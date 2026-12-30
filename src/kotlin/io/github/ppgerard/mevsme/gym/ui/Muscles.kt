package io.github.ppgerard.mevsme.gym.ui

import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.Muscle.*

val Muscle.label get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

/** The groups used to filter the exercises. */
enum class MuscleGroup(val label: String, vararg val muscles: Muscle) {
    CHEST_("Chest", CHEST),
    BACK("Back", LATS, UPPER_BACK, TRAPS, LOWER_BACK),
    SHOULDERS("Shoulders", FRONT_DELTS, SIDE_DELTS, REAR_DELTS, ROTATOR_CUFF),
    ARMS("Arms", BICEPS, TRICEPS, FOREARMS),
    LEGS("Legs", QUADS, HAMSTRINGS, GLUTES, ADDUCTORS, CALVES),
    ABS_("Abs", ABS),
}

val Muscle.group get() = MuscleGroup.entries.first { this in it.muscles }

/** The group with the most primary muscles of an exercise, the first one when several have as many. */
fun mainGroup(muscles: List<ExerciseMuscle>): MuscleGroup? {
    val primary = muscles.filter { it.isPrimary }.map { it.muscle }
    return MuscleGroup.entries.maxBy { group -> primary.count { it in group.muscles } }.takeIf { primary.isNotEmpty() }
}

/** "Chest + front delts, triceps": the primary muscles, then the secondary ones. */
fun muscleSummary(muscles: List<ExerciseMuscle>): String {
    val (primary, secondary) = muscles.sortedBy { it.muscle }.partition { it.isPrimary }
    fun List<ExerciseMuscle>.names() = joinToString(", ") { it.muscle.label.lowercase() }
    val main = primary.names().ifEmpty { "no primary muscle" }
    return (if (secondary.isEmpty()) main else "$main + ${secondary.names()}").replaceFirstChar { it.uppercase() }
}
