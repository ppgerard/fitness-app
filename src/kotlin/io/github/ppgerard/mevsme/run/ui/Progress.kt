package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayChart
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.ui.ticks
import io.github.ppgerard.mevsme.ui.tints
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

/** What the runs say together: the weeks, the best times, the VMA, the pace against the heart rate, the step rate, the zones. */
@Composable
fun Progress(db: AppDatabase, runs: List<PastRun>, write: Write, open: (Long) -> Unit, openPaces: () -> Unit) {
    val today = LocalDate.now()
    val tints = MaterialTheme.tints
    val bests by remember { db.run().observeBests() }.collectAsState(emptyList())
    val hearts by remember(today) { db.run().observeHearts(today.minusDays(DAYS - 1)) }.collectAsState(emptyList())
    // Trails are left out of what the hills and the ground would change.
    val road = remember(runs) { runs.asReversed().filter { !it.run.isTrail } }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp, 10.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
        Weeks(runs, today)
        if (bests.isNotEmpty()) Bests(bests, open)
        VmaBlock(rememberVma(db), open, openPaces)
        val beats = remember(road) { road.mapNotNull { past -> past.run.metresPerBeat?.let { past.session.day to it } } }
        if (beats.isNotEmpty()) Block("Metres per heartbeat", "Your pace against your heart rate. The line goes up when the same effort takes you further. Heat and intervals pull it down.", R.drawable.ic_heart, tints.heart) {
            DayChart(beats, { String.format(Locale.ROOT, "%.2f m", it) }, Modifier.padding(top = 12.dp), color = tints.heart, average = beats.map { it.second }.average()) { listOf("Best" to it.max()) }
        }
        val steps = remember(road) { road.mapNotNull { past -> past.run.cadence?.let { past.session.day to it.toDouble() } } }
        if (steps.isNotEmpty()) Block("Step rate", "The steps per minute of each run. It also goes up with the pace: compare runs of the same kind.", R.drawable.ic_steps, tints.steps) {
            DayChart(steps, { "${it.roundToInt()} /min" }, Modifier.padding(top = 12.dp), WHOLE, tints.steps, steps.map { it.second }.average()) { listOf("Highest" to it.max()) }
        }
        if (runs.any { it.run.heart != null }) Zones(db, hearts.associate { it.bpm to it.seconds }, "The last 4 weeks, trails included.", write)
    }
}

@Composable
private fun Weeks(runs: List<PastRun>, today: LocalDate) {
    val weeks = remember(runs, today) { weeks(runs, today, WEEKS) }
    // The average leaves out the weeks before the first run, and this one, which is not over.
    val over = weeks.dropWhile { it.runs == 0 }.let { if (it.size > 1) it.dropLast(1) else it }
    val average = if (over.isEmpty()) 0.0 else over.sumOf { it.metres } / over.size
    Block("Distance per week", null, R.drawable.ic_bars) {
        LineChart(
            weeks.mapIndexed { i, week -> i.toDouble() to week.metres / 1000 }, { distance(it * 1000) },
            { weeks[it.toInt()].let { week -> "${count(week.runs, "run")}, ${week.monday.format(DAY)} – ${week.monday.plusDays(6).format(DAY)}" } },
            weeks.mapIndexed { i, week -> i.toDouble() to week.monday.format(DAY) }.filterIndexed { i, _ -> i % 4 == 3 }, Modifier.padding(top = 12.dp),
            listOf(Stat("This week", distance(weeks.last().metres)), Stat("Average", distance(average), isLine = true), Stat("Most", distance(weeks.maxOf { it.metres }))),
            average / 1000, axis = { "${it.toInt()}" }, scale = ticks(0.0, weeks.maxOf { it.metres / 1000 }, WHOLE), columns = true,
        )
    }
}

/** One line for each distance. A tap opens the run. */
@Composable
private fun Bests(bests: List<Best>, open: (Long) -> Unit) = Block("Best times", "The fastest part of any run on the road. A pause counts in the time.", R.drawable.ic_trophy) {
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

private val NAMES = listOf("Very easy", "Easy", "Steady", "Hard", "Maximum")

/** The time in each heart rate zone. The highest heart rate, which they come from, is changed here. */
@Composable
fun Zones(db: AppDatabase, hearts: Map<Int, Double>, note: String?, write: Write) {
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val seen by remember { db.run().observeHighest() }.collectAsState(null)
    var changing by rememberSaveable { mutableStateOf(false) }
    val highest = settings?.maxHeart ?: seen ?: return
    val zones = zones(hearts, highest)
    val total = zones.sum()
    val tint = MaterialTheme.tints.heart
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Block("Time in heart rate zones", note, R.drawable.ic_heart, tint) {
        Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
            (ZONES downTo 1).forEach { zone ->
                val seconds = zones[zone - 1]
                val share = if (total > 0) seconds / total else 0.0
                val range = zoneStart(zone, highest).let { if (zone == ZONES) "$it+" else "$it–${zoneStart(zone + 1, highest) - 1}" }
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Column(Modifier.width(92.dp)) {
                        OneLine("$zone ${NAMES[zone - 1]}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), align = TextAlign.Start)
                        OneLine("$range bpm", color = muted, style = MaterialTheme.typography.bodySmall, align = TextAlign.Start)
                    }
                    // The higher the zone, the darker the bar (the lighter in the dark theme).
                    Box(Modifier.weight(1f).height(18.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(6.dp))) {
                        if (share > 0) Box(Modifier.fillMaxWidth((seconds / zones.max()).toFloat()).fillMaxHeight().background(tint.copy(alpha = 0.25f + 0.15f * zone), RoundedCornerShape(6.dp)))
                    }
                    Column(Modifier.width(62.dp), horizontalAlignment = Alignment.End) {
                        OneLine("${(share * 100).roundToInt()}%", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        OneLine(Duration.ofSeconds(seconds.roundToLong()).text(), color = muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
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
