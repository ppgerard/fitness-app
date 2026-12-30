package io.github.ppgerard.mevsme.watch.ui

import androidx.annotation.DrawableRes
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.swim.swum
import io.github.ppgerard.mevsme.watch.distance
import java.util.Locale
import kotlin.math.roundToInt

/** How the pages tell of a sport: its [name], [one] time of it, its distances, and the same in [short] on a chart whose marks are [step] apart at least. By hand, a distance is typed in [unit]s of so many metres. */
class Look(val name: String, val one: String, @DrawableRes val icon: Int, val step: Double, val short: (Double) -> String, val distance: (Double) -> String, val unit: Pair<String, Double>)

val RUNS = Look("Running", "run", R.drawable.ic_run, 1000.0, { String.format(Locale.ROOT, "%.1f", it / 1000) }, ::distance, "km" to 1000.0)
val SWIMS = Look("Swimming", "swim", R.drawable.ic_swim, 100.0, { "${it.roundToInt()}" }, ::swum, "m" to 1.0)
