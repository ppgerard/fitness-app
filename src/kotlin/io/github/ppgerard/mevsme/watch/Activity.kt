package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.monday
import io.github.ppgerard.mevsme.tr
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SESSION = 18
const val LAP = 19
const val RECORD = 20
const val EVENT = 21
private const val ACTIVITY = 34
const val LENGTH = 101

const val RUNNING = 1.0
const val SWIMMING = 5.0

/** What a file of the watch holds. [session] is the message with the totals. */
class Activity(private val messages: List<FitMessage>, val session: FitMessage) {
    val sport get() = session[5]
    operator fun get(kind: Int) = messages.filter { it.kind == kind }

    /** Where the watch was, by its clock. The time zone of the [phone] when the file does not tell. */
    fun zone(phone: ZoneId): ZoneId =
        get(ACTIVITY).firstOrNull()?.let { a -> a[5]?.let { local -> a[TIME]?.let { ((local - it) / 900).roundToInt() * 900 } } }?.takeIf { abs(it) <= 14 * 3600 }?.let(ZoneOffset::ofTotalSeconds) ?: phone
}

/** The only activity of a FIT file. */
fun readActivity(bytes: ByteArray): Activity {
    val messages = readFit(bytes)
    val sessions = messages.filter { it.kind == SESSION }
    if (sessions.isEmpty()) throw UnreadableFile(tr("it holds no activity", "il ne contient aucune activité"))
    return Activity(messages, sessions.singleOrNull() ?: throw UnreadableFile(tr("it holds several activities", "il contient plusieurs activités")))
}

/** The total of the watch when it is near the computed one, or when nothing could be computed. */
fun agreed(watch: Double?, computed: Double, part: Double) = watch?.takeIf { computed == 0.0 || abs(it - computed) <= maxOf(part * computed, 2.0) } ?: computed

/** As a file is stored, and back. */
fun packed(file: ByteArray): ByteArray = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(file) } }.toByteArray()
fun unpacked(stored: ByteArray): ByteArray = GZIPInputStream(stored.inputStream()).use { it.readBytes() }

/** A run or a swim, as the weeks and the lists see it. [seconds] is the time in motion. */
interface Outing { val session: Session; val metres: Double; val seconds: Int }

/** The best time of all the outings over a distance, and the one it comes from. */
data class Best(val metres: Int, val seconds: Double, val sessionId: Long, val day: LocalDate)

/** What the outings of a week add up to. */
data class Week(val monday: LocalDate, val count: Int, val metres: Double, val seconds: Int)

/** The last [count] weeks up to the one of [today], the oldest first. A week without an outing is there too, at 0. */
fun weeks(outings: List<Outing>, today: LocalDate, count: Int): List<Week> {
    val done = outings.groupBy { it.session.day.monday }
    return (count - 1 downTo 0).map { ago ->
        val monday = today.monday.minusWeeks(ago.toLong())
        val same = done[monday].orEmpty()
        Week(monday, same.size, same.sumOf { it.metres }, same.sumOf { it.seconds })
    }
}
