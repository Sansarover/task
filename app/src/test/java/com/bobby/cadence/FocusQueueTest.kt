package com.bobby.cadence

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.FocusEngine
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.Prefs
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A focus session that was finished but not stored is saved the next time the app starts, once (P0 R05). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FocusQueueTest {
    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var engine: FocusEngine

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences("cadence_focus", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        engine = FocusEngine(ctx, db.focusDao(), Prefs(ctx))
    }

    @After fun tearDown() { db.close() }

    private fun queue(json: String) {
        ctx.getSharedPreferences("cadence_focus", Context.MODE_PRIVATE).edit().putString("pending_sessions", json).commit()
    }

    private val one = """[{"a":1000,"s":1500,"p":1500,"m":0,"t":"study","k":0,"n":"","c":true}]"""

    @Test fun aQueuedSessionIsSavedOnce() = runBlocking {
        queue(one)
        engine.flushPendingSessions()
        engine.flushPendingSessions()
        val rows = db.focusDao().getAll()
        assertEquals(1, rows.size)
        assertEquals(1500, rows[0].seconds)
        assertEquals("study", rows[0].tag)
    }

    @Test fun anAlreadyStoredSessionIsNotDuplicated() = runBlocking {
        db.focusDao().insert(com.bobby.cadence.data.FocusSession(startedAt = 1000, seconds = 1500, plannedSeconds = 1500, tag = "study"))
        queue(one)
        engine.flushPendingSessions()
        assertEquals(1, db.focusDao().getAll().size)
    }

    @Test fun abandonDropsTheQueue() = runBlocking {
        queue(one)
        engine.abandon()
        engine.flushPendingSessions()
        assertEquals(0, db.focusDao().getAll().size)
    }
}
