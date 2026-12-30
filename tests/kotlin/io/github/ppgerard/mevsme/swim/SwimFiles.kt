package io.github.ppgerard.mevsme.swim

import io.github.ppgerard.mevsme.watch.FIT_EPOCH
import io.github.ppgerard.mevsme.watch.FitWriter
import io.github.ppgerard.mevsme.watch.FitWriter.Type.ENUM
import io.github.ppgerard.mevsme.watch.FitWriter.Type.UINT16
import io.github.ppgerard.mevsme.watch.FitWriter.Type.UINT32
import io.github.ppgerard.mevsme.watch.TIME
import io.github.ppgerard.mevsme.watch.readActivity
import java.time.Instant
import java.time.ZoneId

/**
 * A swim as a file: the seconds of each of the [lengths], and the [stops] before some of them, by their place from 0.
 * [behind]: the watch rounds each start down from the last one, as some do. [kind] 17 is a pool, 18 open water. [told] false leaves the lengths out: only the totals stay. [idle] writes a message for each stop too.
 */
fun swimFile(
    start: Instant, lengths: List<Double>, stops: Map<Int, Double> = emptyMap(), pool: Double? = 25.0, kind: Int? = 17, told: Boolean = true, idle: Boolean = false, behind: Boolean = false,
    metres: Double? = pool?.let { it * lengths.size }, utcOffset: Int? = 0,
): ByteArray {
    val begin = start.epochSecond - FIT_EPOCH
    var now = 0.0
    var written = 0L // the last start
    fun FitWriter.length(seconds: Double, active: Boolean) {
        val millis = Math.round(seconds * 1000)
        // The start is a whole second, the duration is exact.
        message(101, Triple(TIME, UINT32, begin + (now + seconds).toLong()), Triple(2, UINT32, begin + if (behind) written else now.toLong()), Triple(3, UINT32, millis), Triple(4, UINT32, millis), Triple(12, ENUM, if (active) 1 else 0))
        written += seconds.toLong()
    }
    return FitWriter().apply {
        message(0, Triple(0, ENUM, 4), Triple(1, UINT16, 23))
        lengths.forEachIndexed { i, seconds ->
            stops[i]?.let { if (idle) length(it, active = false); now += it; written = now.toLong() }
            if (told) length(seconds, active = true)
            now += seconds
        }
        val end = begin + now.toLong()
        message(
            18, Triple(TIME, UINT32, end), Triple(2, UINT32, begin), Triple(5, ENUM, 5), Triple(6, ENUM, kind), Triple(7, UINT32, Math.round(now * 1000)), Triple(8, UINT32, Math.round(lengths.sum() * 1000)),
            Triple(9, UINT32, metres?.let { Math.round(it * 100) }), Triple(44, UINT16, pool?.let { Math.round(it * 100) }),
        )
        message(34, Triple(TIME, UINT32, end), Triple(5, UINT32, utcOffset?.let { end + it }))
    }.bytes()
}

fun readSwim(file: ByteArray, phone: ZoneId): Lengths = readSwim(readActivity(file), phone)
