package io.github.ppgerard.mevsme.body

import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.tr
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Something to reach on the "no fap" tracker. */
data class Goal(val days: Int, val name: String)

/** The first ones are close: there is always one within reach. After a year, there is one each year. */
val GOALS get() = listOf(1, 3).map { Goal(it, it.days()) } + listOf(1, 2).map { Goal(it * 7, count(it, tr("week", "semaine"))) } +
    listOf(1, 2, 3, 6).map { Goal(it * 30, count(it, tr("month", "mois"))) } + years(1)
private fun years(n: Int) = Goal(n * 365, count(n, tr("year", "an")))

/** Read one a day, when nothing better can be said. Nothing here promises an effect on the body. */
private val LINES get() = listOf(
    tr("One day at a time. Today is the only one to hold.", "Un jour à la fois. Aujourd'hui est le seul à tenir."),
    tr("You chose this. Each evening, you prove it.", "Tu l'as choisi. Chaque soir, tu le prouves."),
    tr("An urge is like a wave: it rises, then it falls. You do not have to follow it.", "Une envie est comme une vague : elle monte, puis elle retombe. Tu n'as pas à la suivre."),
    tr("The hard days are the ones that count.", "Ce sont les jours difficiles qui comptent."),
    tr("Nobody sees this effort. You do.", "Personne ne voit cet effort. Toi, si."),
    tr("Bored or tired? Go out, move, call someone.", "Ennui ou fatigue ? Sors, bouge, appelle quelqu'un."),
    tr("Leave the phone out of the bedroom tonight.", "Ce soir, laisse le téléphone hors de la chambre."),
    tr("What you hold today, you keep tomorrow.", "Ce que tu tiens aujourd'hui, tu le gardes demain."),
)

/** Why you do it: your own words, or these ones until you write some. */
val Settings.reason get() = noFapReason.ifEmpty {
    tr("To be the one who decides, not the urge. To give my time and my attention to the people and the goals that matter to me. To go to bed proud of today.", "Pour que ce soit moi qui décide, pas l'envie. Pour donner mon temps et mon attention aux personnes et aux buts qui comptent pour moi. Pour m'endormir avec la fierté d'avoir tenu.")
}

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
    val next = GOALS.find { it.days > now } ?: years(now / 365 + 1)

    /** The last days that are known, 30 at most, and those without a relapse among them. */
    val recent = minOf(RECENT, between(days.first(), today))
    val held = recent - days.count { it > today.minusDays(recent.toLong()) }

    /** One sentence for the day. After a relapse, no blame: what it does not take away. */
    val message: String get() {
        val goal = GOALS.find { it.days == now }
        return when {
            now == 0 && before > 0 -> tr("A relapse does not erase what you did. You held ${before.days()} before, and you can do it again.", "Une rechute n'efface pas ce que tu as fait. Tu as déjà tenu ${before.days()}, et tu peux le refaire.")
            now == 0 -> tr("This is the start. Tomorrow is day 1.", "C'est le départ. Demain, c'est le jour 1.")
            goal != null -> tr("${goal.name} reached today. Well done!", "${goal.name} : objectif atteint aujourd'hui. Bravo !")
            isRecord -> tr("A record: you never held this long. Each day makes it longer.", "Un record : tu n'avais jamais tenu aussi longtemps. Chaque jour l'allonge.")
            before - now in 0..2 -> tr("${(before - now + 1).days()} to a new record.", "Encore ${(before - now + 1).days()} pour un nouveau record.")
            else -> LINES.let { it[now % it.size] }
        }
    }

    private fun between(from: LocalDate, to: LocalDate) = ChronoUnit.DAYS.between(from, to).toInt().coerceAtLeast(0)
}

const val RECENT = 30

/** "1 day", "12 days". */
fun Int.days() = count(this, tr("day", "jour"))
