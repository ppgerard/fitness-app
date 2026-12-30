package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.ask
import io.github.ppgerard.mevsme.tr
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import org.json.JSONArray
import org.json.JSONException

/** An activity in the list of the website. */
class Listed(val id: String, val day: LocalDate)

/** What the website holds since a day: the [runsAndSwims] that have a file, and how many activities come from Strava, which does not let them out. */
class Listing(val runsAndSwims: List<Listed>, val fromStrava: Int)

/** Why the website gave nothing, in words for the user. [isKeyRefused]: the key is wrong, or was replaced. */
class WebsiteProblem(message: String, val isKeyRefused: Boolean = false) : Exception(message)

/**
 * The account of the user on intervals.icu, which receives the files of the watch from its maker. It is only read, never written to.
 * Its description: https://intervals.icu/api/v1/docs (docs/knowledge/watch-data.md).
 */
class IntervalsIcu(private val key: String, private val address: String = "https://intervals.icu") {
    suspend fun activities(since: LocalDate): Listing {
        val text = String(read("/api/v1/athlete/0/activities?oldest=$since&fields=id,type,source,file_type,start_date_local") ?: throw WebsiteProblem(STRANGE))
        try {
            val all = JSONArray(text).let { list -> List(list.length()) { list.getJSONObject(it) } }
            val ours = all.filter { one -> one.optString("type").let { it.endsWith("Run") || it.endsWith("Swim") } && one.optString("file_type") == "fit" }
            return Listing(ours.map { Listed(it.getString("id"), LocalDate.parse(it.getString("start_date_local").take(10))) }, all.count { it.optString("source") == "STRAVA" })
        } catch (_: JSONException) {
            throw WebsiteProblem(STRANGE)
        } catch (_: DateTimeParseException) {
            throw WebsiteProblem(STRANGE)
        }
    }

    /** The file as the watch wrote it. The website sends it compressed. */
    suspend fun file(id: String): ByteArray {
        val file = read("/api/v1/activity/$id/file") ?: throw UnreadableFile(tr("the website does not have it", "le site ne l'a pas"))
        if (file.size < 2 || file[0] != 0x1f.toByte() || file[1] != 0x8b.toByte()) return file
        return try { unpacked(file) } catch (_: IOException) { throw UnreadableFile(tr("the file is damaged", "le fichier est abîmé")) }
    }

    /** Null when there is nothing at this place. */
    private suspend fun read(path: String): ByteArray? {
        val (code, page) = try { ask(address + path, "API_KEY:$key") } catch (_: IOException) { throw WebsiteProblem(tr("No connection to intervals.icu.", "Pas de connexion à intervals.icu.")) }
        return when (code) {
            200, 404 -> page
            401 -> throw WebsiteProblem(tr("intervals.icu refuses the key.", "intervals.icu refuse la clé."), isKeyRefused = true)
            429 -> throw WebsiteProblem(tr("intervals.icu asks to wait: too many files at once.", "intervals.icu demande d'attendre : trop de fichiers à la fois."))
            else -> throw WebsiteProblem(tr("intervals.icu does not answer as expected ($code).", "intervals.icu ne répond pas comme prévu ($code)."))
        }
    }
}

private val STRANGE get() = tr("intervals.icu gave a list that the app cannot read.", "intervals.icu a donné une liste que l'application ne sait pas lire.")
