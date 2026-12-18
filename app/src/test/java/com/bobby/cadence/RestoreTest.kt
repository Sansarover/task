package com.bobby.cadence

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.alarm.ReminderScheduler
import com.bobby.cadence.data.AppDatabase
import com.bobby.cadence.data.BackupManager
import com.bobby.cadence.data.Prefs
import com.bobby.cadence.data.SyncSql
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.TaskRepository
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Restoring a backup replaces the data, keeps a way back, and refuses bad files without touching anything (P0 R06). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RestoreTest {
    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        File(ctx.filesDir, TaskRepository.SAFETY_FILE).delete()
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

    private fun titles() = runBlocking { db.taskDao().getAll().map { it.title }.sorted() }

    @Test fun restoreReplacesTheDataAndKeepsACopyOfWhatWasThere() = runBlocking {
        repo.add(Task(title = "A"))
        val backup = repo.exportJson()
        repo.add(Task(title = "B"))
        assertEquals(1, repo.importJson(backup))
        assertEquals(listOf("A"), titles())
        val safety = File(ctx.filesDir, TaskRepository.SAFETY_FILE)
        assertTrue(safety.exists())
        val kept = (BackupManager.parse(safety.readText()) as BackupManager.Parsed.Ok).backup
        assertEquals(listOf("A", "B"), kept.tasks.map { it.title }.sorted())
    }

    @Test fun theCopyCanBeRestoredToGoBack() = runBlocking {
        repo.add(Task(title = "A"))
        val backup = repo.exportJson()
        repo.add(Task(title = "B"))
        repo.importJson(backup)
        repo.importJson(File(ctx.filesDir, TaskRepository.SAFETY_FILE).readText())
        assertEquals(listOf("A", "B"), titles())
    }

    @Test fun aFileThatIsNotABackupChangesNothing() = runBlocking {
        repo.add(Task(title = "A"))
        assertEquals(TaskRepository.IMPORT_INVALID, repo.importJson("this is not json"))
        assertEquals(TaskRepository.IMPORT_INVALID, repo.importJson("{\"app\":\"other\"}"))
        assertEquals(listOf("A"), titles())
    }
}
