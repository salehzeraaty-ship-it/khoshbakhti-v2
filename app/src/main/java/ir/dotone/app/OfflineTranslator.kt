package ir.dotone.app

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Offline-capable translation using downloadable ML Kit language models. */
object OfflineTranslator {
    data class Language(val code: String, val label: String)

    // Language codes are the official ML Kit translation BCP-47 codes.
    val languages = listOf(
        Language("af", "آفریکانس"), Language("ar", "عربی"), Language("be", "بلاروسی"),
        Language("bg", "بلغاری"), Language("bn", "بنگالی"), Language("ca", "کاتالان"),
        Language("cs", "چکی"), Language("cy", "ولزی"), Language("da", "دانمارکی"),
        Language("de", "آلمانی"), Language("el", "یونانی"), Language("en", "انگلیسی"),
        Language("eo", "اسپرانتو"), Language("es", "اسپانیایی"), Language("et", "استونیایی"),
        Language("fa", "فارسی"), Language("fi", "فنلاندی"), Language("fr", "فرانسوی"),
        Language("ga", "ایرلندی"), Language("gl", "گالیسیایی"), Language("gu", "گجراتی"),
        Language("he", "عبری"), Language("hi", "هندی"), Language("hr", "کرواتی"),
        Language("ht", "کریول هائیتی"), Language("hu", "مجاری"), Language("id", "اندونزیایی"),
        Language("is", "ایسلندی"), Language("it", "ایتالیایی"), Language("ja", "ژاپنی"),
        Language("ka", "گرجی"), Language("kn", "کانارا"), Language("ko", "کره‌ای"),
        Language("lt", "لیتوانیایی"), Language("lv", "لتونیایی"), Language("mk", "مقدونی"),
        Language("mr", "مراتی"), Language("ms", "مالایی"), Language("mt", "مالتی"),
        Language("nl", "هلندی"), Language("no", "نروژی"), Language("pl", "لهستانی"),
        Language("pt", "پرتغالی"), Language("ro", "رومانیایی"), Language("ru", "روسی"),
        Language("sk", "اسلواکی"), Language("sl", "اسلوونیایی"), Language("sq", "آلبانیایی"),
        Language("sv", "سوئدی"), Language("sw", "سواحیلی"), Language("ta", "تامیلی"),
        Language("te", "تلوگو"), Language("th", "تایلندی"), Language("tl", "تاگالوگ"),
        Language("tr", "ترکی"), Language("uk", "اوکراینی"), Language("ur", "اردو"),
        Language("vi", "ویتنامی"), Language("zh", "چینی")
    )

    suspend fun identify(text: String): String = withContext(Dispatchers.IO) {
        require(text.isNotBlank()) { "متنی برای تشخیص زبان وارد نشده است." }
        val client = LanguageIdentification.getClient()
        try {
            val code = Tasks.await(client.identifyLanguage(text))
            require(code != "und" && languages.any { it.code == code }) {
                "زبان متن شناسایی نشد یا در فهرست ترجمه پشتیبانی‌شده نیست."
            }
            code
        } finally { client.close() }
    }

    suspend fun translate(text: String, sourceCode: String, targetCode: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            require(text.isNotBlank()) { "متن ورودی خالی است." }
            require(languages.any { it.code == targetCode }) { "زبان مقصد پشتیبانی نمی‌شود." }
            val actualSource = if (sourceCode == "auto") identify(text) else sourceCode
            require(languages.any { it.code == actualSource }) { "زبان مبدأ پشتیبانی نمی‌شود: $actualSource" }
            require(actualSource != targetCode) { "زبان مبدأ و مقصد یکسان هستند." }
            val translator = Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(actualSource).setTargetLanguage(targetCode).build()
            )
            try {
                // The required language packs are downloaded on demand; no API key is used.
                Tasks.await(translator.downloadModelIfNeeded(DownloadConditions.Builder().build()))
                val result = Tasks.await(translator.translate(text))
                result to actualSource
            } finally { translator.close() }
        }
}
