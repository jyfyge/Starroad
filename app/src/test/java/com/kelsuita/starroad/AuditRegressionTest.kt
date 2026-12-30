package com.kelsuita.starroad

import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.repo.MasterDataRules
import com.kelsuita.starroad.domain.CreditRecommendationEngine
import com.kelsuita.starroad.sync.bill.ExternalBillImporter
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditRegressionTest {

    @Test
    fun csvKeepsMultilineQuotedCells() {
        val rows = ExternalBillImporter.parseCsvRows("a,\"line1\nline2\",c\nx,y,z\n")
        assertEquals(2, rows.size)
        assertEquals(listOf("a", "line1\nline2", "c"), rows[0])
        assertEquals(listOf("x", "y", "z"), rows[1])
    }

    private fun credit(billing: Int, offset: Int) = AccountEntity(
        id = 1, name = "卡", type = 2, billingDate = billing, repayDate = offset, repayDayType = 1,
    )

    @Test
    fun offsetRepaymentDuringGracePeriodIsNotSkipped() {
        // Billing on the 5th, due 20 days later (25th). On the 10th the due date is this month's 25th.
        val due = CreditRecommendationEngine.nextRepaymentDueDate(credit(5, 20), LocalDate.of(2026, 3, 10))
        assertEquals(LocalDate.of(2026, 3, 25), due)
    }

    @Test
    fun offsetRepaymentOnDueDayIsIncluded() {
        val due = CreditRecommendationEngine.nextRepaymentDueDate(credit(5, 20), LocalDate.of(2026, 3, 25))
        assertEquals(LocalDate.of(2026, 3, 25), due)
    }

    @Test
    fun offsetLargerThanOneMonthIsSupported() {
        // Billing on the 5th + 50 days = Apr 24 for the March bill. On Apr 1 that is the next due date.
        val due = CreditRecommendationEngine.nextRepaymentDueDate(credit(5, 50), LocalDate.of(2026, 4, 1))
        assertNotNull(due)
        assertEquals(LocalDate.of(2026, 4, 24), due)
    }

    @Test
    fun offsetOutOfRangeReturnsNull() {
        assertNull(CreditRecommendationEngine.nextRepaymentDueDate(credit(5, 200), LocalDate.of(2026, 4, 1)))
    }

    @Test
    fun lockedTransferCategoriesAreProtected() {
        assertTrue(MasterDataRules.isLockedCategory(0, 2, "账户互转"))
        assertTrue(MasterDataRules.isLockedCategory(0, 2, "信用还款"))
        assertFalse(MasterDataRules.isLockedCategory(0, 0, "账户互转"))
        assertFalse(MasterDataRules.isLockedCategory(0, 2, "其他"))
        assertTrue(MasterDataRules.isLockedCategory(1, 0, "任意"))
    }
}
