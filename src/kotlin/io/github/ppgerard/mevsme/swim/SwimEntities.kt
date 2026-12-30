package io.github.ppgerard.mevsme.swim

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.watch.Outing

/** How you swam, chosen by hand: the watch can be wrong about it. */
enum class Stroke {
    FREESTYLE, BREASTSTROKE, BACKSTROKE, BUTTERFLY, MIXED;
    val label get() = when (this) {
        FREESTYLE -> tr("Freestyle", "Crawl"); BREASTSTROKE -> tr("Breaststroke", "Brasse"); BACKSTROKE -> tr("Backstroke", "Dos"); BUTTERFLY -> tr("Butterfly", "Papillon"); MIXED -> tr("Mixed", "Mixte")
    }
}

/** The totals of a swim. Its day and its start are in its session. [seconds] is the time spent swimming, without the rests at the wall. */
@Entity(tableName = "swim", foreignKeys = [ForeignKey(Session::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
data class Swim(
    @PrimaryKey val sessionId: Long,
    val metres: Double,
    val seconds: Int,
    /** The length of the pool in metres, when the watch tells it. */
    val pool: Double? = null,
    /** Null as long as it was not chosen. */
    val stroke: Stroke? = null,
)

/** The file of the watch, compressed, as for a run. */
@Entity(tableName = "swim_file", foreignKeys = [ForeignKey(Swim::class, ["sessionId"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
class SwimFile(@PrimaryKey val sessionId: Long, val file: ByteArray)

/** The best time of a swim over a distance of [SWIM_DISTANCES]. */
@Entity(tableName = "swim_best", primaryKeys = ["sessionId", "metres"], foreignKeys = [ForeignKey(Swim::class, ["sessionId"], ["sessionId"], onDelete = ForeignKey.CASCADE)])
data class SwimBest(val sessionId: Long, @ColumnInfo(index = true) val metres: Int, val seconds: Double)

data class PastSwim(@Embedded override val session: Session, @Embedded val swim: Swim) : Outing {
    override val metres get() = swim.metres
    override val seconds get() = swim.seconds
}

/** The distances with a best time: those of the races in a pool, and 1000 m. */
val SWIM_DISTANCES = listOf(50, 100, 200, 400, 800, 1000, 1500)
