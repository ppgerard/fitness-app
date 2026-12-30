package io.github.ppgerard.mevsme.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
import android.provider.Settings.EXTRA_APP_PACKAGE
import androidx.activity.compose.LocalActivity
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
import io.github.ppgerard.mevsme.Language
import io.github.ppgerard.mevsme.LanguageChoice
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Backup
import io.github.ppgerard.mevsme.data.BackupContent
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.Theme
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.rest.RestAlarm
import io.github.ppgerard.mevsme.gym.ui.ago
import io.github.ppgerard.mevsme.tr
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val Theme.label get() = when (this) { Theme.PHONE -> "Auto"; Theme.LIGHT -> tr("Light", "Clair"); Theme.DARK -> tr("Dark", "Sombre") }

@Composable
fun SettingsScreen(db: AppDatabase, write: Write, back: () -> Unit, isConnected: Boolean, setUp: () -> Unit, newVersion: Release?, openLicences: () -> Unit) {
    val stored by remember { db.settings().observe() }.collectAsState(null)
    val settings = stored ?: Settings()
    Page(tr("Settings", "Réglages"), back) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(16.dp)) {
            LanguageBlock()
            Block(tr("Weights in", "Poids en"), tr("All your weights show in it, the past ones too: they are converted. An exercise can have its own unit.", "Tous tes poids s'affichent dans cette unité, les anciens aussi : ils sont convertis. Un exercice peut avoir la sienne.")) {
                Segments(WeightUnit.entries, settings.unit, { it.name.lowercase() }) { unit -> write { db.settings().edit { it.copy(unit = unit) } } }
            }
            Block(tr("Theme", "Thème"), tr("Auto: light or dark, as the phone.", "Auto : clair ou sombre, comme le téléphone.")) {
                Segments(Theme.entries, settings.theme, { it.label }) { theme -> write { db.settings().edit { it.copy(theme = theme) } } }
            }
            TabsBlock(settings.hidden) { tab, shown -> write { db.settings().edit { it.with(tab, shown) } } }
            if (Tab.RUNNING !in settings.hidden) Block(tr("Map behind a run", "Carte derrière une course"), tr("The area of the run is downloaded from openfreemap.org, which then sees where it is. The route itself stays on the phone.", "La zone de la course est téléchargée depuis openfreemap.org, qui voit donc où elle est. Le tracé, lui, reste sur le téléphone.")) {
                Choice(R.drawable.ic_map, tr("Show the map", "Afficher la carte"), settings.showMap) { show -> write { db.settings().edit { it.copy(showMap = show) } } }
            }
            if (!settings.hidden.containsAll(listOf(Tab.RUNNING, Tab.SWIMMING))) Block(tr("Automatic import", "Import automatique"), tr("The new runs and swims of your watch, each time the app opens. They come through intervals.icu, a free website.", "Les nouvelles courses et nages de ta montre, à chaque ouverture de l'application. Elles passent par intervals.icu, un site gratuit.")) {
                OutlinedButton(setUp, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(if (isConnected) tr("Connected", "Connecté") else tr("Set it up", "Configurer")) }
            }
            if (Tab.BODY !in settings.hidden) Block(tr("No fap tracker", "Suivi no fap"), tr("In the section Body: the days since the last relapse, and the calendar of them all.", "Dans la section Corps : les jours depuis la dernière rechute, et leur calendrier.")) {
                Choice(R.drawable.ic_shield, tr("Show the tracker", "Afficher le suivi"), settings.showNoFap) { show -> write { db.settings().edit { it.copy(showNoFap = show) } } }
            }
            RestAlertBlock()
            BackupBlock(db, settings, write)
            AboutBlock(newVersion, openLicences)
        }
    }
}

/** The names of the languages are not translated: each is found by who reads it. The activity starts again for what Android itself writes, such as its calendar. */
@Composable
private fun LanguageBlock() {
    val activity = LocalActivity.current
    val choice = remember { LanguageChoice(activity ?: return@remember null) } ?: return
    var chosen by remember { mutableStateOf(choice.chosen) }
    Block(tr("Language", "Langue"), tr("Auto: French if your phone is in French, else English. The names of the exercises stay as they are.", "Auto : français si ton téléphone est en français, sinon anglais. Les noms des exercices restent comme ils sont.")) {
        Segments(listOf(null) + Language.entries, chosen, { when (it) { null -> "Auto"; Language.ENGLISH -> "English"; Language.FRENCH -> "Français" } }) { new -> chosen = new; choice.chosen = new; activity?.recreate() }
    }
}

