package io.github.ppgerard.mevsme.data

import android.content.Context
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.Planned
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val backup = Backup(context)
    private var db = AppDatabase.open(context)
    private val now = Instant.parse("2027-01-04T17:00:00Z")
    private val old = File(context.cacheDir, "old.db")

    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), old, AndroidSQLiteDriver(), AppDatabase::class)

    @After fun close() = db.close()

    private fun restart() {
        db.close()
        backup.applyPending()
        db = AppDatabase.open(context)
    }

    private suspend fun logSession(weight: Double) {
        val gym = db.gym()
        val press = gym.exerciseNamed("Press")?.id ?: gym.insert(Exercise(name = "Press"))
        val workout = gym.addWorkout(gym.addRoutine("Routine"), "Upper").also { gym.setPlan(it, listOf(listOf(Planned(press, 3)))) }
        val session = gym.startSession(workout, now, ZoneOffset.UTC)
        gym.logSet(LoggedSet(gym.sessionExercises(session).single().id, 1, weight, WeightUnit.KG, reps = 8, loggedAt = now))
        gym.finish(session, now)
    }

    private suspend fun weights() = (1L..db.gym().sessionCount()).flatMap { id -> db.gym().sessionExercises(id).flatMap { db.gym().sets(it.id) } }.map { it.weight }

    private suspend fun export(): ByteArray {
        val file = ByteArrayOutputStream()
        backup.export(db, now, { file }, { ByteArrayInputStream(file.toByteArray()) })
        return file.toByteArray()
    }

    private suspend fun problem(file: ByteArray): String? = runCatching { backup.inspect { ByteArrayInputStream(file) } }.exceptionOrNull()?.message

    @Test fun `what is exported comes back, and the restore can be undone`() = runBlocking {
        logSession(60.0)
        val file = export()
        assertEquals(now, db.settings().get().lastExportAt)
        logSession(70.0)

        assertEquals(BackupContent(1, 1, LocalDate.of(2027, 1, 4)), backup.inspect { ByteArrayInputStream(file) })
        restart()
        assertEquals("A check alone changes nothing", listOf(60.0, 70.0), weights())

        backup.inspect { ByteArrayInputStream(file) }
        backup.accept(db)
        assertEquals("The data in use is not touched before the restart", listOf(60.0, 70.0), weights())
        restart()
        assertEquals(listOf(60.0), weights())
        assertEquals(now, db.settings().get().lastExportAt)

        assertTrue(backup.canGoBack)
        backup.goBack()
        restart()
        assertEquals(listOf(60.0, 70.0), weights())
        assertFalse(backup.canGoBack)
    }

    @Test fun `a backup of an old version is upgraded`() = runBlocking {
        helper.createDatabase(1).apply {
            execSQL("INSERT INTO routine (id, name, position) VALUES (1, 'Old routine', 0)")
            execSQL("INSERT INTO session (id, workoutId, name, day, startedAt, endedAt) VALUES (1, NULL, 'Upper', '2027-01-02', 1000, 2000)")
            close()
        }
        assertEquals(BackupContent(1, 1, LocalDate.of(2027, 1, 2)), backup.inspect { old.inputStream() })
        backup.accept(db)
        restart()
        assertEquals(listOf("Old routine"), db.gym().routines().map { it.name })
        assertEquals(120, db.settings().get().restSeconds)
    }

    @Test fun `a wrong file is refused, and nothing changes`() = runBlocking {
        logSession(60.0)
        val file = export()
        assertEquals("This file is not a MeVsMe backup.", problem("a holiday picture".toByteArray()))
        assertEquals("This file is not a MeVsMe backup.", problem(ByteArray(0)))
        assertTrue("Cut in the middle", problem(file.copyOf(file.size / 2)) != null)

        val other = File(context.cacheDir, "other.db")
        AndroidSQLiteDriver().open(other.path).apply { execSQL("CREATE TABLE songs (id INTEGER)"); close() }
        assertEquals("This file is not a MeVsMe backup.", problem(other.readBytes()))
        other.writeBytes(file)
        AndroidSQLiteDriver().open(other.path).apply { execSQL("PRAGMA user_version = 99"); close() }
        assertEquals("This backup comes from a newer version of the app. Update the app first.", problem(other.readBytes()))

        restart()
        assertEquals(listOf(60.0), weights())
    }

    @Test fun `an export that is not written completely does not count`() = runBlocking {
        logSession(60.0)
        val error = runCatching { backup.export(db, now, { ByteArrayOutputStream() }, { ByteArrayInputStream(ByteArray(10)) }) }.exceptionOrNull()
        assertEquals("The file was not written completely.", error?.message)
        assertNull(db.settings().get().lastExportAt)

        val file = ByteArrayOutputStream()
        val oneWrong = runCatching { backup.export(db, now, { file }, { ByteArrayInputStream(file.toByteArray().also { it[it.size - 1]++ }) }) }.exceptionOrNull()
        assertEquals("One wrong byte is enough", "The file was not written completely.", oneWrong?.message)
        assertNull(db.settings().get().lastExportAt)
    }
}
