package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.PeriodSpan
import com.just_sri.suvidha.expenses.domain.TrendMode
import com.just_sri.suvidha.expenses.domain.buildTrendPeriods
import com.just_sri.suvidha.expenses.domain.isTrendAtCurrentPeriod
import com.just_sri.suvidha.expenses.domain.shiftTrendAnchor
import com.just_sri.suvidha.expenses.domain.trendPeriodSpan
import com.just_sri.suvidha.expenses.domain.trendPointLabel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpensePeriodsTest {
    private val today: LocalDate = LocalDate.of(2026, 10, 31)
    private val pickedDate: LocalDate = LocalDate.of(2025, 12, 1)

    @Test
    fun buildTrendPeriodsForDayEndsOnPickedDateAndIncludesPreviousDays() {
        val periods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Day, today, pickedDate)
        assertEquals(7, periods.size)
        assertEquals(LocalDate.of(2025, 11, 25), periods.first().start)
        assertEquals(LocalDate.of(2025, 12, 1), periods.last().endInclusive)
    }

    @Test
    fun buildTrendPeriodsForWeekEndsOnWeekOfPickedDateAndIncludesPreviousWeeks() {
        val periods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Week, today, pickedDate)
        assertEquals(4, periods.size)
        assertEquals(LocalDate.of(2025, 11, 10), periods.first().start)
        assertEquals(LocalDate.of(2025, 12, 7), periods.last().endInclusive)
    }

    @Test
    fun buildTrendPeriodsForMonthEndsOnMonthOfPickedDateAndIncludesPreviousMonths() {
        val periods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Month, today, pickedDate)
        assertEquals(6, periods.size)
        assertEquals(LocalDate.of(2025, 7, 1), periods.first().start)
        assertEquals(LocalDate.of(2025, 12, 31), periods.last().endInclusive)
    }

    @Test
    fun buildTrendPeriodsForYearEndsOnYearOfPickedDateAndIncludesFourEarlierYears() {
        val periods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Year, today, pickedDate)
        assertEquals(5, periods.size)
        assertEquals(LocalDate.of(2021, 1, 1), periods.first().start)
        assertEquals(LocalDate.of(2025, 12, 31), periods.last().endInclusive)
    }

    @Test
    fun aYearSpanCoversTheWholeCalendarYearIncludingLeapDays() {
        val actualSpan: PeriodSpan = trendPeriodSpan(TrendMode.Year, LocalDate.of(2028, 6, 15))
        assertEquals(PeriodSpan(LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 31)), actualSpan)
        assertTrue(LocalDate.of(2028, 2, 29) in actualSpan)
        assertEquals("2028", trendPointLabel(TrendMode.Year, actualSpan, 0))
    }

    @Test
    fun buildTrendPeriodsWithoutAnchorUsesToday() {
        val dayPeriods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Day, today, null)
        val weekPeriods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Week, today, null)
        val monthPeriods: List<PeriodSpan> = buildTrendPeriods(TrendMode.Month, today, null)
        assertEquals(today, dayPeriods.last().endInclusive)
        assertEquals(LocalDate.of(2026, 11, 1), weekPeriods.last().endInclusive)
        assertEquals(LocalDate.of(2026, 10, 31), monthPeriods.last().endInclusive)
    }

    @Test
    fun shiftTrendAnchorBackMovesWindowOneWeekEarlier() {
        val inputAnchor: LocalDate? = null
        val actualAnchor: LocalDate? = shiftTrendAnchor(TrendMode.Week, today, inputAnchor, 1)
        assertEquals(LocalDate.of(2026, 10, 19), actualAnchor)
    }

    @Test
    fun shiftTrendAnchorForwardToCurrentPeriodReturnsNull() {
        val inputAnchor: LocalDate = LocalDate.of(2026, 10, 19)
        val actualAnchor: LocalDate? = shiftTrendAnchor(TrendMode.Week, today, inputAnchor, -1)
        assertNull(actualAnchor)
    }

    @Test
    fun shiftTrendAnchorForwardStillBeforeCurrentPeriodKeepsAnchor() {
        val inputAnchor: LocalDate = LocalDate.of(2026, 10, 12)
        val actualAnchor: LocalDate? = shiftTrendAnchor(TrendMode.Week, today, inputAnchor, -1)
        assertEquals(LocalDate.of(2026, 10, 19), actualAnchor)
    }

    @Test
    fun isTrendAtCurrentPeriodDetectsNewerPeriodsAvailable() {
        val inputOlderAnchor: LocalDate = LocalDate.of(2026, 9, 15)
        assertTrue(isTrendAtCurrentPeriod(TrendMode.Month, today, null))
        assertFalse(isTrendAtCurrentPeriod(TrendMode.Month, today, inputOlderAnchor))
    }
}

