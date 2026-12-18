package com.bobby.cadence

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitRepository
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Habit marks against a real in-memory database (P0 R04). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HabitRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: HabitRepository
    private val day = LocalDate.of(2026, 12, 17)

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = HabitRepository(ctx, db.habitDao())
    }

    @After fun tearDown() { db.close() }

    private fun water() = Habit(name = "Water", kind = Habit.COUNT, goal = 6, unit = "glasses")

    @Test fun aCountNeverGoesBelowZero() = runBlocking {
        val h = repo.get(repo.save(water()))!!
        repo.bump(h, day, -1)
        assertEquals(0, repo.count(h, day))
        repo.bump(h, day, 2)
        repo.bump(h, day, -5)
        assertEquals(0, repo.count(h, day))
    }

    @Test fun aCountIsCappedAtTheLimit() = runBlocking {
        val h = repo.get(repo.save(water()))!!
        repo.setCount(h, day, 5000)
        assertEquals(999, repo.count(h, day))
    }

    @Test fun aTickHabitFlipsBetweenDoneAndNotDone() = runBlocking {
        val h = repo.get(repo.save(Habit(name = "Read")))!!
        repo.bump(h, day, 1)
        assertEquals(1, repo.count(h, day))
        repo.bump(h, day, 1)
        assertEquals(0, repo.count(h, day))
    }

    @Test fun editingAHabitKeepsItsMarks() = runBlocking {
        val id = repo.save(water())
        val h = repo.get(id)!!
        repo.setCount(h, day, 3)
        repo.save(h.copy(name = "Drink water", goal = 8))
        assertEquals(3, repo.count(repo.get(id)!!, day))
    }

    @Test fun deletingThenUndoingBringsTheMarksBack() = runBlocking {
        val h = repo.get(repo.save(water()))!!
        repo.setCount(h, day, 4)
        val marks = repo.delete(h)
        assertEquals(1, marks.size)
        repo.restore(h, marks)
        assertEquals(4, repo.count(h, day))
    }

    @Test fun aDoneHabitIsNotRemindedAgain() = runBlocking {
        val today = LocalDate.now()
        val h = repo.get(repo.save(Habit(name = "Read")))!!
        assertFalse(repo.doneForReminder(h, today))
        repo.setCount(h, today, 1)
        assertTrue(repo.doneForReminder(h, today))
    }
}
