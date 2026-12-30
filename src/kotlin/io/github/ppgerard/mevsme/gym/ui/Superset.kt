package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.tr

/** An exercise that can be in a superset: [id] is its own, [label] its place now. */
class Candidate<T>(val id: T, val label: String, val name: String)

/** The name of a superset on its card, with the way to change it. */
@Composable
fun SupersetTitle(edit: (() -> Unit)?) = Row(Modifier.fillMaxWidth().padding(bottom = if (edit == null) 8.dp else 0.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Text("Superset", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
    if (edit != null) TextButton(edit) { Text(tr("Edit superset", "Modifier le superset")) }
}

/**
 * Makes a superset, or changes it: which exercises, and in which order. The same window in a routine and in a workout being done.
 * [now] are the exercises already in it. An exercise ticked again goes to the end: that is how the order changes.
 */
@Composable
fun <T : Any> SupersetDialog(all: List<Candidate<T>>, now: List<T>, note: String?, close: () -> Unit, save: (List<T>) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(now) }
    val colors = MaterialTheme.colorScheme
    val exists = now.size > 1
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (exists) tr("Edit superset", "Modifier le superset") else tr("Make a superset", "Faire un superset")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(listOfNotNull(tr("Tap the exercises you alternate, in the order you do them.", "Touche les exercices que tu alternes, dans l'ordre où tu les fais."), note).joinToString(" "), Modifier.padding(bottom = 8.dp))
                all.forEach { exercise ->
                    val rank = chosen.indexOf(exercise.id) + 1
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                            .toggleable(rank > 0, role = Role.Checkbox) { chosen = if (it) chosen + exercise.id else chosen - exercise.id }.heightIn(min = 52.dp).padding(vertical = 6.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(28.dp).then(if (rank > 0) Modifier.background(colors.primary, CircleShape) else Modifier.border(1.5.dp, colors.outline, CircleShape)), Alignment.Center) {
                            if (rank > 0) Text("$rank", color = colors.onPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(exercise.name, Modifier.weight(1f), if (rank > 0) colors.onSurface else colors.onSurfaceVariant, fontWeight = if (rank > 0) FontWeight.Bold else null)
                        Text(exercise.label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (exists) TextButton({ save(emptyList()); close() }, Modifier.align(Alignment.CenterHorizontally)) { Text(tr("Split it: each exercise alone", "Le séparer : chaque exercice seul")) }
            }
        },
        confirmButton = { Button({ save(chosen); close() }, enabled = chosen.size > 1) { Text(tr("Save", "Enregistrer")) } },
        dismissButton = { TextButton(close) { Text(tr("Cancel", "Annuler")) } },
    )
}
