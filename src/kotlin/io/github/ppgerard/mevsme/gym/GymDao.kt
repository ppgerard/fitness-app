package io.github.ppgerard.mevsme.gym

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import io.github.ppgerard.mevsme.run.Run
import io.github.ppgerard.mevsme.swim.Swim
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** A set taken out of a session, with what was logged and said, to put it back. */
data class RemovedSet(val sessionExerciseId: Long, val number: Int, val set: LoggedSet?, val comment: SetComment?)

/** A finished session of any sport: with its [run], or with its number of logged sets and the names of the exercises done. */
data class PastSession(@Embedded val session: Session, @Embedded val run: Run?, @Embedded(prefix = "swim_") val swim: Swim?, val sets: Int, val exercises: String?)

data class LastDone(val workoutId: Long, val day: LocalDate)

/** One time an exercise was done: the [name] of the workout, and its place in it. */
data class PastExercise(
    @Embedded val row: SessionExercise,
    val name: String, val day: LocalDate,
    val blocksBefore: Int, val placesBefore: Int, val blockSize: Int,
    @Relation(parentColumns = ["id"], entityColumns = ["sessionExerciseId"]) val sets: List<LoggedSet>,
    @Relation(parentColumns = ["id"], entityColumns = ["sessionExerciseId"]) val comments: List<SetComment>,
) {
    val entry get() = SessionEntry(row, sets, comments)
    val label get() = label(blocksBefore, placesBefore, blockSize)
}

/** The name of a workout started empty. */
const val FREE_WORKOUT = "Free workout"

@Dao
interface GymDao {
    // Exercises
    @Insert suspend fun insert(exercise: Exercise): Long
    @Update suspend fun updateRow(exercise: Exercise)
    /** Fails when the exercise is in a routine or in the history. */
    @Delete suspend fun delete(exercise: Exercise)
    @Query("SELECT * FROM exercise WHERE id = :id") suspend fun exercise(id: Long): Exercise?
    @Query("SELECT * FROM exercise WHERE id = :id") fun observeExercise(id: Long): Flow<Exercise?>
    @Query("SELECT * FROM exercise ORDER BY name") suspend fun exercises(): List<Exercise>
    @Query("SELECT * FROM exercise ORDER BY name") fun observeExercises(): Flow<List<Exercise>>
    @Query("SELECT * FROM exercise_muscle") fun observeMuscles(): Flow<List<ExerciseMuscle>>
    @Query("SELECT * FROM exercise WHERE name = :name") suspend fun exerciseNamed(name: String): Exercise?
    @Query("SELECT EXISTS (SELECT 1 FROM routine_exercise WHERE exerciseId = :exerciseId)") suspend fun isPlanned(exerciseId: Long): Boolean
    @Query("SELECT EXISTS (SELECT 1 FROM session_exercise WHERE exerciseId = :exerciseId)") suspend fun isInSession(exerciseId: Long): Boolean
    @Query("SELECT * FROM exercise_muscle WHERE exerciseId = :exerciseId") suspend fun muscles(exerciseId: Long): List<ExerciseMuscle>
    @Query("DELETE FROM exercise_muscle WHERE exerciseId = :exerciseId") suspend fun clearMuscles(exerciseId: Long)
    @Insert suspend fun insertMuscles(muscles: List<ExerciseMuscle>)
    @Query("SELECT EXISTS (SELECT 1 FROM logged_set s JOIN session_exercise e ON e.id = s.sessionExerciseId WHERE e.exerciseId = :exerciseId)")
    suspend fun hasHistory(exerciseId: Long): Boolean

    /** The kind is fixed once sets are logged: they would no longer have a meaning. */
    @Transaction
    suspend fun update(exercise: Exercise) {
        val before = requireNotNull(exercise(exercise.id)) { "No such exercise" }
        require(before.kind == exercise.kind || !hasHistory(exercise.id)) { "The kind cannot change: sets are logged" }
        updateRow(exercise)
    }

    @Transaction
    suspend fun setMuscles(exerciseId: Long, primary: Set<Muscle>, secondary: Set<Muscle>) {
        clearMuscles(exerciseId)
        insertMuscles(primary.map { ExerciseMuscle(exerciseId, it, true) } + (secondary - primary).map { ExerciseMuscle(exerciseId, it, false) })
    }

    /** Creates the exercise when its id is 0, else edits it. */
    @Transaction
    suspend fun save(exercise: Exercise, primary: Set<Muscle>, secondary: Set<Muscle>): Long {
        val id = if (exercise.id == 0L) insert(exercise) else exercise.id.also { update(exercise) }
        setMuscles(id, primary, secondary)
        return id
    }

