package ir.dotone.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.concurrent.TimeUnit

/** Read-only EVM wallet inspection. It never requests signing credentials. */
data class NativeBalance(
    val address: String,
    val balance: BigDecimal,
    val symbol: String,
    val latestBlock: Long
)

data class TokenBalance(
    val contract: String,
    val balance: BigDecimal,
    val symbol: String,
    val decimals: Int
)

class EvmWalletReader {
    private val client = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun readNativeBalance(rpcUrl: String, address: String, symbol: String = "ETH"): NativeBalance =
        withContext(Dispatchers.IO) {
            require(rpcUrl.startsWith("https://")) { "فقط RPC امن HTTPS پذیرفته می‌شود." }
            require(address.matches(Regex("^0x[a-fA-F0-9]{40}$"))) { "آدرس EVM معتبر نیست؛ باید ۴۲ نویسه باشد." }
            val balanceHex = rpc(rpcUrl, "eth_getBalance", "[\"$address\",\"latest\"]")
            val blockHex = rpc(rpcUrl, "eth_blockNumber", "[]")
            val wei = BigInteger(balanceHex.removePrefix("0x").ifBlank { "0" }, 16)
            val native = BigDecimal(wei).divide(BigDecimal.TEN.pow(18), 18, RoundingMode.DOWN)
            val block = blockHex.removePrefix("0x").toLongOrNull(16) ?: 0L
            NativeBalance(address, native, symbol, block)
        }


    suspend fun readErc20Balance(rpcUrl: String, walletAddress: String, tokenContract: String): TokenBalance =
        withContext(Dispatchers.IO) {
            require(rpcUrl.startsWith("https://")) { "فقط RPC امن HTTPS پذیرفته می‌شود." }
            require(walletAddress.matches(Regex("^0x[a-fA-F0-9]{40}$"))) { "آدرس کیف پول EVM معتبر نیست." }
            require(tokenContract.matches(Regex("^0x[a-fA-F0-9]{40}$"))) { "آدرس قرارداد توکن معتبر نیست." }
            val addressWord = walletAddress.removePrefix("0x").lowercase().padStart(64, '0')
            val rawBalance = rpc(rpcUrl, "eth_call", "[{\"to\":\"$tokenContract\",\"data\":\"0x70a08231$addressWord\"},\"latest\"]")
            val rawDecimals = rpc(rpcUrl, "eth_call", "[{\"to\":\"$tokenContract\",\"data\":\"0x313ce567\"},\"latest\"]")
            val rawSymbol = runCatching { rpc(rpcUrl, "eth_call", "[{\"to\":\"$tokenContract\",\"data\":\"0x95d89b41\"},\"latest\"]") }.getOrNull()
            val decimals = rawDecimals.removePrefix("0x").toBigIntegerOrNull(16)?.toInt() ?: 18
            require(decimals in 0..36) { "تعداد اعشار قرارداد نامعتبر است." }
            val integer = BigInteger(rawBalance.removePrefix("0x").ifBlank { "0" }, 16)
            val symbol = rawSymbol?.let(::decodeAbiString)?.takeIf { it.isNotBlank() } ?: "TOKEN"
            TokenBalance(tokenContract, BigDecimal(integer).divide(BigDecimal.TEN.pow(decimals), decimals.coerceAtLeast(1), RoundingMode.DOWN), symbol, decimals)
        }

    private fun decodeAbiString(hex: String): String? = runCatching {
        val data = hex.removePrefix("0x")
        if (data.length < 128) return@runCatching String(data.chunked(2).map { it.toInt(16).toByte() }.toByteArray(), Charsets.UTF_8).trim('\u0000')
        val offset = BigInteger(data.substring(0, 64), 16).toInt() * 2
        val length = BigInteger(data.substring(offset, offset + 64), 16).toInt()
        val start = offset + 64
        String(data.substring(start, start + length * 2).chunked(2).map { it.toInt(16).toByte() }.toByteArray(), Charsets.UTF_8)
    }.getOrNull()

    private fun rpc(url: String, method: String, paramsJson: String): String {
        val body = """{"jsonrpc":"2.0","id":1,"method":"$method","params":$paramsJson}"""
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(url).post(body).header("Accept", "application/json").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("RPC پاسخ نامعتبر داد: HTTP ${response.code}")
            val json = JSONObject(response.body?.string().orEmpty())
            if (json.has("error")) error(json.getJSONObject("error").optString("message", "خطای RPC"))
            return json.optString("result").also { require(it.isNotBlank() && it != "null") { "پاسخ RPC خالی است." } }
        }
    }
}
