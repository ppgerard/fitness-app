package io.github.ppgerard.mevsme.run

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TreeMap
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** What the watch recorded at a [second] of the run. [metres] is the distance since the start, [cadence] the steps per minute of both legs. */
class Point(val second: Int, val metres: Double, val heart: Int?, val altitude: Double?, val lat: Double?, val lon: Double?, val cadence: Int?)

/** A part of a run, between two times: a kilometre, a lap. [seconds] leaves out the pauses, [rise] is the end minus the start. */
class Part(val from: Double, val to: Double, val metres: Double, val seconds: Double, val heart: Int?, val cadence: Int? = null, val rise: Double? = null)

/** What the curves show at a distance. [pace] is in seconds per km. */
class Moment(val metres: Double, val pace: Double, val heart: Int?, val cadence: Int?, val altitude: Double?)

/**
 * A run, second by second. Two clocks: [seconds] since the start, on which the best times are taken (a pause counts), and
 * the time in motion, without the [pauses], which gives the pace.
 */
class Track(
    val start: Instant, val zone: ZoneId, val points: List<Point>, private val pauses: List<IntRange>, private val laps: List<Double>,
    val metres: Double, val moving: Int, val heart: Int?, val maxHeart: Int?, val cadence: Int?, val ascent: Int?, val calories: Int?, val isTrail: Boolean = false,
) {
    val seconds get() = points.last().second

    private fun movingAt(second: Double) = second - pauses.sumOf { (minOf(second, it.last.toDouble()) - it.first).coerceAtLeast(0.0) }

    /** The value at [x] on the line through the points, which go up. */
    private inline fun line(x: Double, known: (Point) -> Double, wanted: (Point) -> Double): Double {
        var low = 0
        var high = points.lastIndex
        if (x <= known(points[0])) return wanted(points[0])
        if (x >= known(points[high])) return wanted(points[high])
        while (high - low > 1) { val middle = (low + high) / 2; if (known(points[middle]) < x) low = middle else high = middle }
        val a = points[low]
        val b = points[high]
        val part = if (known(b) == known(a)) 1.0 else (x - known(a)) / (known(b) - known(a))
        return wanted(a) + part * (wanted(b) - wanted(a))
    }
    fun metresAt(second: Double) = line(second, { it.second.toDouble() }, { it.metres })
    /** When a distance was reached. */
    fun secondAt(metres: Double) = line(metres, { it.metres }, { it.second.toDouble() })

    /** Seconds in motion at each heart rate. */
    fun hearts(from: Double = 0.0, to: Double = seconds.toDouble()) = times(from, to) { it.heart }

    /** Seconds in motion at each value. The time until the next point has the value of the point. */
    private inline fun times(from: Double, to: Double, value: (Point) -> Int?): Map<Int, Double> {
        val sums = TreeMap<Int, Double>()
        val first = points.binarySearch { if (it.second <= from) -1 else 1 }.let { -it - 2 }.coerceAtLeast(0)
        for (i in first until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            if (a.second >= to) break
            val time = movingAt(minOf(b.second.toDouble(), to)) - movingAt(maxOf(a.second.toDouble(), from))
            val here = value(a)
            if (here != null && time > 0) sums.merge(here, time, Double::plus)
        }
        return sums
    }

    private val heights = points.filter { it.altitude != null }
    /** The first height known at a distance or after it. */
    private fun heightAt(metres: Double): Double? =
        if (heights.isEmpty()) null else heights[heights.binarySearch { if (it.metres < metres) -1 else 1 }.let { -it - 1 }.coerceAtMost(heights.lastIndex)].altitude

    fun part(from: Double, to: Double): Part {
        val start = metresAt(from)
        val end = metresAt(to)
        return Part(from, to, end - start, movingAt(to) - movingAt(from), hearts(from, to).mean(), times(from, to) { it.cadence }.mean(), heightAt(end)?.minus(heightAt(start)!!))
    }

    /** Each kilometre, then what is left. */
    fun kilometres(): List<Part> {
        val total = points.last().metres
        val marks = (0..(total / 1000).toInt()).map { if (it == 0) 0.0 else secondAt(it * 1000.0) } + if (total % 1000 > 10) listOf(seconds.toDouble()) else emptyList()
        return marks.zipWithNext { a, b -> part(a, b) }
    }

    /** The laps of the watch, with the end of the run when the watch forgot it. None when there is only one. */
    fun laps(): List<Part> {
        val ends = laps.filter { it > 0 && it < seconds - 5 } + seconds.toDouble()
        return if (ends.size < 2) emptyList() else (listOf(0.0) + ends).zipWithNext { a, b -> part(a, b) }
    }

    /** The run in about [count] steps of the same length, for the curves. The pace is measured on 100 m at least: on less, it shows the errors of the GPS. */
    fun moments(count: Int = 150): List<Moment> {
        val total = points.last().metres
        if (total < 200) return emptyList()
        return (0..count).map { step ->
            val metres = total * step / count
            val half = maxOf(50.0, total / count)
            val from = secondAt(maxOf(0.0, metres - half))
            val to = secondAt(minOf(total, metres + half))
            val part = part(from, to)
            Moment(metres, part.seconds / part.metres * 1000, part.heart, part.cadence, heightAt(metres))
        }
    }

    /** The shortest time over a distance, in the middle of the run or not. Pauses count: a rest makes no record. */
    fun best(distance: Double): Double? {
        if (points.last().metres < distance) return null
        // On a line of points, the best window starts or ends on one of them.
        return points.minOf { point ->
            minOf(
                if (point.metres + distance > points.last().metres) Double.MAX_VALUE else secondAt(point.metres + distance) - point.second,
                if (point.metres < distance) Double.MAX_VALUE else point.second - leftAt(point.metres - distance),
            )
        }
    }

    /** The last moment at a distance: standing still before a start is not a part of it. */
    private fun leftAt(metres: Double): Double {
        val next = points.binarySearch { if (it.metres > metres) 1 else -1 }.let { -it - 1 }
        if (next == 0 || next > points.lastIndex) return secondAt(metres)
        val a = points[next - 1]
        val b = points[next]
        return a.second + (metres - a.metres) / (b.metres - a.metres) * (b.second - a.second)
    }

    /** The longest distance in a time, or null when the run is shorter. */
    fun farthest(duration: Int): Double? = if (seconds < duration) null else points.maxOf { point ->
        maxOf(
            if (point.second + duration > seconds) 0.0 else metresAt(point.second + duration.toDouble()) - point.metres,
            if (point.second < duration) 0.0 else point.metres - metresAt(point.second - duration.toDouble()),
        )
    }
}

