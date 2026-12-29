package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.MAX_SETS
import io.github.ppgerard.mevsme.gym.Plan
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.joined
import io.github.ppgerard.mevsme.gym.label
import io.github.ppgerard.mevsme.gym.moved
import io.github.ppgerard.mevsme.gym.movedInSuperset
import io.github.ppgerard.mevsme.gym.removed
import io.github.ppgerard.mevsme.gym.separated
import io.github.ppgerard.mevsme.gym.setsChanged
import io.github.ppgerard.mevsme.ui.BigButton
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** One workout of a routine: its exercises in order, their sets and supersets. Each change is stored at once. */
@Composable
fun WorkoutScreen(gym: GymDao, id: Long, write: Write, back: () -> Unit, addExercises: () -> Unit, openExercise: (Long) -> Unit) {
    val workouts by remember { gym.observeWorkouts() }.collectAsState(null)
    val rows by remember { gym.observePlans() }.collectAsState(null)
    val exercises = rememberExercises(gym)
    val plan = rememberPlans(gym)[id].orEmpty()
    val workout = workouts?.find { it.id == id } ?: return
    val edit: ((Plan) -> Plan) -> Unit = { change -> write { gym.editPlan(id, change) } }
    var order by remember(plan) { mutableStateOf(plan.indices.toList()) } // follows the finger; stored when it is lifted
    var deleting by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    val drag = rememberReorderableLazyListState(list) { from, to ->
        val a = order.indexOf(from.key)
        val b = order.indexOf(to.key)
        if (a >= 0 && b >= 0) order = order.moved(a, b)
    }

    // Reads the order when the finger is lifted: a position taken in the list below is the one at the start of the drag.
    val drop: (Int) -> Unit = { block -> order.indexOf(block).let { to -> if (to != block) edit { it.moved(block, to) } } }

    Page("Edit workout", back, button = { BigButton("Exercises", "Add exercises", action = addExercises) }) { padding ->
        LazyColumn(Modifier.padding(padding), list, PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { NameField(workout.name) { name -> write { gym.update(workout.copy(name = name)) } } }
            if (rows != null && plan.isEmpty()) item { Empty(R.drawable.ic_exercises, "No exercise yet", "Add the exercises of this workout, in the order you do them.") }
            if (plan.isNotEmpty()) item { Text(plan.summary(), Modifier.padding(start = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(order, key = { _, block -> block }) { place, block ->
                ReorderableItem(drag, block) {
                    val handle: @Composable () -> Unit = {
                        IconButton({}, Modifier.draggableHandle(onDragStopped = { drop(block) })) {
                            Icon(painterResource(R.drawable.ic_drag), "Move ${label(place, 0, 1)}")
                        }
                    }
                    BlockCard(plan, block, place, exercises, handle, edit, openExercise)
                }
            }
            item { DeleteButton("Delete this workout") { deleting = true } }
        }
    }
    if (deleting) ConfirmDialog("Delete ${workout.name}?", "What you logged stays in your history.", "Delete", { deleting = false }) {
        write { gym.delete(workout) }
        back()
    }
}

private fun List<Int>.moved(from: Int, to: Int) = toMutableList().apply { add(to, removeAt(from)) }

/** An exercise alone, or a superset: a bracket on the left, and the labels A1, A2. */
@Composable
private fun BlockCard(
    plan: Plan, block: Int, place: Int, exercises: Map<Long, Exercise>, handle: @Composable () -> Unit,
    edit: ((Plan) -> Plan) -> Unit, openExercise: (Long) -> Unit,
) {
    val rows = plan.getOrNull(block) ?: return
    val next = plan.getOrNull(block + 1)?.first()?.let { exercises[it.exerciseId]?.name }
    val superset = rows.size > 1
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.height(IntrinsicSize.Min).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            handle()
            if (superset) Bracket()
            Column(Modifier.weight(1f).padding(start = if (superset) 10.dp else 0.dp), Arrangement.spacedBy(12.dp)) {
                if (superset) Text("Superset", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                rows.forEachIndexed { i, planned ->
                    ExerciseRow(label(place, i, rows.size), planned, exercises[planned.exerciseId]?.name.orEmpty(), change = { by -> edit { it.setsChanged(block, i, by) } }) { close ->
                        val item: @Composable (String, () -> Unit) -> Unit = { text, action -> DropdownMenuItem({ Text(text) }, { close(); action() }) }
                        if (next != null) item("Superset with $next") { edit { it.joined(block) } }
                        if (superset) item("Take out of the superset") { edit { it.separated(block, i) } }
                        if (superset && i > 0) item("Move up in the superset") { edit { it.movedInSuperset(block, i, i - 1) } }
                        if (superset && i < rows.lastIndex) item("Move down in the superset") { edit { it.movedInSuperset(block, i, i + 1) } }
                        item("Edit the exercise") { openExercise(planned.exerciseId) }
                        item("Remove") { edit { it.removed(block, i) } }
                    }
                }
            }
        }
    }
}

@Composable
fun Bracket() = Box(Modifier.fillMaxHeight().width(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape))

@Composable
private fun ExerciseRow(label: String, planned: Planned, name: String, change: (Int) -> Unit, menu: @Composable (close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row {
                Text(label, Modifier.widthIn(min = 28.dp), MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(name, style = MaterialTheme.typography.titleMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepButton(R.drawable.ic_minus, "Fewer sets for $label", planned.sets > 1) { change(-1) }
                Text(count(planned.sets, "set"), Modifier.width(64.dp), textAlign = TextAlign.Center)
                StepButton(R.drawable.ic_add, "More sets for $label", planned.sets < MAX_SETS) { change(+1) }
            }
        }
        Box {
            IconButton({ open = true }) { Icon(painterResource(R.drawable.ic_more), "Options for $label") }
            DropdownMenu(open, { open = false }) { menu { open = false } }
        }
    }
}

@Composable
private fun StepButton(icon: Int, description: String, enabled: Boolean, action: () -> Unit) =
    FilledTonalIconButton(action, enabled = enabled) { Icon(painterResource(icon), description, Modifier.size(18.dp)) }
