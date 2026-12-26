package ir.dotone.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal data class CoinExBalance(val currency: String, val available: String, val frozen: String)
internal data class CoinExDeposit(val depositId: String, val currency: String, val amount: String, val chain: String, val status: String, val txId: String)

/** Stores credentials encrypted with a non-exportable Android Keystore AES key. */
internal object CoinExCredentialVault {
    private const val PREFS = "coinex_secure_vault"
    private const val ALIAS = "khoshbakhti_coinex_aes_v1"

    private fun key(): java.security.Key {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        ks.getKey(ALIAS, null)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val payload = cipher.iv + cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val payload = Base64.decode(value, Base64.NO_WRAP)
        require(payload.size > 12) { "داده رمزگذاری‌شده نامعتبر است" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, payload.copyOfRange(0, 12)))
        return String(cipher.doFinal(payload.copyOfRange(12, payload.size)), StandardCharsets.UTF_8)
    }

    fun save(context: Context, accessId: String, secret: String) {
        require(accessId.isNotBlank() && secret.isNotBlank())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("access", encrypt(accessId.trim()))
            .putString("secret", encrypt(secret.trim())).apply()
    }

    fun read(context: Context): Pair<String, String>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val access = prefs.getString("access", null) ?: return null
        val secret = prefs.getString("secret", null) ?: return null
        return decrypt(access) to decrypt(secret)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

internal object CoinExSignature {
    fun sign(secret: String, method: String, pathAndQuery: String, body: String, timestamp: String): String {
        val prepared = method.uppercase() + pathAndQuery + body + timestamp
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(prepared.toByteArray(StandardCharsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}

/** CoinEx API v2 read-only account connector. No trade or withdrawal methods are exposed. */
internal class CoinExReadOnlyClient(
    private val accessId: String,
    private val secret: String,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
) {
    private fun get(pathAndQuery: String): JSONObject {
        val timestamp = System.currentTimeMillis().toString()
        val sign = CoinExSignature.sign(secret, "GET", "/v2$pathAndQuery", "", timestamp)
        val request = Request.Builder().url("https://api.coinex.com/v2$pathAndQuery")
            .header("X-COINEX-KEY", accessId)
            .header("X-COINEX-SIGN", sign)
            .header("X-COINEX-TIMESTAMP", timestamp)
            .get().build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            check(response.isSuccessful) { "CoinEx HTTP ${response.code}" }
            val json = JSONObject(raw)
            check(json.optInt("code", -1) == 0) { "CoinEx: ${json.optString("message", "خطای API")}" }
            return json
        }
    }

    fun spotBalances(): List<CoinExBalance> {
        val data = get("/assets/spot/balance").optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val row = data.optJSONObject(i) ?: continue
                add(CoinExBalance(row.optString("ccy"), row.optString("available"), row.optString("frozen")))
            }
        }
    }

    fun recentDeposits(currency: String = ""): List<CoinExDeposit> {
        val safeCurrency = currency.takeIf { it.matches(Regex("[A-Za-z0-9]{2,15}")) }
        val query = buildString {
            append("/assets/deposit-history?page=1&limit=50")
            if (safeCurrency != null) append("&ccy=").append(safeCurrency)
        }
        val data = get(query).optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val row = data.optJSONObject(i) ?: continue
                add(CoinExDeposit(row.optString("deposit_id"), row.optString("ccy"), row.optString("actual_amount", row.optString("amount")),
                    row.optString("chain"), row.optString("status"), row.optString("tx_id")))
            }
        }
    }

    fun depositAddress(currency: String, chain: String): Pair<String, String> {
        require(currency.matches(Regex("[A-Za-z0-9]{2,15}"))) { "نماد دارایی نامعتبر است" }
        require(chain.matches(Regex("[A-Za-z0-9_-]{1,30}"))) { "نام شبکه نامعتبر است" }
        val path = "/assets/deposit-address?ccy=$currency&chain=$chain"
        val data = get(path).optJSONObject("data") ?: JSONObject()
        val address = data.optString("address")
        require(address.isNotBlank()) { "آدرس واریز برای این دارایی/شبکه برنگشت" }
        return address to data.optString("memo")
    }
}


internal data class CoinExWithdrawalResult(val id: String, val asset: String, val amount: String, val actualAmount: String, val fee: String, val status: String, val txId: String)

