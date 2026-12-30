package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.run.Run
import io.github.ppgerard.mevsme.run.VMA_DAYS
import io.github.ppgerard.mevsme.run.Vma
import io.github.ppgerard.mevsme.run.distanceName
import io.github.ppgerard.mevsme.run.vma
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.distance
import java.util.Locale
import kotlin.math.roundToInt

/** "15.4 km/h". */
fun speed(kmh: Double): String = String.format(Locale.ROOT, "%.1f km/h", kmh)

/** The VMA today, or null when nothing tells it. */
@Composable
fun rememberVma(db: AppDatabase): Vma? {
    val today = LocalToday.current
    val runs by remember { db.run().observeRuns() }.collectAsState(emptyList())
    val efforts by remember(today) { db.run().observeEfforts(today.minusDays(VMA_DAYS)) }.collectAsState(emptyList())
    return remember(runs, efforts) { vma(runs, efforts) }
}

private const val HOW = "For a true one: in a run, cover as much as you can in 6 minutes, then open that run here and mark it as a test."

/** The VMA, where it comes from, and the way to the paces. */
@Composable
fun VmaBlock(vma: Vma?, openRun: (Long) -> Unit, openPaces: () -> Unit) = Block("VMA", "Your speed at the maximum of oxygen.", R.drawable.ic_bolt) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (vma == null) { Text(HOW, Modifier.padding(top = 8.dp)); return@Block }
    Numbers(vma)
    Text(vma.origin, Modifier.padding(top = 12.dp))
    if (!vma.isTest) Text("Too low if you did not run it all out. $HOW", Modifier.padding(top = 4.dp), muted, style = MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Button(openPaces) { Text("Paces") }
        TextButton({ openRun(vma.from.sessionId) }) { Text("Open the run") }
    }
}

@Composable
private fun Numbers(vma: Vma) = Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
    // An estimate says so in its value: it is never read as a test.
    Total(if (vma.isTest) "VMA, from a test" else "VMA, estimated", if (vma.isTest) speed(vma.kmh) else "≈ " + speed(vma.kmh))
    Total("VO2max, ml/kg/min", "≈ ${vma.vo2max.roundToInt()}")
}

private val Vma.origin get() = if (isTest) "6-minute test: ${from.metres} m, ${from.day.long()}." else "From ${distanceName(from.metres)} in ${clock(from.seconds)}, ${from.day.long()}."

/** The times at each part of the VMA. */
@Composable
fun PacesScreen(db: AppDatabase, back: () -> Unit) = RunTheme {
    val vma = rememberVma(db)
    Page("Interval paces", back) { padding ->
        if (vma != null) Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            Block("VMA", null, R.drawable.ic_bolt) { Numbers(vma); Text(vma.origin, Modifier.padding(top = 12.dp)) }
            Block("Time for a distance", "At each part of your VMA.", R.drawable.ic_pace) {
                val lines = (120 downTo 60 step 5).map { percent -> listOf("$percent%") + listOf(200.0, 400.0, 1000.0).map { clock(vma.seconds(it, percent / 100.0)) } + speed(vma.kmh * percent / 100).removeSuffix(" km/h") }
                Line(listOf("", "200 m", "400 m", "1 km", "km/h"), Modifier.padding(top = 8.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                lines.forEachIndexed { i, line -> Line(line, if (line.first() == "100%") Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.small) else Modifier, bold = lines[i].first() == "100%") }
            }
        }
    }
}

@Composable
private fun Line(cells: List<String>, modifier: Modifier, color: Color = Color.Unspecified, bold: Boolean = false) = Row(modifier.fillMaxWidth().padding(vertical = 7.dp).semantics(mergeDescendants = true) {}) {
    cells.forEachIndexed { i, cell -> OneLine(cell, Modifier.weight(1f), color, MaterialTheme.typography.bodyLarge.let { if (bold || i == 0) it.copy(fontWeight = FontWeight.Bold) else it }) }
}

/** The fastest 6 minutes of a run: marked as a test, they give the VMA. */
@Composable
fun SixMinutes(run: Run, mark: (Boolean) -> Unit) {
    val metres = run.sixMinutes ?: return
    Block("Fastest 6 minutes", if (run.isTest) "They give your VMA." else "If you ran them as fast as you could, mark them as a test: they give your VMA.", R.drawable.ic_bolt) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text(distance(metres), style = MaterialTheme.typography.headlineSmall)
            Text(if (run.isTest) "VMA ${speed(metres / 100)}" else "", Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant)
            Text("6-minute test")
            Switch(run.isTest, mark, Modifier.semantics { contentDescription = "6-minute test" })
        }
    }
}
