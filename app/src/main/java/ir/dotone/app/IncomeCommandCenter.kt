package ir.dotone.app

import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun IncomeCommandCenterScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("income_command_center", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var clientNeed by remember { mutableStateOf("") }
    var clientRegion by remember { mutableStateOf("جهانی") }
    var portfolioSkills by remember { mutableStateOf("ترجمه، تولید محتوا، تحقیق و ورود اطلاعات") }
    var serviceType by remember { mutableStateOf("ترجمه") }
    var serviceInput by remember { mutableStateOf("") }
    var affiliateName by remember { mutableStateOf("") }
    var affiliateTerms by remember { mutableStateOf("") }
    var riskText by remember { mutableStateOf("") }
    var invoiceTitle by remember { mutableStateOf("") }
    var invoiceAmount by remember { mutableStateOf("") }
    var invoiceCurrency by remember { mutableStateOf("EUR") }
    var invoiceStatus by remember { mutableStateOf("در انتظار پرداخت") }
    var invoices by remember { mutableStateOf(prefs.getStringSet("invoices", emptySet())?.toList() ?: emptyList()) }
    var output by remember { mutableStateOf("از بخش‌های زیر برای آماده‌سازی کار، پیشنهاد، نمونه‌کار و بررسی فرصت استفاده کن.") }
    var automationOn by remember { mutableStateOf(context.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE).getBoolean("auto_income_enabled", false)) }
    var showEventDialog by remember { mutableStateOf(false) }
    var eventType by remember { mutableStateOf("دریافت قرارداد جدید") }
    var eventTitle by remember { mutableStateOf("") }
    var eventAmount by remember { mutableStateOf("") }
    var pendingNotification by remember { mutableStateOf<Pair<String, String>?>(null) }
    var eventLog by remember { mutableStateOf(prefs.getStringSet("income_events", emptySet())?.toList()?.sortedDescending() ?: emptyList()) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingNotification?.let { IncomeNotificationCenter.show(context, it.first, it.second, IncomeNotificationType.fromManualTitle(it.first)) }
        pendingNotification = null
    }
    fun notifyEvent(title: String, message: String) {
        IncomeNotificationCenter.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingNotification = title to message
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else IncomeNotificationCenter.show(context, title, message, IncomeNotificationType.fromManualTitle(title))
    }
    fun saveEvent() {
        if (eventTitle.isBlank()) return
        val detail = if (eventAmount.isBlank()) eventTitle.trim() else "${eventTitle.trim()} • ${eventAmount.trim()}"
        val record = listOf(System.currentTimeMillis().toString(), eventType, detail).joinToString("\u001F")
        eventLog = (listOf(record) + eventLog).take(100)
        prefs.edit().putStringSet("income_events", eventLog.toSet()).apply()
        notifyEvent("خوشبختی: $eventType", detail)
        eventTitle = ""; eventAmount = ""; showEventDialog = false
    }
    var busy by remember { mutableStateOf(false) }
    var action by remember { mutableStateOf("") }
    val aiReady = remember { AiKeyVault.read(context) != null }
    val paid = invoices.count { it.split("\u001F").getOrElse(3) { "" } == "پرداخت شد" }
    val pending = invoices.size - paid

    fun saveInvoices(values: List<String>) {
        invoices = values
        prefs.edit().putStringSet("invoices", values.toSet()).apply()
    }
    fun askAi(label: String, prompt: String) {
        if (!aiReady || busy || prompt.isBlank()) return
        busy = true
        action = label
        scope.launch {
            output = try { FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), prompt) }
            catch (e: Exception) { "خطا: ${e.message ?: "ارتباط با هوش مصنوعی ناموفق بود."}" }
            finally { busy = false; action = "" }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("مدیر درآمد جهانی AI", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("مرکز هماهنگی شکار مشتری، ساخت نمونه‌کار، تولید خدمات، همکاری در فروش، قرارداد و کنترل ریسک. این ابزارها فرصت را آماده می‌کنند؛ درآمد فقط پس از پرداخت واقعی قطعی است.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = if (automationOn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (automationOn) Icons.Default.Radar else Icons.Default.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(38.dp), tint = if (automationOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("موتور درآمدزایی هوشمند", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(if (automationOn) "پایش زمان‌بندی‌شده فرصت‌های عمومی و موجودی کیف پول فعال است." else "با شروع، پایش زمان‌بندی‌شده فرصت‌های عمومی و موجودی کیف پول فعال می‌شود.", fontSize = 12.sp)
                    Button(onClick = {
                        if (automationOn) AutoIncomeEngine.stop(context) else AutoIncomeEngine.start(context)
                        automationOn = !automationOn
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(if (automationOn) Icons.Default.PauseCircle else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(7.dp)); Text(if (automationOn) "توقف عملیات خودکار" else "شروع خودکار درآمدزایی")
                    }
                    Text("قبول سفارش، امضای قرارداد، ارسال نهایی و انتقال وجه بدون تأیید تو انجام نمی‌شود.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اعلان‌های قرارداد و واریزی", fontWeight = FontWeight.Bold)
                Text("برای رویدادهایی که از بازار یا بانک هنوز اتصال مستقیم ندارند، آن‌ها را اینجا ثبت کن تا در برنامه ذخیره و به‌صورت اعلان گوشی نمایش داده شوند.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { eventType = "دریافت قرارداد جدید"; showEventDialog = true }, modifier = Modifier.weight(1f)) { Text("قرارداد جدید", fontSize = 11.sp) }
                    OutlinedButton(onClick = { eventType = "تأیید قرارداد"; showEventDialog = true }, modifier = Modifier.weight(1f)) { Text("تأیید قرارداد", fontSize = 11.sp) }
                }
                Button(onClick = { eventType = "واریزی دریافت شد"; showEventDialog = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.NotificationsActive, null); Spacer(Modifier.width(6.dp)); Text("ثبت واریزی و ارسال اعلان") }
                if (eventLog.isNotEmpty()) {
                    Text("آخرین رویدادها", fontWeight = FontWeight.SemiBold)
                    eventLog.take(5).forEach { entry ->
                        val parts = entry.split("\u001F")
                        Text("• ${parts.getOrElse(1) { "رویداد" }}: ${parts.getOrElse(2) { "" }}", fontSize = 11.sp)
                    }
                }
            } }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CenterMetric("پرونده‌ها", invoices.size.toString(), Modifier.weight(1f))
                CenterMetric("پرداخت‌شده", paid.toString(), Modifier.weight(1f))
                CenterMetric("در انتظار", pending.toString(), Modifier.weight(1f))
            }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("وضعیت موتور هوش مصنوعی", fontWeight = FontWeight.Bold)
                Text(if (aiReady) "کلید AI ذخیره شده؛ تولید متن و تحلیل در صورت دسترسی سرویس فعال است." else "برای تولید پیشنهاد و انجام خدمات، ابتدا کلید OpenRouter را در تب «هوش مصنوعی» ذخیره کن.", fontSize = 12.sp, color = if (aiReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Text("پیشنهادها، رزومه و خروجی خدمات به‌صورت پیش‌نویس هستند؛ ارسال به مشتری و قبول قرارداد با تأیید تو انجام می‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("۱. شکارچی مشتری و پروژه", fontWeight = FontWeight.Bold)
                OutlinedTextField(clientNeed, { clientNeed = it }, Modifier.fillMaxWidth(), label = { Text("نوع خدمت یا نیاز مشتری") })
                OutlinedTextField(clientRegion, { clientRegion = it }, Modifier.fillMaxWidth(), label = { Text("کشور / بازار هدف") }, singleLine = true)
                Button(onClick = { val q = "freelance ${clientNeed.ifBlank { "translation content writing data entry" }} jobs clients ${clientRegion}"; runCatching { uriHandler.openUri("https://www.google.com/search?q=" + java.net.URLEncoder.encode(q, "UTF-8")) } }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Search, null); Spacer(Modifier.width(6.dp)); Text("جست‌وجوی مشتری و پروژه در وب") }
                OutlinedButton(enabled = aiReady && !busy && clientNeed.isNotBlank(), onClick = { askAi("پیشنهاد مشتری", "برای خدمت ${clientNeed} در بازار ${clientRegion} یک پیشنهاد حرفه‌ای کوتاه به فارسی و انگلیسی، کلیدواژه‌های جست‌وجو، مشتری ایده‌آل و معیار تشخیص پروژه معتبر بساز. ادعای تجربه یا نمونه‌کار ساختگی نکن.") }, modifier = Modifier.fillMaxWidth()) { Text(if (busy && action == "پیشنهاد مشتری") "در حال ساخت…" else "ساخت پیام پیشنهاد همکاری") }
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("۲. سازنده رزومه و نمونه‌کار", fontWeight = FontWeight.Bold)
                OutlinedTextField(portfolioSkills, { portfolioSkills = it }, Modifier.fillMaxWidth(), label = { Text("مهارت‌ها و خدمات واقعی تو") }, minLines = 2)
                Button(enabled = aiReady && !busy && portfolioSkills.isNotBlank(), onClick = { askAi("نمونه‌کار", "برای مهارت‌های زیر یک پروفایل فریلنسری صادقانه، عنوان حرفه‌ای، معرفی کوتاه، سه نمونه‌کار تمرینی که صریحاً نمونه فرضی باشند، و فهرست خدمات قابل فروش تهیه کن: $portfolioSkills") }, modifier = Modifier.fillMaxWidth()) { Text("ساخت رزومه و نمونه‌کار") }
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("۳. کارخانه خدمات هوش مصنوعی", fontWeight = FontWeight.Bold)
                var serviceExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = serviceExpanded, onExpandedChange = { serviceExpanded = it }) {
                    OutlinedTextField(serviceType, {}, Modifier.menuAnchor().fillMaxWidth(), readOnly = true, label = { Text("نوع خدمت") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(serviceExpanded) })
                    ExposedDropdownMenu(expanded = serviceExpanded, onDismissRequest = { serviceExpanded = false }) {
                        listOf("ترجمه", "تولید محتوا", "خلاصه‌سازی", "تحقیق", "ورود و پاک‌سازی داده", "ویرایش متن", "پاسخ به مشتری").forEach { opt -> DropdownMenuItem(text = { Text(opt) }, onClick = { serviceType = opt; serviceExpanded = false }) }
                    }
                }
                OutlinedTextField(serviceInput, { serviceInput = it }, Modifier.fillMaxWidth().heightIn(min = 110.dp), label = { Text("متن یا دستور مشتری") })
                Button(enabled = aiReady && !busy && serviceInput.isNotBlank(), onClick = { askAi("تولید خدمت", "خدمت $serviceType را با کیفیت و به‌صورت خروجی نهایی انجام بده. اگر اطلاعات لازم کم است سؤال مشخص بپرس. متن ورودی: $serviceInput") }, modifier = Modifier.fillMaxWidth()) { Text(if (busy && action == "تولید خدمت") "در حال انجام…" else "انجام خدمت با AI") }
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("۴. شکارچی همکاری در فروش", fontWeight = FontWeight.Bold)
                OutlinedTextField(affiliateName, { affiliateName = it }, Modifier.fillMaxWidth(), label = { Text("نام برنامه یا لینک رسمی") })
                OutlinedTextField(affiliateTerms, { affiliateTerms = it }, Modifier.fillMaxWidth(), label = { Text("شرایط، کشورها و هزینه‌ها (در صورت اطلاع)") }, minLines = 2)
                Button(enabled = aiReady && !busy && affiliateName.isNotBlank(), onClick = { askAi("بررسی افیلیت", "برنامه همکاری در فروش زیر را ارزیابی کن. فقط بر اساس اطلاعات داده‌شده نتیجه بگیر؛ موارد نامعلوم را نامعلوم اعلام کن. هزینه ثبت‌نام، خرید اجباری، حداقل برداشت، کشور مجاز، روش پرداخت، کوکی و ریسک کلاهبرداری را بررسی و چک‌لیست راستی‌آزمایی رسمی بده. برنامه: $affiliateName. شرایط: $affiliateTerms") }, modifier = Modifier.fillMaxWidth()) { Text("تحلیل شرایط و ریسک افیلیت") }
                Text("هیچ برنامه‌ای بدون بررسی صفحه رسمی و شرایط کشور محل اقامت، رایگان یا واجد شرایط فرض نمی‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("۵. محافظ درآمد و ضدکلاهبرداری", fontWeight = FontWeight.Bold)
                OutlinedTextField(riskText, { riskText = it }, Modifier.fillMaxWidth().heightIn(min = 90.dp), label = { Text("لینک، متن پیشنهاد یا درخواست پرداخت") })
                Button(enabled = aiReady && !busy && riskText.isNotBlank(), onClick = { askAi("ممیزی ریسک", "این پیشنهاد کاری/درآمدی را از نظر کلاهبرداری بررسی کن. نشانه‌های خطر، ادعاهای قابل راستی‌آزمایی، اطلاعات نامعلوم و اقدام امن بعدی را جدا کن. هرگز قطعی اعلام نکن مگر مدرک کافی وجود داشته باشد. متن: $riskText") }, modifier = Modifier.fillMaxWidth()) { Text("بررسی امنیت و اعتبار پیشنهاد") }
                Text("درخواست عبارت بازیابی، کلید خصوصی، پرداخت برای آزادسازی جایزه یا سود تضمینی را نشانه خطر جدی بدان.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("۶. دفتر قرارداد، فاکتور و دستمزد", fontWeight = FontWeight.Bold)
                OutlinedTextField(invoiceTitle, { invoiceTitle = it }, Modifier.fillMaxWidth(), label = { Text("نام مشتری / پروژه") }, singleLine = true)
                OutlinedTextField(invoiceAmount, { invoiceAmount = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("مبلغ فاکتور") }, singleLine = true)
                OutlinedTextField(invoiceCurrency, { invoiceCurrency = it.uppercase(Locale.ROOT).take(8) }, Modifier.fillMaxWidth(), label = { Text("واحد پول") }, singleLine = true)
                var statusExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
                    OutlinedTextField(invoiceStatus, {}, Modifier.menuAnchor().fillMaxWidth(), readOnly = true, label = { Text("وضعیت") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(statusExpanded) })
                    ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                        listOf("در انتظار پرداخت", "پرداخت شد", "لغو شد").forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { invoiceStatus = s; statusExpanded = false }) }
                    }
                }
                Button(onClick = { val amount = invoiceAmount.toDoubleOrNull(); if (invoiceTitle.isNotBlank() && amount != null && amount > 0 && invoiceCurrency.isNotBlank()) { saveInvoices(invoices + listOf(invoiceTitle.trim(), amount.toString(), invoiceCurrency, invoiceStatus).joinToString("\u001F")); invoiceTitle = ""; invoiceAmount = "" } }, modifier = Modifier.fillMaxWidth()) { Text("ثبت فاکتور / طلب") }
                Text("ثبت محلی است و پرداخت بانکی یا صرافی را مستقلاً تأیید نمی‌کند.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item { Text("فاکتورها و وضعیت پرداخت", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        if (invoices.isEmpty()) item { Text("هنوز فاکتوری ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(invoices) { row ->
            val p = row.split("\u001F")
            Card { Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(p.getOrElse(0) { "پروژه" }, fontWeight = FontWeight.SemiBold)
                    Text("${p.getOrElse(1) { "" }} ${p.getOrElse(2) { "" }} • ${p.getOrElse(3) { "" }}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { saveInvoices(invoices - row) }) { Text("حذف") }
            } }
        }
        item {
            Card { Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("خروجی آخر هوش مصنوعی", fontWeight = FontWeight.Bold)
                SelectionContainer { Text(output, fontSize = 13.sp) }
                OutlinedButton(enabled = output.isNotBlank(), onClick = { val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager; cm.setPrimaryClip(android.content.ClipData.newPlainText("خوشبختی", output)) }, modifier = Modifier.fillMaxWidth()) { Text("کپی خروجی") }
            } }
        }
        item {
            Text("اتصال واقعی به بازارها، استخراج خودکار آگهی‌های خصوصی، ارسال پیشنهاد، قبول قرارداد و دریافت وجه به مجوز و API رسمی هر سرویس نیاز دارد. این نسخه ابزار جست‌وجوی عمومی و آماده‌سازی کار را ارائه می‌دهد و ادعای اتصال حساب یا درآمد تضمینی ندارد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showEventDialog) {
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text(eventType) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(eventTitle, { eventTitle = it }, label = { Text("نام مشتری / پروژه") }, singleLine = true)
                    OutlinedTextField(eventAmount, { eventAmount = it }, label = { Text("مبلغ و واحد پول (اختیاری)") }, singleLine = true)
                    Text("این ثبت دستی است و به‌تنهایی دریافت قرارداد یا واریز بانکی را اثبات نمی‌کند.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = { TextButton(enabled = eventTitle.isNotBlank(), onClick = { saveEvent() }) { Text("ثبت و اعلان") } },
            dismissButton = { TextButton(onClick = { showEventDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun CenterMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold); Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}
