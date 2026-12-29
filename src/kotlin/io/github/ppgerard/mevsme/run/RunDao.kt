package io.github.ppgerard.mevsme.run

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.Sport
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.ZoneId
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** What became of a file: the run it gave, or [isNew] false when the run was already there. */
data class Imported(val id: Long, val isNew: Boolean)

@Dao
interface RunDao {
    @Insert suspend fun insert(session: Session): Long
    @Insert suspend fun insert(run: Run)
    @Insert suspend fun insert(file: RunFile)
    @Insert suspend fun insertBests(bests: List<RunBest>)
    @Insert suspend fun insertHearts(hearts: List<RunHeart>)
    @Query("SELECT id FROM session WHERE sport = 'RUN' AND startedAt = :start") suspend fun startedAt(start: Instant): Long?
    @Query("SELECT file FROM run_file WHERE sessionId = :id") suspend fun file(id: Long): ByteArray?
    @Query("SELECT * FROM session s JOIN run r ON r.sessionId = s.id ORDER BY s.startedAt DESC") fun observeRuns(): Flow<List<PastRun>>
    @Query("SELECT * FROM session s JOIN run r ON r.sessionId = s.id WHERE s.id = :id") fun observeRun(id: Long): Flow<PastRun?>

    /** A run is known by its start: the same file twice gives one run. */
    @Transaction
    suspend fun add(track: Track, file: ByteArray): Imported {
        startedAt(track.start)?.let { return Imported(it, false) }
        val end = track.start.plusSeconds(track.seconds.toLong())
        val id = insert(Session(workoutId = null, name = RUN_NAME, day = track.start.atZone(track.zone).toLocalDate(), startedAt = track.start, endedAt = end, sport = Sport.RUN))
        insert(Run(id, track.metres, track.moving, track.heart, track.maxHeart, track.cadence, track.ascent, track.calories, track.farthest(360)))
        insert(RunFile(id, file))
        insertBests(DISTANCES.mapNotNull { metres -> track.best(metres.toDouble())?.let { RunBest(id, metres, it) } })
        insertHearts(track.hearts().map { (bpm, seconds) -> RunHeart(id, bpm, seconds) })
        return Imported(id, true)
    }
}

const val RUN_NAME = "Run"

/** Reads the file of a watch and stores its run. Fails with [UnreadableFile] when it holds none. */
suspend fun AppDatabase.importRun(bytes: ByteArray, phone: ZoneId): Imported = withContext(Dispatchers.Default) {
    val packed = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()
    run().add(readRun(bytes, phone), packed)
}

/** The details of a run, read again from its file. */
suspend fun AppDatabase.track(id: Long, phone: ZoneId): Track? = withContext(Dispatchers.Default) {
    run().file(id)?.let { packed -> readRun(GZIPInputStream(packed.inputStream()).use { it.readBytes() }, phone) }
}
