package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.ppgerard.mevsme.gym.Muscle

// The body is drawn in a frame of 100 x 220. Only the left half of each muscle is described; the right half is its mirror.

private class Part(val muscle: Muscle, val front: Boolean, val y: Float, val path: Path)

private fun oval(cx: Float, cy: Float, rx: Float, ry: Float) = Path().apply { addOval(Rect(cx - rx, cy - ry, cx + rx, cy + ry)) }

/** A closed smooth shape through the points: each point rounds the corner between the middles of its two sides. */
private fun smooth(vararg p: Pair<Float, Float>) = Path().apply {
    fun middle(a: Pair<Float, Float>, b: Pair<Float, Float>) = (a.first + b.first) / 2 to (a.second + b.second) / 2
    val start = middle(p.last(), p.first())
    moveTo(start.first, start.second)
    p.forEachIndexed { i, point ->
        val end = middle(point, p[(i + 1) % p.size])
        quadraticTo(point.first, point.second, end.first, end.second)
    }
    close()
}

private fun boxes(left: Float, right: Float, vararg tops: Pair<Float, Float>) = Path().apply {
    tops.forEach { (top, bottom) -> addRoundRect(RoundRect(Rect(left, top, right, bottom), CornerRadius(2.5f))) }
}

private val parts = listOf(
    Part(Muscle.CHEST, true, 48f, smooth(49.5f to 38f, 36f to 36f, 30f to 48f, 34f to 60f, 49.5f to 59f)),
    Part(Muscle.FRONT_DELTS, true, 46f, smooth(36f to 34f, 27f to 36f, 24f to 46f, 28f to 55f, 32f to 48f)),
    Part(Muscle.SIDE_DELTS, true, 46f, smooth(27f to 35f, 20f to 40f, 18f to 54f, 23f to 56f, 25f to 45f)),
    Part(Muscle.BICEPS, true, 66f, smooth(27f to 53f, 19f to 55f, 16f to 74f, 20f to 82f, 25f to 74f)),
    Part(Muscle.FOREARMS, true, 96f, smooth(22f to 81f, 14f to 80f, 9f to 100f, 10f to 113f, 15f to 113f, 20f to 98f)),
    Part(Muscle.ABS, true, 78f, boxes(42.5f, 49.2f, 61f to 68.5f, 70f to 77.5f, 79f to 86.5f, 88f to 101f)),
    Part(Muscle.QUADS, true, 136f, smooth(43f to 111f, 33f to 108f, 29f to 130f, 33f to 160f, 42f to 162f, 45f to 138f)),
    Part(Muscle.ADDUCTORS, true, 124f, smooth(44f to 110f, 49.5f to 110f, 49f to 130f, 46f to 146f, 45f to 128f)),
    Part(Muscle.TRAPS, false, 44f, smooth(49.5f to 24f, 46f to 32f, 34f to 37f, 44f to 44f, 49.5f to 62f)),
    Part(Muscle.REAR_DELTS, false, 46f, smooth(36f to 35f, 27f to 36f, 24f to 46f, 28f to 54f, 33f to 47f)),
    Part(Muscle.SIDE_DELTS, false, 46f, smooth(27f to 35f, 20f to 40f, 18f to 54f, 23f to 56f, 25f to 45f)),
    Part(Muscle.ROTATOR_CUFF, false, 48f, smooth(43f to 44f, 34f to 42f, 30f to 53f, 38f to 56f)),
    Part(Muscle.UPPER_BACK, false, 58f, smooth(44f to 47f, 49.3f to 60f, 49.3f to 72f, 40f to 62f, 38f to 54f)),
    Part(Muscle.LATS, false, 70f, smooth(36f to 56f, 29f to 54f, 31f to 74f, 38f to 92f, 47f to 88f, 45f to 72f)),
    Part(Muscle.LOWER_BACK, false, 90f, smooth(49.4f to 72f, 46f to 80f, 42f to 102f, 49.4f to 104f)),
    Part(Muscle.TRICEPS, false, 66f, smooth(27f to 53f, 19f to 55f, 15f to 72f, 19f to 82f, 25f to 76f)),
    Part(Muscle.FOREARMS, false, 96f, smooth(22f to 81f, 14f to 80f, 9f to 100f, 10f to 113f, 15f to 113f, 20f to 98f)),
    Part(Muscle.GLUTES, false, 112f, smooth(49.3f to 102f, 36f to 100f, 30f to 114f, 36f to 126f, 49.3f to 124f)),
    Part(Muscle.HAMSTRINGS, false, 142f, smooth(48f to 126f, 32f to 124f, 30f to 142f, 35f to 162f, 44f to 162f, 47f to 142f)),
    Part(Muscle.CALVES, false, 180f, smooth(45f to 163f, 34f to 163f, 31f to 180f, 36f to 200f, 43f to 200f, 46f to 180f)),
)

