package ir.dotone.app

import android.content.Context

/** AI-assisted contract risk review. It never authenticates a marketplace contract or accepts/signs it. */
object ContractAiVerifier {
    data class Result(val status: String, val report: String, val usedAi: Boolean)

    suspend fun review(context: Context, market: String, title: String, pay: String, terms: String): Result {
        val combined = "$market\n$title\n$pay\n$terms"
        val key = AiKeyVault.read(context).orEmpty()
        if (key.isNotBlank()) {
            val prompt = """
                قرارداد/پیشنهاد زیر را از دید ریسک مالی و اجرایی بررسی کن. پاسخ فارسی و کوتاه با بخش‌های «نتیجه»، «ریسک‌ها»، «موارد مبهم»، «اقدام پیشنهادی» بده.
                هرگز ادعا نکن قرارداد در وب‌سایت واقعاً ثبت یا از طرف بازار تأیید شده؛ متن ورودی به‌تنهایی سند اصالت نیست.
                به‌طور ویژه درخواست پول پیش/هزینه فعال‌سازی، پرداخت خارج از پلتفرم، وعده درآمد غیرواقعی، نبود مبلغ/ارز، شرح کار یا مهلت مبهم، درخواست رمز/OTP/عبارت بازیابی/کلید خصوصی و نبود روش پرداخت امن را بررسی کن.
                اگر شواهد کافی نیست، صریحاً «نیازمند تأیید در حساب رسمی بازار» بنویس. قرارداد را قبول یا امضا نکن.
                بازار: $market
                عنوان: $title
                مبلغ: $pay
                شرایط و توضیحات: $terms
            """.trimIndent()
            val answer = FreeAiClient.ask(key, prompt)
            return Result("تحلیل هوش مصنوعی انجام شد؛ اصالت بازار هنوز مستقل تأیید نشده", answer, true)
        }
        val lower = combined.lowercase()
        val risks = mutableListOf<String>()
        if (listOf("پیش پرداخت", "هزینه فعال", "هزینه ثبت", "deposit", "activation fee", "pay first", "upfront fee").any { lower.contains(it) }) risks += "نشانه درخواست پرداخت اولیه یا هزینه فعال‌سازی"
        if (listOf("seed phrase", "recovery phrase", "private key", "عبارت بازیابی", "کلید خصوصی", "رمز عبور", "کد یکبارمصرف", "otp").any { lower.contains(it) }) risks += "درخواست اطلاعات محرمانه؛ بسیار پرخطر"
        if (listOf("تلگرام", "واتساپ", "خارج از پلتفرم", " خارج از سایت", "off-platform", "telegram", "whatsapp").any { lower.contains(it) }) risks += "احتمال انتقال گفتگو یا پرداخت به خارج از پلتفرم"
        if (pay.isBlank()) risks += "مبلغ و ارز مشخص نشده است"
        if (terms.isBlank()) risks += "شرایط، مهلت و روش پرداخت ارائه نشده است"
        val status = if (risks.any { it.contains("محرمانه") || it.contains("پرداخت اولیه") }) "پرخطر — تأیید نشود" else if (risks.isNotEmpty()) "نیازمند بررسی بیشتر" else "بررسی اولیه؛ اصالت تأیید نشده"
        val report = buildString {
            appendLine("نتیجه: $status")
            appendLine("این بررسی قاعده‌محور و مقدماتی است؛ تأیید زنده از حساب بازار انجام نشده.")
            appendLine("موارد قابل توجه:")
            if (risks.isEmpty()) appendLine("- نشانه آشکار خطر در متن واردشده پیدا نشد؛ این به معنی معتبر بودن قرارداد نیست.") else risks.forEach { appendLine("- $it") }
            append("اقدام پیشنهادی: قرارداد و وضعیت پرداخت را مستقیماً در حساب رسمی بازار بررسی کن؛ پیش از تأیید نهایی، هویت کارفرما و وجود وجه/حفاظت پرداخت را مستقل بررسی کن.")
        }
        return Result(status, report, false)
    }
}
