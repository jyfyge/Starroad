package com.kelsuita.starroad.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kelsuita.starroad.MainActivity
import com.kelsuita.starroad.R
import com.kelsuita.starroad.data.AccountExtrasStore
import com.kelsuita.starroad.data.Languages
import com.kelsuita.starroad.data.PreferencesStore
import com.kelsuita.starroad.data.ReminderSettings
import com.kelsuita.starroad.data.db.StarroadDatabase
import com.kelsuita.starroad.data.notificationsAllowed
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.BalanceCalculator
import com.kelsuita.starroad.domain.CreditRecommendationEngine
import com.kelsuita.starroad.domain.Money
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Pure reminder eligibility logic (reused by unit tests). */
object ReminderPlanner {
    fun shouldNotifyDaily(nowHour: Int, targetHour: Int, todayDetailCount: Int): Boolean =
        nowHour >= targetHour && todayDetailCount == 0

    fun creditDaysUntilRepay(todayDayOfMonth: Int, daysInMonth: Int, repayDay: Int): Int? {
        if (repayDay !in 1..31 || daysInMonth <= 0) return null
        val clamped = repayDay.coerceAtMost(daysInMonth)
        val diff = if (clamped >= todayDayOfMonth) {
            clamped - todayDayOfMonth
        } else {
            (daysInMonth - todayDayOfMonth) + clamped
        }
        return if (diff == 0 || diff == 3 || diff == 7) diff else null
    }

    fun isBorrowDueToday(borrowDateMs: Long, dayStartMs: Long, dayEndMs: Long): Boolean =
        borrowDateMs in dayStartMs until dayEndMs

    fun creditDaysUntilRepay(account: com.kelsuita.starroad.data.db.AccountEntity, today: LocalDate): Int? {
        if (account.type != 2 || account.isDeleted != 0) return null
        val due = CreditRecommendationEngine.nextRepaymentDueDate(account, today) ?: return null
        val diff = java.time.temporal.ChronoUnit.DAYS.between(today, due).toInt()
        return if (diff == 0 || diff == 3 || diff == 7) diff else null
    }
}

object ReminderNotifications {
    const val CHANNEL_DAILY = "reminder_daily"
    const val CHANNEL_CREDIT = "reminder_credit"
    const val CHANNEL_BORROW = "reminder_borrow"
    const val CHANNEL_BALANCE = "reminder_balance"
    const val EXTRA_OPEN_ROUTE = "com.kelsuita.starroad.OPEN_ROUTE"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        listOf(
            Triple(CHANNEL_DAILY, tr("notify.channel_daily"), tr("notify.channel_daily_desc")),
            Triple(CHANNEL_CREDIT, tr("notify.channel_credit"), tr("notify.channel_credit_desc")),
            Triple(CHANNEL_BORROW, tr("notify.channel_borrow"), tr("notify.channel_borrow_desc")),
            Triple(CHANNEL_BALANCE, tr("notify.channel_balance"), tr("notify.channel_balance_desc")),
        ).forEach { (id, name, desc) ->
            manager.createNotificationChannel(
                NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = desc
                },
            )
        }
    }

    fun post(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        route: String,
    ) {
        if (!notificationsAllowed(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPEN_ROUTE, route)
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_starroad)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        manager.notify(notificationId, notification)
    }
}

object ReminderScheduler {
    private const val WORK_NAME = "starroad_hourly_reminders"

    fun sync(context: Context, settings: ReminderSettings, hasAccountExpiryAlert: Boolean? = null) {
        val appCtx = context.applicationContext
        ReminderNotifications.ensureChannels(appCtx)
        val enabledBySettings = settings.dailyEnabled || settings.creditRepayEnabled || settings.borrowDueEnabled ||
            AccountExtrasStore.hasAnyEnabledBalanceAlert(appCtx)
        if (enabledBySettings || hasAccountExpiryAlert == true) {
            enqueue(appCtx)
            return
        }
        if (hasAccountExpiryAlert == false) {
            WorkManager.getInstance(appCtx).cancelUniqueWork(WORK_NAME)
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            val hasExpiry = runCatching {
                StarroadDatabase.getInstance(appCtx).accountDao().getActiveAccounts()
                    .any { it.expireDateMs > 0L && it.notifyType > 0 }
            }.getOrDefault(false)
            if (hasExpiry) {
                enqueue(appCtx)
            } else {
                WorkManager.getInstance(appCtx).cancelUniqueWork(WORK_NAME)
            }
        }
    }

