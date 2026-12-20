package com.bobby.cadence

import com.bobby.cadence.data.EndType
import com.bobby.cadence.data.Recurrence
import com.bobby.cadence.data.RepeatUnit
import com.bobby.cadence.data.describe
import com.bobby.cadence.data.describeShort
import com.bobby.cadence.ui.FuzzySearch
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzySearchTest {
    @Test fun exactSubstringStillMatches() = assertTrue(FuzzySearch.matches("grocer", "Buy groceries"))
    @Test fun oneTypoMatches() = assertTrue(FuzzySearch.matches("grocries", "Buy groceries"))
    @Test fun swappedLettersMatch() = assertTrue(FuzzySearch.matches("gorceries", "Buy groceries"))
    @Test fun unrelatedDoesNotMatch() = assertFalse(FuzzySearch.matches("dentist", "Buy groceries"))
    @Test fun shortWordsMustBeExact() = assertFalse(FuzzySearch.matches("cat", "car wash"))
    @Test fun everyWordMustMatch() {
        assertTrue(FuzzySearch.matches("buy grocries", "Buy groceries"))
        assertFalse(FuzzySearch.matches("buy dentist", "Buy groceries"))
    }
    @Test fun emptyQueryMatches() = assertTrue(FuzzySearch.matches("  ", "anything"))
    @Test fun distanceBounded() {
        assertTrue(FuzzySearch.closeTo("kitten", "kitten", 0))
        assertFalse(FuzzySearch.closeTo("kitten", "sitting", 1))
    }
    @Test fun shortDescribeDropsEndDate() {
        val r = Recurrence(unit = RepeatUnit.DAY, interval = 1, endType = EndType.ON_DATE, endDate = LocalDate.of(2026, 12, 27))
        assertEquals("Every day", r.describeShort())
        assertTrue(r.describe().contains("until"))
    }
    @Test fun shortDescribeKeepsWeekdays() {
        val r = Recurrence(unit = RepeatUnit.WEEK, weekDays = setOf(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.THURSDAY), endType = EndType.AFTER_COUNT, endCount = 5)
        assertEquals(r.describe().substringBefore(", 5 times"), r.describeShort())
    }
}