    // Routines
    @Insert suspend fun insert(routine: Routine): Long
    @Update suspend fun update(routine: Routine)
    @Delete suspend fun delete(routine: Routine)
    @Query("SELECT * FROM routine ORDER BY position, id") suspend fun routines(): List<Routine>
    @Query("SELECT * FROM routine ORDER BY position, id") fun observeRoutines(): Flow<List<Routine>>
    @Query("SELECT * FROM routine_workout ORDER BY position, id") fun observeWorkouts(): Flow<List<RoutineWorkout>>
    @Query("SELECT * FROM routine_exercise ORDER BY workoutId, block, place") fun observePlans(): Flow<List<RoutineExercise>>
    @Insert suspend fun insert(workout: RoutineWorkout): Long
    @Update suspend fun update(workout: RoutineWorkout)
    @Delete suspend fun delete(workout: RoutineWorkout)
    @Query("SELECT * FROM routine_workout WHERE id = :id") suspend fun workout(id: Long): RoutineWorkout?
    @Query("SELECT * FROM routine_workout WHERE routineId = :routineId ORDER BY position, id") suspend fun workouts(routineId: Long): List<RoutineWorkout>
    @Query("SELECT * FROM routine_exercise WHERE workoutId = :workoutId ORDER BY block, place") suspend fun plannedRows(workoutId: Long): List<RoutineExercise>
    @Query("DELETE FROM routine_exercise WHERE workoutId = :workoutId") suspend fun clearPlan(workoutId: Long)
    @Insert suspend fun insertPlan(rows: List<RoutineExercise>)

    /** The blocks of a workout, in order. A block of several exercises is a superset. */
    suspend fun plan(workoutId: Long): Plan = plannedRows(workoutId).toPlan()

    @Transaction
    suspend fun addRoutine(name: String): Long = insert(Routine(name = name, position = (routines().maxOfOrNull { it.position } ?: -1) + 1))

    @Transaction
    suspend fun addWorkout(routineId: Long, name: String): Long =
        insert(RoutineWorkout(routineId = routineId, name = name, position = (workouts(routineId).maxOfOrNull { it.position } ?: -1) + 1))

    @Transaction
    suspend fun moveWorkout(routineId: Long, from: Int, to: Int) {
        val workouts = workouts(routineId).toMutableList()
        if (from !in workouts.indices || to !in workouts.indices) return
        workouts.add(to, workouts.removeAt(from))
        workouts.forEachIndexed { i, it -> update(it.copy(position = i)) }
    }

    @Transaction
    suspend fun setPlan(workoutId: Long, blocks: Plan) {
        require(blocks.all { block -> block.isNotEmpty() && block.all { it.sets >= 1 } }) { "Empty block or no set" }
        clearPlan(workoutId)
        insertPlan(blocks.flatMapIndexed { b, block -> block.mapIndexed { p, it -> RoutineExercise(workoutId, b, p, it.exerciseId, it.sets) } })
    }

    /** A workout changed on its screen: its name and its exercises, at once. */
    @Transaction
    suspend fun save(workout: RoutineWorkout, plan: Plan) {
        update(workout)
        setPlan(workout.id, plan)
    }

    /** When each workout was last done. A session without any logged set does not count. */
    @Query(
        """SELECT s.workoutId, MAX(s.day) AS day FROM session s JOIN routine_workout w ON w.id = s.workoutId
        WHERE EXISTS
            (SELECT 1 FROM logged_set l JOIN session_exercise e ON e.id = l.sessionExerciseId WHERE e.sessionId = s.id)
        GROUP BY s.workoutId""",
    )
    fun observeLastDone(): Flow<List<LastDone>>