    private fun enqueue(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        Languages.attach(ctx)
        val prefsStore = PreferencesStore(ctx)
        Languages.set(prefsStore.language())
        val settings = prefsStore.reminderSettings()
        if (!notificationsAllowed(ctx)) return Result.success()

        val sp = ctx.getSharedPreferences(PreferencesStore.PREFS_NAME, Context.MODE_PRIVATE)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayKey = today.toString()
        val nowHour = LocalTime.now(zone).hour
        val dayStartMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEndMs = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val db = StarroadDatabase.getInstance(ctx)

        if (settings.dailyEnabled) {
            val dedupeKey = "last_notified_day_daily"
            if (sp.getString(dedupeKey, null) != todayKey) {
                val count = db.detailDao().countActiveInRange(dayStartMs, dayEndMs)
                if (ReminderPlanner.shouldNotifyDaily(nowHour, settings.dailyHour, count)) {
                    ReminderNotifications.post(
                        ctx,
                        ReminderNotifications.CHANNEL_DAILY,
                        5101,
                        tr("notify.daily_title"),
                        tr("notify.daily_body"),
                        "detail_create",
                    )
                    sp.edit().putString(dedupeKey, todayKey).apply()
                }
            }
        }

        val accounts = db.accountDao().getActiveAccounts()
        val details = db.detailDao().getAllActive()
        val cyclePlans = db.cyclePlanDao().getActive()
        val currencies = db.currencyDao().getActive().associateBy { it.id.toInt() }
        val balances = BalanceCalculator.computeBalances(accounts, details, cyclePlans, currencies)

        if (settings.creditRepayEnabled && nowHour >= settings.creditRepayHour) {
            for (acc in accounts) {
                if (acc.type != 2 || acc.isDeleted != 0) continue
                val daysLeft = ReminderPlanner.creditDaysUntilRepay(acc, today) ?: continue
                val dedupeKey = "last_notified_day_credit_${acc.id}"
                if (sp.getString(dedupeKey, null) == todayKey) continue
                val owed = -(balances[acc.id] ?: 0L)
                if (owed <= 0L) continue
                val title = when (daysLeft) {
                    7 -> tr("notify.credit_7d_title", acc.name)
                    3 -> tr("notify.credit_3d_title", acc.name)
                    else -> tr("notify.credit_0d_title", acc.name)
                }
                val code = currencies[acc.currencyId]?.code ?: "CNY"
                ReminderNotifications.post(
                    ctx,
                    ReminderNotifications.CHANNEL_CREDIT,
                    5200 + (acc.id % 500).toInt(),
                    title,
                    tr("notify.credit_body", Money.format(owed, code)),
                    "account_detail:${acc.id}",
                )
                sp.edit().putString(dedupeKey, todayKey).apply()
            }
        }

        // Account expiry & balance threshold alerts are configured per account and always evaluated.
        for (acc in accounts) {
            if (acc.isDeleted != 0) continue
            val code = currencies[acc.currencyId]?.code ?: "CNY"
            if (acc.expireDateMs > 0L && acc.notifyType > 0) {
                val expDate = java.time.Instant.ofEpochMilli(acc.expireDateMs).atZone(zone).toLocalDate()
                val daysToExpire = java.time.temporal.ChronoUnit.DAYS.between(today, expDate).toInt()
                val shouldNotify = when (acc.notifyType) {
                    1 -> daysToExpire == 0
                    2 -> daysToExpire == 0 || daysToExpire == 3
                    3 -> daysToExpire == 0 || daysToExpire == 7
                    else -> false
                }
                val expKey = "last_notified_day_expire_${acc.id}"
                if (shouldNotify && sp.getString(expKey, null) != todayKey) {
                    ReminderNotifications.post(
                        ctx,
                        ReminderNotifications.CHANNEL_CREDIT,
                        6200 + (acc.id % 500).toInt(),
                        if (daysToExpire == 0) "${acc.name} 今日到期" else "${acc.name} 将在 $daysToExpire 天后到期",
                        "账户到期日：$expDate",
                        "account_detail:${acc.id}",
                    )
                    sp.edit().putString(expKey, todayKey).apply()
                }
            }
            val alertCfg = AccountExtrasStore.loadBalanceAlert(ctx, acc.id)
            if (alertCfg.enabled) {
                val bal = balances[acc.id] ?: 0L
                val isCredit = acc.type == 2
                val threshold = alertCfg.thresholdCents
                var triggered = false
                var reason = ""
                if (threshold != null) {
                    val metric = if (isCredit) -bal else bal
                    val hit = if (alertCfg.isGreater) metric > threshold else metric < threshold
                    if (hit) {
                        triggered = true
                        reason = if (alertCfg.isGreater) tr("notify.balance_reason_greater") else tr("notify.balance_reason_less")
                    }
                } else {
                    val hitLow = alertCfg.minBalanceCents != null && bal < alertCfg.minBalanceCents
                    val hitHigh = alertCfg.maxBalanceCents != null && bal > alertCfg.maxBalanceCents
                    if (hitLow || hitHigh) {
                        triggered = true
                        reason = if (hitLow) tr("notify.balance_reason_less") else tr("notify.balance_reason_greater")
                    }
                }
                val balKey = "last_notified_day_bal_${acc.id}"
                if (triggered && sp.getString(balKey, null) != todayKey) {
                    val body = if (threshold != null) {
                        val thresholdText = Money.format(threshold, code)
                        if (isCredit) {
                            tr("notify.balance_credit_body", acc.name, Money.format(-bal, code), reason, thresholdText)
                        } else {
                            tr("notify.balance_body", acc.name, Money.format(bal, code), reason, thresholdText)
                        }
                    } else {
                        "当前余额 ${Money.format(bal, code)}（$reason）"
                    }
                    ReminderNotifications.post(
                        ctx,
                        ReminderNotifications.CHANNEL_BALANCE,
                        6700 + (acc.id % 500).toInt(),
                        tr("notify.balance_title"),
                        body,
                        "account_detail:${acc.id}",
                    )
                    sp.edit().putString(balKey, todayKey).apply()
                }
            }
        }

        if (settings.borrowDueEnabled && nowHour >= settings.borrowDueHour) {
            val dueList = db.detailDao().getActiveBorrowDueInRange(dayStartMs, dayEndMs)
            val currencies = db.currencyDao().getActive().associateBy { it.id.toInt() }
            for (d in dueList) {
                val dedupeKey = "last_notified_day_borrow_${d.id}"
                if (sp.getString(dedupeKey, null) == todayKey) continue
                val name = d.remark?.takeIf { it.isNotBlank() } ?: d.smallTypeName ?: tr("detail.type.borrow")
                val code = currencies[d.baseCurrencyId]?.code ?: currencies[d.currencyId]?.code ?: "CNY"
                ReminderNotifications.post(
                    ctx,
                    ReminderNotifications.CHANNEL_BORROW,
                    5700 + (d.id % 500).toInt(),
                    tr("notify.borrow_title", name),
                    tr("notify.borrow_body", Money.format(abs(d.amountCents), code)),
                    "detail_edit:${d.id}",
                )
                sp.edit().putString(dedupeKey, todayKey).apply()
            }
        }

        return Result.success()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val appCtx = context.applicationContext
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Languages.attach(appCtx)
                    val prefs = PreferencesStore(appCtx)
                    Languages.set(prefs.language())
                    val settings = prefs.reminderSettings()
                    val db = StarroadDatabase.getInstance(appCtx)
                    val hasExpiry = runCatching {
                        db.accountDao().getActiveAccounts().any { it.expireDateMs > 0L && it.notifyType > 0 }
                    }.getOrDefault(false)
                    ReminderScheduler.sync(appCtx, settings, hasAccountExpiryAlert = hasExpiry)
                    runCatching { QuickRecordNotification.sync(appCtx, db, settings) }
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
