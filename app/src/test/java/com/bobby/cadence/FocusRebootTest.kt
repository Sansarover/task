package com.bobby.cadence

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.FocusEngine
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.Prefs
import androidx.room.Room
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A timer that was running when the phone restarted is paused, not finished or credited (P0 R05). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FocusRebootTest {
    private lateinit var db: AppDatabase
    private lateinit var engine: FocusEngine

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("cadence_focus", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        engine = FocusEngine(ctx, db.focusDao(), Prefs(ctx))
    }

    @After fun tearDown() { db.close() }

    @Test fun aRunningTimerIsPausedAfterAReboot() {
        engine.start(mode = 2, tag = "", taskId = 0L, taskTitle = "", minutes = 25)
        assertTrue(engine.state.value.running)
        engine.onBoot(rebooted = true)
        val s = engine.state.value
        assertTrue(s.active)
        assertFalse(s.running)
        assertEquals(25 * 60_000L, s.plannedMs)
    }

    @Test fun timeRunBeforeTheRebootIsKept() {
        engine.start(mode = 2, tag = "", taskId = 0L, taskTitle = "", minutes = 15)
        val seg = engine.state.value.segStart
        engine.onBoot(rebooted = true, bootWall = seg + 30_000L)
        val s = engine.state.value
        assertFalse(s.running)
        assertEquals(30_000L, s.elapsedBefore)
        assertEquals(15 * 60_000L - 30_000L, s.remaining(seg + 30_000L + 5_000L) + 5_000L)
    }

    @Test fun aLongGapNeverFinishesTheBlock() {
        engine.start(mode = 2, tag = "", taskId = 0L, taskTitle = "", minutes = 15)
        val seg = engine.state.value.segStart
        engine.onBoot(rebooted = true, bootWall = seg + 3_600_000L)
        val s = engine.state.value
        assertTrue(s.active)
        assertEquals(15 * 60_000L - 1_000L, s.elapsedBefore)
    }

    @Test fun aRestartOfTheAppDoesNotPauseARunningTimer() {
        engine.start(mode = 1, tag = "", taskId = 0L, taskTitle = "")
        engine.onBoot()
        assertTrue(engine.state.value.running)
    }
}
