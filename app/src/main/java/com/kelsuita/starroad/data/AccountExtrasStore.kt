package com.kelsuita.starroad.data

import android.content.Context
import androidx.core.content.edit
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.CyclePlanEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.domain.CycleEngine
import com.kelsuita.starroad.domain.Money
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CreditAnnualFeeConfig(
    val annualFeeCents: Long = 0L,
    val waiveTargetCount: Int = 0,
    val waiveTargetAmountCents: Long = 0L,
)

@Serializable
data class AccountBalanceAlertConfig(
    val enabled: Boolean = false,
    val minBalanceCents: Long? = null,
    val maxBalanceCents: Long? = null,
    val thresholdCents: Long? = null,
    val isGreater: Boolean = true,
)

@Serializable
data class AssetReportPrefs(
    val showAssetsPie: Boolean = true,
    val showDebtPie: Boolean = true,
    val pieItemCount: Int = 6,
    val assetsByType: Boolean = false,
    val debtByType: Boolean = false,
    val balanceByYear: Boolean = false,
)

/**
 * Local persistence for per-account credit annual-fee tracking and balance threshold alerts,
 * plus pure 12-month balance & net-assets historical trend calculators.
 */
object AccountExtrasStore {
    private const val PREFS = "starroad_account_extras_prefs"
    private const val KEY_FEE_PREFIX = "credit_fee_"
    private const val KEY_ALERT_PREFIX = "balance_alert_"
    private const val KEY_BALANCE_DELTA_PREFIX = "balance_delta_record_"
    private const val KEY_REPAY_MARK_PREFIX = "repay_mark_ms_"
    private const val KEY_CREDIT_TIP_DISMISSED = "account_detail_credit_tip_dismissed"
    private const val KEY_ASSET_REPORT_PREFS = "asset_report_prefs"
    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadCreditFee(ctx: Context, accountId: Long): CreditAnnualFeeConfig {
        val raw = prefs(ctx).getString("$KEY_FEE_PREFIX$accountId", null) ?: return CreditAnnualFeeConfig()
        return runCatching { json.decodeFromString<CreditAnnualFeeConfig>(raw) }.getOrDefault(CreditAnnualFeeConfig())
    }

    fun saveCreditFee(ctx: Context, accountId: Long, config: CreditAnnualFeeConfig) {
        prefs(ctx).edit { putString("$KEY_FEE_PREFIX$accountId", json.encodeToString(config)) }
    }

    fun loadBalanceAlert(ctx: Context, accountId: Long): AccountBalanceAlertConfig {
        val raw = prefs(ctx).getString("$KEY_ALERT_PREFIX$accountId", null) ?: return AccountBalanceAlertConfig()
        return runCatching { json.decodeFromString<AccountBalanceAlertConfig>(raw) }.getOrDefault(AccountBalanceAlertConfig())
    }

    fun saveBalanceAlert(ctx: Context, accountId: Long, config: AccountBalanceAlertConfig) {
        prefs(ctx).edit { putString("$KEY_ALERT_PREFIX$accountId", json.encodeToString(config)) }
    }

    fun loadBalanceEditRecordDelta(ctx: Context, accountId: Long): Boolean =
        prefs(ctx).getBoolean("$KEY_BALANCE_DELTA_PREFIX$accountId", false)

    fun saveBalanceEditRecordDelta(ctx: Context, accountId: Long, checked: Boolean) {
        prefs(ctx).edit { putBoolean("$KEY_BALANCE_DELTA_PREFIX$accountId", checked) }
    }

    fun loadRepayMarkMs(ctx: Context, accountId: Long): Long =
        prefs(ctx).getLong("$KEY_REPAY_MARK_PREFIX$accountId", 0L)

    fun saveRepayMarkMs(ctx: Context, accountId: Long, ms: Long) {
        prefs(ctx).edit {
            if (ms > 0L) putLong("$KEY_REPAY_MARK_PREFIX$accountId", ms)
            else remove("$KEY_REPAY_MARK_PREFIX$accountId")
        }
    }

    fun isCreditTipDismissed(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_CREDIT_TIP_DISMISSED, false)

    fun dismissCreditTip(ctx: Context) {
        prefs(ctx).edit { putBoolean(KEY_CREDIT_TIP_DISMISSED, true) }
    }

    fun hasAnyEnabledBalanceAlert(ctx: Context): Boolean =
        prefs(ctx).all.any { (k, v) ->
            k.startsWith(KEY_ALERT_PREFIX) && v is String &&
                runCatching { json.decodeFromString<AccountBalanceAlertConfig>(v).enabled }.getOrDefault(false)
        }

    fun loadAssetReportPrefs(ctx: Context): AssetReportPrefs {
        val raw = prefs(ctx).getString(KEY_ASSET_REPORT_PREFS, null) ?: return AssetReportPrefs()
        return runCatching { json.decodeFromString<AssetReportPrefs>(raw) }.getOrDefault(AssetReportPrefs())
    }

