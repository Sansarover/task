package com.bobby.cadence

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.data.CalendarRetry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The list of phone-calendar events still to be written: add once, remove when done (P0 R01). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalendarRetryTest {
    private lateinit var ctx: Context

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences("cadence_calendar_retry", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun addingTwiceKeepsOne() {
        CalendarRetry.add(ctx, 5L)
        CalendarRetry.add(ctx, 5L)
        assertEquals(listOf(5L), CalendarRetry.ids(ctx))
    }

    @Test fun removeTakesItOff() {
        CalendarRetry.add(ctx, 5L)
        CalendarRetry.add(ctx, 6L)
        CalendarRetry.remove(ctx, 5L)
        assertEquals(listOf(6L), CalendarRetry.ids(ctx))
        CalendarRetry.remove(ctx, 99L)
        assertEquals(listOf(6L), CalendarRetry.ids(ctx))
    }
}
