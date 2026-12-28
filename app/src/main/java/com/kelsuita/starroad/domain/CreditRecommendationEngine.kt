package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.AccountEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Recommends which credit account to pay with today based on the longest interest-free period.
 *
 * Spending today lands in the bill whose billing date is the first billing day on or after today.
 * The due date comes from the account's repayment rule:
 * - `repayDayType == 0`: fixed repayment day of the month (first occurrence after that billing date).
 * - `repayDayType == 1`: `repayDate` days after the billing date.
 * Interest-free days = days from today until the due date; the larger, the better.
 */
object CreditRecommendationEngine {
    data class Recommendation(
        val account: AccountEntity,
        val interestFreeDays: Int,
    )

    fun recommend(accounts: List<AccountEntity>, today: LocalDate = LocalDate.now()): Recommendation? {
        val creditAccounts = accounts.filter { it.isDeleted == 0 && it.type == 2 }
        var best: Recommendation? = null
        for (acc in creditAccounts) {
            val days = interestFreeDays(acc, today) ?: continue
            val current = best
            if (current == null || days > current.interestFreeDays) {
                best = Recommendation(acc, days)
            }
        }
        return best
    }

    fun interestFreeDays(account: AccountEntity, today: LocalDate): Int? {
        if (account.type != 2 || account.isDeleted != 0) return null
        val billingDay = account.billingDate
        if (billingDay !in 1..31) return null

        val todayMonth = YearMonth.from(today)
        val billingThisMonth = dateInMonth(todayMonth, billingDay)
        val billingDate = if (today.isAfter(billingThisMonth)) {
            dateInMonth(todayMonth.plusMonths(1), billingDay)
        } else {
            billingThisMonth
        }

        val dueDate: LocalDate = if (account.repayDayType == 1) {
            val offsetDays = account.repayDate
            if (offsetDays !in 1..120) return null
            billingDate.plusDays(offsetDays.toLong())
        } else {
            val repayDay = account.repayDate
            if (repayDay !in 1..31) return null
            val billingMonth = YearMonth.from(billingDate)
            val thisCycle = dateInMonth(billingMonth, repayDay)
            if (thisCycle.isAfter(billingDate)) thisCycle else dateInMonth(billingMonth.plusMonths(1), repayDay)
        }

        if (dueDate.isBefore(today)) return null
        return ChronoUnit.DAYS.between(today, dueDate).toInt()
    }

    /** Next repayment due date on or after [today] for a credit account (used by repayment reminders). */
    fun nextRepaymentDueDate(account: AccountEntity, today: LocalDate): LocalDate? {
        if (account.type != 2 || account.isDeleted != 0) return null
        if (account.repayDayType == 1) {
            val billingDay = account.billingDate
            if (billingDay !in 1..31) return null
            val offsetDays = account.repayDate
            if (offsetDays !in 1..120) return null
            val todayMonth = YearMonth.from(today)
            val billingThisMonth = dateInMonth(todayMonth, billingDay)
            val billingDate = if (today.isAfter(billingThisMonth)) {
                dateInMonth(todayMonth.plusMonths(1), billingDay)
            } else {
                billingThisMonth
            }
            return billingDate.plusDays(offsetDays.toLong())
        }
        val repayDay = account.repayDate
        if (repayDay !in 1..31) return null
        val thisMonth = dateInMonth(YearMonth.from(today), repayDay)
        return if (thisMonth.isBefore(today)) {
            dateInMonth(YearMonth.from(today).plusMonths(1), repayDay)
        } else {
            thisMonth
        }
    }

    private fun dateInMonth(month: YearMonth, day: Int): LocalDate =
        month.atDay(day.coerceIn(1, month.lengthOfMonth()))
}