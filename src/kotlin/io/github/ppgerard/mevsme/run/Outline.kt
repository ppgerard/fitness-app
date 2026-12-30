package io.github.ppgerard.mevsme.run

import kotlin.math.cos
import kotlin.math.roundToInt

/** A place on flat ground, in metres to the east and to the south of the north-west corner of a route. */
class Place(val metres: Double, val x: Double, val y: Double)

/** The route on flat ground. Empty without positions. */
fun flat(track: Track): List<Place> {
    val known = track.points.filter { it.lat != null && it.lon != null }
    if (known.size < 2) return emptyList()
    val north = known.maxOf { it.lat!! }
    val west = known.minOf { it.lon!! }
    val degree = 111_195.0
    val shrink = cos(Math.toRadians(known.sumOf { it.lat!! } / known.size)) // a degree of longitude is shorter away from the equator
    return known.map { Place(it.metres, (it.lon!! - west) * degree * shrink, (north - it.lat!!) * degree) }
}

private const val DOTS = 60
private const val SIDE = 100

/** The route in small, as text: [DOTS] points at even distances, "x y x y ...", in a square of [SIDE]. */
fun outline(track: Track): String {
    val places = flat(track)
    val width = places.maxOfOrNull { it.x } ?: return ""
    val height = places.maxOf { it.y }
    val zoom = SIDE / maxOf(width, height, 1.0)
    val first = places.first().metres
    val length = places.last().metres - first
    return (0 until DOTS).map { dot -> places.first { it.metres >= first + length * dot / (DOTS - 1) - 1e-6 } }
        .joinToString(" ") { "${((it.x + (maxOf(width, height) - width) / 2) * zoom).roundToInt()} ${((it.y + (maxOf(width, height) - height) / 2) * zoom).roundToInt()}" }
}

/** The points of an [outline], from 0 to 1. */
fun points(outline: String): List<Pair<Float, Float>> = outline.split(" ").mapNotNull { it.toFloatOrNull() }.chunked(2).filter { it.size == 2 }.map { (x, y) -> x / SIDE to y / SIDE }
