package io.github.ppgerard.mevsme.gym.rest

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
import android.provider.Settings.EXTRA_APP_PACKAGE
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.SettingsDao
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Write
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

private val REST = 10..3600
private const val STEP = 10

/** 95 is "1:35". */
fun clock(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

/** Changes the time, and moves the end of a running rest with it: the time kept is the one really used. */
fun Settings.restChanged(by: Int, now: Instant): Settings {
    val seconds = (restSeconds + by).coerceIn(REST)
    val end = restEndsAt?.takeIf { it > now }?.plusSeconds((seconds - restSeconds).toLong())
    return copy(restSeconds = seconds, restEndsAt = end?.takeIf { it > now })
}

/** The rest countdown, at the bottom of the workout. Started by hand only. */
@Composable
fun RestBar(settings: Settings, dao: SettingsDao, write: Write) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val left by produceState(0, settings.restEndsAt) {
        while (true) {
            val millis = settings.restEndsAt?.let { Duration.between(Instant.now(), it).toMillis() } ?: 0
            value = ((millis + 999) / 1000).toInt().coerceAtLeast(0)
            if (value == 0) break
            delay((millis - 1) % 1000 + 1)
        }
    }
    val running = left > 0
    var choosing by rememberSaveable { mutableStateOf(false) }
    var refused by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refused = !granted
        if (granted) write { dao.get().restEndsAt?.takeIf { it > Instant.now() }?.let { RestAlarm.set(context, it) } }
    }
    val change: ((Settings) -> Settings) -> Unit = { edit ->
        write {
            dao.edit(edit)
            val end = dao.get().restEndsAt
            if (end != null && end > Instant.now()) RestAlarm.set(context, end) else RestAlarm.cancel(context)
        }
    }

    Surface(color = colors.surfaceContainer, shadowElevation = 12.dp) {
        Column(Modifier.navigationBarsPadding()) {
            if (running) LinearProgressIndicator({ left.toFloat() / settings.restSeconds }, Modifier.fillMaxWidth())
            if (refused) Text(
                tr("Notifications are off: the phone vibrates, but the time left is not shown. Tap to allow them.", "Les notifications sont coupées : le téléphone vibre, mais le temps restant ne s'affiche pas. Touche ici pour les autoriser."),
                Modifier.fillMaxWidth().clickable { context.startActivity(Intent(ACTION_APP_NOTIFICATION_SETTINGS).putExtra(EXTRA_APP_PACKAGE, context.packageName)) }.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (choosing) FlowRow(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 90, 120, 150, 180, 240, 300).forEach { seconds ->
                    val chosen = seconds == settings.restSeconds
                    FilterChip(
                        chosen, { choosing = false; change { it.restChanged(seconds - it.restSeconds, Instant.now()) } }, { Text(clock(seconds)) },
                        leadingIcon = if (chosen) ({ Text("✓") }) else null,
                    )
                }
            }
            val narrow = PaddingValues(horizontal = 16.dp) // the time left keeps its room in large text
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                FilledTonalButton({ change { it.restChanged(-STEP, Instant.now()) } }, contentPadding = narrow) { Text("−$STEP") }
                OneLine(
                    clock(if (running) left else settings.restSeconds),
                    Modifier.weight(1f).widthIn(min = 72.dp).clip(MaterialTheme.shapes.small).clickable(onClickLabel = tr("Choose the time", "Choisir le temps")) { choosing = !choosing }
                        .semantics { contentDescription = if (running) tr("Rest left", "Repos restant") else tr("Rest time", "Temps de repos") },
                    style = MaterialTheme.typography.headlineMedium,
                )
                FilledTonalButton({ change { it.restChanged(+STEP, Instant.now()) } }, contentPadding = narrow) { Text("+$STEP") }
                if (running) Button({ change { it.copy(restEndsAt = null) } }) { Text("Stop") }
                else Button({
                    change { it.copy(restEndsAt = Instant.now().plusSeconds(it.restSeconds.toLong())) }
                    if (!RestAlarm.allowed(context)) { if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else refused = true }
                }) { Text(tr("Rest", "Repos")) }
            }
        }
    }
}
