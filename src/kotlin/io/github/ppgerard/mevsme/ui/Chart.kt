package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private val DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/** Round values that frame [min] and [max], three to six of them. */
fun ticks(min: Double, max: Double): List<Double> {
    val span = (max - min).takeIf { it > 0 } ?: (abs(max) * 0.1).coerceAtLeast(1.0)
    val power = 10.0.pow(floor(log10(span / 3)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).map { it * power }.first { span / it <= 4 }
    val first = floor(min / step).toLong()
    val last = ceil(max / step).toLong().coerceAtLeast(first + 2)
    return (first..last).map { it * step }
}

/**
 * One value over time, oldest first. The line above the chart tells the last point, or the one under the finger. A single
 * series: its name is the title of the block around it.
 */
@Composable
fun LineChart(points: List<Pair<LocalDate, Double>>, text: (Double) -> String, modifier: Modifier = Modifier) {
    if (points.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val small = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val scale = remember(points) { ticks(points.minOf { it.second }, points.maxOf { it.second }) }
    var chosen by remember(points) { mutableIntStateOf(points.lastIndex) }
    var left by remember { mutableFloatStateOf(0f) }
    var right by remember { mutableFloatStateOf(1f) }
    val first = points.first().first.toEpochDay()
    val days = (points.last().first.toEpochDay() - first).coerceAtLeast(1)
    val x = { i: Int -> if (points.size == 1) (left + right) / 2 else left + (right - left) * (points[i].first.toEpochDay() - first) / days }
    val choose by rememberUpdatedState { at: Float -> chosen = points.indices.minBy { abs(x(it) - at) } }

    Column(modifier) {
        val (day, value) = points[chosen]
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text(value), style = MaterialTheme.typography.headlineSmall)
            Text(day.format(DAY), color = colors.onSurfaceVariant)
        }
        Canvas(
            Modifier.fillMaxWidth().height(170.dp).padding(top = 8.dp)
                .semantics { contentDescription = "Curve of ${points.size} values, from ${text(points.first().second)} to ${text(points.last().second)}" }
                .pointerInput(Unit) { detectTapGestures(onPress = { choose(it.x) }) }
                .pointerInput(Unit) { detectHorizontalDragGestures(onDragStart = { choose(it.x) }) { change, _ -> choose(change.position.x) } },
        ) {
            val names = scale.map { measurer.measure(text(it), small) }
            val dot = 4.dp.toPx()
            left = names.maxOf { it.size.width } + 8.dp.toPx() + dot
            right = size.width - 2 * dot
            val top = names.first().size.height / 2f
            val bottom = size.height - names.first().size.height * 1.8f
            val y = { v: Double -> (bottom - (bottom - top) * (v - scale.first()) / (scale.last() - scale.first())).toFloat() }
            scale.forEachIndexed { i, v ->
                drawLine(colors.outlineVariant, Offset(left - dot, y(v)), Offset(size.width, y(v)), 1.dp.toPx())
                drawText(names[i], topLeft = Offset(0f, y(v) - names[i].size.height / 2f))
            }
            val ends = if (points.size == 1) emptyList() else listOf(points.first().first, points.last().first).map { measurer.measure(it.format(DAY), small) }
            ends.forEachIndexed { i, name -> drawText(name, topLeft = Offset(if (i == 0) left - dot else size.width - name.size.width, size.height - name.size.height)) }

            if (chosen != points.lastIndex) drawLine(colors.outline, Offset(x(chosen), top), Offset(x(chosen), bottom), 1.dp.toPx())
            val line = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.second)) else lineTo(x(i), y(p.second)) } }
            drawPath(line, colors.primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Too many points would hide the line: then only the chosen one is marked.
            points.forEachIndexed { i, p ->
                if (i != chosen && points.size > 40) return@forEachIndexed
                val at = Offset(x(i), y(p.second))
                val radius = if (i == chosen) dot * 1.5f else dot
                drawCircle(colors.surfaceContainerLow, radius + 2.dp.toPx(), at)
                drawCircle(colors.primary, radius, at)
            }
        }
    }
}
