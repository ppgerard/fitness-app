package io.github.ppgerard.mevsme.gym

data class LibraryExercise(val exercise: Exercise, val primary: Set<Muscle>, val secondary: Set<Muscle>)

/** Reads src/assets/exercises.txt; its header describes the format. A wrong line stops the app, and the tests before it. */
fun parseLibrary(text: String): List<LibraryExercise> = text.lines()
    .filter { it.isNotBlank() && !it.startsWith("#") }
    .map { line ->
        val parts = line.split("|").map { it.trim() }
        require(parts.size == 4) { "4 fields expected: $line" }
        val (name, kind, primary, secondary) = parts
        LibraryExercise(Exercise(name = name, kind = ExerciseKind.valueOf(kind.uppercase().replace(' ', '_'))), muscles(primary), muscles(secondary))
    }

private fun muscles(text: String): Set<Muscle> =
    text.split(",").map { it.trim() }.filter { it.isNotEmpty() }.map { Muscle.valueOf(it.uppercase().replace(' ', '_')) }.toSet()
