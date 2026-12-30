package io.github.ppgerard.mevsme.run

import java.util.Locale
import kotlin.math.roundToInt

/** "10.24 km", "850 m". */
fun distance(metres: Double): String = if (metres < 1000) "${metres.roundToInt()} m" else String.format(Locale.ROOT, "%.2f km", metres / 1000)

/** "52:10", "1:02:10". */
fun clock(seconds: Double): String = seconds.roundToInt().let {
    if (it < 3600) String.format(Locale.ROOT, "%d:%02d", it / 60, it % 60) else String.format(Locale.ROOT, "%d:%02d:%02d", it / 3600, it / 60 % 60, it % 60)
}

/** "5:07 /km", or null for a distance too short to have one. */
fun pace(metres: Double, seconds: Double): String? = if (metres < 1) null else clock(seconds / metres * 1000) + " /km"

/** The name of a distance of [DISTANCES]. */
fun distanceName(metres: Int): String = when (metres) { 21_098 -> "Half marathon"; 42_195 -> "Marathon"; else -> if (metres < 1000) "$metres m" else "${metres / 1000} km" }

/** The length of a step, in metres: the speed is the step rate times this length. */
val Run.step: Double? get() = if (cadence == null || seconds == 0) null else metres / (cadence * seconds / 60.0)
/** "1.14 m". */
fun step(metres: Double): String = String.format(Locale.ROOT, "%.2f m", metres)

val Run.title get() = if (isTrail) "Trail run" else "Run"
val Run.pace get() = pace(metres, seconds.toDouble())
/** "10.24 km · 52:10 · 5:07 /km". */
val Run.summary get() = listOfNotNull(distance(metres), clock(seconds.toDouble()), pace).joinToString(" · ")
