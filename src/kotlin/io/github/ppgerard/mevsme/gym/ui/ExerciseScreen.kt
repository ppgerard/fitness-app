package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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

    Page(if (id == 0L) "New exercise" else "Edit exercise", back, actions = { Button({ save() }, Modifier.padding(end = 12.dp)) { Text("Save") } }) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                name, { name = it; problem = null }, Modifier.fillMaxWidth(),
                label = { Text("Name") }, isError = problem != null, supportingText = problem?.let { { Text(it) } }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Block("Muscles", "Tap once: primary, each set counts 1. Tap again: secondary, each set counts ½.") {
                BodyMap(primary, secondary, Modifier.fillMaxWidth().height(190.dp).padding(vertical = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Muscle.entries.forEach { muscle ->
                        MuscleChip(muscle, muscle in primary, muscle in secondary) {
                            when (muscle) {
                                in primary -> { primary = primary - muscle; secondary = secondary + muscle }
                                in secondary -> secondary = secondary - muscle
                                else -> primary = primary + muscle
                            }
                        }
                    }
                }
            }
            Block("Measured by", if (kindIsFixed) "Fixed, because sets are logged." else null) {
                Segments(ExerciseKind.entries, kind, { it.label }, !kindIsFixed) { kind = it }
            }
            Block("Weight in", null) {
                Segments(listOf(null) + WeightUnit.entries, unit, { it?.name?.lowercase() ?: "As the app" }) { unit = it }
            }
            if (id != 0L) TextButton({ deleting = true }, Modifier.align(Alignment.CenterHorizontally)) {
                Text("Delete this exercise", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (deleting) DeleteDialog(gym, id, name, close = { deleting = false }, deleted = back)
}

/** A card with a title, and a note under it. */
@Composable
private fun Block(title: String, note: String?, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

/** "1" and a full chip when primary, "½" and a framed chip when secondary: told apart without colour. */
@Composable
private fun MuscleChip(muscle: Muscle, primary: Boolean, secondary: Boolean, tap: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val count = if (primary) "1" else if (secondary) "½" else null
    FilterChip(
        selected = primary || secondary, onClick = tap, label = { Text(muscle.label) },
        leadingIcon = count?.let { { Text(it, fontWeight = FontWeight.Bold) } },
        colors = if (primary) FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary, selectedLeadingIconColor = colors.onPrimary)
        else FilterChipDefaults.filterChipColors(selectedContainerColor = Color.Transparent, selectedLabelColor = colors.primary, selectedLeadingIconColor = colors.primary),
        border = if (secondary) BorderStroke(2.dp, colors.primary) else FilterChipDefaults.filterChipBorder(true, primary),
    )
}

/** One choice among a few, side by side. The chosen one has a check mark. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Segments(options: List<T>, chosen: T, label: (T) -> String, enabled: Boolean = true, choose: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        options.forEachIndexed { i, option ->
            SegmentedButton(option == chosen, { choose(option) }, SegmentedButtonDefaults.itemShape(i, options.size), enabled = enabled, icon = {}) {
                Text(if (option == chosen) "✓ " + label(option) else label(option), maxLines = 1)
            }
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