    // Sessions
    @Insert suspend fun insert(session: Session): Long
    @Query("SELECT id FROM session WHERE endedAt IS NOT NULL ORDER BY startedAt DESC LIMIT 1") fun observeLastFinished(): Flow<Long?>
    @Query("SELECT COUNT(*) FROM session") suspend fun sessionCount(): Int
    @Query("SELECT MAX(day) FROM session") suspend fun lastDay(): LocalDate?
    @Update suspend fun update(session: Session)
    @Delete suspend fun delete(session: Session)
    @Query("SELECT * FROM session WHERE id = :id") suspend fun session(id: Long): Session?
    @Query("SELECT * FROM session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1") suspend fun openSession(): Session?
    @Query("SELECT * FROM session WHERE id = :id") fun observeSession(id: Long): Flow<Session?>
    @Query("SELECT * FROM session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1") fun observeOpenSession(): Flow<Session?>
    @Transaction @Query("SELECT * FROM session_exercise WHERE sessionId = :sessionId ORDER BY block, place") fun observeEntries(sessionId: Long): Flow<List<SessionEntry>>
    @Transaction @Query("SELECT * FROM session_exercise WHERE id = :sessionExerciseId") suspend fun entry(sessionExerciseId: Long): SessionEntry?
    /** The finished sessions, the last one first. */
    @Query(
        """SELECT s.*, r.*,
            w.sessionId AS swim_sessionId, w.metres AS swim_metres, w.seconds AS swim_seconds, w.pool AS swim_pool, w.stroke AS swim_stroke,
            (SELECT COUNT(*) FROM logged_set l JOIN session_exercise e ON e.id = l.sessionExerciseId WHERE e.sessionId = s.id) AS sets,
            (SELECT GROUP_CONCAT(name, ', ') FROM
                (SELECT x.name FROM session_exercise e JOIN exercise x ON x.id = e.exerciseId
                 WHERE e.sessionId = s.id AND EXISTS (SELECT 1 FROM logged_set l WHERE l.sessionExerciseId = e.id) ORDER BY e.block, e.place)) AS exercises
        FROM session s LEFT JOIN run r ON r.sessionId = s.id LEFT JOIN swim w ON w.sessionId = s.id WHERE s.endedAt IS NOT NULL ORDER BY s.startedAt DESC""",
    )
    fun observePast(): Flow<List<PastSession>>
    @Query(
        """SELECT s.day, e.exerciseId, COUNT(*) AS sets FROM logged_set l JOIN session_exercise e ON e.id = l.sessionExerciseId JOIN session s ON s.id = e.sessionId
        WHERE s.endedAt IS NOT NULL GROUP BY s.id, e.exerciseId""",
    )
    fun observeSetCounts(): Flow<List<SetCount>>
    @Insert suspend fun insertSessionExercises(rows: List<SessionExercise>)
    @Delete suspend fun delete(exercise: SessionExercise)
    @Update suspend fun update(exercise: SessionExercise)
    @Query("UPDATE session_exercise SET plannedSets = :sets WHERE id = :id") suspend fun setPlannedSets(id: Long, sets: Int)
    @Query("UPDATE session SET endedAt = :now WHERE id = :id") suspend fun finish(id: Long, now: Instant)
    @Query("SELECT * FROM session_exercise WHERE sessionId = :sessionId ORDER BY block, place") suspend fun sessionExercises(sessionId: Long): List<SessionExercise>

    /** Starts a workout of a routine, or an empty one when [workoutId] is null. */
    @Transaction
    suspend fun startSession(workoutId: Long?, now: Instant, zone: ZoneId): Long {
        check(openSession() == null) { "A session is already open" }
        val name = if (workoutId == null) FREE_WORKOUT else requireNotNull(workout(workoutId)) { "No such workout" }.name
        val id = insert(Session(workoutId = workoutId, name = name, day = now.atZone(zone).toLocalDate(), startedAt = now))
        if (workoutId != null) insertSessionExercises(plannedRows(workoutId).map { SessionExercise(0, id, it.exerciseId, it.block, it.place, it.sets) })
        return id
    }

    /**
     * Another exercise takes the place of this one, in this session only. What was already logged or said stays with the
     * old one: the new one then comes just after it, for the sets left.
     */
    @Transaction
    suspend fun replaceExercise(sessionExerciseId: Long, exerciseId: Long) {
        val old = entry(sessionExerciseId) ?: return
        val row = old.row
        if (old.sets.isEmpty() && old.comments.isEmpty()) return update(row.copy(exerciseId = exerciseId))
        val rows = sessionExercises(row.sessionId)
        val superset = rows.count { it.block == row.block } > 1
        val new = SessionExercise(0, row.sessionId, exerciseId, if (superset) row.block else row.block + 1, if (superset) row.place + 1 else 0, maxOf(1, old.count - old.sets.size))
        if (superset) rows.filter { it.block == row.block && it.place > row.place }.forEach { update(it.copy(place = it.place + 1)) }
        else rows.filter { it.block > row.block }.forEach { update(it.copy(block = it.block + 1)) }
        setPlannedSets(row.id, (old.sets.map { it.number } + old.comments.map { it.number }).max())
        insertSessionExercises(listOf(new))
    }

