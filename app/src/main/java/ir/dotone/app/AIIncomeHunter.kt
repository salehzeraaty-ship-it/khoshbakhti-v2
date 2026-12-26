package ir.dotone.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun AIIncomeHunterScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var pay by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var acceptance by remember { mutableFloatStateOf(50f) }
    var aiFit by remember { mutableFloatStateOf(70f) }
    var trust by remember { mutableFloatStateOf(70f) }
    var details by remember { mutableStateOf("") }
    var analysis by remember { mutableStateOf("اطلاعات یک فرصت کاری را وارد کن تا امتیاز اولیه و پیشنهاد اجرای آن محاسبه شود.") }
    var busy by remember { mutableStateOf(false) }
    var multiAgentBusy by remember { mutableStateOf(false) }
    var multiAgentStatus by remember { mutableStateOf("چهار عامل مستقل: پژوهشگر، تحلیلگر، برنامه‌ریز و بازرس") }
    val keyAvailable = remember { AiKeyVault.read(context) != null }

    val payValue = pay.toDoubleOrNull()
    val hoursValue = hours.toDoubleOrNull()
    val hourly = if (payValue != null && hoursValue != null && hoursValue > 0) payValue / hoursValue else 0.0
    val score = AIIncomeHunterRules.score(payValue, hoursValue, acceptance.toDouble(), aiFit.toDouble(), trust.toDouble()).toDouble()

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("AI Income Hunter", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("شکارچی هوشمند فرصت‌های درآمد واقعی؛ مقایسه دستمزد، زمان، احتمال پذیرش، تناسب با AI و اعتبار پرداخت‌کننده.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ارزیابی فرصت کاری", fontWeight = FontWeight.Bold)
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان کار / بازار") }, singleLine = true)
                OutlinedTextField(pay, { pay = it.filter { c -> c.isDigit() || c == '.' }.take(12) }, Modifier.fillMaxWidth(), label = { Text("دستمزد تخمینی (یورو)") }, singleLine = true)
                OutlinedTextField(hours, { hours = it.filter { c -> c.isDigit() || c == '.' }.take(8) }, Modifier.fillMaxWidth(), label = { Text("زمان انجام (ساعت)") }, singleLine = true)
                Text("احتمال پذیرش تخمینی: ${acceptance.toInt()}٪")
                Slider(value = acceptance, onValueChange = { acceptance = it }, valueRange = 0f..100f)
                Text("تناسب با توانایی هوش مصنوعی: ${aiFit.toInt()}٪")
                Slider(value = aiFit, onValueChange = { aiFit = it }, valueRange = 0f..100f)
                Text("اعتبار پرداخت‌کننده: ${trust.toInt()}٪")
                Slider(value = trust, onValueChange = { trust = it }, valueRange = 0f..100f)
                OutlinedTextField(details, { details = it }, Modifier.fillMaxWidth().heightIn(min = 90.dp), label = { Text("شرح کار، شرایط پرداخت و لینک/اطلاعات منبع") })
                HorizontalDivider()
                Text("امتیاز اولیه: ${score.toInt()} از 100", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(if (hourly > 0) "نرخ ناخالص تخمینی: ${"%.2f".format(java.util.Locale.US, hourly)} یورو در ساعت" else "برای محاسبه نرخ ساعتی، دستمزد و زمان را وارد کن.", fontSize = 12.sp)
                Button(onClick = {
                    analysis = "عنوان: ${title.ifBlank { "بدون عنوان" }}\nامتیاز: ${score.toInt()}/100\nنرخ ساعتی ناخالص: ${"%.2f".format(java.util.Locale.US, hourly)} یورو\nپیشنهاد: ${if (score >= 70) "بررسی دقیق شرایط و آماده‌سازی درخواست" else if (score >= 45) "مقایسه با فرصت‌های بهتر پیش از اقدام" else "فعلاً اولویت پایین"}\n\nاین امتیاز بر اساس اطلاعات واردشده و تخمینی است؛ درآمد یا پذیرش تضمین نمی‌شود."
                }, modifier = Modifier.fillMaxWidth()) { Text("محاسبه امتیاز فرصت") }
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحلیل و برنامه اجرای AI", fontWeight = FontWeight.Bold)
                Text("با کلید OpenRouter ذخیره‌شده در تب هوش مصنوعی، شرح فرصت را بررسی و مراحل انجام کار را پیشنهاد می‌دهد.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!keyAvailable) Text("ابتدا کلید API را در تب «هوش مصنوعی» ذخیره کن.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                Button(enabled = keyAvailable && !busy && (title.isNotBlank() || details.isNotBlank()), onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val prompt = "فرصت کاری زیر را برای کسب درآمد واقعی و بدون سرمایه اولیه ارزیابی کن. ریسک کلاهبرداری، شرایط احراز صلاحیت و پرداخت، هزینه‌ها، زمان، مهارت لازم و احتمال پذیرش را بررسی کن. سپس برنامه انجام قانونی کار، چک‌لیست کنترل کیفیت و پیش‌نویس درخواست همکاری را بده. اگر اطلاعات کافی نیست، موارد نامعلوم را صریح بگو و هیچ اطلاعاتی را جعل نکن. پذیرش قرارداد یا ارسال درخواست را انجام نده.\nعنوان: $title\nدستمزد یورو: $pay\nزمان ساعت: $hours\nاحتمال پذیرش تخمینی کاربر: ${acceptance.toInt()}٪\nتناسب AI: ${aiFit.toInt()}٪\nاعتبار پرداخت‌کننده تخمینی: ${trust.toInt()}٪\nشرح و منبع: $details"
                            analysis = FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), prompt)
                        } catch (e: Exception) { analysis = "خطا در تحلیل: ${e.message}" }
                        finally { busy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "در حال تحلیل…" else "تحلیل کامل با هوش مصنوعی") }
                SelectionContainer { Text(analysis, fontSize = 13.sp) }
                HorizontalDivider()
                Text("موتور چندعاملی AI Global Income OS", fontWeight = FontWeight.Bold)
                Text("چهار عامل مستقل اطلاعات فرصت را از زاویه اعتبار، اقتصاد، اجرا و کنترل کیفیت بررسی می‌کنند. برای هر عامل یک فراخوانی مدل انجام می‌شود.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(multiAgentStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Button(enabled = keyAvailable && !busy && !multiAgentBusy && (title.isNotBlank() || details.isNotBlank()), onClick = {
                    val opportunity = AIIncomeOrchestrator.Opportunity(title, payValue, hoursValue, acceptance.toInt(), aiFit.toInt(), trust.toInt(), details)
                    val validation = AIIncomeOrchestrator.validate(opportunity)
                    if (validation != null) { multiAgentStatus = validation } else {
                        multiAgentBusy = true
                        analysis = "تحلیل چندعاملی آغاز شد…"
                        scope.launch {
                            try {
                                val stages = AIIncomeOrchestrator.run(opportunity, { prompt -> FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), prompt) }) { stage -> multiAgentStatus = "در حال کار: $stage" }
                                analysis = stages.joinToString("\n\n━━━━━━━━━━━━━━━━━━━━\n\n") { "【${it.agent}】\n${it.output}" }
                                multiAgentStatus = "تحلیل چهارمرحله‌ای کامل شد؛ نتیجه نیازمند بررسی انسانی است."
                            } catch (e: Exception) {
                                analysis = "اجرای چندعاملی ناموفق بود: ${e.message ?: "خطای نامشخص"}"
                                multiAgentStatus = "خطا؛ اتصال و کلید API را بررسی کن."
                            } finally { multiAgentBusy = false }
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (multiAgentBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("اجرای تحلیل پیشرفته با ۴ عامل AI")
                }
                Text("ایمنی: امتیازها تخمینی‌اند. قبل از کار، منبع و قرارداد را بررسی کن. این تب به حساب بازارها متصل نمی‌شود و کار را ارسال یا پرداختی را منتقل نمی‌کند. متن آگهی ورودی غیرقابل اعتماد تلقی می‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}
