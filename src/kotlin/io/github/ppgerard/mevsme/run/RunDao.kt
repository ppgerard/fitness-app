package io.github.ppgerard.mevsme.run

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.watch.Best
import io.github.ppgerard.mevsme.watch.Imported
import io.github.ppgerard.mevsme.watch.Told
import io.github.ppgerard.mevsme.watch.UnreadableFile
import io.github.ppgerard.mevsme.watch.readActivity
import io.github.ppgerard.mevsme.watch.unpacked
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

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

    /** The best time at each distance on the road, the shortest one first. The other columns are those of the row that holds the minimum. */
    @Query("SELECT b.metres, MIN(b.seconds) AS seconds, b.sessionId, s.day FROM run_best b JOIN session s ON s.id = b.sessionId JOIN run r ON r.sessionId = b.sessionId WHERE r.isTrail = 0 GROUP BY b.metres ORDER BY b.metres")
    fun observeBests(): Flow<List<Best>>
    /** The best times of each run on the road since a day. */
    @Query("SELECT b.metres, b.seconds, b.sessionId, s.day FROM run_best b JOIN session s ON s.id = b.sessionId JOIN run r ON r.sessionId = b.sessionId WHERE r.isTrail = 0 AND s.day >= :since ORDER BY s.startedAt, b.metres")
    fun observeEfforts(since: LocalDate): Flow<List<Best>>
    @Query("UPDATE run SET isTest = :isTest WHERE sessionId = :id") suspend fun setTest(id: Long, isTest: Boolean)
    /** On a trail, the fastest 6 minutes are not a test. */
    @Query("UPDATE run SET isTrail = :isTrail, isTest = isTest AND NOT :isTrail WHERE sessionId = :id") suspend fun setTrail(id: Long, isTrail: Boolean)
    /** The runs stored by a version of the app that did not read the outline and the trails, or the zones. */
    @Query("SELECT sessionId FROM run WHERE outline IS NULL OR zones IS NULL") suspend fun incomplete(): List<Long>
    /** Fills what is missing only: a run said to be a trail, or not, stays so. */
    @Query("UPDATE run SET isTrail = CASE WHEN outline IS NULL THEN :isTrail ELSE isTrail END, outline = COALESCE(outline, :outline), zones = COALESCE(zones, :zones) WHERE sessionId = :id")
    suspend fun fill(id: Long, outline: String, isTrail: Boolean, zones: String)
    @Query("DELETE FROM run_heart WHERE sessionId = :id") suspend fun clearHearts(id: Long)
    @Transaction
    suspend fun complete(id: Long, track: Track?) {
        fill(id, track?.let(::outline).orEmpty(), track?.isTrail == true, track?.zones.orEmpty())
        if (track != null) { clearHearts(id); insertHearts(track.hearts(id)) }
    }
    /** The zones of the last run whose watch tells them: they are those of all the runs. */
    @Query("SELECT r.zones FROM run r JOIN session s ON s.id = r.sessionId WHERE r.zones != '' ORDER BY s.startedAt DESC LIMIT 1") fun observeWatchZones(): Flow<String?>
    /** The time at each heart rate, in all the runs since a day. */
    @Query("SELECT h.bpm, SUM(h.seconds) AS seconds FROM run_heart h JOIN session s ON s.id = h.sessionId WHERE s.day >= :since GROUP BY h.bpm")
    fun observeHearts(since: LocalDate): Flow<List<HeartTime>>
    /** The highest heart rate held for 10 seconds in a run: a sensor on the wrist can jump for one or two. */
    @Query("SELECT MAX(bpm) FROM run_heart h WHERE (SELECT SUM(o.seconds) FROM run_heart o WHERE o.sessionId = h.sessionId AND o.bpm >= h.bpm) >= 10")
    fun observeHighest(): Flow<Int?>

    @Update suspend fun update(session: Session)
    @Upsert suspend fun save(run: Run)
    @Query("DELETE FROM run_best WHERE sessionId = :id") suspend fun clearBests(id: Long)

    /** A run told by hand, new or corrected. It has no file. */
    @Transaction
    suspend fun tell(told: Told, heart: Int?, isTrail: Boolean, old: Session?, now: Instant, zone: ZoneId) {
        val session = told.session(Sport.RUN, RUN_NAME, old, now, zone)
        val id = if (old == null) insert(session) else old.id.also { update(session) }
        save(Run(id, told.metres, told.seconds, heart, isTrail = isTrail, outline = "", zones = ""))
        clearBests(id)
        insertBests(told.distances(DISTANCES).map { RunBest(id, it, told.seconds.toDouble()) })
    }

    /** A run is known by its start: the same file twice gives one run. */
    @Transaction
    suspend fun add(track: Track, file: ByteArray): Imported {
        startedAt(track.start)?.let { return Imported(it, Sport.RUN, false) }
        val end = track.start.plusSeconds(track.seconds.toLong())
        val id = insert(Session(workoutId = null, name = RUN_NAME, day = track.start.atZone(track.zone).toLocalDate(), startedAt = track.start, endedAt = end, sport = Sport.RUN))
        insert(Run(id, track.metres, track.moving, track.heart, track.maxHeart, track.cadence, track.ascent, track.calories, track.farthest(360), isTrail = track.isTrail, outline = outline(track), zones = track.zones.orEmpty()))
        insert(RunFile(id, file))
        insertBests(DISTANCES.mapNotNull { metres -> track.best(metres.toDouble())?.let { RunBest(id, metres, it) } })
        insertHearts(track.hearts(id))
        return Imported(id, Sport.RUN, true)
    }
}

const val RUN_NAME = "Run"

private fun Track.hearts(id: Long) = hearts().map { (bpm, seconds) -> RunHeart(id, bpm, seconds) }

/** The details of a run, read again from its file. */
suspend fun AppDatabase.track(id: Long, phone: ZoneId): Track? = withContext(Dispatchers.Default) {
    run().file(id)?.let { readRun(readActivity(unpacked(it)), phone) }
}

/** Reads again the files of the runs stored before the outline, the trails and the zones, and counts again their time at each heart rate. A file that cannot be read keeps its run as it is. */
suspend fun AppDatabase.completeRuns(phone: ZoneId) = run().incomplete().forEach { id ->
    val track = try { track(id, phone) } catch (_: UnreadableFile) { null }
    run().complete(id, track)
}
