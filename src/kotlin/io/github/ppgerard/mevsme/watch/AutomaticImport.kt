package io.github.ppgerard.mevsme.watch

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Write
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** An activity of the website that was already read, so that it is not read again: a run that you delete stays deleted. */
@Entity(tableName = "fetched")
data class Fetched(@PrimaryKey val id: String, val day: LocalDate)

@Dao
interface FetchedDao {
    @Query("SELECT id FROM fetched") suspend fun known(): List<String>
    @Query("SELECT MAX(day) FROM fetched") suspend fun last(): LocalDate?
    @Upsert suspend fun save(fetched: Fetched)
}

/** A watch can reach the website some days after a run. */
private const val LATE_DAYS = 14L
private val FIRST_DAY = LocalDate.of(2000, 1, 1)
/** The app can come back to the screen several times in a row. */
private val PAUSE = Duration.ofMinutes(1)

/**
 * Brings the new runs and swims of an account of intervals.icu, each time the app shows. The key of the account stays in [store], on this phone only:
 * it is not in the database, so not in a backup either.
 */
class AutomaticImport(private val db: AppDatabase, private val store: SharedPreferences, private val write: Write, private val scope: CoroutineScope, private val website: (String) -> IntervalsIcu) {
    var isConnected by mutableStateOf(store.contains(KEY))
        private set
    /** What it is doing, null when it does nothing. */
    var doing by mutableStateOf<String?>(null)
        private set
    /** What came out of the last time, and when. */
    var told by mutableStateOf(store.getString(TOLD, null))
        private set
    var at by mutableStateOf(store.getLong(AT, 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli))
        private set
    /** The runs and swims that just came, to say once, then to clear. */
    var news by mutableStateOf<String?>(null)

    /** The [key] is kept once the website takes it. */
    fun connect(key: String, now: Instant) = read(key.trim(), now)
    fun check(now: Instant) { store.getString(KEY, null)?.let { read(it, now) } }
    /** Each time the app shows. */
    fun checkAgain(now: Instant) { if (at.let { it == null || now < it || now >= it + PAUSE }) check(now) }

    fun disconnect() {
        store.edit { clear() }
        isConnected = false; told = null; at = null
    }

    private fun read(key: String, now: Instant) {
        if (doing != null) return
        doing = tr("Looking for new ones…", "Recherche de nouvelles activités…")
        scope.launch {
            try {
                tell(now, bring(website(key)) { store.edit { putString(KEY, key) }; isConnected = true })
            } catch (problem: WebsiteProblem) {
                if (problem.isKeyRefused) disconnect()
                tell(now, problem.message!!)
            } finally {
                doing = null
            }
        }
    }

    private suspend fun bring(website: IntervalsIcu, accepted: () -> Unit): String {
        val known = db.fetched().known().toSet()
        val listing = website.activities(db.fetched().last()?.minusDays(LATE_DAYS) ?: FIRST_DAY)
        accepted()
        // The oldest first: cut in the middle, the next time goes on from there.
        val new = listing.runsAndSwims.filter { it.id !in known }.sortedBy { it.day }
        val came = mutableListOf<Imported>()
        new.forEachIndexed { i, one ->
            if (new.size > 1) doing = tr("Reading ${i + 1} of ${new.size}…", "Lecture de ${i + 1} sur ${new.size}…")
            val file = try { website.file(one.id) } catch (_: UnreadableFile) { null }
            val stored = CompletableDeferred<Imported?>()
            write {
                val imported = try { file?.let { db.importActivity(it, ZoneId.systemDefault()) } } catch (_: UnreadableFile) { null }
                db.fetched().save(Fetched(one.id, one.day))
                stored.complete(imported)
            }
            stored.await()?.let(came::add)
        }
        val fresh = ImportReport(came.filter { it.isNew }, emptyList()).text.replace("\n", " ")
        if (fresh.isNotEmpty()) news = fresh
        val refused = new.size - came.size
        return listOfNotNull(
            fresh.ifEmpty { tr("Nothing new.", "Rien de nouveau.") }, if (refused > 0) tr("$refused could not be read: a swim in open water, or a file the app does not know.", "$refused n'ont pas pu être lues : une nage en eau libre, ou un fichier que l'application ne connaît pas.") else null,
            if (listing.fromStrava > 0) tr("${listing.fromStrava} came to intervals.icu from Strava, which does not let them out: connect the app of your watch there instead.", "${listing.fromStrava} sont arrivées sur intervals.icu depuis Strava, qui ne les laisse pas sortir : connecte plutôt l'application de ta montre.") else null,
        ).joinToString(" ")
    }

    private fun tell(now: Instant, text: String) {
        store.edit { putString(TOLD, text); putLong(AT, now.toEpochMilli()) }
        told = text; at = now
    }

    private companion object { const val KEY = "key"; const val TOLD = "told"; const val AT = "at" }
}
