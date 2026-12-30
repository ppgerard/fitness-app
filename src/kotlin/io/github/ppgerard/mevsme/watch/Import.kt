package io.github.ppgerard.mevsme.watch

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.run.readRun
import io.github.ppgerard.mevsme.swim.readSwim
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Write
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What became of a file: the session it gave, or [isNew] false when it was already there. */
data class Imported(val id: Long, val sport: Sport, val isNew: Boolean)

/** Reads the file of a watch and stores what it holds. Fails with [UnreadableFile] when it is of no use to the app. */
suspend fun AppDatabase.importActivity(bytes: ByteArray, phone: ZoneId): Imported = withContext(Dispatchers.Default) {
    val activity = readActivity(bytes)
    val add: suspend (ByteArray) -> Imported = when (activity.sport) {
        RUNNING -> readRun(activity, phone).let { run -> { run().add(run, it) } }
        SWIMMING -> readSwim(activity, phone).let { swim -> { swim().add(swim, it) } }
        else -> throw UnreadableFile(tr("it is neither a run nor a swim", "ce n'est ni une course ni une nage"))
    }
    val packed = packed(bytes)
    if (packed.size > LARGEST_ROW) throw UnreadableFile(tr("it is too large", "il est trop gros"))
    add(packed)
}

/** What came out of the files: the sessions, and the files that gave none with the reason. */
class ImportReport(val sessions: List<Imported>, val refused: List<Pair<String, String>>) {
    /** The session to open at once: one file was given, and it holds one. */
    val single get() = sessions.singleOrNull()?.id.takeIf { refused.isEmpty() }
    val text: String get() {
        val (new, known) = sessions.partition { it.isNew }
        return (new.groupBy { it.sport }.toSortedMap().map { (sport, same) -> (if (sport == Sport.RUN) tr("new run", "nouvelle course") else tr("new swim", "nouvelle nage")).let { count(same.size, it) } + "." } +
            listOfNotNull(if (known.isNotEmpty()) tr("${known.size} already there.", "${known.size} déjà là.") else null) + refused.map { (name, reason) -> tr("$name: $reason.", "$name : $reason.") }).joinToString("\n")
    }
}

/** Brings files in, from the file picker or shared by another app. */
class WatchImport(private val db: AppDatabase, private val files: ContentResolver, private val write: Write) {
    var busy by mutableStateOf(false)
        private set
    /** To show, then to clear. */
    var report by mutableStateOf<ImportReport?>(null)

    fun read(uris: List<Uri>) {
        if (uris.isEmpty()) return
        busy = true
        write {
            val sessions = mutableListOf<Imported>()
            val refused = mutableListOf<Pair<String, String>>()
            uris.forEach { uri ->
                try {
                    sessions += db.importActivity(withContext(Dispatchers.IO) { bytes(uri) }, ZoneId.systemDefault())
                } catch (problem: UnreadableFile) {
                    refused += name(uri) to problem.message!!
                } catch (_: IOException) {
                    refused += name(uri) to tr("the phone cannot open it", "le téléphone ne peut pas l'ouvrir")
                } catch (_: SecurityException) {
                    refused += name(uri) to tr("the phone does not allow to open it", "le téléphone ne permet pas de l'ouvrir")
                }
            }
            report = ImportReport(sessions, refused)
            busy = false
        }
    }

    private fun bytes(uri: Uri): ByteArray = files.openInputStream(uri)?.use { it.readAtMost(LARGEST) } ?: throw IOException()

    private fun name(uri: Uri): String = runCatching {
        files.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment ?: tr("File", "Fichier")
}

/** An activity is at most a few MB: a film chosen by mistake must not fill the memory. */
fun InputStream.readAtMost(most: Int): ByteArray {
    val bytes = ByteArrayOutputStream()
    val part = ByteArray(64 * 1024)
    while (true) {
        val size = read(part)
        if (size < 0) break
        bytes.write(part, 0, size)
        if (bytes.size() > most) throw UnreadableFile(tr("it is too large for a file of a watch", "il est trop gros pour un fichier de montre"))
    }
    return bytes.toByteArray()
}

const val LARGEST = 20_000_000
/** Android reads the rows of a database through a window of 2 MB. The file of a Suunto takes about 1.5 KB per minute of run, once compressed. */
private const val LARGEST_ROW = 1_900_000
