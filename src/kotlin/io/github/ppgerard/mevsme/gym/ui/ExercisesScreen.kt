package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.ui.Page

val Muscle.label get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

val ExerciseKind.label
    get() = when (this) {
        ExerciseKind.WEIGHT -> "Weight"
        ExerciseKind.BODYWEIGHT -> "Bodyweight"
        ExerciseKind.TIMED -> "Time"
    }

/** "Chest + front delts, triceps": the primary muscles, then the secondary ones. */
fun muscleSummary(muscles: List<ExerciseMuscle>): String {
    val (primary, secondary) = muscles.sortedBy { it.muscle }.partition { it.isPrimary }
    val main = primary.joinToString(", ") { it.muscle.label }.ifEmpty { "No primary muscle" }
    return if (secondary.isEmpty()) main else main + " + " + secondary.joinToString(", ") { it.muscle.label.lowercase() }
}

@Composable
fun ExercisesScreen(gym: GymDao, back: () -> Unit, open: (Long) -> Unit) {
    val exercises by remember { gym.observeExercises() }.collectAsState(emptyList())
    val muscles by remember { gym.observeMuscles() }.collectAsState(emptyList())
    val musclesOf = remember(muscles) { muscles.groupBy { it.exerciseId } }
    var search by rememberSaveable { mutableStateOf("") }
    // Every word must be in the name or the muscles: "cable triceps" finds the overhead cable triceps extension.
    val shown = remember(exercises, musclesOf, search) {
        val words = search.lowercase().split(" ")
        exercises.map { it to muscleSummary(musclesOf[it.id].orEmpty()) }
            .filter { (exercise, summary) -> "${exercise.name} $summary".lowercase().let { text -> words.all { it in text } } }
    }
    Page("Exercises", back, actions = { TextButton({ open(0) }) { Text("Add") } }) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                label = { Text("Search a name or a muscle") }, singleLine = true,
            )
            LazyColumn {
                items(shown, key = { it.first.id }) { (exercise, summary) ->
                    ListItem(
                        supportingContent = { Text(summary) },
                        trailingContent = { if (exercise.kind != ExerciseKind.WEIGHT) Text(exercise.kind.label) },
                        modifier = Modifier.clickable { open(exercise.id) },
                    ) { Text(exercise.name) }
                    HorizontalDivider()
                }
            }
        }
    }
}