fun Map<Int, Double>.mean(): Int? = values.sum().takeIf { it > 0 }?.let { total -> (entries.sumOf { it.key * it.value } / total).roundToInt() }

private const val SESSION = 18
private const val LAP = 19
private const val RECORD = 20
private const val EVENT = 21
private const val ACTIVITY = 34
private const val RUNNING = 1.0
/** The kind of a run, in its session. */
private const val TRAIL = 3.0
/** A longer silence is a pause, told by the watch or not: watches write at least every 8 seconds or so. */
private const val SILENCE = 10

private class Reading { var metres: Double? = null; var heart: Int? = null; var altitude: Double? = null; var lat: Double? = null; var lon: Double? = null; var cadence: Int? = null }

/**
 * The run of a FIT file. [phone] is the time zone to use when the file does not tell its own.
 * The totals written by the watch are kept when they agree with its points, else the points are right: a Suunto file was
 * seen whose totals leave out the last lap (docs/knowledge/watch-data.md).
 */
fun readRun(bytes: ByteArray, phone: ZoneId): Track {
    val messages = readFit(bytes)
    val sessions = messages.filter { it.kind == SESSION }
    if (sessions.isEmpty()) throw UnreadableFile("it holds no activity")
    if (sessions.size > 1) throw UnreadableFile("it holds several activities")
    val session = sessions.single()
    if (session[5] != RUNNING) throw UnreadableFile("it is not a run")

    // The watch can write several messages for the same second, each with a part of the values.
    val readings = TreeMap<Long, Reading>()
    messages.filter { it.kind == RECORD }.forEach { record ->
        val time = record[TIME]?.toLong() ?: return@forEach
        readings.getOrPut(time) { Reading() }.apply {
            metres = record.scaled(5, 100.0) ?: metres
            heart = record[3]?.toInt()?.takeIf { it > 0 } ?: heart
            altitude = record.scaled(78, 5.0, 500.0) ?: record.scaled(2, 5.0, 500.0) ?: altitude
            lat = record[0]?.let { it * DEGREES } ?: lat
            lon = record[1]?.let { it * DEGREES } ?: lon
            cadence = record[4]?.takeIf { it > 0 }?.let { ((it + (record.scaled(53, 128.0) ?: 0.0)) * 2).roundToInt() } ?: cadence // counted on one leg, with its half steps apart
        }
    }
    val begin = minOf(session[2]?.toLong() ?: Long.MAX_VALUE, readings.keys.firstOrNull() ?: Long.MAX_VALUE)
    if (readings.size < 2) throw UnreadableFile("it holds no measure")
    val distances = distances(readings)
    val points = readings.entries.mapIndexed { i, (time, it) -> Point((time - begin).toInt(), distances[i], it.heart, it.altitude, it.lat, it.lon, it.cadence) }
        .let { if (it.first().second == 0) it else listOf(Point(0, 0.0, null, null, null, null, null)) + it }

    val timer = messages.filter { it.kind == EVENT && it[0] == 0.0 && it[TIME] != null }.map { (it[TIME]!!.toLong() - begin).toInt() to (it[1] == 0.0) }
    val silences = points.zipWithNext { a, b -> a.second..b.second }.filter { it.last - it.first > SILENCE }
    val pauses = joined(pauses(timer) + silences)

    val laps = messages.filter { it.kind == LAP }.mapNotNull { lap -> lap[TIME]?.let { it - begin } }.sorted().distinct()
    val clock = messages.firstOrNull { it.kind == ACTIVITY }?.let { a -> a[5]?.let { local -> a[TIME]?.let { ((local - it) / 900).roundToInt() * 900 } } }?.takeIf { abs(it) <= 14 * 3600 }
    // First with its own totals, to compare them with those of the watch.
    val track = Track(Instant.ofEpochSecond(FIT_EPOCH + begin), clock?.let(ZoneOffset::ofTotalSeconds) ?: phone, points, pauses, laps, points.last().metres, 0, null, null, null, null, null)
    val hearts = track.hearts()
    val whole = track.part(0.0, track.seconds.toDouble())
    return Track(
        track.start, track.zone, points, pauses, laps,
        metres = agreed(session.scaled(9, 100.0), points.last().metres, 0.01),
        moving = agreed(session.scaled(8, 1000.0), whole.seconds, 0.01).roundToInt(),
        heart = hearts.mean()?.let { agreed(session[16], it.toDouble(), 0.03).roundToInt() },
        maxHeart = hearts.keys.maxOrNull()?.let { agreed(session[17], it.toDouble(), 0.03).roundToInt() },
        cadence = whole.cadence,
        ascent = (session[22] ?: messages.filter { it.kind == LAP }.mapNotNull { it[21] }.takeIf { it.isNotEmpty() }?.sum())?.roundToInt(),
        calories = session[11]?.roundToInt(),
        isTrail = session[6] == TRAIL,
    )
}

