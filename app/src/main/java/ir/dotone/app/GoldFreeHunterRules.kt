package ir.dotone.app

/** Prompt builders keep AI assistance within platform rules; they do not execute external actions. */
internal object GoldFreeHunterRules {
    fun opportunityReviewPrompt(offer: String): String =
        "فرصت را از نظر سپرده، خرید اجباری، هزینه claim، KYC، محدودیت کشور، مهلت و برداشت بررسی کن. موارد نامعلوم را نامعلوم بنویس؛ هیچ claim یا تراکنشی انجام نده.\n$offer"

    fun taskPrompt(task: String): String =
        "مأموریت را در چهارچوب قوانین حل کن. CAPTCHA، آزمون ضدربات و احراز هویت را دور نزن؛ اگر حضور انسانی لازم است، به کاربر واگذار کن.\n$task"

    fun referralPrompt(platform: String, language: String, url: String): String =
        "پیام دعوت شفاف و غیرگمراه‌کننده به زبان $language برای $platform بنویس؛ پاداش یا درآمد تضمین نکن و اسپم تولید نکن. لینک: $url"
}
