package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.count
import io.github.ppgerard.mevsme.gym.ui.text
import io.github.ppgerard.mevsme.run.Best
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.ZONES
import io.github.ppgerard.mevsme.run.clock
import io.github.ppgerard.mevsme.run.distance
import io.github.ppgerard.mevsme.run.distanceName
import io.github.ppgerard.mevsme.run.metresPerBeat
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.weeks
import io.github.ppgerard.mevsme.run.zoneStart
import io.github.ppgerard.mevsme.run.zones
import io.github.ppgerard.mevsme.ui.Bar
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayChart
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.ui.ticks
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private const val WEEKS = 12
/** The days over which the time in zones adds up. */
private const val DAYS = 28L

/** What the runs say together: the weeks, the VMA, the best times, the pace against the heart rate, the step rate, the zones. */
@Composable
fun Progress(db: AppDatabase, runs: List<PastRun>, write: Write, open: (Long) -> Unit, openPaces: () -> Unit) {
    val today = LocalDate.now()
    val bests by remember { db.run().observeBests() }.collectAsState(emptyList())
    val hearts by remember(today) { db.run().observeHearts(today.minusDays(DAYS - 1)) }.collectAsState(emptyList())
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp, 8.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
        Weeks(runs, today)
        VmaBlock(rememberVma(db), open, openPaces)
        if (bests.isNotEmpty()) Bests(bests, open)
        val beats = remember(runs) { runs.asReversed().mapNotNull { past -> past.run.metresPerBeat?.let { past.session.day to it } } }
        if (beats.isNotEmpty()) Block("Metres per heartbeat", "Your pace against your heart rate. The line goes up when the same effort takes you further. Hills, heat and intervals pull it down.") {
            DayChart(beats, { String.format(Locale.ROOT, "%.2f m", it) }, Modifier.padding(top = 8.dp))
        }
        val steps = remember(runs) { runs.asReversed().mapNotNull { past -> past.run.cadence?.let { past.session.day to it.toDouble() } } }
        if (steps.isNotEmpty()) Block("Step rate", "The steps per minute of each run, on average. It also goes up with the pace: compare runs of the same kind.") {
            DayChart(steps, { "${it.roundToInt()} /min" }, Modifier.padding(top = 8.dp), WHOLE)
        }
        if (runs.any { it.run.heart != null }) Zones(db, hearts.associate { it.bpm to it.seconds }, "The last 4 weeks.", write)
    }
}

@Composable
private fun Weeks(runs: List<PastRun>, today: LocalDate) {
    val weeks = remember(runs, today) { weeks(runs, today, WEEKS) }
    Block("Distance per week", null) {
        LineChart(
            weeks.mapIndexed { i, week -> i.toDouble() to week.metres / 1000 },
            { if (it == it.toInt().toDouble()) "${it.toInt()} km" else distance(it * 1000) },
            { weeks[it.toInt()].let { week -> "${week.monday.format(DAY)} – ${week.monday.plusDays(6).format(DAY)}\n${count(week.runs, "run")} · ${Duration.ofSeconds(week.seconds.toLong()).text()}" } },
            Modifier.padding(top = 4.dp), scale = ticks(0.0, weeks.maxOf { it.metres / 1000 }), columns = true, end = { weeks[it.toInt()].monday.format(DAY) },
        )
    }
}

/** One line for each distance. A tap opens the run. */
@Composable
private fun Bests(bests: List<Best>, open: (Long) -> Unit) = Block("Best times", "The fastest part of any run. A pause counts in the time.") {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    bests.forEach { best ->
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Open the run") { open(best.sessionId) }.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(distanceName(best.metres), fontWeight = FontWeight.Bold)
                Text(best.day.long(), color = muted, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(clock(best.seconds), fontWeight = FontWeight.Bold)
                Text(pace(best.metres.toDouble(), best.seconds)!!, color = muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

/** The time in each heart rate zone. The highest heart rate, which they come from, is changed here. */
@Composable
fun Zones(db: AppDatabase, hearts: Map<Int, Double>, note: String?, write: Write) {
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val seen by remember { db.run().observeHighest() }.collectAsState(null)
    var changing by rememberSaveable { mutableStateOf(false) }
    val highest = settings?.maxHeart ?: seen ?: return
    val zones = zones(hearts, highest)
    val total = zones.sum()
    Block("Time in heart rate zones", note) {
        Column(Modifier.padding(top = 8.dp)) {
            (ZONES downTo 1).forEach { zone ->
                val seconds = zones[zone - 1]
                val share = if (total > 0) seconds / total else 0.0
                val range = zoneStart(zone, highest).let { if (zone == ZONES) "$it+" else "$it–${zoneStart(zone + 1, highest) - 1}" }
                Bar("$zone · $range", if (total > 0) (seconds / zones.max()).toFloat() else 0f, "${(share * 100).roundToInt()}% · ${Duration.ofSeconds(seconds.roundToLong()).text()}", 92.dp, 126.dp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (settings?.maxHeart == null) "Highest heart rate: $highest bpm, from your runs" else "Highest heart rate: $highest bpm", Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton({ changing = true }) { Text("Change") }
        }
    }
    if (changing) HighestDialog(highest, seen, settings?.maxHeart != null, { changing = false }) { bpm -> write { db.settings().edit { it.copy(maxHeart = bpm) } } }
}

/** Asks for the highest heart rate. Null goes back to the one of the runs. */
@Composable
private fun HighestDialog(now: Int, seen: Int?, chosen: Boolean, close: () -> Unit, save: (Int?) -> Unit) {
    var text by rememberSaveable { mutableStateOf("$now") }
    val bpm = text.toIntOrNull()?.takeIf { it in 100..230 }
    AlertDialog(
        close, { Button({ save(bpm); close() }, enabled = bpm != null) { Text("OK") } },
        dismissButton = { if (chosen && seen != null) TextButton({ save(null); close() }) { Text("Use $seen, from my runs") } else TextButton(close) { Text("Cancel") } },
        title = { Text("Highest heart rate") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("The zones start at 50, 60, 70, 80 and 90% of it. Without a test, the app takes the highest one held for 10 seconds in a run.")
            OutlinedTextField(text, { text = it }, Modifier.width(140.dp), label = { Text("bpm") }, singleLine = true, isError = bpm == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        } },
    )
}
