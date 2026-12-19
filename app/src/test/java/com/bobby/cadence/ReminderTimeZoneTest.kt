package com.bobby.cadence

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.ReminderScheduler
import com.bobby.cadence.data.Prefs
import com.bobby.cadence.data.Task
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Due times follow the phone's current time zone, including daylight-saving gaps and overlaps (P0 R02/R03). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderTimeZoneTest {
    private val saved = TimeZone.getDefault()
    private lateinit var scheduler: ReminderScheduler

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        scheduler = ReminderScheduler(ctx, Prefs(ctx))
    }

    @After fun tearDown() { TimeZone.setDefault(saved) }

    private fun at(date: LocalDate, h: Int, m: Int) =
        Task(title = "x", dueDate = date.toEpochDay(), dueTime = h * 60 + m)

    @Test fun theSameWallClockTimeIsADifferentInstantInAnotherZone() {
        val d = LocalDate.of(2027, 6, 1)
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
        val kolkata = scheduler.dueMillis(at(d, 9, 0))!!
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
        val tokyo = scheduler.dueMillis(at(d, 9, 0))!!
        assertEquals(3.5 * 3_600_000, (kolkata - tokyo).toDouble(), 0.0)
    }

    @Test fun aTimeInTheSpringGapMovesForward() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        val ms = scheduler.dueMillis(at(LocalDate.of(2027, 3, 14), 2, 30))!!
        val z = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(ms), ZoneId.of("America/New_York"))
        assertEquals(3, z.hour)
        assertEquals(30, z.minute)
    }

    @Test fun aTimeInTheAutumnOverlapIsTheFirstOne() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        val ms = scheduler.dueMillis(at(LocalDate.of(2027, 11, 7), 1, 30))!!
        val z = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(ms), ZoneId.of("America/New_York"))
        assertEquals(-4 * 3600, z.offset.totalSeconds)
    }
}
