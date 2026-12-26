package ir.dotone.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max

private data class DealNumbers(
    val clientBudget: Double,
    val deliveryCost: Double,
    val otherCosts: Double,
    val confidence: Int,
    val risk: Int
) {
    val profit: Double get() = clientBudget - deliveryCost - otherCosts
    val margin: Double get() = if (clientBudget > 0) profit / clientBudget * 100.0 else 0.0
    val expectedProfit: Double get() = profit * confidence.coerceIn(0, 100) / 100.0
    val score: Int get() {
        val marginScore = (margin.coerceIn(0.0, 50.0) * 1.2).toInt()
        return (marginScore + confidence / 2 + (100 - risk) / 3).coerceIn(0, 100)
    }
}

@Composable
fun GlobalDealHunterScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    var client by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("جهانی / بدون محدودیت کشور") }
    var service by remember { mutableStateOf("ترجمه و بومی‌سازی، طراحی وب، تولید محتوای AI، اتوماسیون کسب‌وکار") }
    var budget by remember { mutableStateOf("1000") }
    var providerCost by remember { mutableStateOf("650") }
    var extraCost by remember { mutableStateOf("50") }
    var confidence by remember { mutableFloatStateOf(65f) }
    var risk by remember { mutableFloatStateOf(25f) }
    var source by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("اطلاعات یک فرصت یا پروژه را وارد کن. موتور ابتدا سود و ریسک را محاسبه می‌کند؛ سپس می‌تواند تحلیل چندعاملی AI انجام دهد.") }
    var status by remember { mutableStateOf("آماده تحلیل؛ منبع فرصت هنوز به‌صورت دستی وارد می‌شود.") }
    var busy by remember { mutableStateOf(false) }
    var liveJobs by remember { mutableStateOf<List<LiveJob>>(emptyList()) }
    var loadingLeads by remember { mutableStateOf(false) }
    var leadStatus by remember { mutableStateOf("منابع عمومی کاری هنوز بارگیری نشده‌اند.") }
    var activeStage by remember { mutableStateOf("") }
    val keyAvailable = remember { AiKeyVault.read(context) != null }
    val numbers = DealNumbers(
        budget.toDoubleOrNull() ?: 0.0,
        providerCost.toDoubleOrNull() ?: 0.0,
        extraCost.toDoubleOrNull() ?: 0.0,
        confidence.toInt(), risk.toInt()
    )
    val valid = client.isNotBlank() && service.isNotBlank() && numbers.clientBudget > 0 && numbers.deliveryCost >= 0 && numbers.otherCosts >= 0

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Global Deal Hunter", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("موتور هوشمند شکار قراردادهای جهانی، واسطه‌گری شفاف و مدیریت اجرای پروژه", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text("بازار جهانی") }, leadingIcon = { Icon(Icons.Default.Public, null) })
                AssistChip(onClick = {}, label = { Text("تحلیل چندعاملی AI") }, leadingIcon = { Icon(Icons.Default.AutoAwesome, null) })
            }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("اتصال زنده به منابع فرصت", fontWeight = FontWeight.Bold)
                        Text("Remotive، Arbeitnow و YourWeb3Job", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (loadingLeads) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Button(onClick = {
                        scope.launch {
                            loadingLeads = true
                            leadStatus = "در حال دریافت فرصت‌ها از APIهای عمومی…"
                            try {
                                liveJobs = OpportunityApi.jobs()
                                leadStatus = "${liveJobs.size} فرصت دریافت شد؛ منبع و شرایط هر آگهی را قبل از اقدام بررسی کن."
                            } catch (e: Exception) {
                                leadStatus = "دریافت ناموفق بود: ${e.message ?: "خطای شبکه"}"
                            } finally { loadingLeads = false }
                        }
                    }) { Text("کشف فرصت‌ها") }
                }
                Text(leadStatus, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                if (liveJobs.isNotEmpty()) {
                    Text("برای وارد کردن یک فرصت به فرم قرارداد، آن را انتخاب کن:", fontSize = 11.sp)
                    liveJobs.take(20).forEach { job ->
                        OutlinedCard(onClick = {
                            client = job.company.ifBlank { "شرکت درج‌شده در آگهی" }
                            country = job.location.ifBlank { "جهانی / دورکاری" }
                            service = job.title
                            source = job.url
                            requirements = "عنوان: ${job.title}\nشرکت: ${job.company}\nمکان: ${job.location}\nحقوق اعلام‌شده: ${job.salary}\nتاریخ انتشار: ${job.posted}\nوضعیت منبع: ${job.verification}\n\nشرح کامل و شرایط را در صفحه اصلی آگهی بررسی کن."
                        }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(job.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("${job.company} • ${job.location}", fontSize = 11.sp)
                                Text(job.verification, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text("این‌ها فرصت‌های عمومی هستند، نه قرارداد تأییدشده یا تضمین درآمد. برای ارسال درخواست، وارد سایت اصلی شو.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("اتصال حساب‌های بازار کار", fontWeight = FontWeight.Bold)
                Text("این دو اتصال به تأیید رسمی ارائه‌دهنده نیاز دارند؛ کلید و رمز را داخل برنامه یا چت وارد نکن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { uriHandler.openUri("https://www.fiverr.com/docs/get-access") }) { Text("درخواست API فایور") }
                    OutlinedButton(onClick = { uriHandler.openUri("https://www.upwork.com/developer/keys/apply") }) { Text("بررسی API آپ‌ورک") }
                }
                Text("Fiverr: تا زمان تأیید برنامه و دریافت دسترسی، متصل نیست. Upwork: طبق شرایط فعلی، API برای استفاده شخصی/داخلی است و استفاده تجاری پشتیبانی نمی‌شود؛ بنابراین برای شکار تجاری مشتری فعال نمی‌شود.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ثبت فرصت قرارداد", fontWeight = FontWeight.Bold)
                OutlinedTextField(client, { client = it }, Modifier.fillMaxWidth(), label = { Text("نام مشتری / شرکت") }, singleLine = true)
                OutlinedTextField(country, { country = it }, Modifier.fillMaxWidth(), label = { Text("کشور یا بازار هدف") }, singleLine = true)
                OutlinedTextField(service, { service = it }, Modifier.fillMaxWidth().heightIn(min = 70.dp), label = { Text("خدمت یا نوع پروژه") })
                OutlinedTextField(source, { source = it }, Modifier.fillMaxWidth(), label = { Text("لینک یا منبع فرصت (اختیاری)") }, singleLine = true)
                OutlinedTextField(requirements, { requirements = it }, Modifier.fillMaxWidth().heightIn(min = 100.dp), label = { Text("نیاز مشتری، محدوده کار، موعد و شرایط پرداخت") })
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ماشین‌حساب سود و ریسک", fontWeight = FontWeight.Bold)
                MoneyField("بودجه مشتری (یورو)", budget) { budget = it }
                MoneyField("هزینه مجری / پیمانکار (یورو)", providerCost) { providerCost = it }
                MoneyField("هزینه‌های جانبی (یورو)", extraCost) { extraCost = it }
                Text("احتمال موفقیت تخمینی: ${confidence.toInt()}٪")
                Slider(value = confidence, onValueChange = { confidence = it }, valueRange = 0f..100f)
                Text("ریسک تخمینی پروژه: ${risk.toInt()}٪")
                Slider(value = risk, onValueChange = { risk = it }, valueRange = 0f..100f)
                HorizontalDivider()
                Text("سود پیش‌بینی‌شده: ${money(numbers.profit)} €", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = if (numbers.profit > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Text("حاشیه سود: ${format(numbers.margin)}٪  |  سود تعدیل‌شده با احتمال موفقیت: ${money(numbers.expectedProfit)} €")
                Text("امتیاز اولویت: ${numbers.score}/100", fontWeight = FontWeight.SemiBold)
                Button(enabled = valid, onClick = {
                    result = "مشتری: $client\nبازار: $country\nخدمت: $service\nسود تخمینی: ${money(numbers.profit)} یورو\nحاشیه سود: ${format(numbers.margin)}٪\nسود تعدیل‌شده: ${money(numbers.expectedProfit)} یورو\nامتیاز: ${numbers.score}/100\n\n${if (numbers.profit <= 0) "هشدار: پروژه در برآورد فعلی سودآور نیست." else if (numbers.score >= 70) "اولویت بالا؛ بررسی اعتبار مشتری و قرارداد توصیه می‌شود." else "پیش از اقدام، قیمت و ریسک را دوباره بررسی کن."}"
                    status = "محاسبه محلی انجام شد؛ اعداد برآوردی و وابسته به صحت ورودی‌ها هستند."
                }, modifier = Modifier.fillMaxWidth()) { Text("محاسبه و رتبه‌بندی فرصت") }
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحلیل پیشرفته چندعاملی", fontWeight = FontWeight.Bold)
                Text("چهار نقش هوشمند: تحلیلگر بازار و مشتری، بازرس ریسک و اعتبار، طراح اجرای پروژه، مذاکره‌کننده و قیمت‌گذار.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!keyAvailable) Text("برای تحلیل AI، کلید OpenRouter را در تب دستیار هوش مصنوعی ذخیره کن.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                Text(status, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                Button(enabled = keyAvailable && valid && !busy, onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val base = "مشتری: $client\nبازار: $country\nخدمت: $service\nبودجه مشتری: ${numbers.clientBudget} EUR\nهزینه مجری: ${numbers.deliveryCost} EUR\nهزینه جانبی: ${numbers.otherCosts} EUR\nسود محاسباتی: ${numbers.profit} EUR\nحاشیه سود: ${numbers.margin}%\nاحتمال موفقیت تخمینی کاربر: ${numbers.confidence}%\nریسک تخمینی کاربر: ${numbers.risk}%\nمنبع: $source\nشرح: $requirements"
                            val agents = listOf(
                                "تحلیلگر بازار" to "بازار و نیاز مشتری را بررسی کن؛ فرض‌ها را از واقعیت جدا کن، نشانه‌های تقاضا و تناسب خدمت را بسنج و اطلاعات نامعلوم را فهرست کن.",
                                "بازرس ریسک و اعتبار" to "ریسک کلاهبرداری، اعتبار مشتری، پرداخت، مالکیت محتوا، محرمانگی، قوانین و شرایط پلتفرم را ارزیابی کن. هیچ اعتبار یا هویتی را بدون مدرک تأییدشده فرض نکن.",
                                "معمار اجرا" to "مراحل تحویل، مهارت‌های لازم، زمان‌بندی، معیار پذیرش، کنترل کیفیت و گزینه‌های برون‌سپاری شفاف را طراحی کن.",
                                "قیمت‌گذار و مذاکره‌کننده" to "قیمت پیشنهادی، حداقل سود، نقاط مذاکره و پیش‌نویس پیام حرفه‌ای به مشتری را آماده کن. از ادعای ساختگی و ارسال خودکار خودداری کن."
                            )
                            val outputs = mutableListOf<String>()
                            for ((agent, task) in agents) {
                                activeStage = agent
                                status = "در حال تحلیل: $agent"
                                val prompt = "تو یکی از چهار عامل متخصص Global Deal Hunter هستی. فقط تحلیل و پیش‌نویس تولید کن؛ هیچ اقدامی بیرونی انجام نده. اگر داده‌ای در دسترس نیست صریحاً بگو.\n$task\n\nاطلاعات فرصت:\n$base"
                                outputs += "【$agent】\n" + FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), prompt)
                            }
                            activeStage = "جمع‌بندی نهایی"
                            val synthesis = "نتایج چهار عامل را جمع‌بندی کن؛ تصمیم پیشنهادی (رد/نیازمند بررسی/مناسب)، شروط لازم پیش از قرارداد، سقف هزینه مجری، کف قیمت مشتری، سود خالص برآوردی و پیش‌نویس پیشنهاد را ارائه بده. تضادها و عدم قطعیت‌ها را مشخص کن.\n\n$base\n\n${outputs.joinToString("\n\n")}"
                            val final = FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), synthesis)
                            result = outputs.joinToString("\n\n━━━━━━━━━━━━━━━━━━━━\n\n") + "\n\n━━━━━━━━━━━━━━━━━━━━\n【جمع‌بندی هوشمند】\n$final"
                            status = "تحلیل چهارعاملی و جمع‌بندی کامل شد؛ نتیجه نیازمند بررسی انسانی است."
                        } catch (e: Exception) {
                            status = "خطا در تحلیل: ${e.message ?: "نامشخص"}"
                        } finally { busy = false; activeStage = "" }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Psychology, null)
                    Spacer(Modifier.width(8.dp)); Text(if (busy) "در حال تحلیل $activeStage" else "اجرای تحلیل پیشرفته با ۵ مرحله AI")
                }
                SelectionContainer { Text(result, fontSize = 12.sp) }
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("وضعیت اتصال و خودکارسازی", fontWeight = FontWeight.Bold)
                Text("• تحلیل و محاسبه: داخل برنامه\n• کشف خودکار سرنخ‌های زنده: هنوز به منبع/API مجاز هر بازار متصل نشده\n• ارسال پیام و پیشنهاد: فقط پس از تأیید شما\n• قرارداد و پرداخت: ثبت و پیگیری پس از اتصال سرویس مربوطه؛ بدون انتقال خودکار پول\n• برون‌سپاری: فقط با توافق شفاف مشتری و مجری و رعایت قوانین پلتفرم", fontSize = 12.sp)
                Text("این بخش درآمد را تضمین نمی‌کند. قبل از قبول پروژه، احراز هویت طرفین، شرایط پرداخت، مالیات، مالکیت فکری و قوانین محل فعالیت را بررسی کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}

@Composable
private fun MoneyField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.filter { c -> c.isDigit() || c == '.' }.take(12)) }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true)
}

private fun money(value: Double): String = String.format(Locale.US, "%,.2f", value)
private fun format(value: Double): String = String.format(Locale.US, "%.1f", value)
