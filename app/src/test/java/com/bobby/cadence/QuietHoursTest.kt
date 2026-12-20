package com.bobby.cadence

import com.bobby.cadence.alarm.QuietHours
import com.bobby.cadence.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class QuietHoursTest {
    private val night = AppSettings(quietHours = true, quietStartMin = 22 * 60, quietEndMin = 7 * 60)

    @Test fun aWindowAcrossMidnight() {
        assertEquals(true, QuietHours.isQuiet(22 * 60, 7 * 60, 23 * 60 + 30))
        assertEquals(true, QuietHours.isQuiet(22 * 60, 7 * 60, 2 * 60))
        assertEquals(false, QuietHours.isQuiet(22 * 60, 7 * 60, 7 * 60))
        assertEquals(false, QuietHours.isQuiet(22 * 60, 7 * 60, 12 * 60))
        assertEquals(true, QuietHours.isQuiet(22 * 60, 7 * 60, 22 * 60))
    }

    @Test fun aWindowInsideOneDay() {
        assertEquals(true, QuietHours.isQuiet(13 * 60, 15 * 60, 14 * 60))
        assertEquals(false, QuietHours.isQuiet(13 * 60, 15 * 60, 15 * 60))
    }

    @Test fun anEmptyWindowIsNeverQuiet() {
        assertEquals(false, QuietHours.isQuiet(8 * 60, 8 * 60, 8 * 60))
    }

    @Test fun offMeansOff() {
        assertEquals(false, QuietHours.applies(night.copy(quietHours = false), 0, 23 * 60))
    }

    @Test fun highPriorityCanBeLetThrough() {
        assertEquals(false, QuietHours.applies(night, 3, 23 * 60))
        assertEquals(true, QuietHours.applies(night, 2, 23 * 60))
        assertEquals(true, QuietHours.applies(night.copy(quietAllowHigh = false), 3, 23 * 60))
    }
}
