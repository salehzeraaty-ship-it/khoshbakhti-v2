package ir.dotone.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private val opportunityHttp = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

internal data class LiveJob(
    val title: String, val company: String, val location: String,
    val remote: Boolean, val verification: String, val url: String,
    val applyUrl: String, val salary: String, val posted: String
)

internal data class LiveAirdrop(
    val title: String, val chain: String, val status: String,
    val description: String, val url: String
)

internal object OpportunityApi {
    private fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val builder = Request.Builder().url(url).get()
        headers.forEach { (k, v) -> builder.header(k, v) }
        opportunityHttp.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            return response.body?.string() ?: "{}"
        }
    }

    /** Combines independent public feeds. A failed provider never suppresses healthy providers. */
    suspend fun jobs(): List<LiveJob> = withContext(Dispatchers.IO) {
        val sources = listOf(
            { parseYourWeb3(get("https://yourweb3job.com/api/v1/jobs?remote=1&per_page=50&page=1")) },
            { parseRemotive(get("https://remotive.com/api/remote-jobs?limit=100")) },
            { parseArbeitNow(get("https://www.arbeitnow.com/api/job-board-api?page=1")) }
        )
        sources.flatMap { source -> runCatching { source() }.getOrDefault(emptyList()) }
            .distinctBy { (it.title + "|" + it.company + "|" + it.url).lowercase() }
            .take(250)
    }

    private fun parseYourWeb3(raw: String): List<LiveJob> = parseJobs(raw, "YourWeb3Job")

    fun parseJobs(raw: String, source: String = "YourWeb3Job"): List<LiveJob> {
        val root = JSONObject(raw)
        val array = root.optJSONArray("jobs") ?: root.optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val j = array.optJSONObject(i) ?: continue
                val company = j.optJSONObject("company")?.optString("name")
                    ?.takeIf { it.isNotBlank() } ?: j.optString("company_name", j.optString("company"))
                val url = j.optString("url").takeIf { it.startsWith("https://") } ?: "https://yourweb3job.com/"
                add(LiveJob(
                    title = j.optString("title", "عنوان نامشخص"), company = company,
                    location = j.optString("location", "Remote"), remote = j.optBoolean("remote"),
                    verification = j.optString("verification", "فهرست‌شده از $source؛ نیازمند بررسی کارفرما"),
                    url = url,
                    applyUrl = j.optString("applyUrl").takeIf { it.startsWith("https://") } ?: url,
                    salary = j.optJSONObject("salary")?.toString().orEmpty(),
                    posted = j.optString("postedAt", j.optString("created_at"))
                ))
            }
        }
    }

    fun parseRemotive(raw: String): List<LiveJob> {
        val array = JSONObject(raw).optJSONArray("jobs") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val j = array.optJSONObject(i) ?: continue
                val url = j.optString("url").takeIf { it.startsWith("https://") } ?: continue
                add(LiveJob(j.optString("title", "عنوان نامشخص"), j.optString("company_name"),
                    j.optString("candidate_required_location", "Worldwide"), true,
                    "فهرست عمومی Remotive؛ بررسی نهایی در سایت کارفرما", url, url,
                    j.optString("salary"), j.optString("publication_date")))
            }
        }
    }

    fun parseArbeitNow(raw: String): List<LiveJob> {
        val array = JSONObject(raw).optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val j = array.optJSONObject(i) ?: continue
                val url = j.optString("url").takeIf { it.startsWith("https://") } ?: continue
                add(LiveJob(j.optString("title", "عنوان نامشخص"), j.optString("company_name"),
                    j.optString("location", "Europe"), j.optBoolean("remote"),
                    "آگهی تجمیع‌شده از ATSها توسط Arbeitnow؛ بررسی نهایی لازم است", url, url,
                    j.optString("salary"), j.optString("created_at")))
            }
        }
    }

    suspend fun jobsRaw(): String = withContext(Dispatchers.IO) {
        val combined = org.json.JSONArray()
        jobs().forEach { j -> combined.put(JSONObject().put("title", j.title).put("company", j.company)
            .put("location", j.location).put("remote", j.remote).put("verification", j.verification)
            .put("url", j.url).put("applyUrl", j.applyUrl).put("salary", j.salary).put("postedAt", j.posted)) }
        JSONObject().put("jobs", combined).toString()
    }

    suspend fun airdrops(apiKey: String): List<LiveAirdrop> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "برای دریافت فهرست زنده ایردراپ، کلید API سرویس Alpha Drops لازم است." }
        val root = JSONObject(get(
            "https://alphadrops.net/api/v1/airdrops?status=active&limit=100&page=1",
            mapOf("Authorization" to "Bearer $apiKey")
        ))
        val array = root.optJSONArray("airdrops") ?: root.optJSONArray("data") ?: JSONArrayCompat.empty()
        buildList {
            for (i in 0 until array.length()) {
                val a = array.optJSONObject(i) ?: continue
                val slug = a.optString("slug")
                val website = a.optString("website").takeIf { it.startsWith("https://") }
                val url = website ?: if (slug.isNotBlank()) "https://alphadrops.net/airdrops/$slug" else "https://alphadrops.net/"
                add(LiveAirdrop(
                    title = a.optString("name", a.optString("title", "کمپین بدون عنوان")),
                    chain = a.optJSONArray("blockchains")?.let { blocks ->
                        (0 until blocks.length()).map { blocks.optString(it) }.filter { it.isNotBlank() }.joinToString(", ")
                    }?.takeIf { it.isNotBlank() } ?: a.optString("blockchain", a.optString("chain", "نامشخص")),
                    status = a.optString("status", "active"),
                    description = a.optString("description", a.optString("category", "جزئیات در منبع اصلی")),
                    url = url
                ))
            }
        }
    }
}

