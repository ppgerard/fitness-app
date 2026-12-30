package io.github.ppgerard.mevsme.ui

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.ask
import io.github.ppgerard.mevsme.tr
import java.io.IOException
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject

private const val PROJECT = "ppgerard/fitness-app"
/** The page of the last version. */
const val LAST_VERSION = "https://github.com/$PROJECT/releases/latest"
/** What tells which one it is: https://docs.github.com/en/rest/releases/releases#get-the-latest-release. */
const val GITHUB = "https://api.github.com"

private val EACH = Duration.ofDays(1)
private val LATER = Duration.ofDays(7)

/** A version of the app that was published, and where its [file] is. */
data class Release(val version: String, val file: String)

/**
 * Asks [website] once a day which version is the last, when the app shows. Nothing about the user is sent. Null: never asks.
 * What it answered stays in [store], so the message also shows without a connection.
 */
class NewVersion(private val installed: String, private val store: SharedPreferences, private val scope: CoroutineScope, private val website: String?) {
    /** The last version, as long as it is not installed. */
    var release by mutableStateOf<Release?>(null)
        private set
    /** Not put off by the user. */
    var isShown by mutableStateOf(false)
        private set

    /** Each time the app shows. */
    fun checkAgain(now: Instant) {
        if (website == null) return
        read(now)
        if (!since(CHECKED, EACH, now)) return
        scope.launch {
            try {
                val last = ask("$website/repos/$PROJECT/releases/latest").second?.let(::parse)
                store.edit { putLong(CHECKED, now.toEpochMilli()); last?.let { putString(VERSION, it.version); putString(FILE, it.file) } }
                read(now)
            } catch (_: IOException) {} // no connection: the next time
        }
    }

    /** It comes back after a week. */
    fun later(now: Instant) {
        store.edit { putLong(PUT_OFF, now.toEpochMilli()) }
        read(now)
    }

    private fun read(now: Instant) {
        release = store.getString(VERSION, null)?.takeIf { isNewer(it, installed) }?.let { Release(it, store.getString(FILE, null) ?: LAST_VERSION) }
        isShown = release != null && since(PUT_OFF, LATER, now)
    }

    /** Nothing was written at [key] for that long, or the clock of the phone went back. */
    private fun since(key: String, time: Duration, now: Instant) = now.toEpochMilli() - store.getLong(key, 0) !in 0 until time.toMillis()

    private companion object { const val CHECKED = "checked"; const val VERSION = "version"; const val FILE = "file"; const val PUT_OFF = "put-off" }
}

/** Null when the page is not what it should be. Only a file of the project is taken. */
private fun parse(page: ByteArray): Release? = try {
    JSONObject(String(page)).let { last ->
        val files = last.getJSONArray("assets").let { all -> List(all.length()) { all.getJSONObject(it).getString("browser_download_url") } }
        Release(last.getString("tag_name").removePrefix("v"), files.find { it.startsWith("https://github.com/$PROJECT/") && it.endsWith(".apk") } ?: LAST_VERSION)
    }
} catch (_: JSONException) { null }

/** "0.10.0" is newer than "0.9.1". What is not made of numbers is never newer. */
fun isNewer(version: String, than: String): Boolean {
    val (new, old) = listOf(version, than).map { name -> name.split(".").map { it.toIntOrNull() ?: return false } }
    return (0 until maxOf(new.size, old.size)).map { new.getOrElse(it) { 0 } - old.getOrElse(it) { 0 } }.find { it != 0 }.let { it != null && it > 0 }
}

/** Above the tabs, where the workout in progress is when there is one. */
@Composable
fun NewVersionBar(release: Release, later: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val links = LocalUriHandler.current
    Row(Modifier.fillMaxWidth().background(colors.primaryContainer).padding(16.dp, 8.dp, 4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Version ${release.version} is available", "La version ${release.version} est disponible"), Modifier.weight(1f).padding(end = 8.dp), colors.onPrimaryContainer, style = MaterialTheme.typography.titleMedium)
        Button({ links.openUri(release.file) }) { Text(tr("Download", "Télécharger")) }
        IconButton(later) { Icon(painterResource(R.drawable.ic_clear), tr("Later", "Plus tard"), tint = colors.onPrimaryContainer) }
    }
}
