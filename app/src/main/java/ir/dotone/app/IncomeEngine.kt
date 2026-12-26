package ir.dotone.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Local, transparent ledger. It records amounts entered by the user; it does not invent or verify payments. */
data class IncomeEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String,
    val gross: Double,
    val fee: Double,
    val currency: String,
    val txHash: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val net: Double get() = gross - fee
}

class IncomeLedger(context: Context) {
    private val prefs = context.getSharedPreferences("khoshbakhti_ledger", Context.MODE_PRIVATE)
    fun all(): List<IncomeEntry> {
        val raw = prefs.getString("entries", "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        return buildList {
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                add(IncomeEntry(
                    id = o.optString("id"), title = o.optString("title"),
                    category = o.optString("category"), gross = o.optDouble("gross"),
                    fee = o.optDouble("fee"), currency = o.optString("currency", "USDT"),
                    txHash = o.optString("txHash"), createdAt = o.optLong("createdAt")
                ))
            }
        }.sortedByDescending { it.createdAt }
    }
    fun add(entry: IncomeEntry) {
        val items = all().toMutableList().apply { add(entry) }
        save(items)
    }
    fun delete(id: String) = save(all().filterNot { it.id == id })
    private fun save(items: List<IncomeEntry>) {
        val array = JSONArray()
        items.forEach { e -> array.put(JSONObject().apply {
            put("id", e.id); put("title", e.title); put("category", e.category)
            put("gross", e.gross); put("fee", e.fee); put("currency", e.currency)
            put("txHash", e.txHash); put("createdAt", e.createdAt)
        }) }
        prefs.edit().putString("entries", array.toString()).apply()
    }
}

data class RiskAssessment(val score: Int, val grade: String, val reasons: List<String>)

/** Heuristic triage only; never represents an audit or a guarantee of safety. */
object OpportunityRiskEngine {
    fun assess(
        officialSource: Boolean,
        fundedEscrow: Boolean,
        upfrontPayment: Boolean,
        asksForSeedPhrase: Boolean,
        promisesGuaranteedHighReturn: Boolean,
        contractVerified: Boolean,
        liquidMarket: Boolean
    ): RiskAssessment {
        var score = 35
        val reasons = mutableListOf<String>()
        if (officialSource) { score -= 15 } else { score += 15; reasons += "منبع رسمی مستقل تأیید نشده است" }
        if (fundedEscrow) { score -= 20 } else { score += 10; reasons += "پرداخت امانیِ تأمین‌شده وجود ندارد" }
        if (upfrontPayment) { score += 35; reasons += "درخواست پرداخت اولیه؛ علامت خطر" }
        if (asksForSeedPhrase) { score = 100; reasons += "درخواست عبارت بازیابی؛ رد فوری" }
        if (promisesGuaranteedHighReturn) { score += 30; reasons += "وعده سود بالا و تضمینی" }
        if (contractVerified) score -= 10 else { score += 5; reasons += "قرارداد هوشمند/شرایط فنی تأیید نشده" }
        if (liquidMarket) score -= 5 else { score += 10; reasons += "نقدشوندگی اثبات نشده" }
        // A seed-phrase request is an unconditional hard block. Apply this
        // after all other adjustments so later bonuses cannot lower the score.
        score = if (asksForSeedPhrase) 100 else score.coerceIn(0, 100)
        val grade = when {
            asksForSeedPhrase || upfrontPayment || score >= 80 -> "D – مسدود/بسیار پرخطر"
            score >= 60 -> "C – پرخطر"
            score >= 40 -> "B – نیازمند بررسی"
            else -> "A – ریسک پایین‌تر؛ نه بی‌خطر"
        }
        return RiskAssessment(score, grade, reasons)
    }
}

object ProfitCalculator {
    fun net(gross: Double, networkFee: Double, bridgeFee: Double, swapFee: Double, slippage: Double): Double {
        require(listOf(gross, networkFee, bridgeFee, swapFee, slippage).all { it.isFinite() && it >= 0.0 })
        return gross - networkFee - bridgeFee - swapFee - slippage
    }
}

/** Curated discovery entry points. They open source websites; no scraping or reward claim is implied. */
data class OpportunitySource(val title: String, val kind: String, val url: String, val note: String)
object OpportunitySources {
    val all = listOf(
        OpportunitySource("LaborX", "کار فریلنسری", "https://laborx.com/", "پروژه‌های فریلنسری با پرداخت رمزارزی؛ شرایط امانت را جداگانه بررسی کنید."),
        OpportunitySource("CryptoGrind", "مشاغل Web3", "https://cryptogrind.com/", "تابلوی مشاغل Web3؛ طبق اطلاعات فعلی سایت، پرداخت رمزارزی هنوز در حال توسعه است؛ آن را پرداخت رمزارزی فرض نکنید."),
        OpportunitySource("HackerOne", "باگ‌بانتی", "https://www.hackerone.com/bug-bounty-programs", "فقط گزارش معتبر و مطابق محدوده برنامه پاداش می‌گیرد."),
        OpportunitySource("Immunefi", "باگ‌بانتی وب۳", "https://immunefi.com/hackers/", "فقط گزارش معتبر، خارج از محدوده ممنوع و مطابق قوانین هر برنامه ممکن است پاداش بگیرد."),
        OpportunitySource("Binance Learn & Earn", "آموزش و پاداش", "https://www.binance.com/en/learn-and-earn", "وابسته به احراز هویت، کشور، ظرفیت و شرایط کمپین."),
        OpportunitySource("CoinMarketCap Learn & Earn", "آموزش و پاداش", "https://coinmarketcap.com/products/learn-and-earn/", "صفحه آموزشی و نمونه کمپین‌ها؛ وجود پاداش فعال برای حساب شما باید جداگانه بررسی شود."),
        OpportunitySource("Staking Rewards", "استیکینگ و بازده", "https://www.stakingrewards.com/", "برای مقایسه نرخ‌ها و رتبه ریسک؛ استیکینگ معمولاً به دارایی اولیه نیاز دارد و برای حالت بدون سرمایه درآمد محسوب نمی‌شود.")
    )
}
