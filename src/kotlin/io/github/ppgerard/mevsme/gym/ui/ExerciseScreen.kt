package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.Count
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.PinnedComment
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Segments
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
    var note by rememberSaveable { mutableStateOf("") }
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
        note = gym.pinned(id).find { it.setNumber == 0 }?.text.orEmpty()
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
            clean.isEmpty() -> tr("Give it a name", "Donne-lui un nom")
            same != null && same.id != id -> tr("Another exercise has this name", "Un autre exercice a ce nom")
            else -> null
        }
        if (problem == null) {
            val saved = gym.save(Exercise(id, clean, kind, unit), primary.toSet(), secondary.toSet())
            gym.save(PinnedComment(saved, text = note.trim()))
            back()
        } else {
            saving = false
        }
    }

    Page(if (id == 0L) tr("New exercise", "Nouvel exercice") else tr("Edit exercise", "Modifier l'exercice"), back, actions = { Button({ save() }, Modifier.padding(end = 12.dp)) { Text(tr("Save", "Enregistrer")) } }) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                name, { name = it; problem = null }, Modifier.fillMaxWidth(),
                label = { Text(tr("Name", "Nom")) }, isError = problem != null, supportingText = problem?.let { { Text(it) } }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Block("Muscles", tr("Tap once: primary, each set counts 1. Tap again: secondary, each set counts ½.", "Touche une fois : principal, chaque série compte 1. Touche encore : secondaire, chaque série compte ½.")) {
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
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(tr("Pinned note: seat, grip...", "Note épinglée : siège, prise...")) }, supportingText = { Text(tr("Shown in every workout with this exercise.", "Affichée dans chaque séance avec cet exercice.")) })
            val fixed = tr("Fixed, because sets are logged.", "Fixé, car des séries sont notées.").takeIf { kindIsFixed }
            Block(tr("Load", "Charge"), fixed ?: if (kind.load == Load.WEIGHT) tr("Each set has a weight.", "Chaque série a un poids.") else tr("A set can also have a weight, added or as a help.", "Une série peut aussi avoir un poids, ajouté ou en aide.")) {
                Segments(Load.entries, kind.load, { it.label }, !kindIsFixed) { kind = ExerciseKind.of(it, kind.count) }
            }
            Block(tr("Count", "Se compte en"), fixed) {
                Segments(Count.entries, kind.count, { it.label }, !kindIsFixed) { kind = ExerciseKind.of(kind.load, it) }
            }
            Block(tr("Weight in", "Poids en"), tr("Auto: as in the settings of the app. The past sets show in it too, converted.", "Auto : comme dans les réglages de l'application. Les séries passées s'affichent aussi dans cette unité, converties.")) {
                Segments(listOf(null) + WeightUnit.entries, unit, { it?.name?.lowercase() ?: "Auto" }) { unit = it }
            }
            if (id != 0L) TextButton({ deleting = true }, Modifier.align(Alignment.CenterHorizontally)) {
                Text(tr("Delete this exercise", "Supprimer cet exercice"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (deleting) DeleteDialog(gym, id, name, close = { deleting = false }, deleted = back)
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

@Composable
private fun DeleteDialog(gym: GymDao, id: Long, name: String, close: () -> Unit, deleted: () -> Unit) {
    val scope = rememberCoroutineScope()
    var used by rememberSaveable { mutableStateOf<String?>("") }
    LaunchedEffect(id) {
        used = when {
            gym.isInSession(id) -> tr("It is in your history.", "Il est dans ton historique.")
            gym.isPlanned(id) -> tr("It is in a routine. Remove it from there first.", "Il est dans un programme. Retire-le d'abord de là.")
            else -> null
        }
    }
    if (used == "") return
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (used == null) tr("Delete $name?", "Supprimer $name ?") else tr("$name cannot be deleted", "$name ne peut pas être supprimé")) },
        text = { Text(used ?: tr("This cannot be undone.", "C'est définitif.")) },
        confirmButton = {
            if (used == null) TextButton({ scope.launch { gym.exercise(id)?.let { gym.delete(it) }; close(); deleted() } }) { Text(tr("Delete", "Supprimer")) }
            else TextButton(close) { Text("OK") }
        },
        dismissButton = { if (used == null) TextButton(close) { Text(tr("Cancel", "Annuler")) } },
    )
}
