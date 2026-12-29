package io.github.ppgerard.mevsme.run

import java.time.LocalDate
import kotlin.math.pow

/** The sources and the limits of these formulas: docs/knowledge/running-formulas.md. */

/** The speed at the maximum of oxygen, in km/h, and the effort it comes from: a 6-minute test, or a best time. */
data class Vma(val kmh: Double, val isTest: Boolean, val from: Best) {
    /** In ml of oxygen per kg of body weight and per minute. */
    val vo2max get() = 3.5 * kmh
    /** The seconds for a distance at a part of the VMA. */
    fun seconds(metres: Double, part: Double) = metres / (kmh * part / 3.6)
    /** The part of the VMA run in a [part] of a run. */
    fun part(part: Part) = part.metres / part.seconds * 3.6 / kmh
}

const val TEST_SECONDS = 360
/** The runs of the last days count for an estimate: the form changes. */
const val VMA_DAYS = 90L

/** The efforts that Riegel's formula covers: 3.5 minutes at least, and up to the half marathon. */
private const val SHORTEST = 210.0
private const val LONGEST = 21_098

/** A test gives the VMA: the metres run in 6 minutes, divided by 100. */
private fun test(past: PastRun): Vma? = past.run.sixMinutes?.takeIf { past.run.isTest }?.let { Vma(it / 100, true, Best(it.toInt(), TEST_SECONDS.toDouble(), past.session.id, past.session.day)) }

/** A best time tells the distance the same runner would cover in 6 minutes, by Riegel: T2 = T1 x (D2 / D1) ^ 1.06. */
fun estimate(best: Best): Vma? =
    if (best.seconds < SHORTEST || best.metres > LONGEST) null else Vma(best.metres * (TEST_SECONDS / best.seconds).pow(1 / 1.06) / 100, false, best)

/**
 * The last test, unless a later run says better. Without a test, the best estimate of [efforts], the best times of the
 * last [VMA_DAYS] days. An estimate is never too high for a runner who ran less than all out: it is too low.
 */
fun vma(runs: List<PastRun>, efforts: List<Best>): Vma? {
    val test = runs.filter { it.run.isTest }.maxByOrNull { it.session.startedAt }?.let(::test)
    val better = efforts.filter { test == null || it.day > test.from.day }.mapNotNull(::estimate).maxByOrNull { it.kmh }
    return if (test == null || better != null && better.kmh > test.kmh) better else test
}
