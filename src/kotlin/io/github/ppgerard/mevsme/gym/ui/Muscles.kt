package io.github.ppgerard.mevsme.gym.ui

import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.Muscle.*
import io.github.ppgerard.mevsme.tr

val Muscle.label get() = when (this) {
    CHEST -> tr("Chest", "Pectoraux"); FRONT_DELTS -> tr("Front delts", "Épaules avant"); SIDE_DELTS -> tr("Side delts", "Épaules côté"); REAR_DELTS -> tr("Rear delts", "Épaules arrière")
    ROTATOR_CUFF -> tr("Rotator cuff", "Coiffe des rotateurs"); LATS -> tr("Lats", "Grand dorsal"); UPPER_BACK -> tr("Upper back", "Haut du dos"); TRAPS -> tr("Traps", "Trapèzes")
    LOWER_BACK -> tr("Lower back", "Lombaires"); BICEPS -> "Biceps"; TRICEPS -> "Triceps"; FOREARMS -> tr("Forearms", "Avant-bras"); ABS -> tr("Abs", "Abdos"); GLUTES -> tr("Glutes", "Fessiers")
    QUADS -> tr("Quads", "Quadriceps"); HAMSTRINGS -> tr("Hamstrings", "Ischio-jambiers"); ADDUCTORS -> tr("Adductors", "Adducteurs"); CALVES -> tr("Calves", "Mollets")
}

/** The groups used to filter the exercises. */
enum class MuscleGroup(vararg val muscles: Muscle) {
    CHEST_(CHEST), BACK(LATS, UPPER_BACK, TRAPS, LOWER_BACK), SHOULDERS(FRONT_DELTS, SIDE_DELTS, REAR_DELTS, ROTATOR_CUFF), ARMS(BICEPS, TRICEPS, FOREARMS),
    LEGS(QUADS, HAMSTRINGS, GLUTES, ADDUCTORS, CALVES), ABS_(ABS);

    val label get() = when (this) {
        CHEST_ -> tr("Chest", "Pecs"); BACK -> tr("Back", "Dos"); SHOULDERS -> tr("Shoulders", "Épaules"); ARMS -> tr("Arms", "Bras"); LEGS -> tr("Legs", "Jambes"); ABS_ -> tr("Abs", "Abdos")
    }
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
    val main = primary.names().ifEmpty { tr("no primary muscle", "aucun muscle principal") }
    return (if (secondary.isEmpty()) main else "$main + ${secondary.names()}").replaceFirstChar { it.uppercase() }
}
