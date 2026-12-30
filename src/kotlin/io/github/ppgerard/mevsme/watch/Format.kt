package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.language
import kotlin.math.roundToInt

/** "10.24 km", "850 m". */
fun distance(metres: Double): String = if (metres < 1000) "${metres.roundToInt()} m" else String.format(language.locale, "%.2f km", metres / 1000)

/** "52:10", "1:02:10". */
fun clock(seconds: Double): String = seconds.roundToInt().let {
    if (it < 3600) String.format(language.locale, "%d:%02d", it / 60, it % 60) else String.format(language.locale, "%d:%02d:%02d", it / 3600, it / 60 % 60, it % 60)
}
