package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.gym.Count
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.MAX_REPS_TO_ESTIMATE
import io.github.ppgerard.mevsme.gym.PastExercise
import io.github.ppgerard.mevsme.gym.bests
import io.github.ppgerard.mevsme.gym.convert
import io.github.ppgerard.mevsme.gym.load
import io.github.ppgerard.mevsme.gym.oneRepMax
import io.github.ppgerard.mevsme.gym.roughWeight
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayChart
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Sides
import kotlinx.coroutines.flow.map

private val DAY get() = dates("d MMM yyyy")
private val DATE get() = dates("EEE d MMM yyyy")

/** Each time an exercise was done, in any workout, the last one first, and what is best in them. */
@Composable
fun ExerciseHistoryScreen(db: AppDatabase, id: Long, back: () -> Unit, openSession: (Long) -> Unit) {
    val gym = db.gym()
    val exercise = rememberExercises(gym)?.get(id) ?: return
    val times by remember { gym.observeTimes(id) }.collectAsState(null)
    val app by remember { db.settings().observe().map { (it ?: Settings()).unit } }.collectAsState(null)
    val all = times ?: return
    val unit = exercise.shownIn(app ?: return)

    Page(exercise.name, back) { padding ->
        if (all.isEmpty()) Empty(R.drawable.ic_history, tr("Not done yet", "Pas encore fait"), tr("Each time you do this exercise is kept here, whatever the workout.", "Chaque fois que tu fais cet exercice, c'est gardé ici, quelle que soit la séance."), Modifier.padding(padding))
        else Sides(listOf(tr("Workouts", "Séances"), "Records"), Modifier.padding(padding)) { page -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (page == 0) {
                item { Text(tr("In all your workouts · done ", "Dans toutes tes séances · fait ") + count(all.size, tr("time", "fois")), Modifier.padding(4.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
                items(all, key = { it.row.id }) { TimeCard(it, unit, exercise.kind.load) { openSession(it.row.sessionId) } }
            } else {
                if (exercise.kind == ExerciseKind.WEIGHT) item { OneRepMaxBlock(all, unit) }
                item { BestsBlock(all, unit, exercise.kind) }
            }
        } }
    }
}

/** The estimate of each day, from the best set of that day. */
@Composable
private fun OneRepMaxBlock(times: List<PastExercise>, unit: WeightUnit) {
    val curve = remember(times, unit) {
        times.groupBy { it.day }.mapNotNull { (day, same) ->
            same.flatMap { it.sets }.mapNotNull { set -> set.oneRepMax()?.let { convert(it, set.unit!!, unit) } }.maxOrNull()?.let { day to it }
        }.sortedBy { it.first }
    }
    Block(tr("Estimated 1RM", "1RM estimé"), tr("The weight you could lift once: an estimate, from your sets of $MAX_REPS_TO_ESTIMATE reps at most, RIR included.", "Le poids que tu pourrais soulever une fois : une estimation, d'après tes séries de $MAX_REPS_TO_ESTIMATE reps au plus, RIR compris.")) {
        if (curve.isEmpty()) Text(tr("No such set yet.", "Pas encore de série de ce genre."), Modifier.padding(top = 12.dp))
        else DayChart(curve, { roughWeight(it, unit) }, Modifier.padding(top = 12.dp)) { listOf(tr("Best", "Meilleur") to it.max()) }
    }
}

/** For each number of reps, or each time, the most weight, without what a longer set also shows. */
@Composable
private fun BestsBlock(times: List<PastExercise>, unit: WeightUnit, kind: ExerciseKind) {
    val days = times.associate { it.row.id to it.day }
    val time = kind.count == Count.TIME
    Block(
        if (time) tr("Heaviest weight for each time", "Poids maximal pour chaque durée") else tr("Heaviest weight for each number of reps", "Poids maximal pour chaque nombre de reps"),
        "50 ${unit.name.lowercase()}".let { if (time) tr("Your best sets only: $it for 30 s is not listed once you held $it for 40 s.", "Tes meilleures séries seulement : $it pendant 30 s n'y est plus dès que tu as tenu $it pendant 40 s.") else tr("Your best sets only: $it × 8 is not listed once you did $it × 9.", "Tes meilleures séries seulement : $it × 8 n'y est plus dès que tu as fait $it × 9.") },
    ) {
        bests(times.asReversed().flatMap { it.sets }).forEach { set ->
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
                Text(if (time) "${set.seconds} s" else count(set.reps!!, "rep"), Modifier.weight(0.8f))
                Text(set.load(unit, kind.load), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(days.getValue(set.sessionExerciseId).format(DAY), Modifier.weight(1.1f), MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
            }
        }
    }
}

/** One time: the workout, the place in it and the day, since a first exercise and a last one do not compare. */
@Composable
private fun TimeCard(time: PastExercise, unit: WeightUnit, load: Load, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClickLabel = tr("Open the workout", "Ouvrir la séance"), onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${sessionName(time.name)} · ${time.label}", style = MaterialTheme.typography.titleMedium)
                    Text(time.day.format(DATE), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Icon(painterResource(R.drawable.ic_next), null, tint = colors.outline)
            }
            DoneSets(time.entry, unit, load)
        }
    }
}
