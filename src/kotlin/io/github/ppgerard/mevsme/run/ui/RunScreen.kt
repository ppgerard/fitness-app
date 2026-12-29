package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.body.ui.PainLine
import io.github.ppgerard.mevsme.body.ui.PainQuestions
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.DeleteButton
import io.github.ppgerard.mevsme.run.Part
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.Track
import io.github.ppgerard.mevsme.run.Vma
import io.github.ppgerard.mevsme.run.clock
import io.github.ppgerard.mevsme.run.distance
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.step
import io.github.ppgerard.mevsme.run.summary
import io.github.ppgerard.mevsme.run.track
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.ROUND_TIMES
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.ui.ticks
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val HOUR = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

/** One run: its totals at once, then its details, read from its file. */
@Composable
fun RunScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, notePain: () -> Unit, openPain: (Long) -> Unit) {
    val past by remember { db.run().observeRun(id) }.collectAsState(null)
    val pains by remember { db.body().observePains() }.collectAsState(emptyList())
    val questions by remember { db.body().observeQuestions(id) }.collectAsState(emptyList())
    val vma = rememberVma(db)
    var deleting by rememberSaveable { mutableStateOf(false) }
    var read by remember { mutableStateOf(false) }
    val track by produceState<Track?>(null, id) { value = db.track(id, ZoneId.systemDefault()); read = true }
    val run = past ?: return
    Page("Run", back) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            Text(run.session.day.long() + track?.let { ", " + it.start.atZone(it.zone).format(HOUR) }.orEmpty(), Modifier.padding(start = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            pains.filter { it.sessionId == id }.forEach { PainLine(it) { openPain(it.id) } }
            Totals(run)
            if (questions.isNotEmpty()) PainQuestions(questions, db.body(), write)
            track?.let { Details(it, vma) { Zones(db, remember(it) { it.hearts() }, null, write) } }
            if (read) { // not before: the details would push the buttons away from under the finger
                SixMinutes(run.run) { test -> write { db.run().setTest(id, test) } }
                OutlinedButton(notePain, Modifier.fillMaxWidth()) { Text("Note a pain") }
                DeleteButton("Delete this run") { deleting = true }
            }
        }
    }
    if (deleting) ConfirmDialog("Delete this run?", "${run.session.day.long()}, ${run.run.summary}. It can be imported again from its file.", "Delete", { deleting = false }) {
        write { db.gym().delete(run.session) }
        back()
    }
}

@Composable
private fun Totals(past: PastRun) = Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
    val run = past.run
    Column(Modifier.padding(8.dp, 16.dp), Arrangement.spacedBy(16.dp)) {
        listOfNotNull(
            "Distance" to distance(run.metres), "Time" to clock(run.seconds.toDouble()), run.pace?.let { "Pace" to it },
            run.heart?.let { "Heart rate" to "$it bpm" }, run.maxHeart?.let { "Highest" to "$it bpm" }, run.ascent?.let { "Climb" to "$it m" },
            run.cadence?.let { "Steps / min" to "$it" }, run.step?.let { "Step length" to step(it) }, run.calories?.let { "Energy" to "$it kcal" },
        ).chunked(3).forEach { line ->
            Row {
                line.forEach { (label, value) -> Total(label, value) }
                repeat(3 - line.size) { Total("", "") }
            }
        }
    }
}

