package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.ui.Page
import kotlinx.coroutines.launch

/** Adds an exercise when [id] is 0, else edits it. Nothing is stored before "Save". */
@Composable
fun ExerciseScreen(gym: GymDao, id: Long, back: () -> Unit) {
    var loaded by rememberSaveable { mutableStateOf(id == 0L) }
    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(ExerciseKind.WEIGHT) }
    var unit by rememberSaveable { mutableStateOf<WeightUnit?>(null) }
    var primary by rememberSaveable { mutableStateOf(emptyList<Muscle>()) }
    var secondary by rememberSaveable { mutableStateOf(emptyList<Muscle>()) }
    var kindIsFixed by rememberSaveable { mutableStateOf(false) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) } // against a double tap
    val scope = rememberCoroutineScope()

    LaunchedEffect(id) {
        if (loaded) return@LaunchedEffect
        val exercise = gym.exercise(id) ?: return@LaunchedEffect back()
        val muscles = gym.muscles(id)
        name = exercise.name
        kind = exercise.kind
        unit = exercise.unit
        primary = muscles.filter { it.isPrimary }.map { it.muscle }
        secondary = muscles.filter { !it.isPrimary }.map { it.muscle }
        kindIsFixed = gym.hasHistory(id)
        loaded = true
    }
    if (!loaded) return

    fun save() = scope.launch {
        if (saving) return@launch
        saving = true
        val clean = name.trim()
        val same = gym.exerciseNamed(clean)
        problem = when {
            clean.isEmpty() -> "Give it a name"
            same != null && same.id != id -> "Another exercise has this name"
            else -> null
        }
        if (problem == null) {
            gym.save(Exercise(id, clean, kind, unit), primary.toSet(), secondary.toSet())
            back()
        } else {
            saving = false
        }
    }

    Page(if (id == 0L) "New exercise" else "Edit exercise", back, actions = { TextButton({ save() }) { Text("Save") } }) { padding ->
        Column(Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            OutlinedTextField(
                name, { name = it; problem = null }, Modifier.fillMaxWidth(),
                label = { Text("Name") }, isError = problem != null, supportingText = problem?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Choice("Measured by", if (kindIsFixed) "Fixed: sets are logged" else null, ExerciseKind.entries, { it.label }, { it == kind }, !kindIsFixed) { kind = it }
            Choice("Weight in", null, listOf(null) + WeightUnit.entries, { it?.name?.lowercase() ?: "Same as the app" }, { it == unit }) { unit = it }
            Choice("Primary muscles", "Each set counts 1", Muscle.entries, { it.label }, { it in primary }) {
                primary = if (it in primary) primary - it else primary + it
                secondary = secondary - it
            }
            Choice("Secondary muscles", "Each set counts 0.5", Muscle.entries, { it.label }, { it in secondary }) {
                secondary = if (it in secondary) secondary - it else secondary + it
                primary = primary - it
            }
            if (id != 0L) OutlinedButton({ deleting = true }, Modifier.padding(top = 24.dp)) { Text("Delete this exercise") }
        }
    }

    if (deleting) DeleteDialog(gym, id, name, close = { deleting = false }, deleted = back)
}

/** A titled group of chips. The chosen ones have a check mark, not only another colour. */
@Composable
private fun <T> Choice(title: String, note: String?, options: List<T>, label: (T) -> String, chosen: (T) -> Boolean, enabled: Boolean = true, choose: (T) -> Unit) {
    Text(title, Modifier.padding(top = 20.dp), style = MaterialTheme.typography.titleMedium)
    if (note != null) Text(note, style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(chosen(option), { choose(option) }, { Text(label(option)) }, enabled = enabled, leadingIcon = if (chosen(option)) ({ Text("✓") }) else null)
        }
    }
}

@Composable
private fun DeleteDialog(gym: GymDao, id: Long, name: String, close: () -> Unit, deleted: () -> Unit) {
    val scope = rememberCoroutineScope()
    var used by rememberSaveable { mutableStateOf<String?>("") }
    LaunchedEffect(id) {
        used = when {
            gym.isInSession(id) -> "It is in your history."
            gym.isPlanned(id) -> "It is in a routine. Remove it from there first."
            else -> null
        }
    }
    if (used == "") return
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (used == null) "Delete $name?" else "$name cannot be deleted") },
        text = { Text(used ?: "This cannot be undone.") },
        confirmButton = {
            if (used == null) TextButton({ scope.launch { gym.exercise(id)?.let { gym.delete(it) }; close(); deleted() } }) { Text("Delete") }
            else TextButton(close) { Text("OK") }
        },
        dismissButton = { if (used == null) TextButton(close) { Text("Cancel") } },
    )
}