    fun saveAssetReportPrefs(ctx: Context, config: AssetReportPrefs) {
        prefs(ctx).edit { putString(KEY_ASSET_REPORT_PREFS, json.encodeToString(config)) }
    }

    private const val TYPED_PREFIX = "__starroad_typed__:"

    fun exportAll(ctx: Context): Map<String, String> =
        prefs(ctx).all.entries.mapNotNull { (k, v) ->
            when (v) {
                is String -> k to if (v.startsWith(TYPED_PREFIX)) "${TYPED_PREFIX}str:$v" else v
                is Boolean -> k to "${TYPED_PREFIX}bool:$v"
                is Long -> k to "${TYPED_PREFIX}long:$v"
                is Int -> k to "${TYPED_PREFIX}int:$v"
                is Float -> k to "${TYPED_PREFIX}float:$v"
                else -> null
            }
        }.toMap()

    fun importAll(ctx: Context, values: Map<String, String>) {
        prefs(ctx).edit {
            clear()
            values.forEach { (k, v) ->
                if (!v.startsWith(TYPED_PREFIX)) {
                    putString(k, v)
                    return@forEach
                }
                val body = v.removePrefix(TYPED_PREFIX)
                val sep = body.indexOf(':')
                if (sep <= 0) {
                    putString(k, v)
                    return@forEach
                }
                val type = body.substring(0, sep)
                val raw = body.substring(sep + 1)
                when (type) {
                    "str" -> putString(k, raw)
                    "bool" -> putBoolean(k, raw.toBooleanStrictOrNull() ?: false)
                    "long" -> raw.toLongOrNull()?.let { putLong(k, it) } ?: putString(k, v)
                    "int" -> raw.toIntOrNull()?.let { putInt(k, it) } ?: putString(k, v)
                    "float" -> raw.toFloatOrNull()?.let { putFloat(k, it) } ?: putString(k, v)
                    else -> putString(k, v)
                }
            }
        }
    }

    fun clearAll(ctx: Context) {
        prefs(ctx).edit { clear() }
    }

