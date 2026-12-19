package com.bobby.cadence

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bobby.cadence.data.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Opens a real version-9 database, migrates it, and checks the data survived (P0 R07). Runs on an emulator in CI. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val name = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory(),
    )

    @Test fun habitMarksKeepTheirCountsAndGetAnUnknownGoal() {
        helper.createDatabase(name, 9).apply {
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20000, 6)")
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20001, 2)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 10, true, AppDatabase.MIGRATION_9_10)
        db.query("SELECT day, count, goal FROM habit_logs ORDER BY day").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(20000L, c.getLong(0)); assertEquals(6, c.getInt(1)); assertEquals(0, c.getInt(2))
            c.moveToNext()
            assertEquals(20001L, c.getLong(0)); assertEquals(2, c.getInt(1)); assertEquals(0, c.getInt(2))
        }
    }

    @Test fun skippedColumnStartsFalseAndTheWholeChainRuns() {
        helper.createDatabase(name, 9).apply {
            execSQL("INSERT INTO habit_logs (habitId, day, count) VALUES (1, 20000, 6)")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 11, true, AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11)
        db.query("SELECT count, goal, skipped FROM habit_logs").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals(6, c.getInt(0)); assertEquals(0, c.getInt(1)); assertEquals(0, c.getInt(2))
        }
    }
}