/** The total of the watch when it is near the computed one, or when nothing could be computed. */
private fun agreed(watch: Double?, computed: Double, part: Double) = watch?.takeIf { computed == 0.0 || abs(it - computed) <= maxOf(part * computed, 2.0) } ?: computed

/** From each stop of the clock to its next start. A stop at the end is not a pause. */
private fun pauses(timer: List<Pair<Int, Boolean>>): List<IntRange> {
    val pauses = mutableListOf<IntRange>()
    var stopped: Int? = null
    timer.sortedBy { it.first }.forEach { (second, runs) ->
        val since = stopped
        if (!runs && since == null) stopped = second
        if (runs && since != null) { if (second > since) pauses += since..second; stopped = null }
    }
    return pauses
}

/** The same without overlap. */
private fun joined(pauses: List<IntRange>): List<IntRange> = pauses.sortedBy { it.first }.fold(emptyList()) { done, next ->
    val last = done.lastOrNull()
    if (last == null || next.first > last.last) done.plusElement(next) else done.dropLast(1).plusElement(last.first..maxOf(last.last, next.last))
}

/** The distance at each reading, never going back. Between two known ones, in proportion of the time. Without any, along the positions. */
private fun distances(readings: TreeMap<Long, Reading>): List<Double> {
    val times = readings.keys.toList()
    val all = readings.values.toList()
    if (all.none { it.metres != null }) {
        var sum = 0.0
        var last: Reading? = null
        return all.map { here -> if (here.lat != null && here.lon != null) { last?.let { sum += metres(it.lat!!, it.lon!!, here.lat!!, here.lon!!) }; last = here }; sum }
    }
    val result = DoubleArray(all.size)
    var known = -1
    var last = 0.0
    all.forEachIndexed { i, reading ->
        val now = maxOf(reading.metres ?: return@forEachIndexed, last)
        for (k in known + 1..i) result[k] = if (known < 0) if (k == i) now else 0.0 else last + (now - last) * (times[k] - times[known]) / (times[i] - times[known]).toDouble()
        known = i
        last = now
    }
    for (k in known + 1..all.lastIndex) result[k] = last
    return result.toList()
}

private const val DEGREES = 180.0 / (1L shl 31)

/** Between two positions, on a round Earth. */
fun metres(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val a = Math.toRadians(lat1)
    val b = Math.toRadians(lat2)
    val h = sin((b - a) / 2).let { it * it } + cos(a) * cos(b) * sin(Math.toRadians(lon2 - lon1) / 2).let { it * it }
    return 2 * 6_371_009.0 * asin(sqrt(h))
}
