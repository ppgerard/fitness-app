package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.Sport
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** An outing without the watch, as you tell it: its totals only. */
data class Told(val day: LocalDate, val metres: Double, val seconds: Int) {
    /** Its session, new or the [old] one corrected. The hour is not asked: today it has just ended, another day it is put at noon. */
    fun session(sport: Sport, name: String, old: Session?, now: Instant, zone: ZoneId): Session {
        val today = now.atZone(zone).toLocalDate()
        val start = if (old?.day == day) old.startedAt else if (day == today) maxOf(now.minusSeconds(seconds.toLong()), day.atStartOfDay(zone).toInstant()) else day.atTime(LocalTime.NOON).atZone(zone).toInstant()
        return (old ?: Session(workoutId = null, name = name, day = day, startedAt = start, sport = sport)).copy(day = day, startedAt = start, endedAt = start.plusSeconds(seconds.toLong()))
    }

    /** The distances it can be a best time of: nothing is known of its parts, so only the whole of it counts, up to 2 % too long. */
    fun distances(of: List<Int>) = of.filter { metres >= it && metres <= it * 1.02 }
}
