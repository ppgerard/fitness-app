package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.Count
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.ui.BigButton
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Page

val Load.label get() = if (this == Load.WEIGHT) "Weight" else "Bodyweight"
val Count.label get() = if (this == Count.REPS) "Reps" else "Time"

/** What is not the usual weight and reps, one under the other. Null when there is nothing to say. */
private val ExerciseKind.special
    get() = listOfNotNull(load.label.takeIf { load != Load.WEIGHT }, count.label.takeIf { count != Count.REPS }).joinToString("\n").ifEmpty { null }

@Composable
fun ExercisesScreen(gym: GymDao, bar: @Composable () -> Unit, open: (Long) -> Unit) {
    Page("Exercises", bar = bar, button = { BigButton("New", "New exercise") { open(0) } }) { padding ->
        ExerciseList(gym, Modifier.padding(padding), tap = open)
    }
}

/** Chooses exercises for a workout. They are added in the order they are tapped. */
@Composable
fun PickScreen(gym: GymDao, back: () -> Unit, newExercise: () -> Unit, add: (List<Long>) -> Unit) {
    var picked by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    Page(
        "Add exercises", back, actions = { TextButton(newExercise) { Text("New exercise") } },
        button = { if (picked.isNotEmpty()) BigButton("Add " + count(picked.size, "exercise")) { add(picked) } },
    ) { padding ->
        ExerciseList(gym, Modifier.padding(padding), picked) { picked = if (it in picked) picked - it else picked + it }
    }
}

/** Chooses the exercise that takes the place of another one in a session. Those for the same muscles come first. */
@Composable
fun ReplaceScreen(gym: GymDao, sessionExerciseId: Long, back: () -> Unit, newExercise: () -> Unit, replace: (Long) -> Unit) {
    val old by produceState<Long?>(null) { value = gym.entry(sessionExerciseId)?.row?.exerciseId }
    Page("Replace", back, actions = { TextButton(newExercise) { Text("New exercise") } }) { padding ->
        old?.let { ExerciseList(gym, Modifier.padding(padding), like = it, tap = replace) }
    }
}

/** The exercises, with a search and a filter. A picked one shows its rank. With [like], those for its muscles come first, without it. */
@Composable
private fun ExerciseList(gym: GymDao, modifier: Modifier, picked: List<Long> = emptyList(), like: Long? = null, tap: (Long) -> Unit) {
    val exercises by remember { gym.observeExercises() }.collectAsState(null)
    val muscles by remember { gym.observeMuscles() }.collectAsState(null)
    // A list keeps its place when something comes above: it is drawn once its order is known.
    val musclesOf = remember(muscles) { muscles?.groupBy { it.exerciseId } } ?: return
    var search by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    // Every word must be in the name or the muscles: "cable triceps" finds the overhead cable triceps extension.
    val shown = remember(exercises, musclesOf, search, group) {
        val words = search.lowercase().split(" ")
        exercises?.filter { exercise ->
            val worked = musclesOf[exercise.id].orEmpty()
            val text = "${exercise.name} ${muscleSummary(worked)}".lowercase()
            words.all { it in text } && (group == null || worked.any { it.isPrimary && it.muscle in group!!.muscles })
        }
    }
    Column(modifier) {
        SearchField(search) { search = it }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(null) + MuscleGroup.entries) {
                FilterChip(it == group, { group = it }, { Text(it?.label ?: "All") }, leadingIcon = if (it == group) ({ Text("✓") }) else null)
            }
        }
        if (shown?.isEmpty() == true) {
            Empty(R.drawable.ic_search, "Nothing found", "Change the search, or add the exercise.")
        } else LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp), // the last one clears the button
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val main = { id: Long -> musclesOf[id].orEmpty().filter { it.isPrimary }.map { it.muscle }.toSet() }
            val wanted = like?.let(main).orEmpty()
            val (same, others) = shown.orEmpty().filter { it.id != like }.partition { exercise -> main(exercise.id).any { it in wanted } }
            val cards = { list: List<Exercise> -> items(list, key = { it.id }) { ExerciseCard(it, musclesOf[it.id].orEmpty(), picked.indexOf(it.id) + 1) { tap(it.id) } } }
            if (same.isNotEmpty()) {
                item { GroupTitle("Same muscles as " + exercises.orEmpty().find { it.id == like }?.name) }
                cards(same.sortedByDescending { exercise -> main(exercise.id).count { it in wanted } })
                if (others.isNotEmpty()) item { GroupTitle("Others") }
            }
            cards(others)
        }
    }
}

@Composable
private fun GroupTitle(text: String) = Text(text, Modifier.padding(4.dp, 8.dp, 4.dp, 0.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)

@Composable
private fun SearchField(search: String, change: (String) -> Unit) = TextField(
    search, change, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    placeholder = { Text("Search a name or a muscle") }, singleLine = true, shape = CircleShape,
    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
    trailingIcon = { if (search.isNotEmpty()) IconButton({ change("") }) { Icon(painterResource(R.drawable.ic_clear), "Clear") } },
    colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
)

@Composable
private fun ExerciseCard(exercise: Exercise, muscles: List<ExerciseMuscle>, rank: Int, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (primary, secondary) = remember(muscles) {
        muscles.partition { it.isPrimary }.let { (a, b) -> a.map { it.muscle }.sorted() to b.map { it.muscle } }
    }
    Surface(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow,
        border = if (rank > 0) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Row(Modifier.padding(10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            MuscleIcon(primary, secondary, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface))
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                Text(muscleSummary(muscles), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            if (rank > 0) Box(Modifier.size(28.dp).background(colors.primary, CircleShape), Alignment.Center) {
                Text("$rank", color = colors.onPrimary, style = MaterialTheme.typography.labelLarge)
            } else exercise.kind.special?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.End) }
        }
    }
}
