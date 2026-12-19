package com.bobby.cadence

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.ReminderScheduler
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.Prefs
import com.bobby.cadence.data.Recurrence
import com.bobby.cadence.data.RecurrenceJson
import com.bobby.cadence.data.RepeatUnit
import com.bobby.cadence.data.SyncSql
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Completion, reopening and snoozing against a real in-memory Room database (P0 R01). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CompletionTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private val today = LocalDate.of(2026, 12, 17)

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) { SyncSql.installTriggers(db) }
            })
            .build()
        val prefs = Prefs(ctx)
        repo = TaskRepository(ctx, db.taskDao(), ReminderScheduler(ctx, prefs), prefs, db.focusDao(), db.projectDao(), db.subtaskDao())
        repo.database = db
    }

    @After fun tearDown() { db.close() }

    private fun daily() = Task(
        title = "Water plants", dueDate = today.toEpochDay(),
        recurrence = RecurrenceJson.toJson(Recurrence(unit = RepeatUnit.DAY)),
    )

    private fun all() = runBlocking { db.taskDao().getAll() }

    @Test fun completingARepeatTwiceMakesOneFollowUp() = runBlocking {
        val id = repo.add(daily())
        val stale = repo.get(id)!! // what a screen or notification would still hold
        val first = repo.complete(stale, today)
        val second = repo.complete(stale, today)
        assertNotNull(first)
        assertNull(second)
        val rows = all()
        assertEquals(1, rows.count { it.completed })
        assertEquals(1, rows.count { !it.completed })
        assertEquals(today.plusDays(1).toEpochDay(), rows.first { !it.completed }.dueDate)
        assertEquals(2, rows.first { !it.completed }.occurrence)
    }

    @Test fun simultaneousCompletionsMakeOneFollowUp() = runBlocking {
        val id = repo.add(daily())
        val stale = repo.get(id)!!
        val results = (1..8).map { async(Dispatchers.IO) { repo.complete(stale, today) } }.awaitAll()
        assertEquals(1, results.count { it != null })
        val rows = all()
        assertEquals(1, rows.count { it.completed })
        assertEquals(1, rows.count { !it.completed })
    }

    @Test fun aMonthlyTaskOnThe31stComesBackToThe31stAfterFebruary() = runBlocking {
        val jan31 = LocalDate.of(2026, 1, 31)
        val id = repo.add(Task(title = "Rent", dueDate = jan31.toEpochDay(), recurrence = RecurrenceJson.toJson(Recurrence(unit = RepeatUnit.MONTH))))
        val feb = repo.get(repo.complete(repo.get(id)!!, jan31)!!)!!
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), feb.dueDate)
        val mar = repo.get(repo.complete(feb, LocalDate.of(2026, 2, 28))!!)!!
        assertEquals(LocalDate.of(2026, 3, 31).toEpochDay(), mar.dueDate)
    }

    @Test fun completingASingleTaskTwiceChangesNothingTheSecondTime() = runBlocking {
        val id = repo.add(Task(title = "Call mom"))
        assertNull(repo.complete(repo.get(id)!!, today))
        val firstStamp = repo.get(id)!!.completedAt
        assertNotNull(firstStamp)
        Thread.sleep(5)
        assertNull(repo.complete(repo.get(id)!!, today))
        assertEquals(firstStamp, repo.get(id)!!.completedAt)
        assertEquals(1, all().size)
    }

    @Test fun anOutOfDateCopyDoesNotUndoLaterEdits() = runBlocking {
        val id = repo.add(Task(title = "Old title"))
        val stale = repo.get(id)!!
        repo.update(stale.copy(title = "New title"))
        repo.complete(stale, today)
        val stored = repo.get(id)!!
        assertTrue(stored.completed)
        assertEquals("New title", stored.title)
    }

    @Test fun aFinishedTaskCannotBeSnoozed() = runBlocking {
        val id = repo.add(Task(title = "Pay rent", dueDate = today.toEpochDay(), dueTime = 600))
        repo.complete(repo.get(id)!!, today)
        assertNull(repo.snoozeUntil(id, System.currentTimeMillis() + 600_000L))
        assertNull(repo.get(id)!!.snoozedUntil)
    }

    @Test fun anOpenTaskCanBeSnoozed() = runBlocking {
        val id = repo.add(Task(title = "Pay rent", dueDate = today.toEpochDay(), dueTime = 600))
        val until = System.currentTimeMillis() + 600_000L
        assertNotNull(repo.snoozeUntil(id, until))
        assertEquals(until, repo.get(id)!!.snoozedUntil)
    }

    @Test fun reopeningRemovesTheFollowUpOnce() = runBlocking {
        val id = repo.add(daily())
        repo.complete(repo.get(id)!!, today)
        val done = repo.get(id)!!
        repo.uncomplete(done)
        repo.uncomplete(done) // a second Undo tap changes nothing
        val rows = all()
        assertEquals(1, rows.size)
        assertFalse(rows.single().completed)
        assertNull(rows.single().completedAt)
    }

    @Test fun reopeningAnOpenTaskDoesNotTouchTheSeries() = runBlocking {
        val id = repo.add(daily())
        repo.complete(repo.get(id)!!, today)
        val open = all().first { !it.completed }
        repo.uncomplete(open)
        assertEquals(2, all().size)
    }

    @Test fun skippingWithAStaleCopyAdvancesOnlyOnce() = runBlocking {
        val id = repo.add(daily())
        val stale = repo.get(id)!!
        repo.skip(stale, today)
        repo.skip(stale, today)
        val t = repo.get(id)!!
        assertEquals(today.plusDays(1).toEpochDay(), t.dueDate)
        assertEquals(stale.occurrence + 1, t.occurrence)
    }

    @Test fun skippingAFinishedTaskChangesNothing() = runBlocking {
        val id = repo.add(daily())
        val stale = repo.get(id)!!
        repo.complete(stale, today)
        val before = all()
        repo.skip(stale, today)
        assertEquals(before.map { it.id to it.dueDate }, all().map { it.id to it.dueDate })
    }
}
