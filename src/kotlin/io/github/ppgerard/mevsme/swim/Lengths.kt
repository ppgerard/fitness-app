package io.github.ppgerard.mevsme.swim

import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.watch.Activity
import io.github.ppgerard.mevsme.watch.FIT_EPOCH
import io.github.ppgerard.mevsme.watch.LENGTH
import io.github.ppgerard.mevsme.watch.TIME
import io.github.ppgerard.mevsme.watch.UnreadableFile
import io.github.ppgerard.mevsme.watch.agreed
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Once across the pool, in [seconds]. [rest] is the stop at the wall before it, 0 without one. */
class Length(val seconds: Double, val rest: Double)

/** Lengths swum without a stop. [rest] is the stop after them, null for the last ones. */
class SwimSet(val metres: Double, val seconds: Double, val rest: Double?) { val pace get() = seconds / metres * 100 }

/** A swim, length by length. [moving] is the time spent swimming, [seconds] the time from the start of the watch to the end of the last length. */
class Lengths(val start: Instant, val zone: ZoneId, val pool: Double?, val all: List<Length>, val metres: Double, val moving: Int, val seconds: Int) {
    private val each = if (all.isEmpty()) 0.0 else metres / all.size
    val rest get() = all.sumOf { it.rest }

    fun sets(): List<SwimSet> {
        val starts = all.indices.filter { it == 0 || all[it].rest > 0 } + all.size
        return starts.zipWithNext { from, to -> all.subList(from, to).let { same -> SwimSet(same.size * each, same.sumOf { it.seconds }, all.getOrNull(to)?.rest) } }
    }

    /** The shortest time over a distance made of whole lengths. A rest in the middle counts: it makes no record. */
    fun best(distance: Int): Double? {
        val count = if (pool == null) 0 else (distance / pool).roundToInt()
        if (pool == null || count == 0 || count > all.size || abs(count * pool - distance) > 0.5) return null
        return all.windowed(count).minOf { some -> some.sumOf { it.seconds } + some.drop(1).sumOf { it.rest } }
    }

    /** The seconds per 100 m along the swim, on 50 m at least: the watch sees the turns within a second or two. */
    fun paces(): List<Pair<Double, Double>> {
        val count = if (each > 0) ceil(50 / each - 0.01).toInt() else return emptyList()
        return all.chunked(count).mapIndexed { i, some -> (i * count + some.size) * each to some.sumOf { it.seconds } / (some.size * each) * 100 }
    }
}

private const val OPEN_WATER = 18.0
private const val IDLE = 0.0
/** The watch writes the start of a length to the second: less than this between two lengths is no stop. */
private const val STOP = 3.0

/**
 * The swim of a file, in a pool. [phone] is the time zone to use when the file does not tell its own.
 * The stops are what is left between the lengths: a Suunto writes no message for them (docs/knowledge/watch-data.md).
 */
fun readSwim(activity: Activity, phone: ZoneId): Lengths {
    val session = activity.session
    if (session[6] == OPEN_WATER) throw UnreadableFile(tr("it is a swim in open water, and the app reads pool swims only", "c'est une nage en eau libre, et l'application ne lit que les nages en piscine"))

    class Swum(val begin: Double, val seconds: Double)
    val swum = activity[LENGTH].filter { it[12] != IDLE }.mapNotNull { length ->
        val whole = length.scaled(3, 1000.0)
        val seconds = length.scaled(4, 1000.0)?.takeIf { whole == null || it <= whole + 1 } ?: whole // a length cannot take longer than its own time
        val begin = length[2] ?: length[TIME]?.let { it - (whole ?: 0.0) }
        if (seconds == null || begin == null || seconds <= 0) null else Swum(begin, seconds)
    }.sortedBy { it.begin }

    val total = session.scaled(9, 100.0)?.takeIf { it > 0 }
    val pool = session.scaled(44, 100.0)?.takeIf { it > 0 } ?: if (swum.isEmpty()) null else total?.let { it / swum.size }
    val metres = agreed(total, swum.size * (pool ?: 0.0), 0.01)
    val begin = listOfNotNull(session[2], swum.firstOrNull()?.begin).minOrNull()
    if (metres <= 0 || begin == null) throw UnreadableFile(tr("it holds no length", "il ne contient aucune longueur"))

    // Some watches round each start down, and the next one from there: over a long set the starts fall behind by many seconds.
    // The durations are right, so the end of a set is its start plus the time swum.
    var end: Double = swum.firstOrNull()?.begin ?: begin // you can wait at the wall once the watch runs
    val lengths = swum.mapIndexed { i, it ->
        val stopped = i > 0 && it.begin - swum[i - 1].let { last -> last.begin + last.seconds } >= STOP
        val rest = if (stopped) maxOf(it.begin - end, 1.0) else 0.0
        end += rest + it.seconds
        Length(it.seconds, rest)
    }
    val moving = agreed(session.scaled(8, 1000.0), lengths.sumOf { it.seconds }, 0.01)
    if (lengths.isEmpty()) end += session.scaled(7, 1000.0) ?: moving
    return Lengths(Instant.ofEpochSecond(FIT_EPOCH + begin.toLong()), activity.zone(phone), pool, lengths, metres, moving.roundToInt(), (end - begin).roundToInt())
}
