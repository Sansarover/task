package com.bobby.cadence

import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.ReminderScheduler
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.Prefs
import com.bobby.cadence.data.SyncSql
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What happens when a reminder alarm arrives: shown once, never for a task that moved or finished (P0 R02). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderFiringTest {
    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var scheduler: ReminderScheduler
    private lateinit var nm: NotificationManager

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) { SyncSql.installTriggers(db) }
            })
            .build()
        val prefs = Prefs(ctx)
        scheduler = ReminderScheduler(ctx, prefs)
        repo = TaskRepository(ctx, db.taskDao(), scheduler, prefs, db.focusDao(), db.projectDao(), db.subtaskDao())
        repo.database = db
        nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    @After fun tearDown() { db.close() }

    private fun shown() = shadowOf(nm).allNotifications.size

    private fun tomorrowTask() = Task(
        title = "Dentist", dueDate = LocalDate.now().plusDays(1).toEpochDay(), dueTime = 10 * 60, reminders = "0",
    )

    @Test fun aMatchingAlarmShowsTheReminder() = runBlocking {
        val id = repo.add(tomorrowTask())
        val (idx, at) = scheduler.triggerTimes(repo.get(id)!!).single()
        repo.onReminderFired(id, idx, at)
        assertEquals(1, shown())
    }

    @Test fun theSameAlarmDeliveredTwiceIsShownOnce() = runBlocking {
        val id = repo.add(tomorrowTask())
        val (idx, at) = scheduler.triggerTimes(repo.get(id)!!).single()
        repo.onReminderFired(id, idx, at)
        nm.cancelAll()
        repo.onReminderFired(id, idx, at)
        assertEquals(0, shown())
    }

    @Test fun anAlarmForAnOldTimeIsDroppedAfterTheTaskMoved() = runBlocking {
        val id = repo.add(tomorrowTask())
        val old = scheduler.triggerTimes(repo.get(id)!!).single()
        val moved = repo.get(id)!!.copy(dueDate = LocalDate.now().plusDays(3).toEpochDay())
        repo.update(moved)
        repo.onReminderFired(id, old.first, old.second)
        assertEquals(0, shown())
        // the right alarm is still set
        assertTrue(scheduler.isCurrent(repo.get(id)!!, scheduler.triggerTimes(repo.get(id)!!).single().first, scheduler.triggerTimes(repo.get(id)!!).single().second))
    }

    @Test fun aFinishedTaskDoesNotRing() = runBlocking {
        val id = repo.add(tomorrowTask())
        val (idx, at) = scheduler.triggerTimes(repo.get(id)!!).single()
        repo.complete(repo.get(id)!!)
        repo.onReminderFired(id, idx, at)
        assertEquals(0, shown())
    }
}
