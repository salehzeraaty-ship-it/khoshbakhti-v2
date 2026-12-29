package ir.dotone.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Schedules read-only checks. It never signs, claims, swaps, or transfers assets. */
object AutomationScheduler {
    private const val UNIQUE_WORK = "khoshbakhti_read_only_monitor"

    fun setEnabled(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context)
        if (!enabled) {
            manager.cancelUniqueWork(UNIQUE_WORK)
            context.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE)
                .edit().putBoolean("auto_monitor", false).apply()
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<WalletMonitorWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        manager.enqueueUniquePeriodicWork(UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        context.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_monitor", true).apply()
    }
}

class WalletMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("khoshbakhti_settings", Context.MODE_PRIVATE)
        val address = prefs.getString("wallet_address", "").orEmpty().trim()
        val rpc = prefs.getString("rpc_url", "https://cloudflare-eth.com").orEmpty().trim()
        if (!address.matches(Regex("^0x[a-fA-F0-9]{40}$")) || !rpc.startsWith("https://")) {
            prefs.edit().putString("auto_monitor_status", "برای پایش خودکار، آدرس عمومی EVM و RPC امن را در تنظیمات ثبت کنید.")
                .putLong("auto_monitor_time", System.currentTimeMillis()).apply()
            return Result.success()
        }
        return try {
            val reader = EvmWalletReader()
            val symbol = prefs.getString("native_symbol", "ETH").orEmpty().ifBlank { "ETH" }
            val balance = reader.readNativeBalance(rpc, address, symbol)
            val tokenContract = prefs.getString("watch_token_contract", "").orEmpty().trim()
            val token = if (tokenContract.matches(Regex("^0x[a-fA-F0-9]{40}$"))) {
                runCatching { reader.readErc20Balance(rpc, address, tokenContract) }.getOrNull()
            } else null
            val gold = runCatching { MarketDataClient().goldSpot("USD") }.getOrNull()
            val previousNative = prefs.getString("last_native_balance", null)?.toBigDecimalOrNull()
            val previousToken = if (prefs.getString("last_token_contract", "") == tokenContract) prefs.getString("last_token_balance", null)?.toBigDecimalOrNull() else null
            val nativeDelta = previousNative?.let { balance.balance.subtract(it) }
            val tokenDelta = if (token != null) previousToken?.let { token.balance.subtract(it) } else null
            val message = buildString {
                append("پایش خودکار انجام شد؛ موجودی ")
                append(balance.balance.stripTrailingZeros().toPlainString())
                append(" ").append(balance.symbol)
                nativeDelta?.takeIf { it.compareTo(java.math.BigDecimal.ZERO) != 0 }?.let {
                    append("؛ تغییر از پایش قبل: ").append(if (it.signum() > 0) "+" else "").append(it.stripTrailingZeros().toPlainString()).append(" ").append(balance.symbol)
                }
                append("؛ بلاک ").append(balance.latestBlock)
                if (token != null) {
                    append("؛ توکن ").append(token.balance.stripTrailingZeros().toPlainString()).append(" ").append(token.symbol)
                    tokenDelta?.takeIf { it.compareTo(java.math.BigDecimal.ZERO) != 0 }?.let {
                        append(" (تغییر ").append(if (it.signum() > 0) "+" else "").append(it.stripTrailingZeros().toPlainString()).append(")")
                    }
                }
                if (gold != null) append("؛ طلای جهانی: $").append(String.format(java.util.Locale.US, "%.2f", gold.price))
                append(". فقط خواندن اطلاعات عمومی؛ هیچ تراکنشی ارسال نشده است.")
            }
            prefs.edit().putString("auto_monitor_status", message)
                .putString("last_native_balance", balance.balance.toPlainString())
                .apply { if (token != null) { putString("last_token_balance", token.balance.toPlainString()); putString("last_token_contract", tokenContract) } }
                .putLong("auto_monitor_time", System.currentTimeMillis()).apply()
            Result.success()
        } catch (e: Exception) {
            prefs.edit().putString("auto_monitor_status", "خطای پایش خودکار: ${e.message ?: "خطای نامشخص"}")
                .putLong("auto_monitor_time", System.currentTimeMillis()).apply()
            Result.retry()
        }
    }
}


/** Polls CoinEx deposit history with a read-only API key; notifies only newly credited deposits. */
object CoinExDepositMonitor {
    private const val UNIQUE_WORK = "khoshbakhti_coinex_deposit_notifications"
    private const val PREFS = "khoshbakhti_coinex_deposit_monitor"

    fun start(context: Context) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = PeriodicWorkRequestBuilder<CoinExDepositWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", true).apply()
    }

    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply()
    }
}

class CoinExDepositWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val prefs = app.getSharedPreferences("khoshbakhti_coinex_deposit_monitor", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", true)) return Result.success()
        val credentials = runCatching { CoinExCredentialVault.read(app) }.getOrNull() ?: return Result.success()
        return try {
            val deposits = withContext(Dispatchers.IO) {
                CoinExReadOnlyClient(credentials.first, credentials.second).recentDeposits()
            }
            val finished = deposits.filter { it.status.equals("finished", true) && it.depositId.isNotBlank() }
            val known = prefs.getStringSet("known_deposit_ids", null)
            val currentIds = finished.map { it.depositId }.toSet()
            if (known == null) {
                // First run establishes a baseline and deliberately does not notify for old deposits.
                prefs.edit().putStringSet("known_deposit_ids", currentIds).putBoolean("baseline_created", true).apply()
                return Result.success()
            }
            val newDeposits = finished.filter { it.depositId !in known }
            newDeposits.forEach { deposit ->
                val amount = deposit.amount.ifBlank { "مبلغ نامشخص" }
                val chain = deposit.chain.takeIf { it.isNotBlank() }?.let { " روی $it" }.orEmpty()
                IncomeNotificationCenter.show(
                    app,
                    "واریز CoinEx تأیید شد",
                    "${deposit.currency} • $amount$chain • وضعیت: واریز به حساب ثبت شده است.",
                    IncomeNotificationType.COINEX_DEPOSIT
                )
            }
            prefs.edit().putStringSet("known_deposit_ids", (known + currentIds).toList().takeLast(500).toSet())
                .putLong("last_success_at", System.currentTimeMillis()).apply()
            Result.success()
        } catch (e: Exception) {
            prefs.edit().putString("last_error", e.message ?: "خطای نامشخص")
                .putLong("last_attempt_at", System.currentTimeMillis()).apply()
            Result.retry()
        }
    }
}
