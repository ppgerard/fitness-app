package io.github.ppgerard.mevsme.data

import android.content.Context
import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.body.BodyWeight
import io.github.ppgerard.mevsme.body.Pain
import io.github.ppgerard.mevsme.body.PainAnswer
import io.github.ppgerard.mevsme.body.PastAnswer
import io.github.ppgerard.mevsme.body.Relapse
import io.github.ppgerard.mevsme.body.Side
import io.github.ppgerard.mevsme.gym.Count
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.PinnedComment
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.run.Sample
import io.github.ppgerard.mevsme.run.completeRuns
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.swim.Swim
import io.github.ppgerard.mevsme.swim.swimFile
import io.github.ppgerard.mevsme.watch.Fetched
import io.github.ppgerard.mevsme.watch.importActivity
import io.github.ppgerard.mevsme.watch.packed
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Upgrades a database file that holds a workout, then reads it with the current app. Add a step for each new version. */
@RunWith(AndroidJUnit4::class)
class UpgradeTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = context.getDatabasePath("upgrade.db")

    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), file, AndroidSQLiteDriver(), AppDatabase::class,
    )

    private fun current() = Room.databaseBuilder<AppDatabase>(context, file.name).setDriver(AndroidSQLiteDriver()).build()

    private fun SQLiteConnection.fillVersion1() = listOf(
        "INSERT INTO exercise (id, name, kind, unit) VALUES (1, 'Press', 'WEIGHT', 'LB'), (2, 'Row', 'WEIGHT', NULL), (3, 'Plank', 'TIMED', NULL)",
        "INSERT INTO exercise_muscle (exerciseId, muscle, isPrimary) VALUES (1, 'CHEST', 1), (1, 'TRICEPS', 0)",
        "INSERT INTO routine (id, name, position) VALUES (1, 'Routine', 0)",
        "INSERT INTO settings (id, unit, activeRoutineId) VALUES (1, 'LB', 1)",
        "INSERT INTO routine_workout (id, routineId, name, position) VALUES (1, 1, 'Upper', 0)",
        "INSERT INTO routine_exercise (workoutId, block, place, exerciseId, sets) VALUES (1, 0, 0, 1, 3), (1, 0, 1, 2, 2)",
        "INSERT INTO session (id, workoutId, name, day, startedAt, endedAt) VALUES (1, 1, 'Upper', '2027-01-04', 1000, 2000)",
        "INSERT INTO session_exercise (id, sessionId, exerciseId, block, place, plannedSets) VALUES (1, 1, 1, 0, 0, 3)",
        "INSERT INTO logged_set (sessionExerciseId, number, weight, unit, reps, seconds, rir, loggedAt) VALUES (1, 1, 132.5, 'LB', 8, NULL, 2, 1500)",
    ).forEach { execSQL(it) }

    @Test fun `version 1 upgrades to the current version and keeps the workout`() = runBlocking {
        helper.createDatabase(1).apply { fillVersion1(); close() }
        helper.runMigrationsAndValidate(2).apply {
            execSQL("INSERT INTO set_comment (sessionExerciseId, number, text) VALUES (1, 1, 'Pain here')")
            close()
        }
        helper.runMigrationsAndValidate(3).apply { execSQL("UPDATE settings SET restSeconds = 90"); close() }
        helper.runMigrationsAndValidate(4).close()
        helper.runMigrationsAndValidate(5).close()
        helper.runMigrationsAndValidate(6).close()
        helper.runMigrationsAndValidate(7).close()
        helper.runMigrationsAndValidate(8).close()
        helper.runMigrationsAndValidate(9).apply {
            // A run as this version stored it: its file, without its outline nor its kind.
            execSQL("INSERT INTO session (id, name, day, startedAt, endedAt, sport) VALUES (2, 'Run', '2027-01-04', 5000, 6000, 'RUN')")
            execSQL("INSERT INTO run (sessionId, metres, seconds, isTest) VALUES (2, 1200, 400, 0)")
            val trail = (0..400).map { Sample(it, it * 3.0, lat = 45 + it * 1e-5, lon = 6.0) }
            prepare("INSERT INTO run_file (sessionId, file) VALUES (2, ?)").run { bindBlob(1, packed(runFile(Instant.ofEpochSecond(1_800_000_000), trail, kind = 3))); step(); close() }
            execSQL("INSERT INTO run_best (sessionId, metres, seconds) VALUES (2, 1000, 333.0)")
            close()
        }
        helper.runMigrationsAndValidate(10).close()
        helper.runMigrationsAndValidate(11).close()
        helper.runMigrationsAndValidate(12).close()
        helper.runMigrationsAndValidate(13).apply {
            // Read by the version before: its outline is there, not its zones. You said it is no trail, and that stays.
            execSQL("INSERT INTO session (id, name, day, startedAt, endedAt, sport) VALUES (3, 'Run', '2027-01-03', 3000, 4000, 'RUN')")
            execSQL("INSERT INTO run (sessionId, metres, seconds, isTest, isTrail, outline) VALUES (3, 600, 200, 0, 0, '1 2 3 4')")
            execSQL("INSERT INTO run_heart (sessionId, bpm, seconds) VALUES (3, 150, 120.0)") // a third of the time was lost
            prepare("INSERT INTO run_file (sessionId, file) VALUES (3, ?)").run { bindBlob(1, packed(runFile(Instant.ofEpochSecond(1_799_900_000), steady(200, 3.0), kind = 3, zones = listOf(0f, 144f, 154f, 164f, 174f)))); step(); close() }
            close()
        }
        helper.runMigrationsAndValidate(14).close()
        helper.runMigrationsAndValidate(15).close()

        val db = current()
        val gym = db.gym()
        assertEquals(Settings(unit = WeightUnit.LB, activeRoutineId = 1, restSeconds = 90, theme = Theme.PHONE), db.settings().stored())
        assertEquals(listOf(Exercise(1, "Press", ExerciseKind.WEIGHT, WeightUnit.LB), Exercise(2, "Row"), Exercise(3, "Plank", ExerciseKind.of(Load.BODYWEIGHT, Count.TIME))).sortedBy { it.name }, gym.exercises())
        assertEquals(mapOf(Muscle.CHEST to true, Muscle.TRICEPS to false), gym.muscles(1).associate { it.muscle to it.isPrimary })
        assertEquals(listOf(listOf(Planned(1, 3), Planned(2, 2))), gym.plan(1))
        assertEquals("2027-01-04", gym.session(1)!!.day.toString())
        assertEquals(listOf(LoggedSet(1, 1, 132.5, WeightUnit.LB, reps = 8, rir = 2, loggedAt = Instant.ofEpochMilli(1500))), gym.sets(1))

        assertEquals("Pain here", gym.comments(1).single().text)
        gym.save(PinnedComment(1, text = "Seat 4"))
        assertEquals("The new tables work", "Seat 4", gym.pinned(1).single().text)
        val weight = BodyWeight(LocalDate.of(2027, 1, 4), 160.5, WeightUnit.LB)
        db.body().save(weight)
        assertEquals(listOf(weight), db.body().observeWeights().first())
        val pain = Pain(1, BodyPart.KNEE, Side.LEFT, weight.day, "Sharp", "Upper", 1, Instant.ofEpochMilli(1500))
        db.body().save(pain)
        db.body().save(PainAnswer(1, 1, true))
        assertEquals(listOf(pain), db.body().observePains().first())
        assertEquals(listOf(PastAnswer(1, 1, true, "Upper", weight.day)), db.body().observeAnswers().first())
        assertEquals("The old sessions are workouts", Sport.GYM, gym.session(1)!!.sport)
        val run = db.importActivity(runFile(Instant.parse("2027-01-05T17:00:00Z"), steady(600, 3.0)), ZoneOffset.UTC)
        assertEquals(1800.0, db.run().observeRun(run.id).first()!!.run.metres, 1e-6)
        val swim = db.importActivity(swimFile(Instant.parse("2027-01-06T17:00:00Z"), List(8) { 30.0 }), ZoneOffset.UTC)
        db.swim().setStroke(swim.id, Stroke.BACKSTROKE)
        assertEquals(Swim(swim.id, 200.0, 240, 25.0, Stroke.BACKSTROKE), db.swim().observeSwim(swim.id).first()!!.swim)
        assertEquals("The settings the app did not have", listOf(true, "", false, "", 0), db.settings().get().let { listOf(it.showMap, it.hiddenTabs, it.showNoFap, it.noFapReason, it.urgesHeld) })
        db.fetched().save(Fetched("i1", weight.day))
        assertEquals(weight.day, db.fetched().last())
        db.body().save(Relapse(weight.day))
        assertEquals(listOf(Relapse(weight.day)), db.body().observeRelapses().first())
        assertEquals(listOf(2L, 3L), db.run().incomplete())
        db.completeRuns(ZoneOffset.UTC)
        val old = db.run().observeRun(2).first()!!.run
        assertTrue("Read from the file: a trail, straight to the north", old.isTrail && old.outline!!.startsWith("50 100 ") && old.outline.endsWith(" 50 0"))
        assertEquals("Counted again", 200.0, db.run().observeHearts(LocalDate.of(2027, 1, 3)).first().filter { it.bpm == 150 }.sumOf { it.seconds } - 600, 1e-6)
        assertEquals(listOf("1 2 3 4", false, "0,144,154,164,174"), db.run().observeRun(3).first()!!.run.let { listOf(it.outline, it.isTrail, it.zones) })
        assertEquals("A run without positions has an empty outline", "", db.run().observeRun(run.id).first()!!.run.outline)
        assertEquals("The best kilometre is on the road", run.id, db.run().observeBests().first().single { it.metres == 1000 }.sessionId)
        assertEquals(emptyList<Long>(), db.run().incomplete())
        db.close()
    }

    /** The backups of private/, when there are some: they never go in the repo. */
    @Test fun `each real backup upgrades and keeps its plans`() = runBlocking {
        val backups = File("private").listFiles { it -> it.extension == "db" }.orEmpty()
        assumeTrue(backups.isNotEmpty())
        backups.forEach { backup ->
            fun planned(from: File) = AndroidSQLiteDriver().open(from.path).let { connection -> connection.prepare("SELECT COUNT(*) FROM routine_exercise").run { step(); getLong(0).also { close() } }.also { connection.close() } }
            file.parentFile!!.mkdirs()
            backup.copyTo(file, overwrite = true)
            val before = planned(file)
            val db = current()
            assertTrue(backup.name, db.gym().exercises().isNotEmpty())
            assertEquals(emptyList<Any>(), db.swim().observeSwims().first())
            db.close()
            assertEquals(backup.name, before, planned(file))
        }
    }

    @Test fun `a database the app cannot upgrade is refused, never wiped`() = runBlocking {
        helper.createDatabase(1).apply { fillVersion1(); execSQL("PRAGMA user_version = 99"); close() }

        val db = current()
        assertTrue("Opening must fail", runCatching { db.gym().exercises() }.isFailure)
        db.close()
        val sets = AndroidSQLiteDriver().open(file.path).let { connection ->
            val count = connection.prepare("SELECT COUNT(*) FROM logged_set").run { step(); getLong(0).also { close() } }
            connection.close()
            count
        }
        assertEquals("The workout is still in the file", 1L, sets)
    }
}
