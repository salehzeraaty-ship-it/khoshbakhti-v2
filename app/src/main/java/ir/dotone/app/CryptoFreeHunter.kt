package ir.dotone.app
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import org.json.JSONArray

internal data class CryptoBountyLead(
    val title: String,
    val url: String,
    val repository: String,
    val state: String,
    val updatedAt: String,
    val body: String,
    val labels: List<String>
)


internal data class CryptoBountyProgram(
    val name: String, val platform: String, val url: String, val focus: String, val note: String
)

/** Curated official entry points; eligibility and scope must be rechecked on each program page. */
internal object CryptoBountyPrograms {
    val featured = listOf(
        CryptoBountyProgram("Immunefi", "Web3 bug bounty", "https://immunefi.com/bug-bounty/", "قرارداد هوشمند، DeFi و زیرساخت", "هر برنامه محدوده، قوانین تست، KYC و شرایط پرداخت مستقل دارد."),
        CryptoBountyProgram("Ethereum Foundation", "Protocol bounty", "https://ethereum.org/bug-bounty/", "کلاینت‌ها، پروتکل و کامپایلر", "شرایط کشور و محدوده نسخه‌ها را پیش از شروع بررسی کن."),
        CryptoBountyProgram("Etherscan", "Web / API security", "https://etherscan.io/bugbounty", "امنیت وب و سرویس‌های اکسپلورر", "فقط دارایی‌ها و اثرهای داخل محدوده برنامه واجد پاداش‌اند."),
        CryptoBountyProgram("HackerOne", "Security programs", "https://hackerone.com/opportunities/all", "برنامه‌های افشای مسئولانه و باگ‌بانتی", "فقط برنامه‌ای را انتخاب کن که مجوز و safe harbor روشن دارد.")
    )
}

/** Public GitHub issue search. Results are leads only, never proof of payment or legitimacy. */
internal object CryptoBountyFeed {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS).build()

    suspend fun search(query: String): List<CryptoBountyLead> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "عبارت جست‌وجو خالی است." }
        val q = URLEncoder.encode("${query.trim()} is:issue is:open", "UTF-8")
        val request = Request.Builder()
            .url("https://api.github.com/search/issues?q=$q&sort=updated&order=desc&per_page=20")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Khoshbakhti-Android-CryptoHunter")
            .get().build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("جست‌وجوی عمومی GitHub ناموفق بود (${response.code}). ${if (response.code == 403) "محدودیت نرخ درخواست؛ کمی بعد دوباره تلاش کن." else raw.take(180)}")
            val root = JSONObject(raw)
            val arr = root.optJSONArray("items") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val repoApiUrl = item.optString("repository_url")
                    val repo = repoApiUrl.substringAfter("api.github.com/repos/", repoApiUrl)
                    val labelsJson = item.optJSONArray("labels")
                    val labels = buildList { if (labelsJson != null) for (j in 0 until labelsJson.length()) add(labelsJson.optJSONObject(j)?.optString("name").orEmpty()) }
                    add(CryptoBountyLead(
                        title = item.optString("title", "بدون عنوان"),
                        url = item.optString("html_url"),
                        repository = repo,
                        state = item.optString("state"),
                        updatedAt = item.optString("updated_at"),
                        body = item.optString("body").take(5000),
                        labels = labels
                    ))
                }
            }
        }
    }
}

internal object CryptoHunterRules {
    fun reviewPrompt(lead: CryptoBountyLead): String = """
        این مورد را به‌عنوان سرنخ احتمالی درآمد رمزارزی ارزیابی کن، نه فرصت تأییدشده.
        عنوان: ${lead.title}
        مخزن: ${lead.repository}
        نشانی: ${lead.url}
        برچسب‌ها: ${lead.labels.joinToString()}
        متن: ${lead.body}
        خروجی را با این بخش‌ها بده: ۱) آیا واقعاً پاداش مالی/رمزارزی ذکر شده؟ ۲) مبلغ و دارایی و شبکه، اگر صریحاً موجود است ۳) شرایط احراز و کشور ۴) هزینه‌ها و نیاز احتمالی به سرمایه ۵) مهلت و وضعیت بازبودن ۶) ریسک کلاهبرداری/فیشینگ/اتصال کیف پول ۷) مهارت و زمان لازم ۸) قدم بعدی امن.
        اگر اطلاعاتی ذکر نشده، «نامشخص» بنویس. هرگز مبلغ یا پرداخت را حدس نزن. issue عمومی GitHub به‌تنهایی تضمین پرداخت نیست. هیچ تراکنش، امضا، اتصال کیف پول، ارسال پاسخ یا claim انجام نده. CAPTCHA و احراز هویت را دور نزن.
    """.trimIndent()

