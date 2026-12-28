package com.kelsuita.starroad

import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.domain.AccountCurrencyRules
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountCurrencyRulesTest {
    private fun detail(
        currencyId: Int,
        baseCurrencyId: Int,
        currencyAmountCents: Long,
        baseCurrencyAmountCents: Long,
        amountCents: Long = baseCurrencyAmountCents,
    ) = DetailEntity(
        bookId = 1L,
        timeMs = 0L,
        detailType = 0,
        amountCents = amountCents,
        currencyId = currencyId,
        baseCurrencyId = baseCurrencyId,
        currencyAmountCents = currencyAmountCents,
        baseCurrencyAmountCents = baseCurrencyAmountCents,
    )

    @Test
    fun usesTransactionCurrencyWhenItMatchesNewAccountCurrency() {
        val d = detail(currencyId = 1, baseCurrencyId = 0, currencyAmountCents = 10_00, baseCurrencyAmountCents = 70_00)
        assertEquals(10_00L, AccountCurrencyRules.convertAccountAmountToCurrency(d, 1, mapOf(0 to 1.0, 1 to 7.0)))
    }

    @Test
    fun usesBookBaseAmountWhenBaseCurrencyMatchesNewAccountCurrency() {
        val d = detail(currencyId = 2, baseCurrencyId = 0, currencyAmountCents = 100_00, baseCurrencyAmountCents = 720_00)
        assertEquals(720_00L, AccountCurrencyRules.convertAccountAmountToCurrency(d, 0, mapOf(0 to 1.0, 2 to 7.2)))
    }

    @Test
    fun convertsViaRatesOtherwise() {
        val d = detail(currencyId = 1, baseCurrencyId = 0, currencyAmountCents = 10_00, baseCurrencyAmountCents = 70_00)
        // 10 USD -> EUR (rate USD=7, EUR=8) => 8.75 EUR
        assertEquals(875L, AccountCurrencyRules.convertAccountAmountToCurrency(d, 2, mapOf(0 to 1.0, 1 to 7.0, 2 to 8.0)))
    }
}
