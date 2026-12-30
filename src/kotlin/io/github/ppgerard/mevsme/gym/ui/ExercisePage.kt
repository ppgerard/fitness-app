package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Page
import kotlinx.coroutines.flow.map

/** An exercise as it is set, locked. "Edit" leads to its form, "History" to each time it was done. */
@Composable
fun ExercisePage(gym: GymDao, id: Long, back: () -> Unit, edit: () -> Unit, history: () -> Unit) {
    val found by remember { gym.observeExercise(id).map { listOfNotNull(it) } }.collectAsState(null)
    val pinned by remember { gym.observePinned().map { all -> all.filter { it.exerciseId == id }.sortedBy { it.setNumber } } }.collectAsState(emptyList())
    val (primary, secondary) = rememberMuscles(gym)?.get(id).orEmpty().sortedBy { it.muscle }.partition { it.isPrimary }
    val exercise = (found ?: return).firstOrNull() ?: return LaunchedEffect(Unit) { back() } // just deleted

    Page(exercise.name, back, actions = { EditButton(false) { edit() } }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(16.dp)) {
            FilledTonalButton(history, Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_history), null, Modifier.size(18.dp))
                Text(tr("History", "Historique"), Modifier.padding(start = 8.dp))
            }
            Block("Muscles", null) {
                BodyMap(primary.map { it.muscle }, secondary.map { it.muscle }, Modifier.fillMaxWidth().height(190.dp).padding(vertical = 8.dp))
                Line(tr("Primary", "Principaux"), primary.names())
                Line(tr("Secondary", "Secondaires"), secondary.names())
            }
            Block(tr("Sets", "Séries"), null) {
                Line(tr("Load", "Charge"), exercise.kind.load.label)
                Line(tr("Count", "Se compte en"), exercise.kind.count.label)
                Line(tr("Weight in", "Poids en"), exercise.unit?.name?.lowercase() ?: "Auto")
            }
            pinned.forEach { NoteLine(if (it.setNumber == 0) tr("Pinned", "Épinglé") else tr("Pinned to set ${it.setNumber}", "Épinglé à la série ${it.setNumber}"), it.text, null) }
        }
    }
}

private fun List<ExerciseMuscle>.names() = joinToString(", ") { it.muscle.label }.ifEmpty { tr("None", "Aucun") }

@Composable
private fun Line(name: String, value: String) = Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(16.dp)) {
    Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, Modifier.weight(1f), textAlign = TextAlign.End)
}
