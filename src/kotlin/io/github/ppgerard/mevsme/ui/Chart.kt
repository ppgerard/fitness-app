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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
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
import kotlin.math.pow

private val DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/** The steps between round numbers, and between round times. */
val ROUND = (-2..5).flatMap { power -> listOf(1.0, 2.0, 5.0).map { it * 10.0.pow(power) } }
/** For what is told without decimals: else two marks would have the same name. */
val WHOLE = ROUND.filter { it >= 1 }
val ROUND_TIMES = listOf(1.0, 2.0, 5.0, 10.0, 15.0, 30.0, 60.0, 120.0, 300.0, 600.0, 1800.0, 3600.0)

/** Round values that frame [min] and [max], three to six of them. */
fun ticks(min: Double, max: Double, steps: List<Double> = ROUND): List<Double> {
    val span = (max - min).takeIf { it > 0 } ?: (abs(max) * 0.1).coerceAtLeast(1.0)
    val step = steps.firstOrNull { span / it <= 4 } ?: steps.last()
    val first = floor(min / step).toLong()
    val last = ceil(max / step).toLong().coerceAtLeast(first + 2)
    return (first..last).map { it * step }
}

/** One value over time, oldest first. Until it is touched, the last point is told. */
@Composable
fun DayChart(points: List<Pair<LocalDate, Double>>, text: (Double) -> String, modifier: Modifier = Modifier, steps: List<Double> = ROUND) =
    LineChart(points.map { (day, value) -> day.toEpochDay().toDouble() to value }, text, { LocalDate.ofEpochDay(it.toLong()).format(DAY) }, modifier, steps = steps)

/**
 * A line. Above it, the value under the finger, with its [place]; before, [idle], or the last point when it is null. A single
 * series: its name is the title of the block around it. [down] puts the small values at the top: a pace. [columns]: one
 * column from 0 for each point, all as wide. [end] names the first and the last point under the chart.
 */
@Composable
fun LineChart(
    points: List<Pair<Double, Double>>, text: (Double) -> String, place: (Double) -> String, modifier: Modifier = Modifier,
    idle: String? = null, steps: List<Double> = ROUND, scale: List<Double> = ticks(points.minOf { it.second }, points.maxOf { it.second }, steps), down: Boolean = false, columns: Boolean = false, end: (Double) -> String = place,
) {
    if (points.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val small = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    var touched by remember(points) { mutableStateOf<Int?>(null) }
    val chosen = touched ?: if (idle == null) points.lastIndex else null
    var left by remember { mutableFloatStateOf(0f) }
    var right by remember { mutableFloatStateOf(1f) }
    val first = points.first().first
    val length = (points.last().first - first).takeIf { it > 0 } ?: 1.0
    val x = { i: Int -> if (columns) left + (right - left) * (i + 0.5f) / points.size else if (points.size == 1) (left + right) / 2 else (left + (right - left) * (points[i].first - first) / length).toFloat() }
    val choose by rememberUpdatedState { at: Float -> touched = points.indices.minBy { abs(x(it) - at) } }

    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(chosen?.let { text(points[it].second) } ?: idle!!, style = MaterialTheme.typography.headlineSmall)
            if (chosen != null) Text(place(points[chosen].first), color = colors.onSurfaceVariant)
        }
        Canvas(
            Modifier.fillMaxWidth().height(170.dp).padding(top = 8.dp)
                .semantics { contentDescription = "Chart of ${points.size} values, from ${text(points.first().second)} to ${text(points.last().second)}" }
                .pointerInput(Unit) { detectTapGestures(onPress = { choose(it.x) }) }
                .pointerInput(Unit) { detectHorizontalDragGestures(onDragStart = { choose(it.x) }) { change, _ -> choose(change.position.x) } },
        ) {
            val names = scale.map { measurer.measure(text(it), small) }
            val dot = 4.dp.toPx()
            left = names.maxOf { it.size.width } + 8.dp.toPx() + dot
            right = size.width - 2 * dot
            val top = names.first().size.height / 2f
            val bottom = size.height - names.first().size.height * 1.8f
            val y = { v: Double ->
                val part = (v.coerceIn(scale.first(), scale.last()) - scale.first()) / (scale.last() - scale.first())
                (bottom - (bottom - top) * if (down) 1 - part else part).toFloat()
            }
            scale.forEachIndexed { i, v ->
                drawLine(colors.outlineVariant, Offset(left - dot, y(v)), Offset(size.width, y(v)), 1.dp.toPx())
                drawText(names[i], topLeft = Offset(0f, y(v) - names[i].size.height / 2f))
            }
            val ends = if (points.size == 1) emptyList() else listOf(points.first().first, points.last().first).map { measurer.measure(end(it), small) }
            ends.forEachIndexed { i, name -> drawText(name, topLeft = Offset(if (i == 0) left - dot else size.width - name.size.width, size.height - name.size.height)) }

            if (columns) {
                val wide = minOf((right - left) / points.size - 2.dp.toPx(), 24.dp.toPx())
                val round = CornerRadius(4.dp.toPx())
                points.forEachIndexed { i, p -> if (p.second > 0) {
                    val column = Path().apply { addRoundRect(RoundRect(Rect(x(i) - wide / 2, y(p.second), x(i) + wide / 2, bottom), round, round)) }
                    drawPath(column, if (i == chosen) colors.primary else colors.primary.copy(alpha = 0.45f))
                } }
                return@Canvas
            }
            if (touched != null) drawLine(colors.outline, Offset(x(touched!!), top), Offset(x(touched!!), bottom), 1.dp.toPx())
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
