package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.PastExercise
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Page
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.map

private val DATE = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)

/** An exercise to read: its muscles, its notes, and each time it was done, in any workout. "Edit" leads to its form. */
@Composable
fun ExerciseHistoryScreen(gym: GymDao, id: Long, back: () -> Unit, edit: () -> Unit, openSession: (Long) -> Unit) {
    val found by remember { gym.observeExercise(id).map { listOfNotNull(it) } }.collectAsState(null)
    val times by remember { gym.observeTimes(id) }.collectAsState(null)
    val pinned by remember { gym.observePinned().map { all -> all.filter { it.exerciseId == id }.sortedBy { it.setNumber } } }.collectAsState(emptyList())
    val muscles = rememberMuscles(gym)[id].orEmpty()
    val exercise = (found ?: return).firstOrNull() ?: return LaunchedEffect(Unit) { back() } // just deleted
    val all = times ?: return

    Page(exercise.name, back, actions = { EditButton(false) { edit() } }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val (primary, secondary) = muscles.partition { it.isPrimary }
                Row(Modifier.fillMaxWidth().padding(4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Text(muscleSummary(muscles), Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant)
                    BodyMap(primary.map { it.muscle }, secondary.map { it.muscle }, Modifier.size(100.dp, 105.dp))
                }
            }
            items(pinned) { NoteLine(if (it.setNumber == 0) "Pinned" else "Pinned to set ${it.setNumber}", it.text, null) }
            if (all.isEmpty()) item { Empty(R.drawable.ic_history, "Not done yet", "Each time you do this exercise in a workout is kept here.") }
            items(all, key = { it.row.id }) { TimeCard(it, exercise.kind.load) { openSession(it.row.sessionId) } }
        }
    }
}

/** One time: the day, the workout and the place in it, since a first exercise and a last one do not compare. */
@Composable
private fun TimeCard(time: PastExercise, load: Load, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClickLabel = "Open the workout", onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(time.day.format(DATE), style = MaterialTheme.typography.titleMedium)
                    Text("${time.name} · ${time.label}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Icon(painterResource(R.drawable.ic_next), null, tint = colors.outline)
            }
            DoneSets(time.entry, load)
        }
    }
}