    /** Makes a superset of the [chosen] exercises of a session, as [grouped] does. The routine does not change. */
    @Transaction
    suspend fun groupInSession(sessionId: Long, from: Long, chosen: List<Long>) {
        val rows = sessionExercises(sessionId).associateBy { it.id }
        rows.values.groupBy { it.block }.values.map { block -> block.map { it.id } }.grouped(from, chosen).forEachIndexed { b, block ->
            block.forEachIndexed { p, id -> rows.getValue(id).let { if (it.block != b || it.place != p) update(it.copy(block = b, place = p)) } }
        }
    }

    /** Adds exercises to this session only: the routine does not change. */
    @Transaction
    suspend fun addToSession(sessionId: Long, exerciseIds: List<Long>) {
        val block = (sessionExercises(sessionId).maxOfOrNull { it.block } ?: -1) + 1
        insertSessionExercises(exerciseIds.mapIndexed { i, it -> SessionExercise(0, sessionId, it, block + i, 0, DEFAULT_SETS) })
    }

    // Sets
    @Upsert suspend fun saveSetRow(set: LoggedSet)
    @Query("SELECT x.kind FROM exercise x JOIN session_exercise e ON e.exerciseId = x.id WHERE e.id = :sessionExerciseId")
    suspend fun kindOf(sessionExerciseId: Long): ExerciseKind?
    @Query("DELETE FROM logged_set WHERE sessionExerciseId = :sessionExerciseId AND number = :number")
    suspend fun deleteSet(sessionExerciseId: Long, number: Int)
    @Query("SELECT * FROM logged_set WHERE sessionExerciseId = :sessionExerciseId ORDER BY number")
    suspend fun sets(sessionExerciseId: Long): List<LoggedSet>

    @Query("DELETE FROM logged_set WHERE sessionExerciseId = :sessionExerciseId") suspend fun clearSets(sessionExerciseId: Long)
    @Query("DELETE FROM set_comment WHERE sessionExerciseId = :sessionExerciseId") suspend fun clearComments(sessionExerciseId: Long)

    /** Adds a line at the end, in this session only. */
    @Transaction
    suspend fun addSet(sessionExerciseId: Long) { entry(sessionExerciseId)?.let { setPlannedSets(sessionExerciseId, it.count + 1) } }

    /** Takes a set out of this session only: the next ones move up. The only set of an exercise stays, and null is returned. */
    @Transaction
    suspend fun removeSet(sessionExerciseId: Long, number: Int): RemovedSet? {
        val entry = entry(sessionExerciseId)?.takeIf { it.count > 1 && number in 1..it.count } ?: return null
        renumber(entry, entry.count - 1) { if (it == number) null else if (it > number) it - 1 else it }
        return RemovedSet(sessionExerciseId, number, entry.sets.find { it.number == number }, entry.comments.find { it.number == number })
    }

    @Transaction
    suspend fun putBack(removed: RemovedSet) {
        val entry = entry(removed.sessionExerciseId) ?: return
        renumber(entry, entry.count + 1) { if (it >= removed.number) it + 1 else it }
        removed.set?.let { saveSetRow(it) }
        removed.comment?.let { saveRow(it) }
    }

    /** Gives the sets and their comments other numbers. Those that get none are deleted. */
    @Transaction
    suspend fun renumber(entry: SessionEntry, planned: Int, change: (Int) -> Int?) {
        clearSets(entry.row.id)
        clearComments(entry.row.id)
        entry.sets.forEach { set -> change(set.number)?.let { saveSetRow(set.copy(number = it)) } }
        entry.comments.forEach { comment -> change(comment.number)?.let { saveRow(comment.copy(number = it)) } }
        setPlannedSets(entry.row.id, planned)
    }

    /** Logs a set, or replaces the one with the same number. */
    @Transaction
    suspend fun logSet(set: LoggedSet) {
        val kind = requireNotNull(kindOf(set.sessionExerciseId)) { "No such exercise in a session" }
        set.problem(kind)?.let { throw IllegalArgumentException(it) }
        saveSetRow(set)
    }

    /**
     * The sets of this exercise the last time it was done in the same workout: first or last in the workout, it is not the
     * same effort. A free workout has no last time. Twice in the workout, the nearest place counts.
     */
    @Query(
        """SELECT x.* FROM logged_set x WHERE x.sessionExerciseId =
            (SELECT e.id FROM session_exercise mine JOIN session now ON now.id = mine.sessionId
                JOIN session s ON s.workoutId = now.workoutId AND s.startedAt < now.startedAt
                JOIN session_exercise e ON e.sessionId = s.id AND e.exerciseId = mine.exerciseId
             WHERE mine.id = :sessionExerciseId AND EXISTS (SELECT 1 FROM logged_set l WHERE l.sessionExerciseId = e.id)
             ORDER BY s.startedAt DESC, ABS(e.block - mine.block), ABS(e.place - mine.place) LIMIT 1)
        ORDER BY x.number""",
    )
    suspend fun lastSets(sessionExerciseId: Long): List<LoggedSet>

