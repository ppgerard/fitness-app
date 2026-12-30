package io.github.ppgerard.mevsme.gym

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.WeightUnit.KG
import io.github.ppgerard.mevsme.data.WeightUnit.LB
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class GymDaoTest {
    private lateinit var db: AppDatabase
    private val gym get() = db.gym()
    private val zone = ZoneId.of("Europe/Paris")
    private val monday = Instant.parse("2027-01-04T17:00:00Z")

    @Before fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder<AppDatabase>(context).setDriver(AndroidSQLiteDriver()).build()
    }

    @After fun close() = db.close()

    private suspend fun exercise(name: String, kind: ExerciseKind = ExerciseKind.WEIGHT) = gym.insert(Exercise(name = name, kind = kind))

    private suspend fun workout(vararg blocks: List<Planned>, routine: String = "Routine", name: String = "Upper"): Long {
        val routineId = gym.insert(Routine(name = routine))
        return gym.insert(RoutineWorkout(routineId = routineId, name = name)).also { gym.setPlan(it, blocks.toList()) }
    }

    private suspend fun session(workoutId: Long?, at: Instant) = gym.startSession(workoutId, at, zone)

    private suspend fun end(sessionId: Long) {
        val session = gym.session(sessionId)!!
        gym.update(session.copy(endedAt = session.startedAt + Duration.ofHours(1)))
    }

    private suspend fun fails(what: String, action: suspend () -> Unit) {
        val error = runCatching { action() }.exceptionOrNull()
        assertNotNull("Must be refused: $what", error)
    }

    @Test fun `an exercise is created, edited and read back with its muscles`() = runBlocking {
        val id = exercise("Bench press")
        gym.setMuscles(id, setOf(Muscle.CHEST), setOf(Muscle.TRICEPS, Muscle.FRONT_DELTS))
        gym.update(gym.exercise(id)!!.copy(name = "Flat bench press", unit = LB))
        gym.setMuscles(id, setOf(Muscle.CHEST, Muscle.TRICEPS), setOf(Muscle.TRICEPS))

        assertEquals(Exercise(id, "Flat bench press", ExerciseKind.WEIGHT, LB), gym.exercise(id))
        assertEquals(mapOf(Muscle.CHEST to true, Muscle.TRICEPS to true), gym.muscles(id).associate { it.muscle to it.isPrimary })
        fails("two exercises with the same name") { exercise("flat BENCH press") }
    }

    @Test fun `routines and workouts are edited, and one routine is active`() = runBlocking {
        val a = gym.insert(Routine(name = "3 days", position = 1))
        val b = gym.insert(Routine(name = "4 days", position = 0))
        gym.insert(RoutineWorkout(routineId = a, name = "Legs", position = 1))
        val upper = gym.insert(RoutineWorkout(routineId = a, name = "Upper", position = 0))
        gym.update(RoutineWorkout(upper, a, "Upper 1", 0))
        gym.update(Routine(a, "Three days", 1))
        db.settings().edit { it.copy(activeRoutineId = b, unit = LB) }

        assertEquals(listOf("4 days", "Three days"), gym.routines().map { it.name })
        assertEquals(listOf("Upper 1", "Legs"), gym.workouts(a).map { it.name })
        assertEquals(b, db.settings().get().activeRoutineId)

        db.settings().edit { it.copy(activeRoutineId = a) }
        assertEquals("Switching keeps the other routine", 2, gym.routines().size)
        gym.delete(Routine(a, "Three days", 1))
        assertNull("The deleted routine is no longer active", db.settings().get().activeRoutineId)
        assertEquals("The unit is kept", LB, db.settings().get().unit)
    }

    @Test fun `workouts are reordered, and one is stored with its name and its exercises`() = runBlocking {
        val routine = gym.insert(Routine(name = "Routine"))
        val ids = listOf("A", "B", "C").map { gym.addWorkout(routine, it) }
        gym.moveWorkout(routine, 2, 0)
        gym.moveWorkout(routine, 5, 0)
        assertEquals(listOf("C", "A", "B"), gym.workouts(routine).map { it.name })

        val press = exercise("Press")
        gym.save(gym.workout(ids[0])!!.copy(name = "Upper"), listOf(listOf(Planned(press, 5))))
        assertEquals(listOf(listOf(Planned(press, 5))), gym.plan(ids[0]))
        assertEquals("At the same place", listOf("C", "Upper", "B"), gym.workouts(routine).map { it.name })
        fails("an empty block") { gym.save(gym.workout(ids[0])!!.copy(name = "Lower"), listOf(emptyList())) }
        assertEquals("A refused plan does not change the name", "Upper", gym.workout(ids[0])!!.name)
    }

    @Test fun `supersets keep their order and may have unequal numbers of sets`() = runBlocking {
        val press = exercise("Press"); val row = exercise("Row"); val calf = exercise("Calf raise")
        val plan = listOf(listOf(Planned(calf, 3), Planned(press, 2)), listOf(Planned(row, 4)))
        val workout = workout(*plan.toTypedArray())
        assertEquals(plan, gym.plan(workout))

        val other = workout(listOf(Planned(row, 2)), routine = "Other")
        assertEquals("Another workout has its own number of sets", 2, gym.plan(other)[0][0].sets)

        gym.setPlan(workout, plan.reversed())
        assertEquals(plan.reversed(), gym.plan(workout))
        fails("an empty block") { gym.setPlan(workout, listOf(emptyList())) }
        assertEquals("A refused plan changes nothing", plan.reversed(), gym.plan(workout))
    }

    @Test fun `a planned set that is not filled in is not a logged set`() = runBlocking {
        val press = exercise("Press")
        val workout = workout(listOf(Planned(press, 3)))
        val id = session(workout, monday)
        val row = gym.sessionExercises(id).single()
        assertEquals(3, row.plannedSets)
        assertTrue(gym.sets(row.id).isEmpty())

        val third = LoggedSet(row.id, 3, 60.0, KG, reps = 8, rir = 2, loggedAt = monday)
        gym.logSet(third)
        assertEquals("Sets are logged in any order", listOf(third), gym.sets(row.id))

        gym.logSet(third.copy(weight = 135.0, unit = LB))
        assertEquals("A set is replaced, with the unit it was entered in", listOf(third.copy(weight = 135.0, unit = LB)), gym.sets(row.id))
        gym.deleteSet(row.id, 3)
        assertTrue(gym.sets(row.id).isEmpty())
    }

    @Test fun `a set is removed from the session only, the next ones move up, and it is put back`() = runBlocking {
        val workout = workout(listOf(Planned(exercise("Press"), 5)))
        val id = session(workout, monday)
        val row = gym.sessionExercises(id).single().id
        val sets = listOf(1, 2, 3, 5).map { LoggedSet(row, it, 60.0 + it, KG, reps = 8, loggedAt = monday) }
        sets.forEach { gym.logSet(it) }
        gym.save(SetComment(row, 2, "Pain"))
        gym.save(SetComment(row, 5, "Easy"))
        val before = gym.entry(row)

        val removed = gym.removeSet(row, 2)!!
        assertEquals(sets[1] to "Pain", removed.set to removed.comment?.text)
        assertEquals(listOf(1 to 61.0, 2 to 63.0, 4 to 65.0), gym.sets(row).map { it.number to it.weight })
        assertEquals(listOf(SetComment(row, 4, "Easy")), gym.comments(row))
        assertEquals(4, gym.entry(row)!!.count)
        gym.putBack(removed)
        assertEquals(before, gym.entry(row))

        assertNull("No such set", gym.removeSet(row, 6))
        repeat(4) { gym.removeSet(row, 1) }
        assertNull("The only set stays", gym.removeSet(row, 1))
        assertEquals(listOf(1 to 65.0), gym.sets(row).map { it.number to it.weight })
        gym.addSet(row)
        assertEquals(2, gym.entry(row)!!.count)
        assertEquals("The routine does not change", 5, gym.plan(workout)[0][0].sets)
    }

    @Test fun `a set must fit the kind of its exercise`() = runBlocking {
        val kinds = ExerciseKind.entries
        val workout = workout(*kinds.map { listOf(Planned(exercise(it.name, it), 3)) }.toTypedArray())
        val rows = gym.sessionExercises(session(workout, monday)).map { it.id }
        val (weight, body, weightTimed, timed) = rows
        val set = { id: Long -> LoggedSet(id, 1, loggedAt = monday) }

        gym.logSet(set(weight).copy(weight = 80.0, unit = KG, reps = 5))
        gym.logSet(set(body).copy(reps = 10))
        gym.logSet(set(body).copy(number = 2, reps = 10, weight = -20.0, unit = KG))
        gym.logSet(set(timed).copy(seconds = 45))
        gym.logSet(set(timed).copy(number = 2, seconds = 40, weight = 10.0, unit = KG))
        gym.logSet(set(weightTimed).copy(seconds = 45, weight = 30.0, unit = KG))
        val logged = rows.map { gym.sets(it) }

        fails("no weight") { gym.logSet(set(weight).copy(reps = 5)) }
        fails("no reps") { gym.logSet(set(weight).copy(weight = 80.0, unit = KG)) }
        fails("a weight without unit") { gym.logSet(set(weight).copy(weight = 80.0, reps = 5)) }
        fails("a negative weight") { gym.logSet(set(weight).copy(weight = -80.0, unit = KG, reps = 5)) }
        fails("no time") { gym.logSet(set(timed)) }
        fails("reps on a timed set") { gym.logSet(set(timed).copy(seconds = 45, reps = 5)) }
        fails("no weight on a carry") { gym.logSet(set(weightTimed).copy(seconds = 45)) }
        fails("reps on a carry") { gym.logSet(set(weightTimed).copy(weight = 30.0, unit = KG, reps = 5)) }
        fails("an unknown exercise") { gym.logSet(set(999).copy(reps = 5)) }
        assertEquals("Refused sets change nothing", logged, rows.map { gym.sets(it) })
    }

    @Test fun `last time's sets come from the same workout, and only from sessions where the exercise was done`() = runBlocking {
        val press = exercise("Press"); val row = exercise("Row")
        val a = workout(listOf(Planned(press, 2), Planned(row, 2)), listOf(Planned(press, 1)), routine = "A")
        val b = workout(listOf(Planned(row, 1)), listOf(Planned(press, 3)), routine = "B")
        /** Logs one set per weight, each on the exercise at this place in the session. */
        suspend fun done(workout: Long?, at: Instant, vararg sets: Pair<Int, Double>): List<Long> {
            val id = session(workout, at)
            if (workout == null) gym.addToSession(id, listOf(press))
            val rows = gym.sessionExercises(id).map { it.id }
            sets.forEach { (place, weight) -> gym.logSet(LoggedSet(rows[place], 1, weight, KG, reps = 8, loggedAt = at)) }
            gym.save(SetComment(rows.last(), 1, "Comment of $at"))
            end(id)
            return rows
        }
        val first = done(a, monday, 0 to 60.0, 2 to 40.0)
        done(b, monday + Duration.ofDays(2), 1 to 70.0)
        done(null, monday + Duration.ofDays(3), 0 to 80.0)
        done(a, monday + Duration.ofDays(4)) // opened, nothing logged
        val now = gym.sessionExercises(session(a, monday + Duration.ofDays(7))).map { it.id }

        assertEquals("Not the heavier ones of the other workouts", listOf(60.0), gym.lastSets(now[0]).map { it.weight })
        assertEquals("Twice in the workout: each has its own", listOf(40.0), gym.lastSets(now[2]).map { it.weight })
        assertTrue("Never done", gym.lastSets(now[1]).isEmpty())
        assertTrue("Nothing before the first session", gym.lastSets(first[0]).isEmpty())
        assertEquals("The comments too, even without a set", listOf("Comment of ${monday + Duration.ofDays(4)}"), gym.lastComments(now[2]).map { it.text })
        end(gym.openSession()!!.id)
        val free = gym.sessionExercises(session(null, monday + Duration.ofDays(8)).also { gym.addToSession(it, listOf(press)) }).single()
        assertTrue("A free workout has no last time", gym.lastSets(free.id).isEmpty())
        assertEquals("An empty session is not 'last done'", mapOf(a to LocalDate.of(2027, 1, 4), b to LocalDate.of(2027, 1, 6)), gym.observeLastDone().first().associate { it.workoutId to it.day })

        val times = gym.observeTimes(press).first()
        assertEquals("Every workout, the last one first", listOf("Free workout A", "Upper B", "Upper A1", "Upper B"), times.filter { it.sets.isNotEmpty() }.map { "${it.name} ${it.label}" })
        assertEquals(listOf(80.0, 70.0, 60.0, 40.0), times.flatMap { it.sets }.map { it.weight })
    }

    @Test fun `an exercise is replaced in the session only, and what was logged stays with the old one`() = runBlocking {
        val (press, row, fly, dip) = listOf("Press", "Row", "Fly", "Dip").map { exercise(it) }
        val workout = workout(listOf(Planned(press, 3), Planned(row, 2)), listOf(Planned(fly, 3)))
        val id = session(workout, monday)
        suspend fun shown() = gym.sessionExercises(id).map { listOf(it.block, it.place, it.exerciseId.toInt(), it.plannedSets) }
        fun row(block: Int, place: Int, exercise: Long, sets: Int) = listOf(block, place, exercise.toInt(), sets)
        val rows = gym.sessionExercises(id).map { it.id }

        gym.replaceExercise(rows[0], dip)
        assertEquals("Its place in the superset, and its sets", listOf(row(0, 0, dip, 3), row(0, 1, row, 2), row(1, 0, fly, 3)), shown())

        gym.logSet(LoggedSet(rows[0], 1, 60.0, KG, reps = 8, loggedAt = monday))
        gym.replaceExercise(rows[0], press)
        assertEquals("One set done, two left for the new one", listOf(row(0, 0, dip, 1), row(0, 1, press, 2), row(0, 2, row, 2), row(1, 0, fly, 3)), shown())

        gym.save(SetComment(rows[2], 1, "Too much pain"))
        gym.replaceExercise(rows[2], dip)
        assertEquals("Not a superset", listOf(row(1, 0, fly, 1), row(2, 0, dip, 3)), shown().takeLast(2))
        assertEquals("Too much pain", gym.comments(rows[2]).single().text)
        assertEquals("The routine does not change", listOf(press, row, fly), gym.plan(workout).flatten().map { it.exerciseId })
    }

    @Test fun `a superset is made and split in the session only, with what was logged`() = runBlocking {
        val (press, row, fly) = listOf("Press", "Row", "Fly").map { exercise(it) }
        val workout = workout(listOf(Planned(press, 3)), listOf(Planned(row, 2)), listOf(Planned(fly, 3)))
        val id = session(workout, monday)
        suspend fun shown() = gym.sessionExercises(id).map { Triple(it.block, it.place, it.exerciseId) }
        val (a, b, c) = gym.sessionExercises(id).map { it.id }
        gym.logSet(LoggedSet(c, 1, 12.0, KG, reps = 10, loggedAt = monday))

        gym.groupInSession(id, a, listOf(a, c))
        assertEquals(listOf(Triple(0, 0, press), Triple(0, 1, fly), Triple(1, 0, row)), shown())
        assertEquals(1, gym.sets(c).size)
        gym.groupInSession(id, a, listOf(c, b))
        assertEquals("The one left out comes just after", listOf(Triple(0, 0, fly), Triple(0, 1, row), Triple(1, 0, press)), shown())
        gym.delete(gym.sessionExercises(id).last()) // the numbers of the blocks may have holes
        gym.groupInSession(id, c, emptyList())
        assertEquals(listOf(Triple(0, 0, fly), Triple(1, 0, row)), shown())
        assertEquals("The routine does not change", listOf(1, 1, 1), gym.plan(workout).map { it.size })
    }

    @Test fun `the records of a session compare with all the workouts before it`() = runBlocking {
        val press = exercise("Press"); val row = exercise("Row")
        val a = workout(listOf(Planned(press, 3)), listOf(Planned(row, 1)))
        suspend fun done(at: Instant, vararg sets: Pair<Double, Int>): Long {
            val id = session(a, at)
            val rows = gym.sessionExercises(id)
            sets.forEachIndexed { i, (weight, reps) -> gym.logSet(LoggedSet(rows[0].id, i + 1, weight, KG, reps = reps, loggedAt = at)) }
            end(id)
            return id
        }
        val first = done(monday, 60.0 to 8)
        val second = done(monday + Duration.ofDays(3), 60.0 to 9, 60.0 to 8, 65.0 to 5)
        val third = done(monday + Duration.ofDays(6), 60.0 to 9)
        assertEquals("The first time beats nothing", emptyMap<Long, Any>(), gym.records(first))
        assertEquals(mapOf(press to listOf(65.0 to 5, 60.0 to 9)), gym.records(second).mapValues { (_, sets) -> sets.map { it.weight to it.reps } })
        assertEquals("The same again is not a record", emptyMap<Long, Any>(), gym.records(third))
    }

    @Test fun `the sets of the finished sessions are counted by day and exercise`() = runBlocking {
        val press = exercise("Press"); val row = exercise("Row")
        val a = workout(listOf(Planned(press, 3)), listOf(Planned(row, 1)), listOf(Planned(press, 1)))
        listOf(monday, monday + Duration.ofDays(2)).forEach { at ->
            val id = session(a, at)
            val (first, _, last) = gym.sessionExercises(id).map { it.id }
            (1..2).forEach { gym.logSet(LoggedSet(first, it, 60.0, KG, reps = 8, loggedAt = at)) }
            gym.logSet(LoggedSet(last, 1, 60.0, KG, reps = 8, loggedAt = at))
            if (at == monday) end(id) // the second one is still open
        }
        assertEquals("Twice in the workout, no set of row", listOf(SetCount(LocalDate.of(2027, 1, 4), press, 3)), gym.observeSetCounts().first())
    }

    @Test fun `the history survives changes to the routines`() = runBlocking {
        val press = exercise("Press"); val row = exercise("Row")
        val workout = workout(listOf(Planned(press, 2)))
        val late = Instant.parse("2027-01-04T23:30:00Z") // already Tuesday in Paris
        val id = session(workout, late)
        fails("two open sessions") { session(workout, late) }
        val done = gym.sessionExercises(id).single()
        gym.logSet(LoggedSet(done.id, 1, 60.0, KG, reps = 8, loggedAt = late))

        gym.setPlan(workout, listOf(listOf(Planned(row, 5))))
        assertEquals("The open session keeps its exercises", listOf(done), gym.sessionExercises(id))
        end(id)
        gym.routines().forEach { gym.delete(it) }

        val session = gym.session(id)!!
        assertEquals(listOf(null, "Upper", LocalDate.of(2027, 1, 5)), listOf(session.workoutId, session.name, session.day))
        assertEquals(1, gym.sets(done.id).size)
        fails("deleting an exercise that has a history") { gym.delete(gym.exercise(press)!!) }
        fails("changing the kind of an exercise that has a history") { gym.update(gym.exercise(press)!!.copy(kind = ExerciseKind.TIMED)) }
        gym.delete(gym.exercise(row)!!)
        assertEquals(listOf("Press"), gym.exercises().map { it.name })
    }

    @Test fun `comments are created, edited and removed, and the pinned ones belong to the exercise`() = runBlocking {
        val press = exercise("Press")
        val workout = workout(listOf(Planned(press, 3)))
        val row = gym.sessionExercises(session(workout, monday)).single().id

        gym.save(SetComment(row, 2, "Pain here"))
        gym.save(SetComment(row, 3, "Not done"))
        gym.save(SetComment(row, 2, "Pain in the left shoulder"))
        assertEquals(listOf(2 to "Pain in the left shoulder", 3 to "Not done"), gym.comments(row).map { it.number to it.text })
        assertTrue("A comment is not a logged set", gym.sets(row).isEmpty())
        gym.save(SetComment(row, 3, " "))
        assertEquals(listOf(2), gym.comments(row).map { it.number })

        gym.save(PinnedComment(press, text = "Seat 4"))
        gym.save(PinnedComment(press, 1, "Slow"))
        gym.save(PinnedComment(press, text = "Seat 5"))
        gym.routines().forEach { gym.delete(it) }
        assertEquals(listOf(0 to "Seat 5", 1 to "Slow"), gym.pinned(press).map { it.setNumber to it.text })
    }
}
