package ir.dotone.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun TranslatorScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf("auto") }
    var target by remember { mutableStateOf("en") }
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("ترجمه روی دستگاه انجام می‌شود؛ مدل زبان در اولین استفاده دانلود خواهد شد.") }
    var sourceExpanded by remember { mutableStateOf(false) }
    var targetExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مترجم هوشمند", style = MaterialTheme.typography.headlineSmall)
        Text("ترجمهٔ آفلاین پس از دانلود مدل زبان؛ بدون نیاز به کلید API.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ExposedDropdownMenuBox(expanded = sourceExpanded, onExpandedChange = { sourceExpanded = it }) {
            OutlinedTextField(
                value = if (source == "auto") "تشخیص خودکار" else OfflineTranslator.languages.firstOrNull { it.code == source }?.label ?: source,
                onValueChange = {}, readOnly = true, label = { Text("زبان مبدأ") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(sourceExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = sourceExpanded, onDismissRequest = { sourceExpanded = false }) {
                DropdownMenuItem(text = { Text("تشخیص خودکار") }, onClick = { source = "auto"; sourceExpanded = false })
                OfflineTranslator.languages.forEach { lang -> DropdownMenuItem(text = { Text(lang.label) }, onClick = { source = lang.code; sourceExpanded = false }) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { val old = source; source = target; target = if (old == "auto") "fa" else old }) { Icon(Icons.Default.SwapHoriz, contentDescription = "جابه‌جایی زبان‌ها") }
        }
        ExposedDropdownMenuBox(expanded = targetExpanded, onExpandedChange = { targetExpanded = it }) {
            OutlinedTextField(
                value = OfflineTranslator.languages.firstOrNull { it.code == target }?.label ?: target,
                onValueChange = {}, readOnly = true, label = { Text("زبان مقصد") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(targetExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = targetExpanded, onDismissRequest = { targetExpanded = false }) {
                OfflineTranslator.languages.forEach { lang -> DropdownMenuItem(text = { Text(lang.label) }, onClick = { target = lang.code; targetExpanded = false }) }
            }
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth().weight(1f, fill = false), minLines = 5, label = { Text("متن برای ترجمه") })
        Button(enabled = !busy && input.isNotBlank(), onClick = {
            busy = true; output = ""
            scope.launch {
                try {
                    val (translated, detected) = OfflineTranslator.translate(input, source, target)
                    output = translated
                    status = "ترجمه انجام شد. زبان مبدأ: ${OfflineTranslator.languages.firstOrNull { it.code == detected }?.label ?: detected}"
                } catch (e: Exception) { status = "ترجمه ناموفق: ${e.message ?: "خطای نامشخص"}" }
                finally { busy = false }
            }
        }, modifier = Modifier.fillMaxWidth()) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("ترجمه") }
        Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (output.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نتیجه ترجمه", style = MaterialTheme.typography.titleMedium)
                    SelectionContainer { Text(output) }
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("ترجمه", output))
                    }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text("کپی ترجمه") }
                }
            }
        }
    }
}
