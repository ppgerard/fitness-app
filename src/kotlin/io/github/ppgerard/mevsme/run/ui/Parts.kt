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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.run.Part
import io.github.ppgerard.mevsme.run.Track
import io.github.ppgerard.mevsme.run.Vma
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.distance
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The run in parts: its kilometres, or the laps marked on the watch. A longer bar is a faster part, and the fastest one is full. */
@Composable
fun Parts(track: Track, vma: Vma?) {
    val kilometres = remember(track) { track.kilometres() }
    val laps = remember(track) { track.laps().takeUnless { laps -> laps.dropLast(1).all { abs(it.metres - 1000) < 15 } }.orEmpty() } // else the kilometres already tell it
    var byLap by rememberSaveable { mutableStateOf(false) }
    if (kilometres.size < 2 && laps.isEmpty()) return
    val showLaps = byLap && laps.isNotEmpty()
    Block(if (showLaps) "Per lap" else "Per kilometre", null, R.drawable.ic_flag) {
        if (laps.isNotEmpty()) Segments(listOf(false, true), byLap, { if (it) "Laps" else "Kilometres" }) { byLap = it }
        Column(Modifier.padding(top = 12.dp)) { if (showLaps) Laps(laps, vma) else Kilometres(kilometres) }
    }
}

@Composable
private fun Kilometres(parts: List<Part>) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.bodyMedium
    val heart = parts.any { it.heart != null }
    val steps = parts.any { it.cadence != null }
    val rise = parts.any { it.rise != null }
    val fastest = fastest(parts)
    @Composable
    fun line(name: String, bpm: String, cadence: String, height: String, color: Color, bar: @Composable () -> Unit) =
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            OneLine(name, Modifier.width(34.dp), muted, style, TextAlign.Start)
            Box(Modifier.weight(1f), Alignment.CenterStart) { bar() }
            if (heart) OneLine(bpm, Modifier.width(34.dp), color, style, TextAlign.End)
            if (steps) OneLine(cadence, Modifier.width(38.dp), color, style, TextAlign.End)
            if (rise) OneLine(height, Modifier.width(38.dp), color, style, TextAlign.End)
        }
    line("km", "bpm", "steps", "± m", muted) { OneLine("pace", Modifier.padding(start = 10.dp), muted, style) }
    parts.forEachIndexed { i, part ->
        val name = if (part.metres > 999) "${i + 1}" else String.format(Locale.ROOT, "%.2f", part.metres / 1000)
        line(name, part.heart?.toString() ?: "–", part.cadence?.toString() ?: "–", part.rise?.let(::signed) ?: "–", Color.Unspecified) { Bar(part, fastest) }
    }
}

/** On two lines: a lap has more to tell than a kilometre. */
@Composable
private fun Laps(parts: List<Part>, vma: Vma?) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val fastest = fastest(parts)
    parts.forEachIndexed { i, part ->
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp)) {
            OneLine("${i + 1}", Modifier.width(24.dp).padding(top = 3.dp), muted, MaterialTheme.typography.bodyMedium, TextAlign.Start)
            Column(Modifier.weight(1f)) {
                Bar(part, fastest)
                val told = listOfNotNull(distance(part.metres), clock(part.seconds), part.heart?.let { "$it bpm" }, part.cadence?.let { "$it steps" }, vma?.let { "${(it.part(part) * 100).roundToInt()}% VMA" })
                Text(told.joinToString(" · "), Modifier.padding(start = 2.dp, top = 2.dp), muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Of whole parts, when there are some: the last metres are not a record. */
private fun fastest(parts: List<Part>): Part = (parts.filter { it.metres > parts.maxOf(Part::metres) * 0.3 }).maxBy { it.metres / it.seconds }

/** The speed from 0, with the pace on it. */
@Composable
private fun Bar(part: Part, fastest: Part) {
    val colors = MaterialTheme.colorScheme
    val best = part === fastest
    val share = (part.metres / part.seconds / (fastest.metres / fastest.seconds)).toFloat().coerceIn(0f, 1f)
    Box(contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth(share).height(26.dp).background(if (best) colors.primary else colors.primaryContainer, RoundedCornerShape(8.dp)))
        Text(clock(part.seconds / part.metres * 1000), Modifier.padding(start = 10.dp), if (best) colors.onPrimary else if (share > 0.35f) colors.onPrimaryContainer else colors.onSurface, fontWeight = if (best) FontWeight.Bold else FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}

/** "+12", "−5", "0". */
private fun signed(metres: Double): String = metres.roundToInt().let { if (it > 0) "+$it" else if (it < 0) "−${-it}" else "0" }
