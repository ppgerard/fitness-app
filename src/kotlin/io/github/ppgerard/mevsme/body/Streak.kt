package io.github.ppgerard.mevsme.body

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Something to reach on the "no fap" tracker. */
data class Goal(val days: Int, val name: String)

/** The first ones are close: there is always one within reach. After a year, there is one each year. */
val GOALS = listOf(Goal(1, "1 day"), Goal(3, "3 days"), Goal(7, "1 week"), Goal(14, "2 weeks"), Goal(30, "1 month"), Goal(60, "2 months"), Goal(90, "3 months"), Goal(180, "6 months"), Goal(365, "1 year"))

/** Read one a day, when nothing better can be said. Nothing here promises an effect on the body. */
private val LINES = listOf(
    "One day at a time. Today is the only one to hold.",
    "You chose this. Each evening, you prove it.",
    "An urge is like a wave: it rises, then it falls. You do not have to follow it.",
    "The hard days are the ones that count.",
    "Nobody sees this effort. You do.",
    "Bored or tired? Go out, move, call someone.",
    "Leave the phone out of the bedroom tonight.",
    "What you hold today, you keep tomorrow.",
)

/** What the [relapses], one at least, say on a day. The days count from the last one. */
class Streak(relapses: List<Relapse>, today: LocalDate) {
    private val days = relapses.map { it.day }.sorted()
    val last = days.last()
    /** The days since the last relapse. */
    val now = between(last, today)
    /** The longest time before it. */
    private val before = days.zipWithNext { one, next -> between(one, next) - 1 }.maxOrNull() ?: 0
    val longest = maxOf(now, before)
    val isRecord = before in 1 until now
    val next = GOALS.find { it.days > now } ?: (now / 365 + 1).let { Goal(it * 365, "$it years") }

    /** The last days that are known, 30 at most, and those without a relapse among them. */
    val recent = minOf(RECENT, between(days.first(), today))
    val held = recent - days.count { it > today.minusDays(recent.toLong()) }

    /** One sentence for the day. After a relapse, no blame: what it does not take away. */
    val message: String get() {
        val goal = GOALS.find { it.days == now }
        return when {
            now == 0 && before > 0 -> "A relapse does not erase what you did. You held ${before.days()} before, and you can do it again."
            now == 0 -> "This is the start. Tomorrow is day 1."
            goal != null -> "${goal.name} reached today. Well done!"
            isRecord -> "A record: you never held this long. Each day makes it longer."
            before - now in 0..2 -> "${(before - now + 1).days()} to a new record."
            else -> LINES[now % LINES.size]
        }
    }

    private fun between(from: LocalDate, to: LocalDate) = ChronoUnit.DAYS.between(from, to).toInt().coerceAtLeast(0)
}

const val RECENT = 30

/** "1 day", "12 days". */
fun Int.days() = if (this == 1) "1 day" else "$this days"
