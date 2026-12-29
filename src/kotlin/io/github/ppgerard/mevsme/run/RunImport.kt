package io.github.ppgerard.mevsme.run

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.ui.Write
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What came out of the files: the runs, and the files that gave none with the reason. */
class ImportReport(val runs: List<Imported>, val refused: List<Pair<String, String>>) {
    /** The run to open at once: one file was given, and it holds one. */
    val single get() = runs.singleOrNull()?.id.takeIf { refused.isEmpty() }
    val text: String get() {
        val new = runs.count { it.isNew }
        val known = runs.size - new
        return (listOfNotNull(
            if (new > 0) "$new new run" + if (new > 1) "s." else "." else null,
            if (known > 0) "$known already there." else null,
        ) + refused.map { (name, reason) -> "$name: $reason." }).joinToString("\n")
    }
}

/** Brings files in, from the file picker or shared by another app. */
class RunImport(private val db: AppDatabase, private val files: ContentResolver, private val write: Write) {
    var busy by mutableStateOf(false)
        private set
    /** To show, then to clear. */
    var report by mutableStateOf<ImportReport?>(null)

    fun read(uris: List<Uri>) {
        if (uris.isEmpty()) return
        busy = true
        write {
            val runs = mutableListOf<Imported>()
            val refused = mutableListOf<Pair<String, String>>()
            uris.forEach { uri ->
                try {
                    runs += db.importRun(withContext(Dispatchers.IO) { bytes(uri) }, ZoneId.systemDefault())
                } catch (problem: UnreadableFile) {
                    refused += name(uri) to problem.message!!
                } catch (_: IOException) {
                    refused += name(uri) to "the phone cannot open it"
                } catch (_: SecurityException) {
                    refused += name(uri) to "the phone does not allow to open it"
                }
            }
            report = ImportReport(runs, refused)
            busy = false
        }
    }

    private fun bytes(uri: Uri): ByteArray = files.openInputStream(uri)?.use { stream ->
        // A run is at most a few MB: a film chosen by mistake must not fill the memory.
        val bytes = ByteArrayOutputStream()
        val part = ByteArray(64 * 1024)
        while (true) {
            val size = stream.read(part)
            if (size < 0) break
            bytes.write(part, 0, size)
            if (bytes.size() > LARGEST) throw UnreadableFile("it is too large for a run")
        }
        bytes.toByteArray()
    } ?: throw IOException()

    private fun name(uri: Uri): String = runCatching {
        files.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment ?: "File"
}

private const val LARGEST = 20_000_000