    /** All the sets of an exercise done before a time, in any workout. */
    @Query(
        """SELECT l.* FROM logged_set l JOIN session_exercise e ON e.id = l.sessionExerciseId JOIN session s ON s.id = e.sessionId
        WHERE e.exerciseId = :exerciseId AND s.startedAt < :before""",
    )
    suspend fun setsBefore(exerciseId: Long, before: Instant): List<LoggedSet>

    /** The records beaten in a session, by exercise, in the order of the session. */
    @Transaction
    suspend fun records(sessionId: Long): Map<Long, List<LoggedSet>> {
        val session = session(sessionId) ?: return emptyMap()
        return sessionExercises(sessionId).groupBy { it.exerciseId }
            .mapValues { (exercise, rows) -> records(rows.flatMap { sets(it.id) }, setsBefore(exercise, session.startedAt)) }.filterValues { it.isNotEmpty() }
    }

    /** Each time an exercise was done, the last one first. The open session is not over: it is left out. */
    @Transaction
    @Query(
        """SELECT e.*, s.name AS name, s.day AS day,
            (SELECT COUNT(DISTINCT o.block) FROM session_exercise o WHERE o.sessionId = e.sessionId AND o.block < e.block) AS blocksBefore,
            (SELECT COUNT(*) FROM session_exercise o WHERE o.sessionId = e.sessionId AND o.block = e.block AND o.place < e.place) AS placesBefore,
            (SELECT COUNT(*) FROM session_exercise o WHERE o.sessionId = e.sessionId AND o.block = e.block) AS blockSize
        FROM session_exercise e JOIN session s ON s.id = e.sessionId
        WHERE e.exerciseId = :exerciseId AND s.endedAt IS NOT NULL
            AND (EXISTS (SELECT 1 FROM logged_set l WHERE l.sessionExerciseId = e.id)
                OR EXISTS (SELECT 1 FROM set_comment c WHERE c.sessionExerciseId = e.id))
        ORDER BY s.startedAt DESC, e.block, e.place""",
    )
    fun observeTimes(exerciseId: Long): Flow<List<PastExercise>>

    // Comments. An empty text removes the comment.
    @Upsert suspend fun saveRow(comment: SetComment)
    @Delete suspend fun deleteRow(comment: SetComment)
    @Query("SELECT * FROM set_comment WHERE sessionExerciseId = :sessionExerciseId ORDER BY number")
    suspend fun comments(sessionExerciseId: Long): List<SetComment>
    @Upsert suspend fun saveRow(comment: PinnedComment)
    @Delete suspend fun deleteRow(comment: PinnedComment)
    @Query("SELECT * FROM pinned_comment WHERE exerciseId = :exerciseId ORDER BY setNumber")
    suspend fun pinned(exerciseId: Long): List<PinnedComment>

    @Query("SELECT * FROM pinned_comment") fun observePinned(): Flow<List<PinnedComment>>

    /** The comments of the last time, as [lastSets], even when no set was done: "too much pain". */
    @Query(
        """SELECT x.* FROM set_comment x WHERE x.sessionExerciseId =
            (SELECT e.id FROM session_exercise mine JOIN session now ON now.id = mine.sessionId
                JOIN session s ON s.workoutId = now.workoutId AND s.startedAt < now.startedAt
                JOIN session_exercise e ON e.sessionId = s.id AND e.exerciseId = mine.exerciseId
             WHERE mine.id = :sessionExerciseId AND (EXISTS (SELECT 1 FROM logged_set l WHERE l.sessionExerciseId = e.id)
                OR EXISTS (SELECT 1 FROM set_comment c WHERE c.sessionExerciseId = e.id))
             ORDER BY s.startedAt DESC, ABS(e.block - mine.block), ABS(e.place - mine.place) LIMIT 1)
        ORDER BY x.number""",
    )
    suspend fun lastComments(sessionExerciseId: Long): List<SetComment>

    suspend fun save(comment: SetComment) = if (comment.text.isBlank()) deleteRow(comment) else saveRow(comment)
    suspend fun save(comment: PinnedComment) = if (comment.text.isBlank()) deleteRow(comment) else saveRow(comment)
}

/** The rows of one workout, in order, as blocks. */
fun List<RoutineExercise>.toPlan(): Plan = groupBy { it.block }.values.map { rows -> rows.map { Planned(it.exerciseId, it.sets) } }
