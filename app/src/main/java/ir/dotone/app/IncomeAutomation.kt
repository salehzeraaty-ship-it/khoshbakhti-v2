package ir.dotone.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Schedules only public/read-only opportunity and wallet monitors. It never accepts jobs or moves funds. */
object AutoIncomeEngine {
    private const val JOBS = "khoshbakhti_web3_jobs_feed"
    private const val GOLD = "khoshbakhti_gold_campaign_radar"
    private const val WALLET = "khoshbakhti_read_only_monitor"
    private const val PREFS = "khoshbakhti_settings"

    fun start(context: Context) {
        val manager = WorkManager.getInstance(context)
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        manager.enqueueUniquePeriodicWork(
            JOBS, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<JobFeedRefreshWorker>(8, TimeUnit.HOURS).setConstraints(network).build()
        )
        manager.enqueueUniquePeriodicWork(
            GOLD, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<GoldCampaignWorker>(6, TimeUnit.HOURS).setConstraints(network).build()
        )
        manager.enqueueUniquePeriodicWork(
            WALLET, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<WalletMonitorWorker>(15, TimeUnit.MINUTES).setConstraints(network).build()
        )
        CoinExDepositMonitor.start(context)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("auto_income_enabled", true).putLong("auto_income_started_at", System.currentTimeMillis()).apply()
    }

    fun stop(context: Context) {
        val manager = WorkManager.getInstance(context)
        manager.cancelUniqueWork(JOBS)
        manager.cancelUniqueWork(GOLD)
        manager.cancelUniqueWork(WALLET)
        CoinExDepositMonitor.stop(context)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("auto_income_enabled", false).apply()
    }
}

enum class IncomeNotificationType(val key: String, val channelId: String, val channelName: String, val description: String) {
    CONTRACT_NEW("notify_contract_new", "khoshbakhti_contract_new", "قرارداد جدید", "دریافت پیشنهاد یا قرارداد جدید"),
    CONTRACT_REVIEW("notify_contract_review", "khoshbakhti_contract_review", "نتیجه بررسی قرارداد", "نتیجه بررسی هوش مصنوعی و خطاهای بررسی"),
    CONTRACT_APPROVAL("notify_contract_approval", "khoshbakhti_contract_approval", "تأیید قرارداد", "تأیید وضعیت قرارداد در بازار"),
    COINEX_DEPOSIT("notify_coinex_deposit", "khoshbakhti_coinex_deposit", "واریزی CoinEx", "واریزی‌های تأییدشده CoinEx"),
    WALLET("notify_wallet", "khoshbakhti_wallet", "کیف پول", "تغییرات پایش کیف پول"),
    GOLD("notify_gold", "khoshbakhti_gold", "فرصت‌های طلا", "فرصت‌ها و کمپین‌های طلا"),
    GENERAL("notify_general", "khoshbakhti_general", "اعلان‌های عمومی", "رویدادهای دستی و پیام‌های عمومی");

    companion object {
        fun fromManualTitle(title: String): IncomeNotificationType = when {
            title.contains("قرارداد جدید") || title.contains("دریافت قرارداد") -> CONTRACT_NEW
            title.contains("تأیید قرارداد") || title.contains("تایید قرارداد") -> CONTRACT_APPROVAL
            title.contains("واریز") || title.contains("واریزی") -> COINEX_DEPOSIT
            else -> GENERAL
        }
    }
}

object IncomeNotificationCenter {
    private const val PREFS = "khoshbakhti_settings"

    fun isEnabled(context: Context, type: IncomeNotificationType): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(type.key, true)

    fun setEnabled(context: Context, type: IncomeNotificationType, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(type.key, enabled).apply()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            IncomeNotificationType.values().forEach { type ->
                val channel = NotificationChannel(type.channelId, type.channelName, NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = type.description }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun show(context: Context, title: String, message: String, type: IncomeNotificationType = IncomeNotificationType.GENERAL) {
        if (!isEnabled(context, type)) return
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = android.app.Notification.Builder(context, type.channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(android.app.Notification.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
