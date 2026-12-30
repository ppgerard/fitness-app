package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Some values around a centre, from the top and clockwise: their shape tells if they are even. Each one is written at the end of its branch. */
@Composable
fun Star(values: List<Pair<String, Double>>, text: (Double) -> String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
    val rings = ticks(0.0, values.maxOf { it.second }, WHOLE)
    Canvas(modifier.fillMaxWidth().height(280.dp).semantics { contentDescription = values.joinToString { (name, value) -> "$name ${text(value)}" } }) {
        val names = values.map { (name, value) -> measurer.measure(buildAnnotatedString {
            append(name + "\n")
            withStyle(SpanStyle(colors.onSurface, style.fontSize * 1.15f, FontWeight.Bold)) { append(text(value)) }
        }, style) }
        val gap = 8.dp.toPx()
        val high = names.maxOf { it.size.height }
        val radius = minOf(size.height / 2 - high - gap, size.width / 2 - names.maxOf { it.size.width } - gap)
        val towards = { i: Int -> (2 * PI * i / values.size - PI / 2).let { Offset(cos(it).toFloat(), sin(it).toFloat()) } }
        val at = { i: Int, value: Double -> center + towards(i) * (radius * value / rings.last()).toFloat() }
        val shape = { value: (Int) -> Double -> Path().apply { values.indices.forEach { i -> at(i, value(i)).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }; close() } }

        rings.drop(1).forEach { ring -> drawPath(shape { ring }, colors.outlineVariant, style = Stroke(1.dp.toPx())) }
        values.indices.forEach { drawLine(colors.outlineVariant, center, at(it, rings.last()), 1.dp.toPx()) }
        val done = shape { values[it].second }
        drawPath(done, colors.primary.copy(alpha = 0.25f))
        drawPath(done, colors.primary, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
        values.forEachIndexed { i, (_, value) -> drawCircle(colors.primary, 4.dp.toPx(), at(i, value)) }

        names.forEachIndexed { i, name ->
            // Beside its branch, or above and under it when it goes straight up or down.
            val (x, y) = towards(i)
            val end = center + Offset(x, y) * (radius + gap)
            val left = if (abs(x) < 0.1f) end.x - name.size.width / 2f else if (x > 0) end.x else end.x - name.size.width
            val top = if (abs(x) >= 0.1f) end.y - name.size.height / 2f else if (y < 0) end.y - name.size.height else end.y
            drawText(name, topLeft = Offset(left, top))
        }
    }
}