    /**
     * Computes end-of-month balance snapshots for [accountId] over the trailing [months] months
     * by walking backward from [currentBalanceCents].
     */
    fun computeAccountMonthlyTrend(
        accountId: Long,
        currentBalanceCents: Long,
        allDetails: List<DetailEntity>,
        months: Int = 12,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        accountCurrencyId: Int = -1,
        currencies: Map<Int, CurrencyEntity> = emptyMap(),
        cyclePlans: List<CyclePlanEntity> = emptyList(),
    ): List<Pair<String, Long>> {
        val curYm = YearMonth.from(Instant.ofEpochMilli(nowMs).atZone(zoneId))
        val monthList = (months - 1 downTo 0).map { curYm.minusMonths(it.toLong()) }
        val rel = allDetails.filter {
            it.isDeleted == 0 && it.isPre == 0 && (it.accountId == accountId || it.account2Id == accountId)
        }
        // Group net delta per YearMonth
        val deltaByYm = HashMap<YearMonth, Long>()
        for (d in rel) {
            val ym = YearMonth.from(Instant.ofEpochMilli(d.timeMs).atZone(zoneId))
            var delta = 0L
            if (d.accountId == accountId) {
                delta += when (d.detailType) {
                    1, 4 -> d.accountAmountCents
                    0, 2, 3 -> -d.accountAmountCents
                    else -> 0L
                }
            }
            if (d.detailType in 2..3 && d.account2Id == accountId) {
                delta += d.accountAmount2Cents
            }
            deltaByYm[ym] = (deltaByYm[ym] ?: 0L) + delta
        }
        if (cyclePlans.isNotEmpty()) {
            val accCurrencyId = if (accountCurrencyId >= 0) accountCurrencyId else {
                cyclePlans.firstOrNull { it.accountId == accountId }?.currencyId ?: 0
            }
            val accRate = currencies[accCurrencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
            for (plan in cyclePlans) {
                if (plan.accountId != accountId) continue
                val planRate = currencies[plan.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
                for ((timeMs, deltaPlanCents) in CycleEngine.installmentCommitmentHistoryEvents(plan, allDetails, zoneId)) {
                    if (deltaPlanCents == 0L) continue
                    val deltaAcc = if (plan.currencyId == accCurrencyId || currencies.isEmpty()) {
                        deltaPlanCents
                    } else {
                        Money.convert(deltaPlanCents, planRate, accRate)
                    }
                    val ym = YearMonth.from(Instant.ofEpochMilli(timeMs).atZone(zoneId))
                    deltaByYm[ym] = (deltaByYm[ym] ?: 0L) + deltaAcc
                }
            }
        }
        // Walk backwards from current month
        val snapshots = LongArray(monthList.size)
        var running = currentBalanceCents
        for (i in monthList.lastIndex downTo 0) {
            snapshots[i] = running
            running -= (deltaByYm[monthList[i]] ?: 0L)
        }
        return monthList.mapIndexed { idx, ym -> "${ym.monthValue}月" to snapshots[idx] }
    }

    /**
     * Computes trailing [months]-month net-assets trend across all active net-asset accounts.
     */
    fun computeNetAssetsMonthlyTrend(
        accounts: List<AccountEntity>,
        currentNetAssetsCents: Long,
        allDetails: List<DetailEntity>,
        months: Int = 12,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<Pair<String, Long>> {
        val includedIds = accounts.filter { it.isDeleted == 0 && it.isRecordNetAssets != 0 }.mapTo(HashSet()) { it.id }
        val curYm = YearMonth.from(Instant.ofEpochMilli(nowMs).atZone(zoneId))
        val monthList = (months - 1 downTo 0).map { curYm.minusMonths(it.toLong()) }
        val deltaByYm = HashMap<YearMonth, Long>()
        for (d in allDetails) {
            if (d.isDeleted != 0 || d.isPre != 0) continue
            val ym = YearMonth.from(Instant.ofEpochMilli(d.timeMs).atZone(zoneId))
            var delta = 0L
            if (d.accountId in includedIds) {
                delta += when (d.detailType) {
                    1, 4 -> d.baseCurrencyAmountCents
                    0, 2, 3 -> -d.baseCurrencyAmountCents
                    else -> 0L
                }
            }
            if (d.detailType in 2..3 && d.account2Id in includedIds) {
                delta += d.baseCurrencyAmountCents
            }
            deltaByYm[ym] = (deltaByYm[ym] ?: 0L) + delta
        }
        val snapshots = LongArray(monthList.size)
        var running = currentNetAssetsCents
        for (i in monthList.lastIndex downTo 0) {
            snapshots[i] = running
            running -= (deltaByYm[monthList[i]] ?: 0L)
        }
        return monthList.mapIndexed { idx, ym -> "${ym.monthValue}月" to snapshots[idx] }
    }

    fun computeAssetsLiabilitiesMonthlyTrend(
        accounts: List<AccountEntity>,
        balances: Map<Long, Long>,
        currencies: Map<Int, CurrencyEntity>,
        baseCurrencyId: Int,
        allDetails: List<DetailEntity>,
        months: Int = 12,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Triple<List<Pair<String, Long>>, List<Pair<String, Long>>, List<Pair<String, Long>>> {
        val baseRate = currencies[baseCurrencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
        val curYm = YearMonth.from(Instant.ofEpochMilli(nowMs).atZone(zoneId))
        val monthList = (months - 1 downTo 0).map { curYm.minusMonths(it.toLong()) }
        val assetSums = LongArray(monthList.size)
        val liabilitySums = LongArray(monthList.size)
        val included = accounts.filter { it.isDeleted == 0 && it.isRecordNetAssets != 0 }
        for (a in included) {
            val accRate = currencies[a.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
            val deltaByYm = HashMap<YearMonth, Long>()
            for (d in allDetails) {
                if (d.isDeleted != 0 || d.isPre != 0) continue
                if (d.accountId != a.id && !(d.detailType in 2..3 && d.account2Id == a.id)) continue
                val ym = YearMonth.from(Instant.ofEpochMilli(d.timeMs).atZone(zoneId))
                var delta = 0L
                if (d.accountId == a.id) {
                    delta += when (d.detailType) {
                        1, 4 -> d.accountAmountCents
                        0, 2, 3 -> -d.accountAmountCents
                        else -> 0L
                    }
                }
                if (d.detailType in 2..3 && d.account2Id == a.id) {
                    delta += d.accountAmount2Cents
                }
                deltaByYm[ym] = (deltaByYm[ym] ?: 0L) + delta
            }
            var running = balances[a.id] ?: 0L
            for (i in monthList.lastIndex downTo 0) {
                val baseBal = Money.convert(running, accRate, baseRate)
                if (baseBal >= 0L || (a.type != 2 && a.type != 7)) {
                    assetSums[i] += baseBal
                } else {
                    liabilitySums[i] += -baseBal
                }
                running -= (deltaByYm[monthList[i]] ?: 0L)
            }
        }
        val labels = monthList.map { "${it.monthValue}月" }
        val assets = labels.mapIndexed { idx, label -> label to assetSums[idx] }
        val liabilities = labels.mapIndexed { idx, label -> label to liabilitySums[idx] }
        val net = labels.mapIndexed { idx, label -> label to (assetSums[idx] - liabilitySums[idx]) }
        return Triple(assets, liabilities, net)
    }

    fun currentYearCreditUsage(
        accountId: Long,
        allDetails: List<DetailEntity>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<Int, Long> {
        val year = LocalDate.ofInstant(Instant.ofEpochMilli(nowMs), zoneId).year
        var count = 0
        var sum = 0L
        for (d in allDetails) {
            if (d.isDeleted != 0 || d.isPre != 0 || d.detailType != 0 || d.accountId != accountId) continue
            val dYear = LocalDate.ofInstant(Instant.ofEpochMilli(d.timeMs), zoneId).year
            if (dYear == year) {
                count++
                sum += d.accountAmountCents
            }
        }
        return count to sum
    }
}