/** Avoids a nullable JSONArray branch while retaining compatibility with provider schema changes. */
private object JSONArrayCompat {
    fun empty() = org.json.JSONArray()
}

@Composable
fun OpportunityHubScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var jobs by remember { mutableStateOf(runCatching { OpportunityApi.parseJobs(prefs.getString("jobs_cache", "{}").orEmpty()) }.getOrDefault(emptyList())) }
    var airdrops by remember { mutableStateOf<List<LiveAirdrop>>(emptyList()) }
    var apiKey by remember { mutableStateOf("") }
    var loadingJobs by remember { mutableStateOf(false) }
    var loadingDrops by remember { mutableStateOf(false) }
    var jobMessage by remember { mutableStateOf("برای دریافت آگهی‌های زنده، دکمه به‌روزرسانی را بزن.") }
    var dropMessage by remember { mutableStateOf("فهرست زنده از Alpha Drops به کلید API توسعه‌دهنده نیاز دارد.") }

    LaunchedEffect(Unit) {
        if (jobs.isEmpty()) {
            runCatching { OpportunityApi.jobs() }.onSuccess { jobs = it }
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("رادار فرصت‌های زنده", fontSize = 25.sp, fontWeight = FontWeight.Bold) }
        item { Text("استخراج از APIهای عمومی/رسمی؛ آگهی یا کمپین به معنی درآمد یا واجدشرایط‌بودن قطعی نیست.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("آگهی‌های شغلی Web3", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    if (loadingJobs) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Button(onClick = {
                        scope.launch {
                            loadingJobs = true; jobMessage = "در حال دریافت آگهی‌ها…"
                            try { jobs = OpportunityApi.jobs(); jobMessage = "${jobs.size} آگهی زنده دریافت شد؛ آدرس درخواست و شرکت را قبل از اقدام بررسی کن." }
                            catch (e: Exception) { jobMessage = "خطا در دریافت آگهی‌ها: ${e.message}" }
                            loadingJobs = false
                        }
                    }) { Text("به‌روزرسانی") }
                }
                Text(jobMessage, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("منابع: YourWeb3Job + Remotive + Arbeitnow • فهرست عمومی چندمنبعی؛ محدودیت‌ها و شرایط هر منبع رعایت می‌شود", fontSize = 10.sp)
            } }
        }
        items(jobs) { job ->
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(job.title, fontWeight = FontWeight.Bold)
                Text(job.company, color = MaterialTheme.colorScheme.primary)
                Text("${job.location} • ${if (job.remote) "دورکاری" else "حضوری/ترکیبی"} • تأیید منبع: ${job.verification}", fontSize = 11.sp)
                if (job.posted.isNotBlank()) Text("انتشار: ${job.posted}", fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { uriHandler.openUri(job.url) }) { Text("جزئیات آگهی") }
                    TextButton(onClick = { uriHandler.openUri(job.applyUrl) }) { Text("درخواست همکاری") }
                }
            } }
        }
        if (jobs.isEmpty()) item { Text("هنوز آگهی‌ای بارگیری نشده است.", fontSize = 12.sp) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("رادار ایردراپ و کمپین‌ها", fontWeight = FontWeight.Bold)
                OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), label = { Text("کلید API سرویس Alpha Drops") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("فهرست فعال", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    if (loadingDrops) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Button(onClick = {
                        scope.launch {
                            loadingDrops = true; dropMessage = "در حال دریافت کمپین‌های فعال…"
                            try { airdrops = OpportunityApi.airdrops(apiKey.trim()); dropMessage = "${airdrops.size} کمپین دریافت شد؛ واجدشرایط‌بودن و امکان claim باید جداگانه بررسی شود." }
                            catch (e: Exception) { dropMessage = "دریافت ناموفق: ${e.message}" }
                            loadingDrops = false
                        }
                    }) { Text("دریافت") }
                }
                Text(dropMessage, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("توجه: طبق مستندات ارائه‌دهنده، دسترسی API نیازمند اشتراک فعال است؛ پیش از ساخت کلید هزینه را بررسی کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { uriHandler.openUri("https://alphadrops.net/docs/api") }) { Text("مستندات و شرایط API") }
            } }
        }
        items(airdrops) { drop ->
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(drop.title, fontWeight = FontWeight.Bold)
                Text("شبکه: ${drop.chain} • وضعیت: ${drop.status}", fontSize = 11.sp)
                Text(drop.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { uriHandler.openUri(drop.url) }) { Text("مشاهده کمپین و شرایط رسمی") }
            } }
        }
        item {
            Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("اتصال Atomic Wallet و انجام claim/انتقال", fontWeight = FontWeight.Bold)
                Text("Atomic Wallet کیف پول خودامانی است و کلید خصوصی را فقط روی دستگاه نگه می‌دارد. این برنامه به حساب یا کلیدهای Atomic دسترسی مستقیم ندارد؛ بنابراین امضای تراکنش خودکار و برداشت بدون تأیید کاربر عمداً پیاده‌سازی نمی‌شود.", fontSize = 12.sp)
                Text("روش امن: خوشبختی فرصت و صفحه رسمی claim را پیدا می‌کند؛ تو صفحه را باز می‌کنی، کیف پول را در خود محیط رسمی وصل می‌کنی، جزئیات تراکنش و کارمزد را بررسی و در Atomic تأیید می‌کنی. پس از ارسال، TXID را در خوشبختی ثبت و تأیید شبکه را بررسی می‌کنی.", fontSize = 12.sp)
                Button(onClick = { uriHandler.openUri("https://atomicwallet.io/dapps") }, modifier = Modifier.fillMaxWidth()) { Text("بازکردن فهرست رسمی DAppهای Atomic") }
                Text("هر درخواست Seed Phrase، کلید خصوصی یا مجوز نامحدود انتقال، مسدود است.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            } }
        }
    }
}


/** Periodically refreshes a public, read-only remote Web3 jobs feed. */
object OpportunityFeedScheduler {
    private const val UNIQUE = "khoshbakhti_web3_jobs_feed"
    fun ensure(context: Context) {
        val request = PeriodicWorkRequestBuilder<JobFeedRefreshWorker>(8, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(UNIQUE, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

class JobFeedRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val raw = OpportunityApi.jobsRaw()
        val count = OpportunityApi.parseJobs(raw).size
        applicationContext.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE).edit()
            .putString("jobs_cache", raw)
            .putLong("jobs_cache_time", System.currentTimeMillis())
            .putString("jobs_cache_status", "$count آگهی دریافت شد")
            .apply()
        Result.success()
    } catch (e: Exception) {
        applicationContext.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE).edit()
            .putString("jobs_cache_status", "خطای دریافت فهرست مشاغل: ${e.message}")
            .apply()
        Result.retry()
    }
}
