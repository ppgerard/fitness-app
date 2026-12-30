package io.github.ppgerard.mevsme.gym

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation
import io.github.ppgerard.mevsme.data.WeightUnit
import java.time.Instant
import java.time.LocalDate

// Words used in the code:
// - a routine has workouts, a workout has exercises (what you plan);
// - a session is one workout done on one day (what you did).
// The names of the enum values are stored: renaming one needs a migration.

/** What is lifted. With BODYWEIGHT, the weight of a set is optional: added, or a help when negative. */
enum class Load { WEIGHT, BODYWEIGHT }

/** What is counted. */
enum class Count { REPS, TIME }

/** The two choices that say what a set is made of, stored as one word. */
enum class ExerciseKind(val load: Load, val count: Count) {
    WEIGHT(Load.WEIGHT, Count.REPS), BODYWEIGHT(Load.BODYWEIGHT, Count.REPS), WEIGHT_TIMED(Load.WEIGHT, Count.TIME), TIMED(Load.BODYWEIGHT, Count.TIME);

    companion object { fun of(load: Load, count: Count) = entries.first { it.load == load && it.count == count } }
}

enum class Muscle {
    CHEST, FRONT_DELTS, SIDE_DELTS, REAR_DELTS, ROTATOR_CUFF, LATS, UPPER_BACK, TRAPS, LOWER_BACK,
    BICEPS, TRICEPS, FOREARMS, ABS, GLUTES, QUADS, HAMSTRINGS, ADDUCTORS, CALVES,
}

@Entity(tableName = "exercise", indices = [Index("name", unique = true)])
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val kind: ExerciseKind = ExerciseKind.WEIGHT,
    /** Null: the unit of the app. */
    val unit: WeightUnit? = null,
) {
    /** The unit of all its weights on the screen, the past ones too, when the one of the [app] is this one. */
    fun shownIn(app: WeightUnit) = unit ?: app
}

@Entity(
    tableName = "exercise_muscle",
    primaryKeys = ["exerciseId", "muscle"],
    foreignKeys = [ForeignKey(Exercise::class, ["id"], ["exerciseId"], onDelete = ForeignKey.CASCADE)],
)
data class ExerciseMuscle(val exerciseId: Long, val muscle: Muscle, val isPrimary: Boolean)

@Entity(tableName = "routine")
data class Routine(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val position: Int = 0)

@Entity(
    tableName = "routine_workout",
    foreignKeys = [ForeignKey(Routine::class, ["id"], ["routineId"], onDelete = ForeignKey.CASCADE)],
)
data class RoutineWorkout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(index = true) val routineId: Long,
    val name: String,
    val position: Int = 0,
)

/**
 * An exercise planned in a workout. A workout is a list of blocks; a block is one exercise, or several in a superset.
 * [block] and [place] both start at 0: block 0, place 1 is shown as "A2".
 */
@Entity(
    tableName = "routine_exercise",
    primaryKeys = ["workoutId", "block", "place"],
    foreignKeys = [
        ForeignKey(RoutineWorkout::class, ["id"], ["workoutId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exerciseId"], onDelete = ForeignKey.RESTRICT),
    ],
)
data class RoutineExercise(
    val workoutId: Long,
    val block: Int,
    val place: Int,
    @ColumnInfo(index = true) val exerciseId: Long,
    val sets: Int,
)

enum class Sport { GYM, RUN, SWIM }

/**
 * Something done on a day, of any sport: the calendar, the week and the pains know only this. What belongs to one sport is in its own tables.
 * [name] is a copy: the session keeps it when the routine changes or is deleted.
 */
@Entity(
    tableName = "session",
    foreignKeys = [ForeignKey(RoutineWorkout::class, ["id"], ["workoutId"], onDelete = ForeignKey.SET_NULL)],
)
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(index = true) val workoutId: Long?,
    val name: String,
    /** The day where you were, whatever the time zone of the phone later. */
    val day: LocalDate,
    val startedAt: Instant,
    /** Null while the session is open. Only a workout can be. */
    val endedAt: Instant? = null,
    @ColumnInfo(defaultValue = "GYM") val sport: Sport = Sport.GYM,
)

/** An exercise of a session, copied from the routine at the start. [plannedSets] says nothing about what was done. */
@Entity(
    tableName = "session_exercise",
    foreignKeys = [
        ForeignKey(Session::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exerciseId"], onDelete = ForeignKey.RESTRICT),
    ],
)
data class SessionExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(index = true) val sessionId: Long,
    @ColumnInfo(index = true) val exerciseId: Long,
    val block: Int,
    val place: Int,
    val plannedSets: Int,
)

/**
 * A set that was done. A planned set that was not filled in has no row, so it can never be counted.
 * [weight] is in [unit], as entered: it is converted to be shown, never stored converted. On a bodyweight exercise it is the added weight, negative when assisted.
 */
@Entity(
    tableName = "logged_set",
    primaryKeys = ["sessionExerciseId", "number"],
    foreignKeys = [
        ForeignKey(SessionExercise::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class LoggedSet(
    val sessionExerciseId: Long,
    /** From 1. */
    val number: Int,
    val weight: Double? = null,
    val unit: WeightUnit? = null,
    val reps: Int? = null,
    val seconds: Int? = null,
    val rir: Int? = null,
    val loggedAt: Instant,
) {
    /** Why this set cannot be logged on an exercise of this kind, or null when it can. */
    fun problem(kind: ExerciseKind): String? = when {
        number < 1 -> "set numbers start at 1"
        (weight == null) != (unit == null) -> "a weight needs a unit"
        rir != null && rir < 0 -> "RIR is negative"
        kind.count == Count.TIME && (seconds == null || seconds < 1) -> "no time"
        kind.count == Count.TIME && reps != null -> "reps on a timed exercise"
        kind.count == Count.REPS && (reps == null || reps < 1) -> "no reps"
        kind.count == Count.REPS && seconds != null -> "time on an exercise with reps"
        kind.load == Load.WEIGHT && weight == null -> "no weight"
        kind.load == Load.WEIGHT && weight!! < 0 -> "the weight is negative"
        else -> null
    }
}

/** A comment on a set of a session. The set may be one that was not done: "stopped because...". */
@Entity(
    tableName = "set_comment",
    primaryKeys = ["sessionExerciseId", "number"],
    foreignKeys = [
        ForeignKey(SessionExercise::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class SetComment(val sessionExerciseId: Long, val number: Int, val text: String)

/** An exercise of a session with its sets and comments. Read together, so that they change together when a set is removed. */
data class SessionEntry(
    @Embedded val row: SessionExercise,
    @Relation(parentColumns = ["id"], entityColumns = ["sessionExerciseId"]) val sets: List<LoggedSet>,
    @Relation(parentColumns = ["id"], entityColumns = ["sessionExerciseId"]) val comments: List<SetComment>,
) {
    /** The lines to show: the sets planned, and those done beyond. */
    val count get() = maxOf(row.plannedSets, sets.maxOfOrNull { it.number } ?: 0)
}

/** A comment that stays until changed, in all routines: on the exercise when [setNumber] is 0, else on that set. */
@Entity(
    tableName = "pinned_comment",
    primaryKeys = ["exerciseId", "setNumber"],
    foreignKeys = [ForeignKey(Exercise::class, ["id"], ["exerciseId"], onDelete = ForeignKey.CASCADE)],
)
data class PinnedComment(val exerciseId: Long, val setNumber: Int = 0, val text: String)
