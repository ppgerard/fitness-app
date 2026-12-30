package io.github.ppgerard.mevsme.run

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The distance run in one heartbeat: the speed against the heart rate, in one number. Null for a run without heart rate, or
 * of less than 10 minutes: the heart needs some minutes to follow the pace.
 */
val Run.metresPerBeat: Double? get() = if (heart == null || seconds < 600) null else metres / (heart * seconds / 60.0)

const val ZONES = 5

/** The first heart rate of each zone, at 50, 60, 70, 80 and 90 % of the [highest] one: for a runner whose watch tells no zones (docs/knowledge/running-formulas.md). */
fun zoneStarts(highest: Int): List<Int> = List(ZONES) { ceil(highest * (50 + 10 * it) / 100.0).toInt() }

/** The zones set on the watch, as they are stored: "0,144,154,164,174". Null when the watch does not tell five, or tells them without order. */
fun zonesText(starts: List<Double>?): String? = starts?.map { it.roundToInt() }?.takeIf { it.size == ZONES && it.zipWithNext().all { (a, b) -> a < b } }?.joinToString(",")
fun zoneStarts(text: String): List<Int> = text.split(",").map { it.toInt() }

/** The seconds in each zone, the first one first. What is under zone 1 is left out. */
fun zones(hearts: Map<Int, Double>, starts: List<Int>): List<Double> = starts.mapIndexed { i, start ->
    hearts.filterKeys { it >= start && (i == starts.lastIndex || it < starts[i + 1]) }.values.sum()
}