@Composable
private fun Details(track: Track, vma: Vma?, zones: @Composable () -> Unit) {
    val moments = remember(track) { track.moments() }
    val kilometres = remember(track) { track.kilometres() }
    val laps = remember(track) { track.laps().takeUnless { laps -> laps.dropLast(1).all { abs(it.metres - 1000) < 15 } }.orEmpty() } // else the kilometres already tell it
    if (track.points.any { it.lat != null }) Block("Route", null) { Route(track, Modifier.fillMaxWidth().height(260.dp).padding(top = 8.dp)) }
    if (moments.isNotEmpty()) {
        val place = { metres: Double -> distance(metres) }
        val usual = moments.map { it.pace }.sorted()[moments.size / 2]
        // A stop would flatten all the rest: slower than a walk between two efforts, the line leaves at the bottom.
        val slowest = minOf(moments.maxOf { it.pace }, usual * 1.6)
        Block("Pace", null) {
            LineChart(moments.map { it.metres to it.pace }, { clock(it) + " /km" }, place, idle = pace(track.metres, track.moving.toDouble())!! + " on average", scale = ticks(moments.minOf { it.pace }, slowest, ROUND_TIMES), down = true)
        }
        val steps = moments.mapNotNull { moment -> moment.cadence?.let { moment.metres to it.toDouble() } }
        if (steps.size > 1) Block("Step rate", null) { LineChart(steps, { "${it.roundToInt()} /min" }, place, idle = track.cadence?.let { "$it /min on average" }, steps = WHOLE) }
        val hearts = moments.mapNotNull { moment -> moment.heart?.let { moment.metres to it.toDouble() } }
        if (hearts.size > 1) Block("Heart rate", null) { LineChart(hearts, { "${it.roundToInt()} bpm" }, place, idle = track.heart?.let { "$it bpm on average" }, steps = WHOLE) }
        if (hearts.size > 1) zones()
        val heights = moments.mapNotNull { moment -> moment.altitude?.let { moment.metres to it } }
        if (heights.size > 1) Block("Altitude", null) {
            LineChart(heights, { "${it.roundToInt()} m" }, place, idle = track.ascent?.let { "$it m of climb" } ?: "${heights.maxOf { it.second }.roundToInt()} m at the highest", steps = WHOLE)
        }
    }
    if (laps.isNotEmpty()) Block("Laps", if (vma == null) "As marked on the watch. A longer bar is a faster lap." else "As marked on the watch. The bars are in percent of your VMA of today, ${speed(vma.kmh)}.") { Parts(laps, laps.indices.map { "${it + 1}" }, whole = false, vma) }
    if (kilometres.size > 1) Block("Kilometres", "A longer bar is a faster kilometre.") { Parts(kilometres, kilometres.mapIndexed { i, it -> if (it.metres > 999) "${i + 1}" else distance(it.metres) }, whole = true) }
}

/** The parts of a run. The bars show the speed, from 0, with the percent of the [vma] when it is given. [whole]: they are all as long, their length is not told. */
@Composable
private fun Parts(parts: List<Part>, names: List<String>, whole: Boolean, vma: Vma? = null) {
    val fastest = parts.maxOf { it.metres / it.seconds }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val heart = parts.any { it.heart != null }
    val steps = parts.any { it.cadence != null }
    @Composable
    fun line(name: String, distance: String, time: String, pace: String, bpm: String, cadence: String, bar: (@Composable () -> Unit)?) =
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            val style = MaterialTheme.typography.bodyMedium
            val color = if (bar == null) muted else Color.Unspecified
            OneLine(name, Modifier.width(if (whole) 48.dp else 18.dp), muted, style)
            Box(Modifier.weight(1f), Alignment.CenterStart) { bar?.invoke() }
            if (!whole) { OneLine(distance, Modifier.width(58.dp), color, style); OneLine(time, Modifier.width(44.dp), color, style) }
            OneLine(pace, Modifier.width(42.dp), color, if (bar == null) style else style.copy(fontWeight = FontWeight.Bold))
            if (heart) OneLine(bpm, Modifier.width(32.dp), color, style)
            if (steps) OneLine(cadence, Modifier.width(36.dp), color, style)
        }
    Column(Modifier.padding(top = 8.dp)) {
        line(if (whole) "km" else "", "", "time", "/km", "bpm", "steps", null)
        parts.forEachIndexed { i, part ->
            line(names[i], distance(part.metres), clock(part.seconds), clock(part.seconds / part.metres * 1000), part.heart?.toString() ?: "–", part.cadence?.toString() ?: "–") {
                val primary = MaterialTheme.colorScheme.primary
                Box(
                    Modifier.fillMaxWidth((part.metres / part.seconds / fastest).toFloat()).height(if (vma == null) 12.dp else 20.dp)
                        .background(if (vma == null) primary else primary.copy(alpha = 0.3f), RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)),
                )
                if (vma != null) OneLine("${(vma.part(part) * 100).roundToInt()}%", Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