    fun codeReviewPrompt(sourceCode: String, programRules: String): String = """
        نقش تو دستیار بازبینی ایستای امنیت نرم‌افزار هستی. فقط کد منبعی را بررسی کن که کاربر مالک آن است یا اجازه بررسی‌اش را دارد.
        قوانین/محدوده برنامه که کاربر ارائه کرده: $programRules
        کد منبع: ${sourceCode.take(18000)}
        خروجی فارسی: خلاصه معماری، یافته‌های قابل اثبات با ارجاع به قطعه کد، شدت احتمالی و دلیل، شرایط بهره‌برداری صرفاً در محیط محلی، اصلاح پیشنهادی و تست واحد بی‌خطر.
        هیچ آسیب‌پذیری یا نتیجه آزمایش را جعل نکن. اگر شواهد کافی نیست «نیازمند بررسی» بنویس. کد اکسپلویت عملیاتی، سرقت دارایی، استخراج داده، دسترسی غیرمجاز، DoS یا دستور حمله به شبکه زنده تولید نکن. تست را به mock/local fork یا محیطی که مجوز کتبی دارد محدود کن. گزارش نهایی را فقط پیش‌نویس بدان؛ ارسال و هر تعامل با هدف فقط با تأیید کاربر انجام می‌شود.
    """.trimIndent()

    fun taskPrompt(lead: CryptoBountyLead, userTask: String): String = """
        برای انجام قانونی و اخلاقی وظیفه متناظر با این سرنخ کمک کن.
        سرنخ: ${lead.title} (${lead.url})
        توضیح وظیفه: $userTask
        راه‌حل، چک‌لیست فنی و پیش‌نویس گزارش را تهیه کن. هیچ ادعای آزمایش‌نشده یا آسیب‌پذیری ساختگی نساز. فقط روی سامانه‌ای کار کن که مجوز صریح تست آن وجود دارد. از دسترسی غیرمجاز، استخراج داده، اختلال سرویس، دورزدن CAPTCHA یا افشای اطلاعات خودداری کن. ارسال نهایی و هر اقدام مالی فقط با تأیید کاربر باشد.
    """.trimIndent()
}


internal object CryptoHunterStore {
    private const val PREFS = "crypto_ai_hunter"
    private const val LEADS = "cached_public_leads"

    fun save(context: Context, leads: List<CryptoBountyLead>) {
        val array = JSONArray()
        leads.forEach { lead ->
            array.put(JSONObject().put("title", lead.title).put("url", lead.url)
                .put("repository", lead.repository).put("state", lead.state)
                .put("updatedAt", lead.updatedAt).put("body", lead.body)
                .put("labels", JSONArray(lead.labels)))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(LEADS, array.toString()).putLong("last_scan", System.currentTimeMillis()).apply()
    }

    fun load(context: Context): List<CryptoBountyLead> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(LEADS, "[]") ?: "[]"
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val labels = item.optJSONArray("labels") ?: JSONArray()
                add(CryptoBountyLead(item.optString("title"), item.optString("url"), item.optString("repository"),
                    item.optString("state"), item.optString("updatedAt"), item.optString("body"),
                    (0 until labels.length()).map { labels.optString(it) }))
            }
        }
    }.getOrDefault(emptyList())
}

internal object CryptoHunterScheduler {
    private const val UNIQUE = "khoshbakhti_crypto_hunter_scan"
    fun setEnabled(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context)
        if (!enabled) {
            manager.cancelUniqueWork(UNIQUE)
            context.getSharedPreferences("crypto_ai_hunter", Context.MODE_PRIVATE).edit().putBoolean("auto_scan", false).apply()
            return
        }
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = PeriodicWorkRequestBuilder<CryptoHunterWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints).build()
        manager.enqueueUniquePeriodicWork(UNIQUE, ExistingPeriodicWorkPolicy.UPDATE, request)
        context.getSharedPreferences("crypto_ai_hunter", Context.MODE_PRIVATE).edit().putBoolean("auto_scan", true).apply()
    }
}

class CryptoHunterWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = try {
        val leads = CryptoBountyFeed.search("web3 bounty OR crypto bounty OR paid in crypto")
        CryptoHunterStore.save(applicationContext, leads)
        Result.success()
    } catch (_: Exception) { Result.retry() }
}