private val silhouette = listOf(
    oval(50f, 14f, 9.5f, 12f),
    smooth(45f to 20f, 44f to 31f, 24f to 32f, 24f to 52f, 34f to 74f, 34f to 92f, 28f to 118f, 50f to 124f, 72f to 118f, 66f to 92f, 66f to 74f, 76f to 52f, 76f to 32f, 56f to 31f, 55f to 20f),
)

private fun limbs(side: Float) = Path().apply { // side: -1 left, 1 right
    moveTo(50 + side * 26, 42f); lineTo(50 + side * 29.5f, 78f); lineTo(50 + side * 37, 114f)
}
private fun legs(side: Float) = Path().apply { moveTo(50 + side * 11, 116f); lineTo(50 + side * 11.5f, 158f); lineTo(50 + side * 11, 206f) }

private fun DrawScope.body(front: Boolean, primary: Collection<Muscle>, secondary: Collection<Muscle>, base: Color, idle: Color, accent: Color) {
    for (side in listOf(-1f, 1f)) {
        drawPath(limbs(side), base, style = Stroke(12.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(legs(side), base, style = Stroke(19f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    silhouette.forEach { drawPath(it, base) }
    // A primary muscle is full; a secondary one is an outline with a light filling: told apart without colour.
    val order = parts.filter { it.front == front }.sortedBy { if (it.muscle in primary) 2 else if (it.muscle in secondary) 1 else 0 }
    for (part in order) for (mirror in listOf(1f, -1f)) scale(mirror, 1f, Offset(50f, 0f)) {
        when (part.muscle) {
            in primary -> drawPath(part.path, accent)
            in secondary -> {
                drawPath(part.path, accent, alpha = 0.25f)
                drawPath(part.path, accent, style = Stroke(1.6f))
            }
            else -> drawPath(part.path, idle)
        }
    }
}

/** Front and back of the body, with the muscles of an exercise. */
@Composable
fun BodyMap(primary: Collection<Muscle>, secondary: Collection<Muscle>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val scale = minOf(size.width / 210f, size.height / 220f)
        val left = (size.width - 210f * scale) / 2
        listOf(true, false).forEachIndexed { i, front ->
            withTransform({ translate(left + i * 110f * scale, 0f); scale(scale, scale, Offset.Zero) }) {
                body(front, primary, secondary, colors.outlineVariant, colors.surface, colors.primary)
            }
        }
    }
}

/** A square view of the body around the main muscle of an exercise. */
@Composable
fun MuscleIcon(primary: Collection<Muscle>, secondary: Collection<Muscle>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val main = parts.firstOrNull { it.muscle == primary.firstOrNull() }
    Canvas(modifier) {
        val scale = size.width / 88f
        val top = ((main?.y ?: 60f) - 44f).coerceIn(0f, 125f)
        clipRect {
            withTransform({ scale(scale, scale, Offset.Zero); translate(-6f, -top) }) {
                body(main?.front ?: true, primary, secondary, colors.outlineVariant, colors.surface, colors.primary)
            }
        }
    }
}