/** The tabs to show. One stays at least. */
@Composable
private fun TabsBlock(hidden: Set<Tab>, show: (Tab, Boolean) -> Unit) = Block(tr("Tabs", "Onglets"), tr("Hide what you do not use. Its data stays, and it comes back when you show it again.", "Cache ce que tu n'utilises pas. Les données restent, et reviennent quand tu le réaffiches.")) {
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
    if (!allowed) Block("Notifications", tr("They are off for this app. The phone vibrates at the end of a rest, but the lock screen does not show the time left, and nothing asks about a workout left open.", "Elles sont coupées pour cette application. Le téléphone vibre à la fin d'un repos, mais l'écran verrouillé ne montre pas le temps restant, et rien ne signale une séance restée ouverte.")) {
        OutlinedButton({ context.startActivity(Intent(ACTION_APP_NOTIFICATION_SETTINGS).putExtra(EXTRA_APP_PACKAGE, context.packageName)) }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(tr("Allow the notifications", "Autoriser les notifications")) }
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
        write { try { action() } catch (e: Exception) { message = e.message ?: tr("It did not work.", "Ça n'a pas marché.") } }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) attempt {
            backup.export(db, Instant.now(), { context.stream(uri) { openOutputStream(it, "wt") } }, { context.stream(uri) { openInputStream(it) } })
            message = tr("Exported.", "Exporté.")
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) attempt { found = backup.inspect { context.stream(uri) { openInputStream(it) } } }
    }
    val last = settings.lastExportAt?.atZone(ZoneId.systemDefault())?.toLocalDate()

    Block(tr("Backup", "Sauvegarde"), tr("Your data is only on this phone. Export it to a file, and keep that file somewhere else.", "Tes données sont seulement sur ce téléphone. Exporte-les dans un fichier, et garde ce fichier ailleurs.")) {
        Text(tr("Last export: ", "Dernier export : ") + (last?.let { ago(it, LocalToday.current).lowercase() } ?: tr("never", "jamais")), Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
            Button({ export.launch("MeVsMe ${LocalDate.now()}.db") }, Modifier.weight(1f)) { Text(tr("Export", "Exporter")) }
            OutlinedButton({ restore.launch(arrayOf("*/*")) }, Modifier.weight(1f)) { Text(tr("Restore", "Restaurer")) }
        }
        message?.let { Text(it, Modifier.padding(top = 8.dp)) }
        if (backup.canGoBack) TextButton({ goingBack = true }) { Text(tr("Undo the last restore", "Annuler la dernière restauration")) }
    }

    found?.let { content ->
        val lastDay = content.lastDay?.let { tr(", the last one on $it", ", la dernière le $it") }.orEmpty()
        ConfirmDialog(
            tr("Replace all your data?", "Remplacer toutes tes données ?"), tr("The file holds ${count(content.routines, "routine")} and ${count(content.sessions, "session")}$lastDay. It replaces everything in the app, which then restarts.", "Le fichier contient ${count(content.routines, "programme")} et ${count(content.sessions, "séance")}$lastDay. Il remplace tout dans l'application, qui redémarre ensuite."),
            tr("Replace", "Remplacer"), { found = null },
        ) { attempt { backup.accept(db); context.restart() } }
    }
    if (goingBack) ConfirmDialog(tr("Undo the last restore?", "Annuler la dernière restauration ?"), tr("The data you had before it comes back. What you logged since is lost. The app restarts.", "Les données que tu avais avant reviennent. Ce que tu as noté depuis est perdu. L'application redémarre."), tr("Undo", "Annuler"), { goingBack = false }) {
        attempt { backup.goBack(); context.restart() }
    }
}

/** Which version it is, and where the last one is: its file when it is a [new] one, else its page. */
@Composable
private fun AboutBlock(new: Release?, openLicences: () -> Unit) {
    val context = LocalContext.current
    val links = LocalUriHandler.current
    val version = remember { context.version } + new?.let { tr(". Version ${it.version} is available", ". La version ${it.version} est disponible") }.orEmpty()
    Block(tr("About", "À propos"), tr("Version $version. To update, install the last version over this one: your data stays. Do not uninstall the app, that deletes your data.", "Version $version. Pour mettre à jour, installe la dernière version par-dessus celle-ci : tes données restent. Ne désinstalle pas l'application, cela efface tes données.")) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ links.openUri(new?.file ?: LAST_VERSION) }, Modifier.weight(1f)) { OneLine(if (new != null) tr("Download", "Télécharger") else tr("Last version", "Dernière version")) }
            OutlinedButton(openLicences, Modifier.weight(1f)) { OneLine("Licences") }
        }
    }
}

val Context.version: String get() = packageManager.getPackageInfo(packageName, 0).versionName!!

private fun <T> Context.stream(uri: Uri, open: android.content.ContentResolver.(Uri) -> T?): T = contentResolver.open(uri) ?: throw IOException(tr("The file cannot be opened.", "Le fichier ne peut pas être ouvert."))

/** The database in use is replaced at the start of the app only. */
private fun Context.restart() {
    startActivity(Intent.makeRestartActivityTask(packageManager.getLaunchIntentForPackage(packageName)!!.component))
    Runtime.getRuntime().exit(0)
}
