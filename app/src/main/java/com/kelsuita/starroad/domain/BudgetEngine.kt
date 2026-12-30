package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.BudgetItemEntity
import com.kelsuita.starroad.data.db.BudgetItemFilterEntity
import com.kelsuita.starroad.data.db.DetailEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class BudgetFilterSpec(
    val smallCategoryIds: Set<Long> = emptySet(),
    val accountIds: Set<Long> = emptySet(),
    val memberIds: Set<Long> = emptySet(),
    val shopIds: Set<Long> = emptySet(),
    val tagIds: Set<Long> = emptySet(),
) {
    val isEmpty: Boolean
        get() = smallCategoryIds.isEmpty() &&
            accountIds.isEmpty() &&
            memberIds.isEmpty() &&
            shopIds.isEmpty() &&
            tagIds.isEmpty()

    fun toEntities(budgetItemId: Long): List<BudgetItemFilterEntity> = buildList {
        smallCategoryIds.forEach { add(BudgetItemFilterEntity(budgetItemId = budgetItemId, kind = BudgetEngine.KIND_SMALL_CATEGORY, refId = it)) }
        accountIds.forEach { add(BudgetItemFilterEntity(budgetItemId = budgetItemId, kind = BudgetEngine.KIND_ACCOUNT, refId = it)) }
        memberIds.forEach { add(BudgetItemFilterEntity(budgetItemId = budgetItemId, kind = BudgetEngine.KIND_MEMBER, refId = it)) }
        shopIds.forEach { add(BudgetItemFilterEntity(budgetItemId = budgetItemId, kind = BudgetEngine.KIND_SHOP, refId = it)) }
        tagIds.forEach { add(BudgetItemFilterEntity(budgetItemId = budgetItemId, kind = BudgetEngine.KIND_TAG, refId = it)) }
    }

    companion object {
        fun fromEntities(list: List<BudgetItemFilterEntity>): BudgetFilterSpec {
            if (list.isEmpty()) return BudgetFilterSpec()
            val smalls = HashSet<Long>()
            val accounts = HashSet<Long>()
            val members = HashSet<Long>()
            val shops = HashSet<Long>()
            val tags = HashSet<Long>()
            for (f in list) {
                when (f.kind) {
                    BudgetEngine.KIND_SMALL_CATEGORY -> smalls += f.refId
                    BudgetEngine.KIND_ACCOUNT -> accounts += f.refId
                    BudgetEngine.KIND_MEMBER -> members += f.refId
                    BudgetEngine.KIND_SHOP -> shops += f.refId
                    BudgetEngine.KIND_TAG -> tags += f.refId
                }
            }
            return BudgetFilterSpec(
                smallCategoryIds = smalls,
                accountIds = accounts,
                memberIds = members,
                shopIds = shops,
                tagIds = tags,
            )
        }
    }
}

data class BudgetProgress(
    val item: BudgetItemEntity,
    val filters: BudgetFilterSpec,
    val range: PeriodRange,
    val availableCents: Long,
    val usedCents: Long,
    val remainingCents: Long,
    val todayUsedCents: Long,
    val remainingDays: Int,
    val dailyAvailableCents: Long,
    val progress: Float,
    val isOverspent: Boolean,
    val isActiveToday: Boolean = true,
    /** Linear time progress through the current period, used as the ideal-progress marker on the budget bar. */
    val timeProgress: Float = 0f,
)

/**
 * Pure budget evaluation, carry-over, and transfer engine matching Xiaoxing §7.1–7.6:
 * - Used amount intentionally INCLUDES `isNotInclude == 1` and EXCLUDES `isReimbursement == 1`,
 *   `bx != 0`, `isPre != 0`, and `isDeleted != 0`.
 * - Non-repeat budgets always include `transferAmountCents`; repeat budgets only include it
 *   while `nowMs <= transferValidTimeMs`.
 * - Carry-over is NOT clamped to zero (overspending rolls over as a negative balance).
 */
object BudgetEngine {
    const val TYPE_MONTH = 0
    const val TYPE_YEAR = 1
    const val TYPE_WEEK = 2
    const val TYPE_DAY = 3

    const val DAY_FILTER_ALL = 0
    const val DAY_FILTER_WORKDAY = 1
    const val DAY_FILTER_HOLIDAY = 2

    const val DETAIL_EXPENSE = 0
    const val DETAIL_INCOME = 1
    const val DETAIL_BALANCE = 2

    const val KIND_SMALL_CATEGORY = "small_category"
    const val KIND_ACCOUNT = "account"
    const val KIND_MEMBER = "member"
    const val KIND_SHOP = "shop"
    const val KIND_TAG = "tag"

    fun basePeriodOf(type: Int): Int = (type % 10).let { if (it in 0..3) it else TYPE_MONTH }

    fun dayFilterOf(type: Int): Int = (type / 10).let { if (it in 0..2) it else DAY_FILTER_ALL }

    fun encodePeriodType(basePeriod: Int, dayFilter: Int): Int {
        val base = if (basePeriod in 0..3) basePeriod else TYPE_MONTH
        val filter = if (dayFilter in 0..2) dayFilter else DAY_FILTER_ALL
        return if (filter == DAY_FILTER_ALL) base else filter * 10 + base
    }

