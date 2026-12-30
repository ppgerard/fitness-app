package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.tr
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

private val DAY get() = dates("d MMM yyyy")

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

/** The round places from 0 to [end], six at most. */
fun marks(end: Double, steps: List<Double> = WHOLE): List<Double> {
    val step = steps.firstOrNull { end / it <= 6 } ?: steps.last()
    return (0..(end / step).toInt()).map { it * step }
}

/** One value over time, oldest first, under the latest one and what [more] says of them all. */
@Composable
fun DayChart(
    points: List<Pair<LocalDate, Double>>, text: (Double) -> String, modifier: Modifier = Modifier, steps: List<Double> = ROUND,
    color: Color = MaterialTheme.colorScheme.primary, average: Double? = null, more: (List<Double>) -> List<Pair<String, Double>> = { emptyList() },
) {
    if (points.isEmpty()) return
    val name = { at: Double -> LocalDate.ofEpochDay(at.toLong()).format(DAY) }
    val places = points.map { (day, value) -> day.toEpochDay().toDouble() to value }
    val stats = listOf(Stat(tr("Latest", "Dernier"), text(points.last().second))) + if (points.size < 2) emptyList() else
        more(points.map { it.second }).map { (label, value) -> Stat(label, text(value)) } + listOfNotNull(average?.let { Stat(tr("Average", "Moyenne"), text(it), isLine = true) })
    LineChart(places, text, name, listOf(places.first(), places.last()).distinctBy { it.first }.map { it.first to name(it.first) }, modifier, stats, average.takeIf { points.size > 1 }, color, steps = steps)
}

/**
 * A line, or [columns] from 0. The [stats] above it never move; the value under the finger shows in a bubble, with its
 * [place]. The finger follows a line; a column is tapped, and a slide is left to what is around the chart. A single series: its name is the title of the block around it. [marks] are the places named under the chart.
 * [average] is a dashed line. [down] puts the small values at the top: a pace. [axis] is the short form of [text], for the scale.
 */
