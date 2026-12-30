package io.github.ppgerard.mevsme.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
import android.provider.Settings.EXTRA_APP_PACKAGE
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Backup
import io.github.ppgerard.mevsme.data.BackupContent
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.Theme
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.rest.RestAlarm
import io.github.ppgerard.mevsme.gym.ui.ago
import io.github.ppgerard.mevsme.gym.ui.count
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val LAST_VERSION = "https://github.com/ppgerard/fitness-app/releases/latest"
private val THEMES = mapOf(Theme.PHONE to "Auto", Theme.LIGHT to "Light", Theme.DARK to "Dark")

@Composable
fun SettingsScreen(db: AppDatabase, write: Write, back: () -> Unit, isConnected: Boolean, setUp: (() -> Unit)?, openLicences: () -> Unit) {
    val stored by remember { db.settings().observe() }.collectAsState(null)
    val settings = stored ?: Settings()
    Page("Settings", back) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(16.dp)) {
            Block("Weights in", "All your weights show in it, the past ones too: they are converted. An exercise can have its own unit.") {
                Segments(WeightUnit.entries, settings.unit, { it.name.lowercase() }) { unit -> write { db.settings().edit { it.copy(unit = unit) } } }
            }
            Block("Theme", "Auto: light or dark, as the phone.") {
                Segments(Theme.entries, settings.theme, { THEMES.getValue(it) }) { theme -> write { db.settings().edit { it.copy(theme = theme) } } }
            }
            TabsBlock(settings.hidden) { tab, shown -> write { db.settings().edit { it.with(tab, shown) } } }
            if (Tab.RUNNING !in settings.hidden) Block("Map behind a run", "The area of the run is downloaded from openfreemap.org, which then sees where it is. The route itself stays on the phone.") {
                Choice(R.drawable.ic_map, "Show the map", settings.showMap) { show -> write { db.settings().edit { it.copy(showMap = show) } } }
            }
            if (setUp != null && !settings.hidden.containsAll(listOf(Tab.RUNNING, Tab.SWIMMING))) Block("Automatic import", "The new runs and swims of your watch, each time the app opens. They come through intervals.icu, a free website.") {
                OutlinedButton(setUp, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(if (isConnected) "Connected" else "Set it up") }
            }
            if (Tab.BODY !in settings.hidden) Block("No fap tracker", "In the section Body: the days since the last relapse, and the calendar of them all.") {
                Choice(R.drawable.ic_shield, "Show the tracker", settings.showNoFap) { show -> write { db.settings().edit { it.copy(showNoFap = show) } } }
            }
            RestAlertBlock()
            BackupBlock(db, settings, write)
            AboutBlock(openLicences)
        }
    }
}

/** The tabs to show. One stays at least. */
@Composable
private fun TabsBlock(hidden: Set<Tab>, show: (Tab, Boolean) -> Unit) = Block("Tabs", "Hide what you do not use. Its data stays, and it comes back when you show it again.") {
    Column(Modifier.padding(top = 4.dp)) {
        Tab.entries.forEach { tab ->
            val shown = tab !in hidden
            Choice(tab.icon, tab.label, shown, enabled = !shown || hidden.size < Tab.entries.size - 1) { show(tab, it) }
        }
    }
}

/** Shown only when the notifications are off: nothing to set otherwise. */
@Composable
private fun RestAlertBlock() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) { allowed = RestAlarm.allowed(context); onPauseOrDispose {} }
    if (!allowed) Block("Notifications", "They are off for this app. The phone vibrates at the end of a rest, but the lock screen does not show the time left, and nothing asks about a workout left open.") {
        OutlinedButton({ context.startActivity(Intent(ACTION_APP_NOTIFICATION_SETTINGS).putExtra(EXTRA_APP_PACKAGE, context.packageName)) }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text("Allow the notifications") }
    }
}

@Composable
private fun BackupBlock(db: AppDatabase, settings: Settings, write: Write) {
    val context = LocalContext.current
    val backup = remember { Backup(context.applicationContext) }
    var message by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<BackupContent?>(null) }
    var goingBack by remember { mutableStateOf(false) }
    val attempt: (suspend () -> Unit) -> Unit = { action ->
        message = null
        write { try { action() } catch (e: Exception) { message = e.message ?: "It did not work." } }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) attempt {
            backup.export(db, Instant.now(), { context.stream(uri) { openOutputStream(it, "wt") } }, { context.stream(uri) { openInputStream(it) } })
            message = "Exported."
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) attempt { found = backup.inspect { context.stream(uri) { openInputStream(it) } } }
    }
    val last = settings.lastExportAt?.atZone(ZoneId.systemDefault())?.toLocalDate()

    Block("Backup", "Your data is only on this phone. Export it to a file, and keep that file somewhere else.") {
        Text("Last export: " + (last?.let { ago(it, LocalToday.current).lowercase() } ?: "never"), Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
            Button({ export.launch("MeVsMe ${LocalDate.now()}.db") }, Modifier.weight(1f)) { Text("Export") }
            OutlinedButton({ restore.launch(arrayOf("*/*")) }, Modifier.weight(1f)) { Text("Restore") }
        }
        message?.let { Text(it, Modifier.padding(top = 8.dp)) }
        if (backup.canGoBack) TextButton({ goingBack = true }) { Text("Undo the last restore") }
    }

    found?.let { content ->
        val lastDay = content.lastDay?.let { ", the last one on $it" }.orEmpty()
        ConfirmDialog(
            "Replace all your data?", "The file holds ${count(content.routines, "routine")} and ${count(content.sessions, "session")}$lastDay. It replaces everything in the app, which then restarts.",
            "Replace", { found = null },
        ) { attempt { backup.accept(db); context.restart() } }
    }
    if (goingBack) ConfirmDialog("Undo the last restore?", "The data you had before it comes back. What you logged since is lost. The app restarts.", "Undo", { goingBack = false }) {
        attempt { backup.goBack(); context.restart() }
    }
}

/** The app does not look for new versions by itself: this page tells which one it is, and where the last one is. */
@Composable
private fun AboutBlock(openLicences: () -> Unit) {
    val context = LocalContext.current
    val links = LocalUriHandler.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    Block("About", "Version $version. To update, install the last version over this one: your data stays. Do not uninstall the app, that deletes your data.") {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ links.openUri(LAST_VERSION) }, Modifier.weight(1f)) { OneLine("Last version") }
            OutlinedButton(openLicences, Modifier.weight(1f)) { OneLine("Licences") }
        }
    }
}

private fun <T> Context.stream(uri: Uri, open: android.content.ContentResolver.(Uri) -> T?): T = contentResolver.open(uri) ?: throw IOException("The file cannot be opened.")

/** The database in use is replaced at the start of the app only. */
private fun Context.restart() {
    startActivity(Intent.makeRestartActivityTask(packageManager.getLaunchIntentForPackage(packageName)!!.component))
    Runtime.getRuntime().exit(0)
}
