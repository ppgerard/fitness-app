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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.run.VMA_DAYS
import io.github.ppgerard.mevsme.run.Vma
import io.github.ppgerard.mevsme.run.distanceName
import io.github.ppgerard.mevsme.run.vma
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.watch.clock
import kotlin.math.roundToInt

/** "15.4 km/h". */
fun speed(kmh: Double): String = String.format(language.locale, "%.1f km/h", kmh)

/** The VMA today, or null when nothing tells it. */
@Composable
fun rememberVma(db: AppDatabase): Vma? {
    val today = LocalToday.current
    val runs by remember { db.run().observeRuns() }.collectAsState(emptyList())
    val efforts by remember(today) { db.run().observeEfforts(today.minusDays(VMA_DAYS)) }.collectAsState(emptyList())
    return remember(runs, efforts) { vma(runs, efforts) }
}

private val HOW get() = tr("For a true one: in a run, cover as much as you can in 6 minutes, then open that run here and mark it as a test.", "Pour une vraie valeur : pendant une course, parcours le plus de distance possible en 6 minutes, puis ouvre cette course ici et marque-la comme un test.")

/** The VMA, where it comes from, and the way to the paces. */
@Composable
fun VmaBlock(vma: Vma?, openRun: (Long) -> Unit, openPaces: () -> Unit) = Block("VMA", tr("Your speed at the maximum of oxygen.", "Ta vitesse maximale aérobie."), R.drawable.ic_bolt) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (vma == null) { Text(HOW, Modifier.padding(top = 8.dp)); return@Block }
    Numbers(vma)
    Text(vma.origin, Modifier.padding(top = 12.dp))
    if (!vma.isTest) Text(tr("Too low if you did not run it all out. $HOW", "Trop basse si tu n'as pas couru à fond. $HOW"), Modifier.padding(top = 4.dp), muted, style = MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Button(openPaces) { Text(tr("Paces", "Allures")) }
        TextButton({ openRun(vma.from.sessionId) }) { Text(tr("Open the run", "Ouvrir la course")) }
    }
}

@Composable
private fun Numbers(vma: Vma) = Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
    // An estimate says so in its value: it is never read as a test.
    Total(if (vma.isTest) tr("VMA, from a test", "VMA, d'après un test") else tr("VMA, estimated", "VMA, estimée"), if (vma.isTest) speed(vma.kmh) else "≈ " + speed(vma.kmh))
    Total("VO2max, ml/kg/min", "≈ ${vma.vo2max.roundToInt()}")
}

private val Vma.origin get() = if (isTest) tr("6-minute test: ${from.metres} m, ${from.day.long()}.", "Test de 6 minutes : ${from.metres} m, ${from.day.long()}.") else tr("From ${distanceName(from.metres)} in ${clock(from.seconds)}, ${from.day.long()}.", "D'après ${distanceName(from.metres)} en ${clock(from.seconds)}, ${from.day.long()}.")

/** The times at each part of the VMA. */
@Composable
fun PacesScreen(db: AppDatabase, back: () -> Unit) = RunTheme {
    val vma = rememberVma(db)
    Page(tr("Interval paces", "Allures de fractionné"), back) { padding ->
        if (vma != null) Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            Block("VMA", null, R.drawable.ic_bolt) { Numbers(vma); Text(vma.origin, Modifier.padding(top = 12.dp)) }
            Block(tr("Time for a distance", "Temps pour une distance"), tr("At each part of your VMA.", "À chaque pourcentage de ta VMA."), R.drawable.ic_pace) {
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