    fun matchesDayFilter(date: LocalDate, type: Int): Boolean = when (dayFilterOf(type)) {
        DAY_FILTER_WORKDAY -> CycleEngine.isChinaLegalWorkday(date)
        DAY_FILTER_HOLIDAY -> !CycleEngine.isChinaLegalWorkday(date)
        else -> true
    }

    fun currentRange(
        item: BudgetItemEntity,
        nowMs: Long,
        monthStart: Int = 1,
        weekStart: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PeriodRange {
        if (item.isRepeat == 0) {
            return PeriodRange(item.startDateMs, maxOf(item.endDateMs, item.startDateMs + 1L))
        }
        return when (basePeriodOf(item.type)) {
            TYPE_YEAR -> DatePeriods.yearRange(nowMs, monthStart, zoneId)
            TYPE_WEEK -> DatePeriods.weekRange(nowMs, weekStart, zoneId)
            TYPE_DAY -> DatePeriods.dayRange(nowMs, zoneId)
            else -> DatePeriods.monthRange(nowMs, monthStart, zoneId)
        }
    }

    fun previousRangeBefore(
        item: BudgetItemEntity,
        boundaryStartMs: Long,
        monthStart: Int = 1,
        weekStart: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PeriodRange = currentRange(item, boundaryStartMs - 1L, monthStart, weekStart, zoneId)

    fun availableCents(item: BudgetItemEntity, nowMs: Long): Long {
        val activeTransfer = if (item.isRepeat == 0 || nowMs <= item.transferValidTimeMs) {
            item.transferAmountCents
        } else {
            0L
        }
        return item.amountCents + item.carryOverAmountCents + activeTransfer
    }

    fun usedCents(
        item: BudgetItemEntity,
        filters: BudgetFilterSpec,
        details: List<DetailEntity>,
        range: PeriodRange,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val filterDays = item.isRepeat != 0 && dayFilterOf(item.type) != DAY_FILTER_ALL
        var income = 0L
        var expense = 0L
        for (d in details) {
            if (d.isDeleted != 0 || d.isPre != 0 || d.bx != 0 || d.isReimbursement != 0) continue
            if (d.bookId != item.bookId) continue
            if (!range.contains(d.timeMs)) continue
            if (filterDays && !matchesDayFilter(DatePeriods.localDateOf(d.timeMs, zoneId), item.type)) continue
            if (d.detailType != 0 && d.detailType != 1) continue
            if (!matchesFilters(d, filters)) continue
            val net = d.amountCents - d.refundAmountCents
            if (d.detailType == 0) expense += net else income += net
        }
        return when (item.detailType) {
            DETAIL_INCOME -> income
            DETAIL_BALANCE -> income - expense
            else -> expense
        }
    }

    private fun matchesFilters(d: DetailEntity, filters: BudgetFilterSpec): Boolean {
        if (filters.smallCategoryIds.isNotEmpty() && d.smallTypeId !in filters.smallCategoryIds) return false
        if (filters.accountIds.isNotEmpty() && d.accountId !in filters.accountIds) return false
        if (filters.shopIds.isNotEmpty() && d.shopId !in filters.shopIds) return false
        if (filters.tagIds.isNotEmpty()) {
            val ids = TagCodec.detailTagIds(d)
            val matchNoTag = 0L in filters.tagIds && !TagCodec.detailHasAnyTag(d)
            if (!matchNoTag && ids.none { it in filters.tagIds }) return false
        }
        if (filters.memberIds.isNotEmpty()) {
            val detailMemberIds = MemberSplitCodec.memberIds(d.memberAmount)
            val matchNoMember = 0L in filters.memberIds && detailMemberIds.isEmpty()
            if (!matchNoMember && detailMemberIds.none { it in filters.memberIds }) return false
        }
        return true
    }

    fun evaluate(
        item: BudgetItemEntity,
        filters: BudgetFilterSpec,
        details: List<DetailEntity>,
        nowMs: Long = System.currentTimeMillis(),
        monthStart: Int = 1,
        weekStart: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetProgress {
        val range = currentRange(item, nowMs, monthStart, weekStart, zoneId)
        val available = availableCents(item, nowMs)
        val used = usedCents(item, filters, details, range, zoneId)
        val remaining = available - used
        val today = DatePeriods.localDateOf(nowMs, zoneId)
        val inRange = nowMs >= range.startMs && nowMs < range.endMs
        val filterDays = item.isRepeat != 0 && dayFilterOf(item.type) != DAY_FILTER_ALL
        val activeToday = inRange && (!filterDays || matchesDayFilter(today, item.type))
        val todayUsed = if (activeToday) usedCents(item, filters, details, DatePeriods.dayRange(nowMs, zoneId), zoneId) else 0L
        val endDate = Instant.ofEpochMilli(range.endMs).atZone(zoneId).toLocalDate()
        val remainingDays = if (filterDays) {
            var count = 0
            var cur = today
            while (cur.isBefore(endDate)) {
                if (matchesDayFilter(cur, item.type)) count++
                cur = cur.plusDays(1)
            }
            count
        } else {
            ChronoUnit.DAYS.between(today, endDate).toInt().coerceAtLeast(1)
        }
        val dailyAvailable = if (remaining > 0L && remainingDays > 0) remaining / remainingDays else 0L
        val progress = when {
            available > 0L -> (used.toFloat() / available.toFloat()).coerceIn(0f, 1.5f)
            used > 0L -> 1f
            else -> 0f
        }
        val isOverspent = item.detailType == DETAIL_EXPENSE && remaining < 0L
        val spanMs = (range.endMs - range.startMs).toFloat().coerceAtLeast(1f)
        val timeProgress = if (filterDays) {
            val startDate = Instant.ofEpochMilli(range.startMs).atZone(zoneId).toLocalDate()
            var total = 0
            var elapsed = 0f
            var cur = startDate
            while (cur.isBefore(endDate)) {
                if (matchesDayFilter(cur, item.type)) {
                    total++
                    if (cur.isBefore(today)) {
                        elapsed += 1f
                    } else if (cur == today) {
                        val dayStart = cur.atStartOfDay(zoneId).toInstant().toEpochMilli()
                        val dayEnd = cur.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                        elapsed += ((nowMs - dayStart).toFloat() / (dayEnd - dayStart).toFloat()).coerceIn(0f, 1f)
                    }
                }
                cur = cur.plusDays(1)
            }
            if (total > 0) (elapsed / total.toFloat()).coerceIn(0f, 1f) else 0f
        } else {
            ((nowMs - range.startMs).toFloat() / spanMs).coerceIn(0f, 1f)
        }
        return BudgetProgress(
            item = item,
            filters = filters,
            range = range,
            availableCents = available,
            usedCents = used,
            remainingCents = remaining,
            todayUsedCents = todayUsed,
            remainingDays = remainingDays,
            dailyAvailableCents = dailyAvailable,
            progress = progress,
            isOverspent = isOverspent,
            isActiveToday = activeToday,
            timeProgress = timeProgress,
        )
    }

    fun settleCarryOver(
        item: BudgetItemEntity,
        filters: BudgetFilterSpec,
        details: List<DetailEntity>,
        nowMs: Long,
        monthStart: Int = 1,
        weekStart: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxPeriods: Int = 120,
    ): BudgetItemEntity {
        var cursor = item
        var steps = 0
        while (cursor.isRepeat != 0 &&
            cursor.isCarryOver != 0 &&
            cursor.nextCarryOverTimeMs in 1..nowMs &&
            steps < maxPeriods
        ) {
            val boundary = cursor.nextCarryOverTimeMs
            val prevRange = previousRangeBefore(cursor, boundary, monthStart, weekStart, zoneId)
            val prevDayExcluded = basePeriodOf(cursor.type) == TYPE_DAY &&
                dayFilterOf(cursor.type) != DAY_FILTER_ALL &&
                !matchesDayFilter(DatePeriods.localDateOf(prevRange.startMs, zoneId), cursor.type)
            val nextCarry = if (prevDayExcluded) {
                cursor.carryOverAmountCents
            } else {
                val prevUsed = usedCents(cursor, filters, details, prevRange, zoneId)
                val prevTransfer = if (cursor.transferValidTimeMs > 0L && prevRange.contains(cursor.transferValidTimeMs)) {
                    cursor.transferAmountCents
                } else {
                    0L
                }
                cursor.carryOverAmountCents + cursor.amountCents + prevTransfer - prevUsed
            }
            val nextBoundary = currentRange(cursor, boundary, monthStart, weekStart, zoneId).endMs
            cursor = cursor.copy(
                carryOverAmountCents = nextCarry,
                nextCarryOverTimeMs = if (nextBoundary > boundary) nextBoundary else boundary + 86_400_000L,
            )
            steps++
        }
        return cursor
    }

    fun planTransfer(
        from: BudgetItemEntity,
        to: BudgetItemEntity,
        amountCents: Long,
        nowMs: Long,
        monthStart: Int = 1,
        weekStart: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<BudgetItemEntity, BudgetItemEntity>? {
        if (from.id == to.id || from.detailType != to.detailType || amountCents <= 0L) return null

        val fromBase = if (from.isRepeat != 0 && nowMs > from.transferValidTimeMs) 0L else from.transferAmountCents
        val toBase = if (to.isRepeat != 0 && nowMs > to.transferValidTimeMs) 0L else to.transferAmountCents

        val fromValid = if (from.isRepeat != 0) {
            currentRange(from, nowMs, monthStart, weekStart, zoneId).endMs - 1L
        } else {
            from.transferValidTimeMs
        }
        val toValid = if (to.isRepeat != 0) {
            currentRange(to, nowMs, monthStart, weekStart, zoneId).endMs - 1L
        } else {
            to.transferValidTimeMs
        }

        return from.copy(
            transferAmountCents = fromBase - amountCents,
            transferValidTimeMs = fromValid,
        ) to to.copy(
            transferAmountCents = toBase + amountCents,
            transferValidTimeMs = toValid,
        )
    }
}