internal object CoinExWithdrawalPolicy {
    data class Validated(val asset: String, val chain: String, val address: String, val amount: java.math.BigDecimal)
    fun validate(asset: String, chain: String, address: String, amount: String): Validated {
        val ccy = asset.trim().uppercase()
        val network = chain.trim()
        val destination = address.trim()
        val quantity = amount.trim().toBigDecimalOrNull() ?: error("مبلغ نامعتبر است")
        require(ccy.matches(Regex("[A-Z0-9]{2,15}"))) { "نماد دارایی نامعتبر است" }
        require(network.matches(Regex("[A-Za-z0-9_-]{1,30}"))) { "نام شبکه نامعتبر است" }
        require(destination.length in 12..160 && destination.none { it.isWhitespace() }) { "آدرس مقصد نامعتبر است" }
        require(quantity > java.math.BigDecimal.ZERO && quantity.scale() <= 18) { "مبلغ باید مثبت و معتبر باشد" }
        return Validated(ccy, network, destination, quantity)
    }
}

/** Separate credential vault: use a dedicated API key with withdrawal permission only if the owner enables it. */
internal object CoinExWithdrawalCredentialVault {
    private const val PREFS = "coinex_withdraw_vault"
    private const val ALIAS = "khoshbakhti_coinex_withdraw_aes_v1"
    private fun key(): java.security.Key {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        ks.getKey(ALIAS, null)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
    private fun crypt(value: String, encrypt: Boolean, iv: ByteArray? = null): Pair<String, ByteArray?> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        return if (encrypt) {
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
            Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP) to cipher.iv
        } else {
            val payload = Base64.decode(value, Base64.NO_WRAP)
            require(payload.size > 12) { "داده رمزگذاری‌شده نامعتبر است" }
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, payload.copyOfRange(0, 12)))
            String(cipher.doFinal(payload.copyOfRange(12, payload.size)), StandardCharsets.UTF_8) to null
        }
    }
    fun save(context: Context, accessId: String, secret: String) {
        require(accessId.isNotBlank() && secret.isNotBlank())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("access", crypt(accessId.trim(), true).first)
            .putString("secret", crypt(secret.trim(), true).first).apply()
    }
    fun read(context: Context): Pair<String, String>? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val a = p.getString("access", null) ?: return null
        val s = p.getString("secret", null) ?: return null
        return crypt(a, false).first to crypt(s, false).first
    }
    fun clear(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply() }
}

/**
 * Executes only a withdrawal explicitly confirmed by the user in the UI.
 * CoinEx requires the destination to be pre-whitelisted in its Developer Console.
 * This class deliberately has no scheduler/background entry point.
 */
internal class CoinExWithdrawalClient(
    private val accessId: String,
    private val secret: String,
    private val http: OkHttpClient = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS).build()
) {
    fun withdraw(asset: String, chain: String, address: String, amount: String, memo: String = ""): CoinExWithdrawalResult {
        val validated = CoinExWithdrawalPolicy.validate(asset, chain, address, amount)
        val ccy = validated.asset
        val network = validated.chain
        val destination = validated.address
        val quantity = validated.amount
        val bodyJson = JSONObject().put("ccy", ccy).put("chain", network).put("to_address", destination)
            .put("amount", quantity.stripTrailingZeros().toPlainString()).put("withdraw_method", "on_chain")
        if (memo.isNotBlank()) bodyJson.put("memo", memo.trim())
        val body = bodyJson.toString()
        val path = "/v2/assets/withdraw"
        val timestamp = System.currentTimeMillis().toString()
        val sign = CoinExSignature.sign(secret, "POST", path, body, timestamp)
        val request = Request.Builder().url("https://api.coinex.com$path")
            .header("X-COINEX-KEY", accessId).header("X-COINEX-SIGN", sign)
            .header("X-COINEX-TIMESTAMP", timestamp)
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            check(response.isSuccessful) { "CoinEx HTTP ${response.code}: ${raw.take(220)}" }
            val root = JSONObject(raw)
            check(root.optInt("code", -1) == 0) { "CoinEx: ${root.optString("message", "درخواست برداشت ناموفق")}" }
            val data = root.optJSONObject("data") ?: JSONObject()
            return CoinExWithdrawalResult(data.optString("withdraw_id"), ccy,
                data.optString("amount", quantity.toPlainString()), data.optString("actual_amount"),
                data.optString("tx_fee"), data.optString("status", "submitted"), data.optString("tx_id"))
        }
    }
}
