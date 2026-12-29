package io.github.ppgerard.mevsme.gym

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The logged sets of an exercise in a finished workout. */
data class SetCount(val day: LocalDate, val exerciseId: Long, val sets: Int)

/** A week starts on Monday, and is named by it. */
val LocalDate.monday: LocalDate get() = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Each set counts 1 for every primary muscle of its exercise, and 0.5 for every secondary one. */
fun setsPerMuscle(done: List<SetCount>, muscles: Map<Long, List<ExerciseMuscle>>): Map<Muscle, Double> =
    done.flatMap { count -> muscles[count.exerciseId].orEmpty().map { it.muscle to count.sets * if (it.isPrimary) 1.0 else 0.5 } }
        .groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
