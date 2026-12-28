package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.DetailEntity

/**
 * Xiaoxing-compatible recalculation of detail account amounts when an existing account changes its
 * currency (`AccountEditViewModel` -> `account/i.java` using `setting/currency/c.g`).
 */
object AccountCurrencyRules {
    fun convertAccountAmountToCurrency(
        detail: DetailEntity,
        newCurrencyId: Int,
        currencyRates: Map<Int, Double>,
    ): Long {
        if (detail.currencyId == newCurrencyId) {
            return detail.currencyAmountCents
        }
        if (detail.baseCurrencyId == newCurrencyId) {
            return detail.baseCurrencyAmountCents
        }
        val sourceRate = currencyRates[detail.currencyId]?.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        val targetRate = currencyRates[newCurrencyId]?.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        val sourceAmount = detail.currencyAmountCents.takeIf { it != 0L } ?: detail.amountCents
        return Money.convert(sourceAmount, sourceRate, targetRate)
    }
}
