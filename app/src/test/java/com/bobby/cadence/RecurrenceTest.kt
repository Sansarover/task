package com.bobby.cadence

import com.bobby.cadence.data.EndType
import com.bobby.cadence.data.MonthMode
import com.bobby.cadence.data.Recurrence
import com.bobby.cadence.data.RecurrenceCalc
import com.bobby.cadence.data.RepeatBasis
import com.bobby.cadence.data.RepeatUnit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Pins down how repeats move today, so later fixes to completion and recurrence cannot change them by accident. */
class RecurrenceTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun step(base: LocalDate, r: Recurrence) = RecurrenceCalc.step(base, r)

    @Test fun everyNDays() {
        assertEquals(d(2026, 12, 20), step(d(2026, 12, 17), Recurrence(unit = RepeatUnit.DAY, interval = 3)))
    }

    @Test fun everyWeekKeepsTheWeekday() {
        assertEquals(d(2026, 12, 24), step(d(2026, 12, 17), Recurrence(unit = RepeatUnit.WEEK)))
    }

    @Test fun mondayWednesdayFridayCycle() {
        val r = Recurrence(unit = RepeatUnit.WEEK, weekDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))
        assertEquals(d(2026, 12, 18), step(d(2026, 12, 16), r)) // Wed -> Fri
        assertEquals(d(2026, 12, 21), step(d(2026, 12, 18), r)) // Fri -> Mon
    }

    @Test fun everyOtherMondaySkipsTheOffWeek() {
        val r = Recurrence(unit = RepeatUnit.WEEK, interval = 2, weekDays = setOf(DayOfWeek.MONDAY))
        assertEquals(d(2026, 12, 28), step(d(2026, 12, 14), r))
    }

    @Test fun monthlyOnThe31stUsesTheLastDayOfShortMonthsAndComesBack() {
        val r = Recurrence(unit = RepeatUnit.MONTH, monthMode = MonthMode.DAY_OF_MONTH, dayOfMonth = 31)
        assertEquals(d(2026, 2, 28), step(d(2026, 1, 31), r))
        assertEquals(d(2026, 3, 31), step(d(2026, 2, 28), r))
    }

    @Test fun lastDayOfMonth() {
        val r = Recurrence(unit = RepeatUnit.MONTH, monthMode = MonthMode.LAST_DAY)
        assertEquals(d(2026, 3, 31), step(d(2026, 2, 28), r))
        assertEquals(d(2027, 2, 28), step(d(2027, 1, 31), r))
        assertEquals(d(2028, 2, 29), step(d(2028, 1, 31), r)) // leap year
    }

    @Test fun secondTuesdayOfTheMonth() {
        val r = Recurrence(unit = RepeatUnit.MONTH, monthMode = MonthMode.NTH_WEEKDAY, nth = 2, nthWeekday = DayOfWeek.TUESDAY)
        assertEquals(d(2027, 1, 12), step(d(2026, 12, 1), r))
    }

    @Test fun lastFridayOfTheMonth() {
        val r = Recurrence(unit = RepeatUnit.MONTH, monthMode = MonthMode.NTH_WEEKDAY, nth = 5, nthWeekday = DayOfWeek.FRIDAY)
        assertEquals(d(2027, 1, 29), step(d(2026, 12, 17), r))
    }

    @Test fun nthWeekdayHelper() {
        assertEquals(d(2027, 1, 12), RecurrenceCalc.nthWeekdayOf(YearMonth.of(2027, 1), DayOfWeek.TUESDAY, 2))
        assertEquals(d(2027, 1, 29), RecurrenceCalc.nthWeekdayOf(YearMonth.of(2027, 1), DayOfWeek.FRIDAY, 5))
    }

    @Test fun stopsAfterTheLastCount() {
        val r = Recurrence(unit = RepeatUnit.DAY, endType = EndType.AFTER_COUNT, endCount = 3)
        val due = d(2026, 12, 17)
        assertNotNull(RecurrenceCalc.next(due, due, due, r, count = 2))
        assertNull(RecurrenceCalc.next(due, due, due, r, count = 3))
    }

    @Test fun stopsAfterTheEndDate() {
        val r = Recurrence(unit = RepeatUnit.DAY, endType = EndType.ON_DATE, endDate = d(2026, 12, 20))
        assertEquals(d(2026, 12, 20), RecurrenceCalc.next(d(2026, 12, 19), d(2026, 12, 19), d(2026, 12, 19), r, 1))
        assertNull(RecurrenceCalc.next(d(2026, 12, 20), d(2026, 12, 20), d(2026, 12, 20), r, 1))
    }

    @Test fun lateCompletionSkipsMissedDaysButNeverLandsInThePast() {
        val r = Recurrence(unit = RepeatUnit.DAY)
        val today = d(2026, 12, 17)
        assertEquals(today, RecurrenceCalc.next(d(2026, 12, 10), today, today, r, 1))
    }

    @Test fun afterCompletionCountsFromTheDayItWasDone() {
        val r = Recurrence(unit = RepeatUnit.WEEK, basis = RepeatBasis.FROM_COMPLETION)
        val done = d(2026, 12, 17)
        assertEquals(d(2026, 12, 24), RecurrenceCalc.next(d(2026, 12, 1), done, done, r, 1))
    }

    @Test fun aLeapDaySeriesReturnsToTheTwentyNinth() {
        val r = Recurrence(unit = RepeatUnit.YEAR, dayOfMonth = 29)
        assertEquals(d(2027, 2, 28), step(d(2026, 2, 28), r.copy(dayOfMonth = 28)))
        assertEquals(d(2028, 2, 29), step(d(2027, 2, 28), r))
        assertEquals(d(2029, 2, 28), step(d(2028, 2, 29), r))
    }

    @Test fun calendarProjectionListsFutureDatesInsideTheWindow() {
        val r = Recurrence(unit = RepeatUnit.DAY)
        val out = RecurrenceCalc.project(d(2026, 12, 17), r, 1, d(2026, 12, 18), d(2026, 12, 20))
        assertEquals(listOf(d(2026, 12, 18), d(2026, 12, 19), d(2026, 12, 20)), out)
    }
}
