package ir.dotone.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class AiRole(val title: String, val mission: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSpecialistHubScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val roles = listOf(
        AiRole("توسعه‌دهنده", "نقش توسعه‌دهنده ارشد را بگیر. راه‌حل فنی، معماری، کد قابل نگهداری و ملاحظات امنیتی ارائه کن؛ قابلیت اجرا یا تست انجام‌نشده را ادعا نکن."),
        AiRole("تستر نرم‌افزار", "نقش مهندس QA را بگیر. سناریوهای تست، موارد مرزی، آزمون رگرسیون و معیار پذیرش بساز. نتیجه تست اجرا نشده را جعل نکن."),
        AiRole("پژوهشگر", "نقش پژوهشگر را بگیر. شواهد، فرضیه‌ها، منابع لازم، عدم قطعیت و جمع‌بندی مستند را تفکیک کن."),
        AiRole("فروش و CRM", "نقش مدیر فروش و CRM را بگیر. مشتری هدف، پیام ارتباطی صادقانه، پیگیری و قیف فروش طراحی کن؛ ادعای تجربه یا نتیجه ساختگی نکن."),
        AiRole("تحلیلگر", "نقش تحلیلگر کسب‌وکار را بگیر. هزینه، درآمد خالص، زمان، ریسک، سناریوها و فرض‌های محاسبه را روشن کن."),
        AiRole("ممیز و کنترل ریسک", "نقش ممیز مستقل را بگیر. تناقض‌ها، ریسک تقلب، داده ناقص، مجوزها و نقاط شکست را شناسایی کن؛ قطعیت بی‌مدرک نده."),
        AiRole("متخصص اتوماسیون", "نقش مهندس اتوماسیون را بگیر. جریان کار، محرک‌ها، خطاها، ثبت رخداد و نقاط نیازمند تأیید انسانی را طراحی کن. اقدام مالی یا حقوقی را خودکار تأیید نکن."),
        AiRole("برنامه‌ریز", "نقش مدیر برنامه‌ریزی را بگیر. هدف را به مراحل اجرایی، اولویت، وابستگی، معیار موفقیت و برنامه جایگزین تقسیم کن.")
    )
    var selected by remember { mutableStateOf(roles.first()) }
    var expanded by remember { mutableStateOf(false) }
    var task by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("متناسب با نقش انتخابی، شرح کار را وارد کن.") }
    var busy by remember { mutableStateOf(false) }
    val aiReady = remember { AiKeyVault.read(context) != null }
    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("تیم متخصصان هوش مصنوعی", style = MaterialTheme.typography.headlineSmall)
        Text("هشت نقش تخصصی در یک مرکز؛ همه از کلید هوش مصنوعی ذخیره‌شده در تب دستیار استفاده می‌کنند.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(selected.title, {}, Modifier.menuAnchor().fillMaxWidth(), readOnly = true, label = { Text("انتخاب متخصص") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) })
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                roles.forEach { role -> DropdownMenuItem(text = { Text(role.title) }, onClick = { selected = role; expanded = false }) }
            }
        }
        Card(Modifier.fillMaxWidth()) { Text(selected.mission, Modifier.padding(12.dp), fontSize = 12.sp) }
        OutlinedTextField(task, { task = it }, Modifier.fillMaxWidth().weight(1f, fill = false), minLines = 5, label = { Text("شرح مسئله یا مأموریت") })
        Button(enabled = aiReady && !busy && task.isNotBlank(), onClick = {
            busy = true
            scope.launch {
                output = try { FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), "${selected.mission}\n\nوظیفه:\n$task\n\nپاسخ را فارسی، عملی و همراه با فرض‌ها و محدودیت‌ها ارائه کن.") }
                catch (e: Exception) { "خطا در اجرای متخصص: ${e.message ?: "نامشخص"}" }
                finally { busy = false }
            }
        }, modifier = Modifier.fillMaxWidth()) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("اجرای متخصص انتخاب‌شده") }
        if (!aiReady) Text("برای اجرای نقش‌ها، کلید OpenRouter را در تب دستیار هوش مصنوعی ذخیره کن.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("خروجی متخصص", style = MaterialTheme.typography.titleMedium); SelectionContainer { Text(output, fontSize = 13.sp) } } }
    }
}
