package ir.dotone.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

 data class GoldSpot(
    val price: Double,
    val currency: String,
    val updatedAt: String
)

data class CountryGoldQuote(
    val country: String,
    val iso3: String,
    val currency: String,
    val spotPerGram24k: Double,
    val marketPerGram24k: Double,
    val bankPerGram24k: Double?,
    val marketPerGram22k: Double?,
    val markupPct: Double?,
    val dutyPct: Double?,
    val vatPct: Double?,
    val updatedAt: String,
    val stale: Boolean,
    val attribution: String
)

data class DexPair(
    val chain: String,
    val dex: String,
    val baseSymbol: String,
    val baseName: String,
    val quoteSymbol: String,
    val priceUsd: Double?,
    val liquidityUsd: Double,
    val volume24hUsd: Double,
    val priceChange24h: Double?,
    val url: String
)

class MarketDataClient {
    private val client = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun goldSpot(currency: String = "USD"): GoldSpot = withContext(Dispatchers.IO) {
        val safeCurrency = currency.uppercase().filter { it in 'A'..'Z' }.take(3).ifBlank { "USD" }
        val json = getJson("https://api.gold-api.com/price/XAU/$safeCurrency")
        GoldSpot(
            price = json.optDouble("price", Double.NaN),
            currency = json.optString("currency", safeCurrency),
            updatedAt = json.optString("updatedAt", "")
        ).also { require(it.price.isFinite() && it.price > 0) { "قیمت طلا از منبع معتبر دریافت نشد." } }
    }

    suspend fun countryGold(iso3: String): CountryGoldQuote = withContext(Dispatchers.IO) {
        val code = iso3.trim().uppercase()
        require(code.matches(Regex("[A-Z]{3}"))) { "کد کشور باید ISO سه‌حرفی باشد؛ مانند KWT یا ARE." }
        val json = getJson("https://goldprice.earth/api/price/$code")
        val perGram = json.optJSONObject("per_gram_24k") ?: error("قیمت محلی برای این کشور در دسترس نیست.")
        val market = perGram.optDouble("market", Double.NaN)
        val spot = perGram.optDouble("spot", Double.NaN)
        require(market.isFinite() && market > 0 && spot.isFinite() && spot > 0) { "داده قیمت محلی معتبر نیست." }
        CountryGoldQuote(
            country = json.optString("country", code),
            iso3 = json.optString("iso3", code),
            currency = json.optString("currency", "USD"),
            spotPerGram24k = spot,
            marketPerGram24k = market,
            bankPerGram24k = perGram.optDouble("bank").takeIf { it.isFinite() && it > 0 },
            marketPerGram22k = json.optDouble("per_gram_22k_market").takeIf { it.isFinite() && it > 0 },
            markupPct = json.optDouble("markup_pct").takeIf { it.isFinite() },
            dutyPct = json.optDouble("duty_pct").takeIf { it.isFinite() },
            vatPct = json.optDouble("vat_pct").takeIf { it.isFinite() },
            updatedAt = json.optString("updated", ""),
            stale = json.optBoolean("stale", false),
            attribution = json.optString("attribution", "GoldPrice.Earth")
        )
    }

    suspend fun searchDex(query: String): List<DexPair> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "نماد یا آدرس قرارداد را وارد کنید." }
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val root = getJson("https://api.dexscreener.com/latest/dex/search?q=$encoded")
        val pairs = root.optJSONArray("pairs") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until pairs.length()) {
                val p = pairs.optJSONObject(i) ?: continue
                val base = p.optJSONObject("baseToken") ?: JSONObject()
                val quote = p.optJSONObject("quoteToken") ?: JSONObject()
                val liquidity = p.optJSONObject("liquidity")?.optDouble("usd", 0.0) ?: 0.0
                add(
                    DexPair(
                        chain = p.optString("chainId", "-"),
                        dex = p.optString("dexId", "-"),
                        baseSymbol = base.optString("symbol", "?"),
                        baseName = base.optString("name", "Unknown token"),
                        quoteSymbol = quote.optString("symbol", "?"),
                        priceUsd = p.optString("priceUsd").toDoubleOrNull(),
                        liquidityUsd = liquidity,
                        volume24hUsd = p.optJSONObject("volume")?.optDouble("h24", 0.0) ?: 0.0,
                        priceChange24h = p.optJSONObject("priceChange")?.optDouble("h24"),
                        url = p.optString("url", "")
                    )
                )
            }
        }.sortedByDescending { it.liquidityUsd }.take(30)
    }

    private fun getJson(url: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Khoshbakhti-Android/4.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("خطای سرویس داده: HTTP ${response.code}")
            return JSONObject(response.body?.string().orEmpty())
        }
    }
}
