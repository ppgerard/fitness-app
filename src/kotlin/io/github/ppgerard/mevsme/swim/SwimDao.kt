package io.github.ppgerard.mevsme.swim

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.watch.Best
import io.github.ppgerard.mevsme.watch.Imported
import io.github.ppgerard.mevsme.watch.readActivity
import io.github.ppgerard.mevsme.watch.unpacked
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** The best time over a distance in one stroke. Null: the swims whose stroke was not chosen. */
data class StrokeBest(@Embedded val best: Best, val stroke: Stroke?)

@Dao
interface SwimDao {
    @Insert suspend fun insert(session: Session): Long
    @Insert suspend fun insert(swim: Swim)
    @Insert suspend fun insert(file: SwimFile)
    @Insert suspend fun insertBests(bests: List<SwimBest>)
    @Query("SELECT id FROM session WHERE sport = 'SWIM' AND startedAt = :start") suspend fun startedAt(start: Instant): Long?
    @Query("SELECT file FROM swim_file WHERE sessionId = :id") suspend fun file(id: Long): ByteArray?
    @Query("SELECT * FROM session s JOIN swim w ON w.sessionId = s.id ORDER BY s.startedAt DESC") fun observeSwims(): Flow<List<PastSwim>>
    @Query("SELECT * FROM session s JOIN swim w ON w.sessionId = s.id WHERE s.id = :id") fun observeSwim(id: Long): Flow<PastSwim?>
    @Query("UPDATE swim SET stroke = :stroke WHERE sessionId = :id") suspend fun setStroke(id: Long, stroke: Stroke?)

    /** The best time at each distance in each stroke, the shortest distance first. The other columns are those of the row that holds the minimum. */
    @Query("SELECT b.metres, MIN(b.seconds) AS seconds, b.sessionId, s.day, w.stroke FROM swim_best b JOIN session s ON s.id = b.sessionId JOIN swim w ON w.sessionId = b.sessionId GROUP BY w.stroke, b.metres ORDER BY b.metres")
    fun observeBests(): Flow<List<StrokeBest>>

    /** A swim is known by its start: the same file twice gives one swim. */
    @Transaction
    suspend fun add(lengths: Lengths, file: ByteArray): Imported {
        startedAt(lengths.start)?.let { return Imported(it, Sport.SWIM, false) }
        val end = lengths.start.plusSeconds(lengths.seconds.toLong())
        val id = insert(Session(workoutId = null, name = SWIM_NAME, day = lengths.start.atZone(lengths.zone).toLocalDate(), startedAt = lengths.start, endedAt = end, sport = Sport.SWIM))
        insert(Swim(id, lengths.metres, lengths.moving, lengths.pool))
        insert(SwimFile(id, file))
        insertBests(SWIM_DISTANCES.mapNotNull { metres -> lengths.best(metres)?.let { SwimBest(id, metres, it) } })
        return Imported(id, Sport.SWIM, true)
    }
}

const val SWIM_NAME = "Swim"

/** The details of a swim, read again from its file. */
suspend fun AppDatabase.lengths(id: Long, phone: ZoneId): Lengths? = withContext(Dispatchers.Default) {
    swim().file(id)?.let { readSwim(readActivity(unpacked(it)), phone) }
}
