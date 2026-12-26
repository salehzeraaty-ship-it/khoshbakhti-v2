package ir.dotone.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Central HappyWork API client. Never persist access tokens in plain SharedPreferences. */
class HappyWorkApi(baseUrl: String, private val token: String? = null) {
    private val base = baseUrl.trimEnd('/')
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun health(): JSONObject = request("GET", "/health")
    suspend fun register(email: String, phone: String, password: String, role: String, displayName: String, countryCode: String): JSONObject =
        request("POST", "/api/v1/auth/register", JSONObject().put("email", email).put("phone", phone)
            .put("password", password).put("role", role).put("displayName", displayName).put("countryCode", countryCode))
    suspend fun verifyPhone(phone: String, code: String): JSONObject =
        request("POST", "/api/v1/auth/verify-phone", JSONObject().put("phone", phone).put("code", code))
    suspend fun login(email: String, password: String): JSONObject =
        request("POST", "/api/v1/auth/login", JSONObject().put("email", email).put("password", password))
    suspend fun createOrder(title: String, description: String, serviceCategory: String, budget: Double, currency: String = "EUR", commissionPct: Double = 15.0): JSONObject =
        request("POST", "/api/v1/orders", JSONObject().put("title", title).put("description", description)
            .put("serviceCategory", serviceCategory).put("budget", budget).put("currency", currency).put("commissionPct", commissionPct))
    suspend fun orders(): JSONObject = request("GET", "/api/v1/orders")
    suspend fun messages(orderId: String): JSONObject = request("GET", "/api/v1/orders/$orderId/messages")
    suspend fun sendMessage(orderId: String, body: String): JSONObject =
        request("POST", "/api/v1/orders/$orderId/messages", JSONObject().put("body", body))
    suspend fun marketplaceJobs(): JSONObject = request("GET", "/api/v1/marketplaces/jobs")
    suspend fun marketplaceConnections(): JSONObject = request("GET", "/api/v1/marketplaces/connections")
    suspend fun syncMarketplaceJobs(skills: List<String>, languages: List<String>): JSONObject =
        request("POST", "/api/v1/marketplaces/sync", JSONObject()
            .put("skills", org.json.JSONArray(skills)).put("languages", org.json.JSONArray(languages)))

    private suspend fun request(method: String, path: String, payload: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        if (base.isBlank() || !base.startsWith("https://")) throw IOException("HappyWork API base URL must be configured with HTTPS")
        val builder = Request.Builder().url(base + path).header("Accept", "application/json")
        token?.takeIf { it.isNotBlank() }?.let { builder.header("Authorization", "Bearer $it") }
        val body = payload?.toString()?.toRequestBody(jsonType)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(body ?: "{}".toRequestBody(jsonType))
            else -> throw IOException("Unsupported HTTP method")
        }
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("HappyWork API ${response.code}: ${text.take(500)}")
            if (text.isBlank()) JSONObject() else JSONObject(text)
        }
    }
}