@Composable
fun LineChart(
    points: List<Pair<Double, Double>>, text: (Double) -> String, place: (Double) -> String, marks: List<Pair<Double, String>>, modifier: Modifier = Modifier,
    stats: List<Stat> = emptyList(), average: Double? = null, color: Color = MaterialTheme.colorScheme.primary, axis: (Double) -> String = text,
    steps: List<Double> = ROUND, scale: List<Double> = ticks(points.minOf { it.second }, points.maxOf { it.second }, steps), down: Boolean = false, columns: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val small = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val told = MaterialTheme.typography.labelLarge.copy(color = colors.inverseOnSurface)
    val measurer = rememberTextMeasurer()
    var chosen by remember(points) { mutableStateOf<Int?>(null) }
    var left by remember { mutableFloatStateOf(0f) }
    var right by remember { mutableFloatStateOf(1f) }
    val first = points.first().first
    val length = (points.last().first - first).takeIf { it > 0 } ?: 1.0
    // The columns stand side by side in the width; a point alone is in the middle.
    val across = { at: Double -> if (columns) left + (right - left) * ((at - first + 0.5) / points.size).toFloat() else if (points.size == 1) (left + right) / 2 else (left + (right - left) * (at - first) / length).toFloat() }
    val nearest by rememberUpdatedState { at: Float -> points.indices.minBy { abs(across(points[it].first) - at) } }

    Column(modifier) {
        if (stats.isNotEmpty()) Stats(stats)
        Canvas(
            Modifier.fillMaxWidth().padding(top = 4.dp).height(190.dp)
                .semantics { contentDescription = tr("Chart of ${points.size} values, from ${text(points.first().second)} to ${text(points.last().second)}", "Courbe de ${points.size} valeurs, de ${text(points.first().second)} à ${text(points.last().second)}") }
                .pointerInput(Unit) { detectTapGestures { at -> chosen = nearest(at.x).takeIf { it != chosen } } } // the same point again: the bubble goes
                .pointerInput(columns) { if (!columns) detectHorizontalDragGestures(onDragStart = { chosen = nearest(it.x) }) { change, _ -> chosen = nearest(change.position.x) } },
        ) {
            val names = scale.map { measurer.measure(axis(it), small) }
            val dot = 4.dp.toPx()
            val line = names.first().size.height
            left = names.maxOf { it.size.width } + 8.dp.toPx() + dot
            right = size.width - 2 * dot
            val top = 34.dp.toPx() // under the bubble
            val bottom = size.height - line * 1.7f
            val y = { v: Double ->
                val part = (v.coerceIn(scale.first(), scale.last()) - scale.first()) / (scale.last() - scale.first())
                (bottom - (bottom - top) * if (down) 1 - part else part).toFloat()
            }
            scale.forEachIndexed { i, v ->
                drawLine(colors.outlineVariant, Offset(left - dot, y(v)), Offset(size.width, y(v)), 1.dp.toPx())
                drawText(names[i], topLeft = Offset(0f, y(v) - line / 2f))
            }
            var free = 0f // where the next name can start
            marks.forEach { (at, name) ->
                val shown = measurer.measure(name, small)
                val x = across(at)
                val start = (x - shown.size.width / 2f).coerceIn(left - dot, size.width - shown.size.width)
                if (start < free) return@forEach
                if (!columns) drawLine(colors.outline, Offset(x, bottom), Offset(x, bottom + 4.dp.toPx()), 1.dp.toPx())
                drawText(shown, topLeft = Offset(start, size.height - line))
                free = start + shown.size.width + 8.dp.toPx()
            }

            if (columns) {
                val wide = minOf((right - left) / points.size - 3.dp.toPx(), 26.dp.toPx())
                val round = CornerRadius(minOf(wide / 3, 6.dp.toPx()))
                points.forEachIndexed { i, (at, value) -> if (value > 0) {
                    val column = Path().apply { addRoundRect(RoundRect(Rect(across(at) - wide / 2, y(value), across(at) + wide / 2, bottom), round, round)) }
                    drawPath(column, if (chosen == null || i == chosen) color else color.copy(alpha = 0.4f))
                } }
            } else {
                val curve = Path().apply { points.forEachIndexed { i, (at, value) -> if (i == 0) moveTo(across(at), y(value)) else lineTo(across(at), y(value)) } }
                if (points.size > 1) {
                    val under = Path().apply { addPath(curve); lineTo(across(points.last().first), bottom); lineTo(across(first), bottom); close() }
                    drawPath(under, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f)), top, bottom))
                }
                drawPath(curve, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            if (average != null) drawLine(colors.onSurfaceVariant, Offset(left - dot, y(average)), Offset(size.width, y(average)), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
            if (!columns && points.size <= 40) points.forEach { (at, value) -> // more would hide the line
                val here = Offset(across(at), y(value))
                drawCircle(colors.surfaceContainerLow, dot + 2.dp.toPx(), here)
                drawCircle(color, dot, here)
            }

            chosen?.let { points[it] }?.let { (at, value) ->
                val said = measurer.measure("${text(value)}  ·  ${place(at)}", told, constraints = Constraints(maxWidth = (size.width - 24.dp.toPx()).toInt()))
                val box = Size(said.size.width + 24.dp.toPx(), said.size.height + 10.dp.toPx())
                val x = across(at)
                val corner = Offset((x - box.width / 2).coerceIn(0f, size.width - box.width), 0f)
                drawLine(colors.inverseSurface, Offset(x, box.height), Offset(x, if (columns) y(value) else bottom), 1.5.dp.toPx())
                if (!columns) { drawCircle(colors.surfaceContainerLow, dot * 2, Offset(x, y(value))); drawCircle(color, dot * 1.5f, Offset(x, y(value))) } // over its line
                drawRoundRect(colors.inverseSurface, corner, box, CornerRadius(box.height / 2))
                drawText(said, topLeft = corner + Offset(12.dp.toPx(), 5.dp.toPx()))
            }
        }
    }
}
