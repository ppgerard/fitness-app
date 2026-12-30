package io.github.ppgerard.mevsme.run

import io.github.ppgerard.mevsme.gym.monday
import java.time.LocalDate
import kotlin.math.ceil

/** The best time of all the runs over a distance, and the run it comes from. */
data class Best(val metres: Int, val seconds: Double, val sessionId: Long, val day: LocalDate)

/** What the runs of a week add up to. [seconds] is the time in motion. */
data class RunWeek(val monday: LocalDate, val runs: Int, val metres: Double, val seconds: Int)

/** The last [count] weeks up to the one of [today], the oldest first. A week without a run is there too, at 0. */
fun weeks(runs: List<PastRun>, today: LocalDate, count: Int): List<RunWeek> {
    val done = runs.groupBy { it.session.day.monday }
    return (count - 1 downTo 0).map { ago ->
        val monday = today.monday.minusWeeks(ago.toLong())
        val same = done[monday].orEmpty().map { it.run }
        RunWeek(monday, same.size, same.sumOf { it.metres }, same.sumOf { it.seconds })
    }
}

/**
 * The distance run in one heartbeat: the speed against the heart rate, in one number. Null for a run without heart rate, or
 * of less than 10 minutes: the heart needs some minutes to follow the pace.
 */
val Run.metresPerBeat: Double? get() = if (heart == null || seconds < 600) null else metres / (heart * seconds / 60.0)

/** Zones 1 to 5 begin at 50, 60, 70, 80 and 90 % of the highest heart rate (docs/knowledge/running-formulas.md). */
const val ZONES = 5
fun zoneStart(zone: Int, highest: Int): Int = ceil(highest * (40 + 10 * zone) / 100.0).toInt()

/** The seconds in each zone, the first one first. What is under zone 1 is left out. */
fun zones(hearts: Map<Int, Double>, highest: Int): List<Double> = (1..ZONES).map { zone ->
    hearts.filterKeys { it >= zoneStart(zone, highest) && (zone == ZONES || it < zoneStart(zone + 1, highest)) }.values.sum()
}
