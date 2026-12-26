package ir.dotone.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BurnEvent(
    val tokenContract: String,
    val transactionHash: String,
    val blockNumber: Long,
    val destination: String
)

data class ScanReport(
    val latestBlock: Long,
    val fromBlock: Long,
    val toBlock: Long,
    val events: List<BurnEvent>
)

class EvmBurnScanner {
    private val client = OkHttpClient.Builder()
        .callTimeout(35, TimeUnit.SECONDS)
        .build()

    suspend fun scanRecentBurnEvents(rpcUrl: String, lookbackBlocks: Int = 500): ScanReport =
        withContext(Dispatchers.IO) {
            require(rpcUrl.startsWith("https://")) { "فقط RPC امن با HTTPS پذیرفته می‌شود." }
            require(lookbackBlocks in 1..2000) { "بازه اسکن باید بین ۱ تا ۲۰۰۰ بلاک باشد." }

            val latestHex = rpc(rpcUrl, "eth_blockNumber", JSONArray())
            val latest = latestHex.removePrefix("0x").toLong(16)
            val from = (latest - lookbackBlocks + 1).coerceAtLeast(0)
            val topics = JSONArray()
                .put("0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef")
                .put(JSONObject.NULL)
                .put(JSONArray()
                    .put("0x" + "0".repeat(64))
                    .put("0x" + "0".repeat(24) + "000000000000000000000000000000000000dead")
                )
            val filter = JSONObject()
                .put("fromBlock", "0x" + from.toString(16))
                .put("toBlock", "0x" + latest.toString(16))
                .put("topics", topics)
            val params = JSONArray().put(filter)
            val logs = JSONArray(rpc(rpcUrl, "eth_getLogs", params))
            val events = buildList {
                for (i in 0 until logs.length()) {
                    val item = logs.getJSONObject(i)
                    val topicsItem = item.optJSONArray("topics") ?: continue
                    if (topicsItem.length() < 3) continue
                    val destinationTopic = topicsItem.optString(2)
                    val destination = "0x" + destinationTopic.takeLast(40)
                    add(
                        BurnEvent(
                            tokenContract = item.optString("address"),
                            transactionHash = item.optString("transactionHash"),
                            blockNumber = item.optString("blockNumber").removePrefix("0x").toLongOrNull(16) ?: 0L,
                            destination = destination
                        )
                    )
                }
            }
            ScanReport(latest, from, latest, events)
        }

    private fun rpc(url: String, method: String, params: JSONArray): String {
        val body = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", method)
            .put("params", params)
            .toString()
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(url).post(body).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("RPC پاسخ نامعتبر داد: HTTP ${response.code}")
            val json = JSONObject(response.body?.string().orEmpty())
            if (json.has("error")) error(json.getJSONObject("error").optString("message", "خطای RPC"))
            return json.optString("result")
        }
    }
}
