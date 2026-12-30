package io.github.ppgerard.mevsme.data

import android.content.Context
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import io.github.ppgerard.mevsme.tr
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What a backup holds, to show before it replaces the data. */
data class BackupContent(val sessions: Int, val routines: Int, val lastDay: LocalDate?)

class BackupProblem(message: String) : Exception(message)

/**
 * A backup is the database file itself (decision 0004). An old one goes through the same upgrades as the app.
 * A restore never touches the data in use: the file is checked and upgraded aside, then takes its place at the next
 * start, before the database is opened. What it replaces is kept once, to go back.
 */
class Backup(private val context: Context, private val name: String = AppDatabase.FILE) {
    private val current get() = context.getDatabasePath(name)
    private val checked get() = context.getDatabasePath("checked-$name")
    private val pending get() = context.getDatabasePath("pending-$name")
    private val previous get() = context.getDatabasePath("previous-$name")

    val canGoBack get() = previous.exists()

    /** Writes a copy to [output], then reads it again from [reread]: only a complete file counts as an export. */
    suspend fun export(db: AppDatabase, now: Instant, output: () -> OutputStream, reread: () -> InputStream) = withContext(Dispatchers.IO) {
        val copy = context.getDatabasePath("export-$name")
        try {
            copyTo(db, copy)
            openAside(copy) { it.settings().edit { settings -> settings.copy(lastExportAt = now) } }
            output().use { out -> copy.inputStream().use { it.copyTo(out) } }
            if (!reread().digest().contentEquals(copy.inputStream().digest())) throw BackupProblem(tr("The file was not written completely.", "Le fichier n'a pas été écrit en entier."))
            db.settings().edit { it.copy(lastExportAt = now) }
        } finally {
            remove(copy)
        }
    }

    /** Checks a file and upgrades it aside. Nothing changes in the app before [accept]. */
    suspend fun inspect(input: () -> InputStream): BackupContent = withContext(Dispatchers.IO) {
        remove(checked)
        checked.parentFile!!.mkdirs()
        input().use { source -> checked.outputStream().use { source.copyTo(it) } }
        try {
            val header = checked.inputStream().use { source -> ByteArray(15).also { source.read(it) } }
            if (!header.contentEquals("SQLite format 3".toByteArray())) throw BackupProblem(tr("This file is not a MeVsMe backup.", "Ce fichier n'est pas une sauvegarde de MeVsMe."))
            AndroidSQLiteDriver().open(checked.path).use { file ->
                if (file.text("SELECT COUNT(*) FROM sqlite_master WHERE name IN ('room_master_table', 'session', 'logged_set', 'routine')") != "4") throw BackupProblem(tr("This file is not a MeVsMe backup.", "Ce fichier n'est pas une sauvegarde de MeVsMe."))
                if (file.text("PRAGMA user_version")!!.toInt() > AppDatabase.VERSION) throw BackupProblem(tr("This backup comes from a newer version of the app. Update the app first.", "Cette sauvegarde vient d'une version plus récente de l'application. Mets d'abord l'application à jour."))
                if (file.text("PRAGMA integrity_check") != "ok" || file.text("PRAGMA foreign_key_check") != null) throw BackupProblem(tr("This backup is damaged.", "Cette sauvegarde est abîmée."))
            }
            openAside(checked) { BackupContent(it.gym().sessionCount(), it.gym().routines().size, it.gym().lastDay()) }
        } catch (e: BackupProblem) {
            remove(checked)
            throw e
        } catch (e: Exception) {
            remove(checked)
            throw BackupProblem(tr("This backup cannot be read: ${e.message}", "Cette sauvegarde ne peut pas être lue : ${e.message}"))
        }
    }

    /** The checked file will replace the data at the next start. */
    suspend fun accept(db: AppDatabase) = withContext(Dispatchers.IO) {
        copyTo(db, previous)
        check(checked.renameTo(pending))
        remove(checked)
    }

    /** The data replaced by the last restore will come back at the next start. */
    suspend fun goBack() = withContext(Dispatchers.IO) { check(previous.renameTo(pending)) }

    /** To call at the start, before the database is opened. */
    fun applyPending() {
        if (!pending.exists()) return
        // The leftovers of the old database go first: they would be applied to the new one.
        listOf("-wal", "-shm", "-journal").forEach { File(current.path + it).delete() }
        check(pending.renameTo(current)) { tr("The backup could not be put in place", "La sauvegarde n'a pas pu être mise en place") }
    }

    private suspend fun <T> openAside(file: File, action: suspend (AppDatabase) -> T): T {
        val db = AppDatabase.open(context, file.name)
        return try { action(db).also { db.settle() } } finally { db.close() }
    }

    private suspend fun copyTo(db: AppDatabase, file: File) {
        db.settle()
        current.copyTo(file, overwrite = true)
        AndroidSQLiteDriver().open(file.path).use { if (it.text("PRAGMA integrity_check") != "ok") throw BackupProblem(tr("The copy is damaged.", "La copie est abîmée.")) }
    }

    /** Brings into the file what SQLite still keeps beside it. */
    private suspend fun AppDatabase.settle() = useWriterConnection { connection ->
        val busy = connection.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { it.step(); it.getLong(0) }
        if (busy != 0L) throw BackupProblem(tr("The data is in use. Try again.", "Les données sont en cours d'utilisation. Réessaie."))
    }

    /** What tells two contents apart, read piece by piece: years of runs do not fit in the memory of the app. */
    private fun InputStream.digest(): ByteArray = use {
        val digest = MessageDigest.getInstance("SHA-256")
        val part = ByteArray(64 * 1024)
        while (true) {
            val size = it.read(part)
            if (size < 0) break
            digest.update(part, 0, size)
        }
        digest.digest()
    }

    private fun remove(file: File) = listOf("", "-wal", "-shm", "-journal", ".lck").forEach { File(file.path + it).delete() }

    private fun SQLiteConnection.text(sql: String): String? = prepare(sql).use { if (it.step() && !it.isNull(0)) it.getText(0) else null }
}
