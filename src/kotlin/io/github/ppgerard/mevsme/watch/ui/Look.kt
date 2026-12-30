package io.github.ppgerard.mevsme.watch.ui

import androidx.annotation.DrawableRes
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.swim.swum
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.watch.distance
import kotlin.math.roundToInt

/** How the pages tell of a sport: its [name], [one] time of it, its distances, and the same in [short] on a chart whose marks are [step] apart at least. By hand, a distance is typed in [unit]s of so many metres. */
class Look(private val told: () -> Pair<String, String>, @DrawableRes val icon: Int, val step: Double, val short: (Double) -> String, val distance: (Double) -> String, val unit: Pair<String, Double>) {
    val name get() = told().first
    val one get() = told().second
}

val RUNS = Look({ tr("Running", "Course") to tr("run", "course") }, R.drawable.ic_run, 1000.0, { String.format(language.locale, "%.1f", it / 1000) }, ::distance, "km" to 1000.0)
val SWIMS = Look({ tr("Swimming", "Natation") to tr("swim", "nage") }, R.drawable.ic_swim, 100.0, { "${it.roundToInt()}" }, ::swum, "m" to 1.0)
