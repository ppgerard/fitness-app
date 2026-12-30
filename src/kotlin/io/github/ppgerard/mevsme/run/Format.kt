package io.github.ppgerard.mevsme.run

import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.distance

/** "5:07 /km", or null for a distance too short to have one. */
fun pace(metres: Double, seconds: Double): String? = if (metres < 1) null else clock(seconds / metres * 1000) + " /km"

/** The name of a distance of [DISTANCES]. */
fun distanceName(metres: Int): String = when (metres) { 21_098 -> tr("Half marathon", "Semi-marathon"); 42_195 -> "Marathon"; else -> if (metres < 1000) "$metres m" else "${metres / 1000} km" }

/** The length of a step, in metres: the speed is the step rate times this length. */
val Run.step: Double? get() = if (cadence == null || seconds == 0) null else metres / (cadence * seconds / 60.0)
/** "1.14 m". */
fun step(metres: Double): String = String.format(language.locale, "%.2f m", metres)

val Run.title get() = if (isTrail) tr("Trail run", "Trail") else tr("Run", "Course")
val Run.pace get() = pace(metres, seconds.toDouble())
/** "10.24 km · 52:10 · 5:07 /km". */
val Run.summary get() = listOfNotNull(distance(metres), clock(seconds.toDouble()), pace).joinToString(" · ")
