package io.github.ppgerard.mevsme.run

import io.github.ppgerard.mevsme.watch.FIT_EPOCH
import io.github.ppgerard.mevsme.watch.FitWriter
import io.github.ppgerard.mevsme.watch.TIME
import io.github.ppgerard.mevsme.watch.readActivity
import java.time.Instant
import java.time.ZoneId

/** What the watch writes at a second: null when it has nothing. [cadence] is counted on one leg. */
class Sample(val second: Int, val metres: Double? = null, val heart: Int? = null, val altitude: Double? = null, val lat: Double? = null, val lon: Double? = null, val cadence: Double? = null)

/** A run as a file. [stops] are pauses told by the watch; [laps] are the seconds where a lap ends; [kind] 3 is a trail; [zones] are where those of the heart rate start. */
fun runFile(
    start: Instant, samples: List<Sample>, laps: List<Int> = emptyList(), stops: List<IntRange> = emptyList(), sport: Int = 1,
    totalMetres: Double? = null, totalSeconds: Double? = null, heart: Int? = null, ascent: Int? = null, utcOffset: Int? = 0, kind: Int? = null, zones: List<Float> = emptyList(),
): ByteArray {
    val begin = start.epochSecond - FIT_EPOCH
    val end = begin + samples.last().second
    fun semicircles(degrees: Double?) = degrees?.let { (it / 180 * (1L shl 31)).toLong() }
    return FitWriter().apply {
        message(0, Triple(0, FitWriter.Type.ENUM, 4), Triple(1, FitWriter.Type.UINT16, 23))
        samples.forEach {
            message(
                20, Triple(TIME, FitWriter.Type.UINT32, begin + it.second), Triple(5, FitWriter.Type.UINT32, it.metres?.let { m -> Math.round(m * 100) }), Triple(3, FitWriter.Type.UINT8, it.heart),
                Triple(2, FitWriter.Type.UINT16, it.altitude?.let { a -> Math.round((a + 500) * 5) }), Triple(0, FitWriter.Type.SINT32, semicircles(it.lat)), Triple(1, FitWriter.Type.SINT32, semicircles(it.lon)),
                Triple(4, FitWriter.Type.UINT8, it.cadence?.toInt()), Triple(53, FitWriter.Type.UINT8, it.cadence?.let { c -> Math.round(c % 1 * 128) }),
            )
        }
        stops.forEach { stop ->
            message(21, Triple(TIME, FitWriter.Type.UINT32, begin + stop.first), Triple(0, FitWriter.Type.ENUM, 0), Triple(1, FitWriter.Type.ENUM, 4))
            message(21, Triple(TIME, FitWriter.Type.UINT32, begin + stop.last), Triple(0, FitWriter.Type.ENUM, 0), Triple(1, FitWriter.Type.ENUM, 0))
        }
        laps.forEach { message(19, Triple(TIME, FitWriter.Type.UINT32, begin + it)) }
        if (zones.isNotEmpty()) describe(19, "hr_zone_lower_limits")
        message(
            18, Triple(TIME, FitWriter.Type.UINT32, end), Triple(2, FitWriter.Type.UINT32, begin), Triple(5, FitWriter.Type.ENUM, sport), Triple(9, FitWriter.Type.UINT32, totalMetres?.let { Math.round(it * 100) }),
            Triple(8, FitWriter.Type.UINT32, totalSeconds?.let { Math.round(it * 1000) }), Triple(16, FitWriter.Type.UINT8, heart), Triple(22, FitWriter.Type.UINT16, ascent),
            Triple(6, FitWriter.Type.ENUM, kind), added = 19, values = zones,
        )
        message(34, Triple(TIME, FitWriter.Type.UINT32, end), Triple(5, FitWriter.Type.UINT32, utcOffset?.let { end + it }))
    }.bytes()
}

/** An even run: a point each second. */
fun steady(seconds: Int, metresPerSecond: Double, heart: Int? = 150, from: Sample = Sample(0, 0.0)) =
    (0..seconds).map { Sample(from.second + it, from.metres!! + it * metresPerSecond, heart) }

fun readRun(file: ByteArray, phone: ZoneId): Track = readRun(readActivity(file), phone)
