package ir.dotone.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class MoneyPlatform(val name: String, val category: String, val url: String, val details: String, val mode: String)
private val moneyPlatforms = listOf(
    MoneyPlatform("Upwork", "فریلنس و پروژه تخصصی", "https://www.upwork.com/", "پروژه‌های برنامه‌نویسی، ترجمه، طراحی و تحلیل؛ روش برداشت و احراز شرایط را در حساب بررسی کن.", "بازار رسمی؛ جست‌وجو و اقدام در سایت"),
    MoneyPlatform("Fiverr", "خدمات و سفارش فریلنس", "https://www.fiverr.com/", "ارائه خدمات و دریافت سفارش؛ ساخت پروفایل و تحویل نهایی با تأیید کاربر.", "بازار رسمی؛ جست‌وجو و اقدام در سایت"),
    MoneyPlatform("Freelancer", "پروژه و مسابقه", "https://www.freelancer.com/", "پروژه‌های دورکاری و مسابقه؛ مراقب هزینه‌ها و شرایط برداشت باش.", "بازار رسمی؛ جست‌وجو و اقدام در سایت"),
    MoneyPlatform("PeoplePerHour", "فریلنس بین‌المللی", "https://www.peopleperhour.com/", "پروژه‌های خدماتی و تخصصی؛ دسترسی کشور و روش پرداخت را بررسی کن.", "بازار رسمی؛ جست‌وجو و اقدام در سایت"),
    MoneyPlatform("ProZ", "ترجمه تخصصی", "https://www.proz.com/", "فرصت‌های ترجمه و همکاری زبانی؛ توافق پرداخت مستقیم با کارفرما را بررسی کن.", "بازار تخصصی؛ جست‌وجو و اقدام در سایت"),
    MoneyPlatform("uTest", "تست نرم‌افزار و گزارش باگ", "https://www.utest.com/signup/", "پروژه‌های تست و گزارش ایراد؛ پرداخت وابسته به پذیرش و کیفیت گزارش است.", "ثبت‌نام رسمی؛ بدون API حساب در برنامه"),
    MoneyPlatform("UserTesting", "تست تجربه کاربری", "https://www.usertesting.com/get-paid-to-test", "بازخورد درباره سایت و اپ؛ روش پرداخت و شرایط کشور را در حساب بررسی کن.", "ثبت‌نام رسمی؛ بدون API حساب در برنامه"),
    MoneyPlatform("Prolific", "مطالعات پژوهشی پولی", "https://www.prolific.com/participants", "شرکت در مطالعات پژوهشی؛ ظرفیت و احراز شرایط بر اساس کشور و پروفایل.", "ثبت‌نام رسمی؛ بدون API حساب در برنامه"),
    MoneyPlatform("HackerOne", "گزارش آسیب‌پذیری مجاز", "https://www.hackerone.com/", "فقط برنامه‌های دارای مجوز و محدوده رسمی؛ پرداخت فقط برای گزارش پذیرفته‌شده.", "برنامه باگ‌بانتی؛ رعایت دقیق محدوده الزامی"),
    MoneyPlatform("Bugcrowd", "برنامه باگ‌بانتی مجاز", "https://www.bugcrowd.com/", "فقط اهداف و آزمون‌های مجاز؛ هیچ اسکن یا اقدام خارج از محدوده انجام نده.", "برنامه باگ‌بانتی؛ رعایت دقیق محدوده الزامی")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyLabScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("khoshbakhti_money_lab", android.content.Context.MODE_PRIVATE) }
    var taskTitle by remember { mutableStateOf("") }
    var taskDetails by remember { mutableStateOf("") }
    var taskType by remember { mutableStateOf("تست نرم‌افزار") }
    var aiResult by remember { mutableStateOf("شرح فرصت یا دستور تست را وارد کن تا هوش مصنوعی آن را ارزیابی و مراحل انجام و گزارش حرفه‌ای را آماده کند.") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(prefs.getString("status", "بدون پروژه") ?: "بدون پروژه") }
    var reward by remember { mutableStateOf(prefs.getString("reward", "0") ?: "0") }
    var history by remember { mutableStateOf(prefs.getString("history", "") ?: "") }
    var showSaved by remember { mutableStateOf(false) }
    var payoutSaved by remember { mutableStateOf(false) }
    var payoutAsset by remember { mutableStateOf(prefs.getString("payout_asset", "USDT") ?: "USDT") }
    var payoutNetwork by remember { mutableStateOf(prefs.getString("payout_network", "هنوز انتخاب نشده") ?: "هنوز انتخاب نشده") }
    var payoutTx by remember { mutableStateOf(prefs.getString("payout_tx", "") ?: "") }
    var payoutAmount by remember { mutableStateOf(prefs.getString("payout_amount", "") ?: "") }
    var payoutStatus by remember { mutableStateOf(prefs.getString("payout_status", "در انتظار واریز") ?: "در انتظار واریز") }
    var coinExAccessId by remember { mutableStateOf("") }
    var coinExSecret by remember { mutableStateOf("") }
    var coinExBalances by remember { mutableStateOf<List<CoinExBalance>>(emptyList()) }
    var coinExBusy by remember { mutableStateOf(false) }
    var coinExMessage by remember { mutableStateOf("اتصال حساب CoinEx هنوز تنظیم نشده است.") }
    var coinExAsset by remember { mutableStateOf("USDT") }
    var coinExChain by remember { mutableStateOf("TRC20") }
    var coinExAddress by remember { mutableStateOf("") }
    var coinExMemo by remember { mutableStateOf("") }
    var coinExDeposits by remember { mutableStateOf<List<CoinExDeposit>>(emptyList()) }
    var withdrawAccessId by remember { mutableStateOf("") }
    var withdrawSecret by remember { mutableStateOf("") }
    var withdrawAmount by remember { mutableStateOf("") }
    var withdrawAddress by remember { mutableStateOf("") }
    var withdrawMemo by remember { mutableStateOf("") }
    var withdrawBusy by remember { mutableStateOf(false) }
    var confirmWithdraw by remember { mutableStateOf(false) }
    var withdrawMessage by remember { mutableStateOf("برداشت فقط پس از تأیید صریح در همین صفحه ارسال می‌شود.") }

    fun saveProgress(newStatus: String = status) {
        status = newStatus
        prefs.edit().putString("status", status).putString("reward", reward).putString("history", history).apply()
    }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("AI Money Lab", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("مرکز هوشمند شکار و اجرای فرصت‌های درآمدی بدون سرمایه اولیه", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("موتور خودکارسازی", fontWeight = FontWeight.Bold)
                Text("۱) ارزیابی اعتبار و شرایط فرصت  ۲) تخمین زمان/ریسک  ۳) آماده‌سازی تست و گزارش با AI  ۴) پیگیری وضعیت و ثبت درآمد", fontSize = 12.sp)
                Text("برای تحلیل هوشمند، کلید OpenRouter را در تب هوش مصنوعی ذخیره کن. اتصال API زنده حساب‌های این بازارها در این نسخه فعال نیست؛ این نسخه لینک رسمی و میزکار AI را فراهم می‌کند و وانمود به اتصال حساب یا پذیرش خودکار پروژه نمی‌کند.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item { Text("منابع فرصت", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        items(moneyPlatforms.size) { index ->
            val p = moneyPlatforms[index]
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text(p.category, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                }
                Text(p.details, fontSize = 12.sp)
                Text("وضعیت اتصال: ${p.mode}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { uriHandler.openUri(p.url) }) { Text("بازکردن منبع رسمی") }
            } }
        }
        item { Text("AI Task Engine", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(taskTitle, { taskTitle = it }, Modifier.fillMaxWidth(), label = { Text("عنوان فرصت یا پروژه") }, singleLine = true)
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(taskType, {}, Modifier.menuAnchor().fillMaxWidth(), readOnly = true, label = { Text("نوع کار") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) })
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        listOf("تست نرم‌افزار", "گزارش باگ مجاز", "تست تجربه کاربری", "مطالعه پژوهشی", "تحلیل شرایط پرداخت").forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { taskType = option; expanded = false })
                        }
                    }
                }
                OutlinedTextField(taskDetails, { taskDetails = it }, Modifier.fillMaxWidth(), minLines = 4, label = { Text("شرح فرصت، قوانین، ورودی یا دستور تست") })
                Button(onClick = {
                    scope.launch {
                        busy = true
                        aiResult = try {
                            val key = AiKeyVault.read(context).orEmpty()
                            FreeAiClient.ask(key, "نقش: متخصص ارزیابی و اجرای کارهای crowdtesting و تحقیقات کاربری. نوع کار: $taskType\nعنوان: ${taskTitle.ifBlank { "بدون عنوان" }}\nشرح و قوانین منبع: $taskDetails\n\nخروجی را به فارسی و با این بخش‌ها بده: (۱) اعتبار/نشانه‌های کلاهبرداری و موارد نامشخص، (۲) شرایط کشور و پرداختی که باید از منبع رسمی بررسی شود، (۳) مراحل مجاز و دقیق انجام، (۴) چک‌لیست تست و شواهد لازم، (۵) پیش‌نویس گزارش حرفه‌ای، (۶) زمان و ریسک تقریبی بدون تضمین درآمد. فقط در محدوده مجاز برنامه تست کن؛ تست مخرب، دسترسی غیرمجاز، دورزدن CAPTCHA، ساخت حساب جعلی یا ارسال خودکار گزارش ممنوع. اگر اطلاعات کافی نیست صریح بگو.")
                        } catch (e: Exception) { "تحلیل انجام نشد: ${e.message}\nابتدا کلید API را در تب هوش مصنوعی ذخیره کن و شرح فرصت را کامل وارد کن." }
                        busy = false
                    }
                }, enabled = !busy && taskDetails.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.AutoAwesome, null)
                    Spacer(Modifier.width(8.dp)); Text("تحلیل و آماده‌سازی با هوش مصنوعی")
                }
                SelectionContainer { Text(aiResult, fontSize = 12.sp) }
                OutlinedButton(onClick = {
                    history = (history + "\n${taskTitle.ifBlank { taskType }} | ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())}").trim()
                    saveProgress("در حال بررسی")
                    showSaved = true
                }, enabled = taskDetails.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("ذخیره فرصت در پیگیری‌ها") }
                if (showSaved) Text("فرصت در پیگیری محلی ذخیره شد.", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
            } }
        }
        item { Text("پیگیری و درآمد تأییدشده", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("وضعیت فعلی: $status", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("در حال بررسی", "ارسال توسط کاربر", "پذیرفته‌شده", "ردشده", "پرداخت‌شده").forEach { s ->
                        TextButton(onClick = { saveProgress(s) }) { Text(s, fontSize = 10.sp) }
                    }
                }
                OutlinedTextField(reward, { reward = it; prefs.edit().putString("reward", it).apply() }, Modifier.fillMaxWidth(), label = { Text("مبلغ دریافتی تأییدشده (فقط پس از واریز)") }, singleLine = true)
                Button(onClick = { saveProgress("پرداخت‌شده"); history = (history + "\nواریزی تأییدشده: $reward").trim(); prefs.edit().putString("history", history).apply() }, modifier = Modifier.fillMaxWidth()) { Text("ثبت واریزی تأییدشده") }
                Text("درآمد تخمینی یا پاداش اعلام‌شده، درآمد واقعی محسوب نمی‌شود. مبلغ را فقط پس از مشاهده واریز ثبت کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (history.isNotBlank()) SelectionContainer { Text("سوابق:\n$history", fontSize = 11.sp) }
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اتصال امن حساب CoinEx (فقط خواندنی)", fontWeight = FontWeight.Bold)
                Text("در CoinEx یک API Key با مجوز فقط مشاهده موجودی بساز؛ مجوز برداشت، معامله و انتقال را فعال نکن. کلید محرمانه با Android Keystore رمزگذاری و روی دستگاه ذخیره می‌شود.", fontSize = 11.sp)
                OutlinedTextField(coinExAccessId, { coinExAccessId = it }, Modifier.fillMaxWidth(), label = { Text("API Access ID") }, singleLine = true)
                OutlinedTextField(coinExSecret, { coinExSecret = it }, Modifier.fillMaxWidth(), label = { Text("API Secret — فقط روی دستگاه") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                Button(onClick = {
                    runCatching { CoinExCredentialVault.save(context, coinExAccessId, coinExSecret) }
                        .onSuccess { coinExSecret = ""; coinExMessage = "کلیدها به‌صورت رمزگذاری‌شده ذخیره شدند. اکنون موجودی را همگام کن." }
                        .onFailure { coinExMessage = "ذخیره امن ناموفق بود: ${it.message}" }
                }, enabled = coinExAccessId.isNotBlank() && coinExSecret.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("ذخیره امن کلیدها") }
                OutlinedButton(onClick = {
                    scope.launch {
                        coinExBusy = true
                        coinExMessage = "در حال اتصال امن به CoinEx…"
                        try {
                            val credentials = CoinExCredentialVault.read(context) ?: error("ابتدا API Key را ذخیره کن")
                            coinExBalances = withContext(kotlinx.coroutines.Dispatchers.IO) { CoinExReadOnlyClient(credentials.first, credentials.second).spotBalances() }
                            coinExMessage = "اتصال موفق؛ ${coinExBalances.size} دارایی از حساب Spot دریافت شد."
                        } catch (e: Exception) { coinExMessage = "اتصال ناموفق: ${e.message}" }
                        coinExBusy = false
                    }
                }, enabled = !coinExBusy, modifier = Modifier.fillMaxWidth()) {
                    if (coinExBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Sync, null)
                    Spacer(Modifier.width(6.dp)); Text("دریافت موجودی زنده CoinEx")
                }
                Text(coinExMessage, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                coinExBalances.forEach { b -> Text("${b.currency}: موجودی ${b.available} | مسدود ${b.frozen}", fontSize = 12.sp) }
                Divider()
                Text("دریافت آدرس واریز و سوابق واریزی تأییدشده", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(coinExAsset, { coinExAsset = it.uppercase() }, Modifier.fillMaxWidth(), label = { Text("دارایی (مثلاً USDT)") }, singleLine = true)
                OutlinedTextField(coinExChain, { coinExChain = it.uppercase() }, Modifier.fillMaxWidth(), label = { Text("نام شبکه دقیق در CoinEx") }, singleLine = true)
                OutlinedButton(onClick = {
                    scope.launch {
                        coinExBusy = true
                        try {
                            val credentials = CoinExCredentialVault.read(context) ?: error("ابتدا API Key را ذخیره کن")
                            val result = withContext(kotlinx.coroutines.Dispatchers.IO) { CoinExReadOnlyClient(credentials.first, credentials.second).depositAddress(coinExAsset, coinExChain) }
                            coinExAddress = result.first; coinExMemo = result.second
                            coinExMessage = "آدرس واریز از CoinEx دریافت شد؛ شبکه و Memo را قبل از استفاده تطبیق بده."
                        } catch (e: Exception) { coinExMessage = "دریافت آدرس ناموفق: ${e.message}" }
                        coinExBusy = false
                    }
                }, enabled = !coinExBusy, modifier = Modifier.fillMaxWidth()) { Text("دریافت آدرس واریز") }
                if (coinExAddress.isNotBlank()) SelectionContainer {
                    Text("آدرس: $coinExAddress\nMemo/Tag: ${coinExMemo.ifBlank { "ندارد" }}", fontSize = 11.sp)
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        coinExBusy = true
                        try {
                            val credentials = CoinExCredentialVault.read(context) ?: error("ابتدا API Key را ذخیره کن")
                            coinExDeposits = withContext(kotlinx.coroutines.Dispatchers.IO) { CoinExReadOnlyClient(credentials.first, credentials.second).recentDeposits(coinExAsset) }
                            coinExMessage = "${coinExDeposits.size} رکورد واریز از CoinEx دریافت شد؛ فقط وضعیت finish واریز قطعی محسوب می‌شود."
                        } catch (e: Exception) { coinExMessage = "دریافت سوابق ناموفق: ${e.message}" }
                        coinExBusy = false
                    }
                }, enabled = !coinExBusy, modifier = Modifier.fillMaxWidth()) { Text("همگام‌سازی سوابق واریز") }
                coinExDeposits.forEach { d -> Text("${d.currency} ${d.amount} • ${d.chain} • ${d.status} • ${d.txId}", fontSize = 11.sp) }
                TextButton(onClick = {
                    CoinExCredentialVault.clear(context); coinExAccessId = ""; coinExSecret = ""; coinExBalances = emptyList(); coinExDeposits = emptyList(); coinExAddress = ""; coinExMemo = ""
                    coinExMessage = "کلیدهای ذخیره‌شده از این دستگاه پاک شدند."
                }) { Text("پاک‌کردن کلیدهای ذخیره‌شده") }
                Text("این کلید فقط موجودی Spot را می‌خواند. برداشت در کارت جداگانه، با API Key مستقل، آدرس فهرست سفید و تأیید نهایی کاربر انجام می‌شود؛ برداشت پس‌زمینه یا بی‌تأیید فعال نیست.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("برداشت CoinEx به آدرس از پیش تأییدشده", fontWeight = FontWeight.Bold)
                Text("برای این بخش یک API Key جداگانه با مجوز برداشت بساز و آدرس مقصد را ابتدا در فهرست سفید CoinEx ثبت کن. این کلید با کلید فقط‌خواندنی جدا ذخیره می‌شود. هیچ برداشت زمان‌بندی‌شده یا بی‌تأییدی اجرا نمی‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                OutlinedTextField(withdrawAccessId, { withdrawAccessId = it }, Modifier.fillMaxWidth(), label = { Text("Withdrawal API Access ID") }, singleLine = true)
                OutlinedTextField(withdrawSecret, { withdrawSecret = it }, Modifier.fillMaxWidth(), label = { Text("Withdrawal API Secret") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                Button(onClick = {
                    runCatching { CoinExWithdrawalCredentialVault.save(context, withdrawAccessId, withdrawSecret) }
                        .onSuccess { withdrawSecret = ""; withdrawMessage = "کلید برداشت جداگانه روی دستگاه رمزگذاری شد." }
                        .onFailure { withdrawMessage = "ذخیره کلید ناموفق: ${it.message}" }
                }, enabled = withdrawAccessId.isNotBlank() && withdrawSecret.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("ذخیره امن کلید برداشت") }
                OutlinedTextField(coinExAsset, {}, Modifier.fillMaxWidth(), readOnly = true, label = { Text("دارایی") })
                OutlinedTextField(coinExChain, { coinExChain = it.uppercase() }, Modifier.fillMaxWidth(), label = { Text("شبکه دقیق CoinEx") }, singleLine = true)
                OutlinedTextField(withdrawAmount, { withdrawAmount = it }, Modifier.fillMaxWidth(), label = { Text("مبلغ برداشت") }, singleLine = true)
                OutlinedTextField(withdrawAddress, { withdrawAddress = it.trim() }, Modifier.fillMaxWidth(), label = { Text("آدرس مقصدِ فهرست سفید") }, minLines = 2)
                OutlinedTextField(withdrawMemo, { withdrawMemo = it }, Modifier.fillMaxWidth(), label = { Text("Memo / Tag (در صورت نیاز)") }, singleLine = true)
                Button(enabled = !withdrawBusy && withdrawAmount.isNotBlank() && withdrawAddress.isNotBlank(), onClick = { confirmWithdraw = true }, modifier = Modifier.fillMaxWidth()) { Text("بررسی و تأیید برداشت") }
                Text(withdrawMessage, fontSize = 11.sp)
                TextButton(onClick = { CoinExWithdrawalCredentialVault.clear(context); withdrawAccessId = ""; withdrawSecret = ""; withdrawMessage = "کلید برداشت از این دستگاه پاک شد." }) { Text("پاک‌کردن کلید برداشت") }
            } }
        }
        item { Text("مقصد درآمد رمزارزی — CoinEx", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مقصد اصلی: CoinEx  |  جایگزین: Atomic Wallet", fontWeight = FontWeight.SemiBold)
                Text("این پنل برای ثبت و تطبیق واریزی‌هاست. اتصال خواندن موجودی در بخش بالا فعال است؛ آدرس واریز را از API رسمی یا حساب خودت بررسی کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(payoutAsset, { payoutAsset = it; prefs.edit().putString("payout_asset", it).apply() }, Modifier.fillMaxWidth(), label = { Text("دارایی (مثلاً USDT)") }, singleLine = true)
                OutlinedTextField(payoutNetwork, { payoutNetwork = it; prefs.edit().putString("payout_network", it).apply() }, Modifier.fillMaxWidth(), label = { Text("شبکه دقیق واریز (مثلاً ERC20 / TRC20)") }, singleLine = true)
                OutlinedTextField(payoutAmount, { payoutAmount = it; prefs.edit().putString("payout_amount", it).apply() }, Modifier.fillMaxWidth(), label = { Text("مبلغ واریزی") }, singleLine = true)
                OutlinedTextField(payoutTx, { payoutTx = it; prefs.edit().putString("payout_tx", it).apply() }, Modifier.fillMaxWidth(), label = { Text("شناسه تراکنش TXID (اختیاری)") }, minLines = 2)
                Text("وضعیت: $payoutStatus", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { payoutStatus = "در انتظار واریز"; prefs.edit().putString("payout_status", payoutStatus).apply() }) { Text("در انتظار") }
                    TextButton(onClick = { payoutStatus = "در حال تأیید شبکه"; prefs.edit().putString("payout_status", payoutStatus).apply() }) { Text("در حال تأیید") }
                    TextButton(onClick = { payoutStatus = "تأییدشده توسط کاربر"; prefs.edit().putString("payout_status", payoutStatus).apply() }) { Text("تأیید شد") }
                }
                Button(onClick = { prefs.edit().putString("payout_asset", payoutAsset).putString("payout_network", payoutNetwork).putString("payout_amount", payoutAmount).putString("payout_tx", payoutTx).putString("payout_status", payoutStatus).apply(); payoutSaved = true }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره اطلاعات واریزی") }
                if (payoutSaved) Text("اطلاعات واریزی روی همین دستگاه ذخیره شد.", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                TextButton(onClick = { uriHandler.openUri("https://www.coinex.com/") }) { Text("بازکردن وب‌سایت رسمی CoinEx") }
                Text("هشدار: شبکه انتخابی باید دقیقاً با شبکه برداشت مبدأ و شبکه واریز CoinEx یکسان باشد. قبل از انتقال اصلی، حداقل واریز و کارمزد را بررسی و در صورت امکان ابتدا مبلغ آزمایشی بفرست. عبارت بازیابی، کلید خصوصی، رمز یا کد ورود را هرگز در برنامه وارد نکن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            } }
        }
        item {
            Text("مرزهای ایمنی: برنامه می‌تواند جست‌وجو، تحلیل، آماده‌سازی و پیگیری را خودکار کند؛ اما ورود به حساب، قبول قرارداد، ارسال نهایی، احراز هویت و دریافت پول باید با حساب و تأیید خودت انجام شود. رمز عبور، کد یک‌بارمصرف یا عبارت بازیابی کیف پول را وارد نکن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmWithdraw) {
        AlertDialog(onDismissRequest = { if (!withdrawBusy) confirmWithdraw = false },
                title = { Text("تأیید نهایی برداشت") },
                text = { Text("درخواست برداشت ${withdrawAmount} ${coinExAsset} روی شبکه ${coinExChain} به آدرس زیر ارسال شود؟\n${withdrawAddress}\nاین عملیات ممکن است برگشت‌ناپذیر باشد. آدرس، شبکه، Memo، حداقل برداشت و کارمزد را دوباره بررسی کن.") },
                confirmButton = { TextButton(enabled = !withdrawBusy, onClick = {
                    confirmWithdraw = false
                    scope.launch {
                        withdrawBusy = true; withdrawMessage = "در حال ارسال درخواست به CoinEx…"
                        try {
                            val credentials = CoinExWithdrawalCredentialVault.read(context) ?: error("ابتدا کلید برداشت را ذخیره کن")
                            val result = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                CoinExWithdrawalClient(credentials.first, credentials.second).withdraw(coinExAsset, coinExChain, withdrawAddress, withdrawAmount, withdrawMemo)
                            }
                            withdrawMessage = "درخواست ثبت شد؛ شناسه: ${result.id} • وضعیت: ${result.status} • کارمزد: ${result.fee.ifBlank { "در انتظار پاسخ" }} • TXID: ${result.txId.ifBlank { "هنوز صادر نشده" }}"
                        } catch (e: Exception) { withdrawMessage = "نتیجه درخواست نامشخص/ناموفق: ${e.message}. اگر خطای شبکه رخ داده، پیش از ارسال مجدد سوابق برداشت CoinEx را بررسی کن تا برداشت تکراری نشود." }
                        withdrawBusy = false
                    }
                }) { Text("ارسال برداشت") } },
                dismissButton = { TextButton(onClick = { confirmWithdraw = false }) { Text("انصراف") } })

    }
}
}
