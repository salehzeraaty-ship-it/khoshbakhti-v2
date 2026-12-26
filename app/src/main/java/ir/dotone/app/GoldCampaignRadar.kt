package ir.dotone.app

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

internal data class GoldCampaignCandidate(
    val title: String,
    val url: String,
    val publisher: String,
    val published: String,
    val language: String,
    val warning: String = "سرنخ تأییدنشده؛ شرایط و دامنه رسمی را بررسی کن"
)

/**
 * Searches multilingual public news RSS indexes for candidate gold giveaways.
 * This is discovery only: news search results are never treated as official offers or proof of eligibility.
 */
internal object GoldCampaignRadar {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    private data class Query(val text: String, val hl: String, val gl: String, val ceid: String, val language: String)
    private val queries = listOf(
        Query("(\"gold giveaway\" OR \"win gold\" OR \"free gold coin\" OR \"gold bar contest\")", "en-US", "US", "US:en", "English"),
        Query("(\"مسابقة ذهب\" OR \"اربح ذهب\" OR \"جائزة ذهب مجانية\")", "ar", "AE", "AE:ar", "العربية"),
        Query("(\"جایزه طلا\" OR \"مسابقه طلا\" OR \"طلای رایگان\")", "fa", "IR", "IR:fa", "فارسی"),
        Query("(\"Gold Gewinnspiel\" OR \"Gold gratis gewinnen\" OR \"Gold Verlosung\")", "de", "DE", "DE:de", "Deutsch"),
        Query("(\"concours or\" OR \"gagner de l'or\" OR \"cadeau or\")", "fr", "FR", "FR:fr", "Français")
    )

    fun toCache(items: List<GoldCampaignCandidate>): String = JSONArray().apply {
        items.forEach { put(JSONObject().put("title", it.title).put("url", it.url).put("publisher", it.publisher).put("published", it.published).put("language", it.language)) }
    }.toString()

    fun fromCache(raw: String): List<GoldCampaignCandidate> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { j ->
            val url = j.optString("url")
            if (!url.startsWith("https://")) null else GoldCampaignCandidate(j.optString("title"), url, j.optString("publisher"), j.optString("published"), j.optString("language"))
        } }
    }.getOrDefault(emptyList())

    suspend fun scan(): List<GoldCampaignCandidate> = withContext(Dispatchers.IO) {
        queries.flatMap { q -> runCatching { fetch(q) }.getOrDefault(emptyList()) }
            .filter { isCandidateTitle(it.title) }
            .distinctBy { it.url.substringBefore("&ved=").lowercase() }
            .take(100)
    }

    internal fun isCandidateTitle(title: String): Boolean {
        val t = title.lowercase()
        val gold = listOf("gold", "ذهب", "طلا", "or ").any { t.contains(it) }
        val reward = listOf("giveaway", "win", "contest", "competition", "raffle", "reward", "مسابقة", "اربح", "جائزة", "رایگان", "جایزه", "gewinnspiel", "verlosung", "gratis", "concours", "gagner", "cadeau").any { t.contains(it) }
        val paid = listOf("buy gold", "purchase required", "deposit required", "pay to enter", "paid entry", "اشتراک پولی", "خرید اجباری", "واریز اجباری", "رسوم الاشتراك", "شراء إلزامي", "einzahlung erforderlich").any { t.contains(it) }
        return gold && reward && !paid
    }

    private fun fetch(q: Query): List<GoldCampaignCandidate> {
        val query = URLEncoder.encode(q.text, "UTF-8")
        val url = "https://news.google.com/rss/search?q=$query&hl=${q.hl}&gl=${q.gl}&ceid=${q.ceid}"
        val request = Request.Builder().url(url).header("User-Agent", "Khoshbakhti-GoldRadar/6.2").get().build()
        http.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "RSS HTTP ${response.code}" }
            val parser = Xml.newPullParser()
            parser.setInput(response.body?.byteStream(), "UTF-8")
            val result = mutableListOf<GoldCampaignCandidate>()
            var event = parser.eventType
            var inItem = false
            var title = ""; var link = ""; var source = ""; var date = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name.lowercase()) {
                            "item" -> { inItem = true; title = ""; link = ""; source = ""; date = "" }
                            "title" -> if (inItem) title = parser.nextText().trim()
                            "link" -> if (inItem) link = parser.nextText().trim()
                            "source" -> if (inItem) source = parser.nextText().trim()
                            "pubdate" -> if (inItem) date = parser.nextText().trim()
                        }
                    }
                    XmlPullParser.END_TAG -> if (parser.name.equals("item", true)) {
                        if (title.isNotBlank() && link.startsWith("https://")) result.add(
                            GoldCampaignCandidate(title, link, source.ifBlank { "Google News RSS" }, date, q.language)
                        )
                        inItem = false
                    }
                }
                event = parser.next()
            }
            return result
        }
    }
}


internal object GoldCampaignScheduler {
    private const val WORK = "khoshbakhti_gold_campaign_radar"
    fun ensure(context: android.content.Context) {
        val request = androidx.work.PeriodicWorkRequestBuilder<GoldCampaignWorker>(6, TimeUnit.HOURS)
            .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
            .build()
        androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK, androidx.work.ExistingPeriodicWorkPolicy.KEEP, request
        )
    }
}

internal class GoldCampaignWorker(context: android.content.Context, params: androidx.work.WorkerParameters) :
    androidx.work.CoroutineWorker(context, params) {
    override suspend fun doWork(): androidx.work.ListenableWorker.Result = try {
        val candidates = GoldCampaignRadar.scan()
        applicationContext.getSharedPreferences("gold_free_hunter", android.content.Context.MODE_PRIVATE)
            .edit().putString("campaign_candidates", GoldCampaignRadar.toCache(candidates))
            .putLong("campaign_scan_time", System.currentTimeMillis()).apply()
        androidx.work.ListenableWorker.Result.success()
    } catch (_: Exception) { androidx.work.ListenableWorker.Result.retry() }
}