@Composable
internal fun CryptoFreeHunterSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("crypto_ai_hunter", Context.MODE_PRIVATE) }
    var query by remember { mutableStateOf("web3 bounty OR crypto bounty OR paid in crypto") }
    var leads by remember { mutableStateOf(CryptoHunterStore.load(context)) }
    var autoScan by remember { mutableStateOf(prefs.getBoolean("auto_scan", false)) }
    var selected by remember { mutableStateOf<CryptoBountyLead?>(null) }
    var task by remember { mutableStateOf("") }
    var sourceCode by remember { mutableStateOf("") }
    var programRules by remember { mutableStateOf("فقط محدوده و قوانین رسمی برنامه‌ای که مجوز تست آن را دارم.") }
    var output by remember { mutableStateOf("برای شروع، سرنخ‌های عمومی GitHub را جست‌وجو کن. این نتایج فقط سرنخ‌اند و پرداخت آن‌ها تضمین‌شده نیست.") }
    var loading by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Crypto AI Hunter", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("کشف سرنخ‌های عمومی باگ‌بانتی، وظایف Web3 و پاداش‌های رمزارزی؛ هوش مصنوعی شرایط را بررسی و کار را آماده می‌کند.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("عبارت جست‌وجو") })
            Button(enabled = !loading && query.isNotBlank(), onClick = {
                loading = true; error = ""; output = "در حال جست‌وجوی issueهای عمومی و باز GitHub…"
                scope.launch {
                    try { leads = CryptoBountyFeed.search(query); CryptoHunterStore.save(context, leads); output = "${leads.size} سرنخ عمومی پیدا شد. هیچ‌کدام هنوز از نظر پرداخت یا اعتبار تأیید نشده‌اند." }
                    catch (e: Exception) { error = e.message ?: "خطای جست‌وجو"; output = error }
                    finally { loading = false }
                }
            }, modifier = Modifier.fillMaxWidth()) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("جست‌وجوی خودکار فرصت‌ها")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("جست‌وجوی پس‌زمینه هر ۶ ساعت", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Text("فقط کشف سرنخ عمومی؛ تحلیل AI پس از انتخاب شما اجرا می‌شود.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoScan, onCheckedChange = { enabled ->
                    autoScan = enabled
                    CryptoHunterScheduler.setEnabled(context, enabled)
                })
            }
            Text("منبع فعلی: GitHub Search API عمومی. محدودیت نرخ دارد و همه بازارها یا همه کمپین‌ها را پوشش نمی‌دهد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        leads.forEach { lead ->
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(lead.title, fontWeight = FontWeight.SemiBold)
                Text(lead.repository, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("به‌روزرسانی: ${lead.updatedAt}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { selected = lead; output = "سرنخ انتخاب شد. برای تحلیل اعتبار و شرایط، دکمه تحلیل را بزن." }) { Text("انتخاب و تحلیل") }
                    TextButton(onClick = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(lead.url))) } }) { Text("مشاهده منبع") }
                }
            } }
        }
        Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("فهرست برنامه‌های رسمی باگ‌بانتی", fontWeight = FontWeight.Bold)
            Text("این‌ها مسیرهای رسمی شروع هستند، نه تضمین پذیرش یا پرداخت. شرایط کشور، KYC، دارایی‌های داخل محدوده و روش تست را در صفحه هر برنامه دوباره بررسی کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CryptoBountyPrograms.featured.forEach { program ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(program.name, fontWeight = FontWeight.SemiBold)
                    Text("${program.focus} · ${program.note}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(program.url))) } }) { Text("باز کردن برنامه رسمی") }
                }
                Divider()
            }
        } }
        Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("کارگاه بازبینی کد با AI", fontWeight = FontWeight.Bold)
            Text("کد قرارداد یا مخزن مجاز خودت را وارد کن تا AI بازبینی ایستا، پیشنهاد اصلاح و تست محلی بی‌خطر آماده کند.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = programRules, onValueChange = { programRules = it }, modifier = Modifier.fillMaxWidth(), label = { Text("قوانین و محدوده مجاز برنامه") }, minLines = 2)
            OutlinedTextField(value = sourceCode, onValueChange = { sourceCode = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp), label = { Text("کد منبع مجاز برای بازبینی") }, minLines = 5)
            Button(enabled = !aiBusy && sourceCode.isNotBlank(), onClick = {
                aiBusy = true
                scope.launch {
                    try { output = FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), CryptoHunterRules.codeReviewPrompt(sourceCode, programRules)) }
                    catch (e: Exception) { output = e.message ?: "خطای AI" }
                    finally { aiBusy = false }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("بازبینی ایستای کد با AI") }
        } }
        selected?.let { lead ->
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحلیل با هوش مصنوعی", fontWeight = FontWeight.Bold)
                Text(lead.title, fontSize = 12.sp)
                Button(enabled = !aiBusy, onClick = {
                    aiBusy = true
                    scope.launch {
                        try { output = FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), CryptoHunterRules.reviewPrompt(lead)) }
                        catch (e: Exception) { output = e.message ?: "خطای AI" }
                        finally { aiBusy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) { if (aiBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("بررسی اعتبار، هزینه و پاداش") }
                OutlinedTextField(value = task, onValueChange = { task = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp), label = { Text("شرح وظیفه یا نیاز فنی (اختیاری)") })
                OutlinedButton(enabled = !aiBusy && task.isNotBlank(), onClick = {
                    aiBusy = true
                    scope.launch {
                        try { output = FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), CryptoHunterRules.taskPrompt(lead, task)) }
                        catch (e: Exception) { output = e.message ?: "خطای AI" }
                        finally { aiBusy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("آماده‌سازی راه‌حل با AI") }
            } }
        }
        Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("گزارش Crypto AI Hunter", fontWeight = FontWeight.Bold)
            if (aiBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(output, fontSize = 12.sp)
        } }
        Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("مرزهای ایمنی و درآمد", fontWeight = FontWeight.Bold)
            Text("این بخش فقط سرنخ عمومی پیدا می‌کند و تحلیل/پیش‌نویس می‌سازد. پذیرش قرارداد، ارسال گزارش، claim، امضای تراکنش و انتقال دارایی خودکار نیست. هرگز seed phrase یا کلید خصوصی وارد نکن. فقط پاداشی درآمد محسوب می‌شود که واقعاً به کیف پول رسیده و شبکه آن تأیید کرده باشد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
    }
}
