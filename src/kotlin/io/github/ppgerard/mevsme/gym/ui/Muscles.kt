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
    CORE("Core", ABS),
}

/** "Chest + front delts, triceps": the primary muscles, then the secondary ones. */
fun muscleSummary(muscles: List<ExerciseMuscle>): String {
    val (primary, secondary) = muscles.sortedBy { it.muscle }.partition { it.isPrimary }
    fun List<ExerciseMuscle>.names() = joinToString(", ") { it.muscle.label.lowercase() }
    val main = primary.names().ifEmpty { "no primary muscle" }
    return (if (secondary.isEmpty()) main else "$main + ${secondary.names()}").replaceFirstChar { it.uppercase() }
}
