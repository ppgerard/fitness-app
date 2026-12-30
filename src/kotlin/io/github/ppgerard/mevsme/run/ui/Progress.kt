package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.text
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.ZONES
import io.github.ppgerard.mevsme.run.distanceName
import io.github.ppgerard.mevsme.run.metresPerBeat
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.zoneStarts
import io.github.ppgerard.mevsme.run.zones
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayChart
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.tints
import io.github.ppgerard.mevsme.watch.ui.Bests
import io.github.ppgerard.mevsme.watch.ui.RUNS
import io.github.ppgerard.mevsme.watch.ui.WeeksBlock
import java.time.Duration
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.map

/** The days over which the time in zones adds up. */
private const val DAYS = 28L

/** What the runs say together: the weeks, the best times, the VMA, the pace against the heart rate, the step rate, the zones. */
@Composable
fun Progress(db: AppDatabase, runs: List<PastRun>, write: Write, open: (Long) -> Unit, openPaces: () -> Unit) {
    val today = LocalToday.current
    val tints = MaterialTheme.tints
    val bests by remember { db.run().observeBests() }.collectAsState(emptyList())
    val hearts by remember(today) { db.run().observeHearts(today.minusDays(DAYS - 1)) }.collectAsState(emptyList())
    // Trails are left out of what the hills and the ground would change.
    val road = remember(runs) { runs.asReversed().filter { !it.run.isTrail } }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp, 10.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
        WeeksBlock(RUNS, runs, today)
        if (bests.isNotEmpty()) Bests(RUNS, tr("The fastest part of any run on the road. A pause counts in the time.", "La partie la plus rapide de toutes tes courses sur route. Une pause compte dans le temps."), bests, ::distanceName, { pace(it.metres.toDouble(), it.seconds)!! }, open)
        VmaBlock(rememberVma(db), open, openPaces)
        val beats = remember(road) { road.mapNotNull { past -> past.run.metresPerBeat?.let { past.session.day to it } } }
        if (beats.isNotEmpty()) Block(tr("Metres per heartbeat", "Mètres par battement"), tr("Your pace against your heart rate. The line goes up when the same effort takes you further. Heat and intervals pull it down.", "Ton allure par rapport à ton cœur. La courbe monte quand le même effort te mène plus loin. La chaleur et le fractionné la font baisser."), R.drawable.ic_heart, tints.heart) {
            DayChart(beats, { String.format(language.locale, "%.2f m", it) }, Modifier.padding(top = 12.dp), color = tints.heart, average = beats.map { it.second }.average()) { listOf(tr("Best", "Meilleur") to it.max()) }
        }
        val steps = remember(road) { road.mapNotNull { past -> past.run.cadence?.let { past.session.day to it.toDouble() } } }
        if (steps.isNotEmpty()) Block(tr("Step rate", "Cadence"), tr("The steps per minute of each run. It also goes up with the pace: compare runs of the same kind.", "Les pas par minute de chaque course. La cadence monte aussi avec l'allure : compare des courses du même genre."), R.drawable.ic_steps, tints.steps) {
            DayChart(steps, { "${it.roundToInt()} /min" }, Modifier.padding(top = 12.dp), WHOLE, tints.steps, steps.map { it.second }.average()) { listOf(tr("Highest", "Maximum") to it.max()) }
        }
        if (runs.any { it.run.heart != null }) Zones(db, hearts.associate { it.bpm to it.seconds }, tr("The last 4 weeks, trails included.", "Les 4 dernières semaines, trails compris."), write)
    }
}

private val NAMES get() = listOf(tr("Very easy", "Très facile"), tr("Easy", "Facile"), tr("Steady", "Modérée"), tr("Hard", "Dure"), "Maximum")

/** The time in each heart rate zone. They are those set on the watch. When it does not tell them, they come from the highest heart rate, which is changed here. */
@Composable
fun Zones(db: AppDatabase, hearts: Map<Int, Double>, note: String?, write: Write) {
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val seen by remember { db.run().observeHighest() }.collectAsState(null)
    val watch by remember { db.run().observeWatchZones().map { it.orEmpty() } }.collectAsState(null)
    var changing by rememberSaveable { mutableStateOf(false) }
    val highest = settings?.maxHeart ?: seen ?: return
    val told = watch ?: return
    val starts = if (told.isEmpty()) zoneStarts(highest) else zoneStarts(told)
    val zones = zones(hearts, starts)
    val total = zones.sum()
    val tint = MaterialTheme.tints.heart
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Block(tr("Time in heart rate zones", "Temps par zone cardiaque"), note, R.drawable.ic_heart, tint) {
        Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
            (ZONES downTo 1).forEach { zone ->
                val seconds = zones[zone - 1]
                val share = if (total > 0) seconds / total else 0.0
                val (start, next) = starts[zone - 1] to starts.getOrNull(zone)
                val range = if (next == null) "$start+" else if (start == 0) tr("under $next", "moins de $next") else "$start–${next - 1}"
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
        if (told.isNotEmpty()) Text(tr("Zones set on your watch, as in your last run.", "Zones réglées sur ta montre, comme dans ta dernière course."), Modifier.padding(top = 12.dp), muted, style = MaterialTheme.typography.bodySmall)
        else Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (settings?.maxHeart == null) tr("Highest heart rate: $highest bpm, from your runs", "Fréquence cardiaque maximale : $highest bpm, d'après tes courses") else tr("Highest heart rate: $highest bpm", "Fréquence cardiaque maximale : $highest bpm"), Modifier.weight(1f), muted, style = MaterialTheme.typography.bodySmall)
            TextButton({ changing = true }) { Text(tr("Change", "Modifier")) }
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
        dismissButton = { if (chosen && seen != null) TextButton({ save(null); close() }) { Text(tr("Use $seen, from my runs", "Utiliser $seen, d'après mes courses")) } else TextButton(close) { Text(tr("Cancel", "Annuler")) } },
        title = { Text(tr("Highest heart rate", "Fréquence cardiaque maximale")) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("The zones start at 50, 60, 70, 80 and 90% of it. Without a test, the app takes the highest one held for 10 seconds in a run.", "Les zones commencent à 50, 60, 70, 80 et 90 % de celle-ci. Sans test, l'application prend la plus haute tenue pendant 10 secondes en course."))
            OutlinedTextField(text, { text = it }, Modifier.width(140.dp), label = { Text("bpm") }, singleLine = true, isError = bpm == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        } },
    )
}
