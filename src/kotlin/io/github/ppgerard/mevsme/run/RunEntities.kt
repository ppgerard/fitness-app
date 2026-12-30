package io.github.ppgerard.mevsme.run

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.watch.Outing

/** The totals of a run. Its day and its start are in its session. [seconds] is the time in motion. */
@Entity(tableName = "run", foreignKeys = [ForeignKey(Session::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
data class Run(
    @PrimaryKey val sessionId: Long,
    val metres: Double,
    val seconds: Int,
    val heart: Int? = null,
    val maxHeart: Int? = null,
    /** Steps per minute, of both legs. */
    val cadence: Int? = null,
    val ascent: Int? = null,
    val calories: Int? = null,
    /** The longest distance in 6 minutes. */
    val sixMinutes: Double? = null,
    /** These 6 minutes were a test, run as fast as possible: they give the VMA. */
    val isTest: Boolean = false,
    /** Off the road. The hills and the ground change the pace: it counts in the totals, not in the best times nor the VMA. */
    @ColumnInfo(defaultValue = "0") val isTrail: Boolean = false,
    /** The [outline] of the route, for the lists. Empty without positions, null as long as it was not read from the file. */
    val outline: String? = null,
    /** Where the heart rate zones set on the watch start, as [zonesText]. Empty when it does not tell them, null as long as they were not read from the file. */
    val zones: String? = null,
)

/** The file of the watch, compressed. Kept whole: the details of a run are read from it, and nothing it says is lost. */
@Entity(tableName = "run_file", foreignKeys = [ForeignKey(Run::class, ["sessionId"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
class RunFile(@PrimaryKey val sessionId: Long, val file: ByteArray)

/** The best time of a run over a distance of [DISTANCES]. */
@Entity(tableName = "run_best", primaryKeys = ["sessionId", "metres"], foreignKeys = [ForeignKey(Run::class, ["sessionId"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
data class RunBest(val sessionId: Long, @ColumnInfo(index = true) val metres: Int, val seconds: Double)

/** The time in motion spent at a heart rate. The zones can then change without reading the files again. */
@Entity(tableName = "run_heart", primaryKeys = ["sessionId", "bpm"], foreignKeys = [ForeignKey(Run::class, ["sessionId"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
data class RunHeart(val sessionId: Long, val bpm: Int, val seconds: Double)

data class HeartTime(val bpm: Int, val seconds: Double)

data class PastRun(@Embedded override val session: Session, @Embedded val run: Run) : Outing {
    override val metres get() = run.metres
    override val seconds get() = run.seconds
}

/** The distances with a best time. The half marathon and the marathon are longer by a few metres, to be whole. */
val DISTANCES = listOf(400, 1000, 3000, 5000, 10_000, 21_098, 42_195)
