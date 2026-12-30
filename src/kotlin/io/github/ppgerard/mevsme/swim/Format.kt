package io.github.ppgerard.mevsme.swim

import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.distance
import kotlin.math.roundToInt

/** "1950 m": a swim is told in metres. "12.40 km" for the sum of many. */
fun swum(metres: Double): String = if (metres < 10_000) "${metres.roundToInt()} m" else distance(metres)

/** "1:48 /100 m", from the seconds per 100 m. */
fun pace100(seconds: Double): String = clock(seconds) + " /100 m"
val Swim.pace get() = pace100(seconds / metres * 100)
/** "1950 m · 35:09 · 1:48 /100 m". */
val Swim.summary get() = "${swum(metres)} · ${clock(seconds.toDouble())} · $pace"
/** "25 m", "33.3 m". */
fun poolSize(metres: Double): String = (if (metres % 1 < 0.05) "${metres.toInt()}" else "%.1f".format(language.locale, metres)) + " m"
