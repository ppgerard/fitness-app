package io.github.ppgerard.mevsme.data

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.withWriteTransaction
import androidx.sqlite.driver.AndroidSQLiteDriver
import io.github.ppgerard.mevsme.body.BodyDao
import io.github.ppgerard.mevsme.body.BodyWeight
import io.github.ppgerard.mevsme.body.Pain
import io.github.ppgerard.mevsme.body.PainAnswer
import io.github.ppgerard.mevsme.body.Relapse
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.LibraryExercise
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.PinnedComment
import io.github.ppgerard.mevsme.gym.Routine
import io.github.ppgerard.mevsme.gym.RoutineExercise
import io.github.ppgerard.mevsme.gym.RoutineWorkout
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.SessionExercise
import io.github.ppgerard.mevsme.gym.SetComment
import io.github.ppgerard.mevsme.run.Run
import io.github.ppgerard.mevsme.run.RunBest
import io.github.ppgerard.mevsme.run.RunDao
import io.github.ppgerard.mevsme.run.RunFile
import io.github.ppgerard.mevsme.run.RunHeart
import io.github.ppgerard.mevsme.swim.Swim
import io.github.ppgerard.mevsme.swim.SwimBest
import io.github.ppgerard.mevsme.swim.SwimDao
import io.github.ppgerard.mevsme.swim.SwimFile
import io.github.ppgerard.mevsme.watch.Fetched
import io.github.ppgerard.mevsme.watch.FetchedDao
import java.time.Instant
import java.time.LocalDate

/** Every change of a table raises [AppDatabase.VERSION] and needs a migration, covered by UpgradeTest. */
@Database(
    version = AppDatabase.VERSION,
    entities = [
        Settings::class,
        Exercise::class, ExerciseMuscle::class,
        Routine::class, RoutineWorkout::class, RoutineExercise::class,
        Session::class, SessionExercise::class, LoggedSet::class,
        SetComment::class, PinnedComment::class,
        BodyWeight::class, Pain::class, PainAnswer::class, Relapse::class,
        Run::class, RunFile::class, RunBest::class, RunHeart::class,
        Swim::class, SwimFile::class, SwimBest::class,
        Fetched::class,
    ],
    autoMigrations = [
        AutoMigration(1, 2), // adds the comments
        AutoMigration(2, 3), // adds the rest countdown and the date of the last export to the settings
        AutoMigration(3, 4), // adds the theme to the settings
        AutoMigration(4, 5), // no change of the tables: a kind of exercise, WEIGHT_TIMED, that older versions of the app cannot read
        AutoMigration(5, 6), // adds the body weight
        AutoMigration(6, 7), // adds the pains
        AutoMigration(7, 8), // adds the runs, and their sport to the sessions
        AutoMigration(8, 9), // adds the highest heart rate to the settings
        AutoMigration(9, 10), // adds the trails and the outline of the runs, the map and the hidden tabs to the settings
        AutoMigration(10, 11), // adds the swims
        AutoMigration(11, 12), // adds the relapses, and their tracker to the settings
        AutoMigration(12, 13), // adds the reason and the urges held to the settings
        AutoMigration(13, 14), // adds the heart rate zones of the watch to the runs
        AutoMigration(14, 15), // adds what was read from intervals.icu
    ],
)
@ColumnTypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun settings(): SettingsDao
    abstract fun gym(): GymDao
    abstract fun body(): BodyDao
    abstract fun run(): RunDao
    abstract fun swim(): SwimDao
    abstract fun fetched(): FetchedDao

    companion object {
        const val VERSION = 15
        const val FILE = "mevsme.db"

        /** A missing migration makes the app stop, never wipe: no destructive fallback here. */
        fun open(context: Context, name: String = FILE): AppDatabase =
            Room.databaseBuilder<AppDatabase>(context, name).setDriver(AndroidSQLiteDriver()).build()
    }
}

/** Fills a new database with the common exercises. The settings row marks it as filled: what you delete stays deleted. */
suspend fun AppDatabase.fillIfNew(library: () -> List<LibraryExercise>) = withWriteTransaction {
    if (settings().stored() == null) {
        library().forEach { gym().save(it.exercise, it.primary, it.secondary) }
        settings().save(Settings())
    }
}

class Converters {
    @ColumnTypeConverter fun toMillis(instant: Instant?): Long? = instant?.toEpochMilli()
    @ColumnTypeConverter fun toInstant(millis: Long?): Instant? = millis?.let(Instant::ofEpochMilli)
    @ColumnTypeConverter fun toText(day: LocalDate?): String? = day?.toString()
    @ColumnTypeConverter fun toDay(text: String?): LocalDate? = text?.let(LocalDate::parse)
}
