package com.example

import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class ExpiryEvaluatorTest {

    private val baseTodayUtc = 1_795_824_000_000L // Exact UTC midnight

    private fun daysFromBase(days: Long): Long =
        baseTodayUtc + TimeUnit.DAYS.toMillis(days)

    @Test
    fun moreThanTwoWeeksRemaining_isSafe() {
        val status15 = ExpiryEvaluator.evaluate(daysFromBase(15), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.SAFE, status15.level)
        assertEquals(15L, status15.daysRemaining)
    }

    @Test
    fun exactlyTwoWeeksToEightDays_isTwoWeekWarning() {
        val status14 = ExpiryEvaluator.evaluate(daysFromBase(14), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.WARNING_2_WEEKS, status14.level)
        assertEquals(14L, status14.daysRemaining)

        val status8 = ExpiryEvaluator.evaluate(daysFromBase(8), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.WARNING_2_WEEKS, status8.level)
        assertEquals(8L, status8.daysRemaining)
    }

    @Test
    fun oneWeekOrLess_isFinalWarning() {
        val status7 = ExpiryEvaluator.evaluate(daysFromBase(7), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.FINAL_WARNING_1_WEEK, status7.level)
        assertEquals(7L, status7.daysRemaining)

        val status1 = ExpiryEvaluator.evaluate(daysFromBase(1), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.FINAL_WARNING_1_WEEK, status1.level)
        assertEquals(1L, status1.daysRemaining)
    }

    @Test
    fun zeroOrNegativeDays_isExpired() {
        val status0 = ExpiryEvaluator.evaluate(daysFromBase(0), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.EXPIRED, status0.level)

        val statusPast = ExpiryEvaluator.evaluate(daysFromBase(-3), baseTodayUtc)
        assertEquals(ExpiryAlertLevel.EXPIRED, statusPast.level)
    }
}
