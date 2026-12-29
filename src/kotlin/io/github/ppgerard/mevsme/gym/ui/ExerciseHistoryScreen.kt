package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private val DATE = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)

/** Each time an exercise was done, in any workout, the last one first. */
@Composable
fun ExerciseHistoryScreen(gym: GymDao, id: Long, back: () -> Unit, openSession: (Long) -> Unit) {
    val exercise = rememberExercises(gym)[id] ?: return
    val times by remember { gym.observeTimes(id) }.collectAsState(null)
    val all = times ?: return

    Page(exercise.name, back) { padding ->
        if (all.isEmpty()) Empty(R.drawable.ic_history, "Not done yet", "Each time you do this exercise is kept here, whatever the workout.", Modifier.padding(padding))
        else LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("In all your workouts · done " + count(all.size, "time"), Modifier.padding(4.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
            items(all, key = { it.row.id }) { TimeCard(it, exercise.kind.load) { openSession(it.row.sessionId) } }
        }
    }
}

/** One time: the workout, the place in it and the day, since a first exercise and a last one do not compare. */
@Composable
private fun TimeCard(time: PastExercise, load: Load, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClickLabel = "Open the workout", onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${time.name} · ${time.label}", style = MaterialTheme.typography.titleMedium)
                    Text(time.day.format(DATE), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Icon(painterResource(R.drawable.ic_next), null, tint = colors.outline)
            }
            DoneSets(time.entry, load)
        }
    }
}
