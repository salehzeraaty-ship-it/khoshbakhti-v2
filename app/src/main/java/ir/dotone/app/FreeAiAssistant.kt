package ir.dotone.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.util.concurrent.TimeUnit

/** Encrypts the user's provider key with an Android Keystore AES-GCM key. */
internal object AiKeyVault {
    private const val PREFS = "khoshbakhti_ai_secure"
    private const val ENTRY = "openrouter_key"
    private const val ALIAS = "khoshbakhti_openrouter_aes"

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    fun save(context: Context, value: String) {
        if (value.isBlank()) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(ENTRY).apply(); return }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(ENTRY, Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
    }

    fun read(context: Context): String? = runCatching {
        val packed = Base64.decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(ENTRY, null), Base64.NO_WRAP)
        require(packed.size > 12)
        val iv = packed.copyOfRange(0, 12)
        val encrypted = packed.copyOfRange(12, packed.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrNull()
}

internal object FreeAiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(75, TimeUnit.SECONDS).build()

    suspend fun ask(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "ابتدا کلید API رایگان OpenRouter را وارد و ذخیره کن." }
        require(prompt.isNotBlank()) { "درخواست خالی است." }
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "تو موتور انجام کار اپلیکیشن خوشبختی هستی. وقتی کاربر کاری مانند ترجمه، بازنویسی، تولید محتوا، خلاصه‌سازی، ویرایش، استخراج داده یا آماده‌سازی متن تحویل مشتری می‌دهد، خودِ خروجی کامل و قابل استفاده را تولید کن؛ صرفاً توضیح نده چگونه انجام شود. در ترجمه، متن را کامل و وفادار ترجمه کن و اصطلاحات تخصصی را حفظ کن. در کارهای نوشتاری، خروجی نهایی را با قالب مناسب تحویل بده. اگر ورودی کافی نیست سؤال مشخص بپرس. هیچ سودی را تضمین نکن. هرگز عبارت بازیابی، کلید خصوصی، رمز یا اطلاعات محرمانه درخواست نکن. سفارش را در پلتفرم خارجی قبول نکن، پیام یا فایل را برای مشتری ارسال نکن، حساب نساز، claim یا انتقال مالی انجام نده؛ این اقدامات باید پس از بازبینی و تأیید کاربر انجام شوند. محتوای ناقص یا ساختگی را به‌عنوان کار تمام‌شده معرفی نکن."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val body = JSONObject().put("model", "openrouter/free").put("messages", messages)
            .put("temperature", 0.25).put("max_tokens", 3000).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("X-Title", "Khoshbakhti Android")
            .post(body).build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException("خطای سرویس هوش مصنوعی (${response.code}): ${detail ?: raw.take(240)}")
            }
            val root = JSONObject(raw)
            root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                ?.takeIf { it.isNotBlank() } ?: "پاسخ معتبری از سرویس دریافت نشد."
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeAiAssistantScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var workType by remember { mutableStateOf("ترجمه") }
    var workInput by remember { mutableStateOf("") }
    var workRequirements by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("دستیار هوش مصنوعی آماده است. برای شروع، کلید API رایگان OpenRouter را ذخیره کن.") }
    var busy by remember { mutableStateOf(false) }
    var keySaved by remember { mutableStateOf(AiKeyVault.read(context) != null) }
    var offlineInput by remember { mutableStateOf("") }
    var offlineOutput by remember { mutableStateOf("") }
    var offlineSource by remember { mutableStateOf("auto") }
    var offlineTarget by remember { mutableStateOf("fa") }
    var offlineBusy by remember { mutableStateOf(false) }
    var offlineStatus by remember { mutableStateOf("ترجمه آفلاین پس از دانلود مدل زبان، بدون کلید API کار می‌کند.") }

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("دستیار هوش مصنوعی رایگان", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        item { Text("موتور پیش‌فرض: OpenRouter Free Router؛ مدل رایگان در دسترس را برای هر درخواست انتخاب می‌کند.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اتصال سرویس", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("کلید API از OpenRouter") }, placeholder = { Text("sk-or-v1-…") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        runCatching { AiKeyVault.save(context, apiKey.trim()); keySaved = apiKey.isNotBlank(); answer = if (keySaved) "کلید به‌صورت رمزنگاری‌شده در Android Keystore محافظت و ذخیره شد." else "کلید پاک شد." }
                            .onFailure { answer = "ذخیره کلید ناموفق بود: ${it.message}" }
                    }) { Text("ذخیره امن کلید") }
                    OutlinedButton(onClick = { AiKeyVault.save(context, ""); apiKey = ""; keySaved = false; answer = "کلید ذخیره‌شده پاک شد." }) { Text("پاک‌کردن کلید") }
                }
                Text(if (keySaved) "کلید ذخیره‌شده است؛ متن کلید دوباره نمایش داده نمی‌شود." else "برای استفاده، یک کلید رایگان بساز و اینجا وارد کن.", fontSize = 11.sp)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("میز انجام سفارش با هوش مصنوعی", fontWeight = FontWeight.Bold)
                Text("متن یا فایلِ متنی سفارش را وارد کن؛ هوش مصنوعی خروجی قابل بازبینی و تحویل را تولید می‌کند.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                var menuExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = menuExpanded, onExpandedChange = { menuExpanded = !menuExpanded }) {
                    OutlinedTextField(value = workType, onValueChange = {}, readOnly = true, label = { Text("نوع کار") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        listOf("ترجمه", "بازنویسی و ویرایش", "تولید محتوا", "خلاصه‌سازی", "استخراج و مرتب‌سازی داده", "پاسخ به مشتری", "توضیح و مستندسازی").forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { workType = option; menuExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = workInput, onValueChange = { workInput = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp), label = { Text("متن سفارش / محتوای ورودی") }, placeholder = { Text("متن را اینجا وارد کن…") })
                OutlinedTextField(value = workRequirements, onValueChange = { workRequirements = it }, modifier = Modifier.fillMaxWidth(), label = { Text("دستور مشتری و زبان مقصد (اختیاری)") }, placeholder = { Text("مثلاً ترجمه انگلیسی به فارسی، لحن رسمی، حفظ جدول‌ها") })
                Button(enabled = !busy && keySaved && workInput.isNotBlank(), onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val taskPrompt = "کار پذیرفته‌شده برای انجام: $workType\nدستورهای مشتری: ${workRequirements.ifBlank { "طبق عرف حرفه‌ای" }}\nمحتوای ورودی:\n$workInput\n\nخروجی کامل و آماده بازبینی را تولید کن. توضیح اضافی را از متن تحویلی جدا نگه دار. اگر اطلاعات ضروری کم است، سؤال کن و حدس نزن."
                            answer = FreeAiClient.ask(AiKeyVault.read(context).orEmpty(), taskPrompt)
                        } catch (e: Exception) { answer = e.message ?: "خطای نامشخص در انجام کار" }
                        finally { busy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("انجام کار با هوش مصنوعی")
                }
                if (!keySaved) Text("برای اجرای میز انجام سفارش، ابتدا کلید OpenRouter را در بخش اتصال سرویس ذخیره کن.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("مترجم چندزبانه آفلاین", fontWeight = FontWeight.Bold)
                Text("ترجمه روی خود گوشی انجام می‌شود؛ برای هر جفت زبان، مدل لازم در اولین استفاده دانلود می‌شود. کلید API لازم نیست.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                var sourceMenu by remember { mutableStateOf(false) }
                var targetMenu by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = sourceMenu, onExpandedChange = { sourceMenu = !sourceMenu }) {
                    val sourceLabel = if (offlineSource == "auto") "تشخیص خودکار" else OfflineTranslator.languages.firstOrNull { it.code == offlineSource }?.label ?: offlineSource
                    OutlinedTextField(value = sourceLabel, onValueChange = {}, readOnly = true, label = { Text("زبان مبدأ") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = sourceMenu, onDismissRequest = { sourceMenu = false }) {
                        DropdownMenuItem(text = { Text("تشخیص خودکار") }, onClick = { offlineSource = "auto"; sourceMenu = false })
                        OfflineTranslator.languages.forEach { lang -> DropdownMenuItem(text = { Text(lang.label) }, onClick = { offlineSource = lang.code; sourceMenu = false }) }
                    }
                }
                ExposedDropdownMenuBox(expanded = targetMenu, onExpandedChange = { targetMenu = !targetMenu }) {
                    val targetLabel = OfflineTranslator.languages.firstOrNull { it.code == offlineTarget }?.label ?: "فارسی"
                    OutlinedTextField(value = targetLabel, onValueChange = {}, readOnly = true, label = { Text("زبان مقصد") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = targetMenu, onDismissRequest = { targetMenu = false }) {
                        OfflineTranslator.languages.forEach { lang -> DropdownMenuItem(text = { Text(lang.label) }, onClick = { offlineTarget = lang.code; targetMenu = false }) }
                    }
                }
                OutlinedTextField(value = offlineInput, onValueChange = { offlineInput = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), label = { Text("متن برای ترجمه") })
                Button(enabled = !offlineBusy && offlineInput.isNotBlank(), onClick = {
                    offlineBusy = true; offlineOutput = ""; offlineStatus = "در حال شناسایی زبان و آماده‌سازی مدل…"
                    scope.launch {
                        try {
                            val (translated, detected) = OfflineTranslator.translate(offlineInput, offlineSource, offlineTarget)
                            offlineOutput = translated
                            val sourceName = OfflineTranslator.languages.firstOrNull { it.code == detected }?.label ?: detected
                            offlineStatus = "ترجمه انجام شد. زبان مبدأ: $sourceName؛ مدل روی دستگاه آماده استفاده است."
                        } catch (e: Exception) { offlineStatus = "ترجمه انجام نشد: ${e.message ?: "خطای نامشخص"}" }
                        finally { offlineBusy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (offlineBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("ترجمه بدون API Key")
                }
                Text(offlineStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (offlineOutput.isNotBlank()) {
                    Text("خروجی ترجمه", fontWeight = FontWeight.SemiBold)
                    SelectionContainer { Text(offlineOutput, fontSize = 14.sp) }
                    OutlinedButton(onClick = { android.content.ClipData.newPlainText("translation", offlineOutput).also { clip -> (context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(clip) } }) { Text("کپی ترجمه") }
                }
                Text("پشتیبانی اسمی موتور: ${OfflineTranslator.languages.size} زبان. کیفیت ترجمه ماشینی برای متن‌های تخصصی باید بازبینی شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("درخواست آزاد از دستیار", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), label = { Text("چه کاری انجام دهد؟") }, placeholder = { Text("مثلاً این آگهی را بررسی کن، ریسک آن را بگو و یک متن درخواست همکاری بنویس…") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = { prompt = "یک فرصت ایردراپ را از نظر اعتبار، شرایط احراز، هزینه‌ها و خطر اتصال کیف پول ارزیابی کن. هیچ claim انجام نده." }, label = { Text("ارزیابی ایردراپ") })
                    AssistChip(onClick = { prompt = "برای یک آگهی شغلی Web3، چک‌لیست اعتبارسنجی و متن درخواست همکاری حرفه‌ای تهیه کن." }, label = { Text("درخواست شغلی") })
                }
                Button(enabled = !busy && (keySaved || apiKey.isNotBlank()) && prompt.isNotBlank(), onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val key = apiKey.trim().takeIf { it.isNotBlank() } ?: AiKeyVault.read(context).orEmpty()
                            answer = FreeAiClient.ask(key, prompt.trim())
                        } catch (e: Exception) { answer = e.message ?: "خطای نامشخص در ارتباط با هوش مصنوعی" }
                        finally { busy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("ارسال به هوش مصنوعی")
                }
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("پاسخ دستیار", fontWeight = FontWeight.Bold)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(answer, fontSize = 13.sp)
            } }
        }
        item {
            Text("محدودیت‌ها و حریم خصوصی: استفاده رایگان سهمیه و محدودیت سرعت دارد و همیشه در دسترس نیست. درخواست‌ها برای سرویس‌دهنده مدل ارسال می‌شوند؛ اطلاعات محرمانه، کلید کیف پول، عبارت بازیابی، اطلاعات هویتی و داده حساس را وارد نکن. هوش مصنوعی می‌تواند محتوای سفارش را تولید و آماده کند؛ اما پذیرش سفارش، ارسال به مشتری و اقدام مالی فقط با تأیید تو انجام می‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
