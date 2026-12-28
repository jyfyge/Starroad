package com.kelsuita.starroad

import com.kelsuita.starroad.data.db.CyclePlanEntity
import com.kelsuita.starroad.domain.CycleEngine
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleEngineExtraTest {
    private val utc = ZoneId.of("UTC")
    private fun ms(y: Int, m: Int, d: Int): Long =
        LocalDate.of(y, m, d).atStartOfDay(utc).toInstant().toEpochMilli()

    private fun installmentPlan(
        json: String? = null,
        executed: Int = 0,
        endMode: Int = CycleEngine.END_BY_COUNT,
        nextRun: Long = ms(2026, 2, 15),
    ) = CyclePlanEntity(
        id = 1,
        bookId = 1,
        cycleType = CycleEngine.CYCLE_CONSUME_INSTALLMENT,
        name = "Installment",
        detailType = 0,
        amountCents = 10_000L,
        handlingFeeCents = 300L,
        totalCount = 3,
        executedCount = executed,
        startTimeMs = ms(2026, 1, 15),
        nextRunTimeMs = nextRun,
        endMode = endMode,
        frequencyType = CycleEngine.FREQ_MONTHLY,
        customScheduleJson = json,
    )

    @Test
    fun partialCustomScheduleOverrideKeepsComputedOtherField() {
        val principalOnly = CycleEngine.installmentSchedule(
            installmentPlan(json = """[{"index":1,"principalCents":4000}]"""),
            utc,
        )
        assertEquals(4000L, principalOnly[1].principalCents)
        assertEquals(100L, principalOnly[1].feeCents)

        val feeOnly = CycleEngine.installmentSchedule(
            installmentPlan(json = """[{"index":2,"feeCents":500}]"""),
            utc,
        )
        assertEquals(3333L, feeOnly[2].principalCents)
        assertEquals(500L, feeOnly[2].feeCents)
    }

    @Test
    fun overdueImmediateExecutionDoesNotImmediatelyTriggerCatchUpAgain() {
        val plan = CyclePlanEntity(
            id = 2,
            bookId = 1,
            cycleType = CycleEngine.CYCLE_NORMAL,
            name = "Rent",
            detailType = 0,
            amountCents = 100_000L,
            startTimeMs = ms(2026, 1, 15),
            nextRunTimeMs = ms(2026, 1, 15),
            frequencyType = CycleEngine.FREQ_MONTHLY,
            endMode = CycleEngine.END_NEVER,
        )
        val now = ms(2026, 3, 1)
        val (_, updated) = CycleEngine.planSingleImmediateExecution(plan, now, utc)!!
        assertTrue(updated.nextRunTimeMs > now)
        assertFalse(CycleEngine.isDue(updated, now))
        val (execs, _) = CycleEngine.collectDueExecutions(updated, now, zoneId = utc)
        assertTrue(execs.isEmpty())
    }

    @Test
    fun completedInstallmentWithEndNeverIsFinishedAndStopsCatchUp() {
        val plan = installmentPlan(
            executed = 3,
            endMode = CycleEngine.END_NEVER,
            nextRun = ms(2026, 1, 15),
        )
        assertTrue(CycleEngine.isFinished(plan))
        val (execs, after) = CycleEngine.collectDueExecutions(plan, ms(2026, 6, 1), zoneId = utc)
        assertTrue(execs.isEmpty())
        assertEquals(3, after.executedCount)
        assertEquals(plan.nextRunTimeMs, after.nextRunTimeMs)
    }
}
