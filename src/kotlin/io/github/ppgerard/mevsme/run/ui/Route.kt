package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.run.Track
import io.github.ppgerard.mevsme.run.flat
import io.github.ppgerard.mevsme.run.points
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.watch.distance

/** The shape of the route on an empty ground, north up, [inside] the edges, with its kilometres and its scale: what shows without a map. */
@Composable
fun Route(track: Track, inside: PaddingValues, modifier: Modifier) {
    val route = remember(track) { flat(track) }
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val bold = label.copy(color = colors.onSurface, fontWeight = FontWeight.Bold)
    if (route.isEmpty()) return
    Canvas(modifier.semantics { contentDescription = tr("Route of the run", "Tracé de la course") }) {
        val left = inside.calculateStartPadding(layoutDirection).toPx()
        val top = inside.calculateTopPadding().toPx()
        val wide = size.width - left - inside.calculateEndPadding(layoutDirection).toPx()
        val high = size.height - top - inside.calculateBottomPadding().toPx()
        val width = route.maxOf { it.x }.toFloat()
        val height = route.maxOf { it.y }.toFloat()
        val zoom = minOf(wide / maxOf(width, 50f), high / maxOf(height, 50f))
        val corner = Offset(left + (wide - width * zoom) / 2, top + (high - height * zoom) / 2)
        val places = route.map { it.metres to Offset(it.x.toFloat(), it.y.toFloat()) * zoom + corner }

        val line = Path().apply { places.forEachIndexed { i, (_, at) -> if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y) } }
        drawPath(line, colors.primary, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // A number every kilometre, or less often: ten at most.
        val every = listOf(1, 2, 5, 10, 20).first { track.points.last().metres / 1000 / it <= 10 }
        for (km in every..(track.points.last().metres / 1000).toInt() step every) {
            val at = places.firstOrNull { it.first >= km * 1000.0 }?.second ?: break
            val name = measurer.measure("$km", bold)
            val radius = maxOf(name.size.width, name.size.height) / 2 + 2.dp.toPx()
            drawCircle(colors.primary, radius + 1.5.dp.toPx(), at)
            drawCircle(colors.surfaceContainerLow, radius, at)
            drawText(name, topLeft = at - Offset(name.size.width / 2f, name.size.height / 2f))
        }
        // The start is a circle, the end a square.
        val mark = 6.dp.toPx()
        places.last().second.let { drawRect(colors.surfaceContainerLow, it - Offset(mark + 2, mark + 2), Size(2 * mark + 4, 2 * mark + 4)); drawRect(colors.onSurface, it - Offset(mark, mark), Size(2 * mark, 2 * mark)) }
        places.first().second.let { drawCircle(colors.onSurface, mark, it); drawCircle(colors.surfaceContainerLow, mark - 2.5.dp.toPx(), it) }

        val scale = listOf(5000, 2000, 1000, 500, 200, 100, 50, 20).firstOrNull { it * zoom < wide / 4 } ?: 20
        val base = top + high + 14.dp.toPx()
        drawLine(colors.onSurfaceVariant, Offset(left, base), Offset(left + scale * zoom, base), 2.dp.toPx())
        drawText(measurer.measure(distance(scale.toDouble()).replace(".00", ""), label), topLeft = Offset(left + scale * zoom + 6.dp.toPx(), base - 9.dp.toPx()))
    }
}

/** The outline of a route, small, in a list. */
@Composable
fun Thumbnail(outline: String, modifier: Modifier) {
    val dots = remember(outline) { points(outline) }
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val edge = 9.dp.toPx()
        val line = Path().apply { dots.forEachIndexed { i, (x, y) -> (edge + x * (size.width - 2 * edge) to edge + y * (size.height - 2 * edge)).let { (a, b) -> if (i == 0) moveTo(a, b) else lineTo(a, b) } } }
        drawPath(line, colors.primary, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
