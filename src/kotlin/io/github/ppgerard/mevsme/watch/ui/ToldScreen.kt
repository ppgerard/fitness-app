package io.github.ppgerard.mevsme.watch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.gym.parseWeight
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.ui.TrailChoice
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.swim.pace100
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Chips
import io.github.ppgerard.mevsme.ui.DayButton
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.SwimTheme
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.watch.Outing
import io.github.ppgerard.mevsme.watch.Told
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** A run without the watch: a new one, or the one of [id] to correct. */
@Composable
fun ToldRunScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit) = RunTheme {
    val (old, isRead) = remember { if (id == 0L) flowOf(null to true) else db.run().observeRun(id).map { it to true } }.collectAsState(null to false).value
    if (!isRead) return@RunTheme
    var heart by rememberSaveable { mutableStateOf(old?.run?.heart?.toString().orEmpty()) }
    var isTrail by rememberSaveable { mutableStateOf(old?.run?.isTrail == true) }
    val bpm = heart.toIntOrNull()?.takeIf { it in 40..230 }
    ToldPage(RUNS, old, { pace(it.metres, it.seconds.toDouble()).orEmpty() }, heart.isEmpty() || bpm != null, back, { told -> write { db.run().tell(told, bpm, isTrail, old?.session, Instant.now(), ZoneId.systemDefault()) } }) {
        Block(tr("Heart rate", "Fréquence cardiaque"), tr("The average, if you know it.", "La moyenne, si tu la connais."), R.drawable.ic_heart) { Digits(heart, "bpm", Modifier.fillMaxWidth(0.5f), 3) { heart = it } }
        Block(tr("About this run", "À propos de cette course"), null, R.drawable.ic_flag) { TrailChoice(isTrail) { isTrail = it } }
    }
}

@Composable
fun ToldSwimScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit) = SwimTheme {
    val (old, isRead) = remember { if (id == 0L) flowOf(null to true) else db.swim().observeSwim(id).map { it to true } }.collectAsState(null to false).value
    if (!isRead) return@SwimTheme
    var stroke by rememberSaveable { mutableStateOf(old?.swim?.stroke) }
    ToldPage(SWIMS, old, { pace100(it.seconds / it.metres * 100) }, true, back, { told -> write { db.swim().tell(told, stroke, old?.session, Instant.now(), ZoneId.systemDefault()) } }) {
        Block(tr("Stroke", "Style de nage"), null, R.drawable.ic_swim) { Chips(Stroke.entries, stroke, { it.label }) { stroke = it.takeIf { it != stroke } } }
    }
}

/** What both sports ask: the day, the distance and the time. The pace shows as you type, to see a mistake. */
@Composable
private fun ToldPage(look: Look, old: Outing?, pace: (Told) -> String, isRight: Boolean, back: () -> Unit, save: (Told) -> Unit, more: @Composable () -> Unit) {
    val today = LocalToday.current
    val (unit, size) = look.unit
    var day by rememberSaveable { mutableStateOf(old?.session?.day ?: today) }
    var distance by rememberSaveable { mutableStateOf(old?.let { formatWeight(it.metres / size) }.orEmpty()) }
    val before = old?.seconds
    var hours by rememberSaveable { mutableStateOf(before?.div(3600)?.takeIf { it > 0 }?.toString().orEmpty()) }
    var minutes by rememberSaveable { mutableStateOf(before?.let { "${it / 60 % 60}" }.orEmpty()) }
    var seconds by rememberSaveable { mutableStateOf(before?.let { "${it % 60}" }.orEmpty()) }
    val time = (hours.toIntOrNull() ?: 0) * 3600 + (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
    val metres = (parseWeight(distance) ?: 0.0) * size
    val told = if (metres > 0 && time > 0) Told(day, metres, time) else null
    Page(if (old == null) tr("Add a ${look.one}", "Ajouter une ${look.one}") else tr("Edit the ${look.one}", "Modifier la ${look.one}"), back, actions = { Button({ told?.let(save); back() }, Modifier.padding(end = 12.dp), enabled = told != null && isRight) { Text(tr("Save", "Enregistrer")) } }) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            Block(tr("Day", "Jour"), null, R.drawable.ic_calendar) { DayButton(day, today) { day = it } }
            Block(tr("Distance and time", "Distance et temps"), null, look.icon) {
                OutlinedTextField(
                    distance, { distance = it }, Modifier.fillMaxWidth(0.5f).padding(top = 10.dp), label = { Text("Distance") }, suffix = { Text(unit) }, singleLine = true, isError = distance.isNotEmpty() && metres <= 0,
                    textStyle = MaterialTheme.typography.headlineSmall, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                )
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    Digits(hours, "h", Modifier.weight(1f), 2) { hours = it }
                    Digits(minutes, "min", Modifier.weight(1f), 3) { minutes = it }
                    Digits(seconds, "s", Modifier.weight(1f), 2) { seconds = it }
                }
                Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(told?.let(pace) ?: "–", style = MaterialTheme.typography.headlineSmall)
                    Text(tr("Pace", "Allure"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            more()
        }
    }
}

@Composable
private fun Digits(text: String, name: String, modifier: Modifier, most: Int, change: (String) -> Unit) = OutlinedTextField(
    text, { new -> if (new.length <= most && new.all(Char::isDigit)) change(new) }, modifier.padding(top = 8.dp), label = { Text(name) }, singleLine = true,
    textStyle = MaterialTheme.typography.headlineSmall, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
)
