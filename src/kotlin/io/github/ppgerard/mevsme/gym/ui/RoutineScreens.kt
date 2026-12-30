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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.ui.BigButton
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.NameDialog
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** All the routines. A tap makes one the active routine, its arrow opens it. */
@Composable
fun RoutinesScreen(db: AppDatabase, write: Write, back: () -> Unit, open: (Long) -> Unit) {
    val gym = db.gym()
    val routines by remember { gym.observeRoutines() }.collectAsState(emptyList())
    val workouts by remember { gym.observeWorkouts() }.collectAsState(emptyList())
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val active = active(routines, settings?.activeRoutineId)
    var naming by rememberSaveable { mutableStateOf(false) }

    Page("Routines", back, button = { BigButton("New", "New routine") { naming = true } }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Tap a routine to make it the active one: its workouts are then on the page Workout. The arrow opens it.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(routines, key = { it.id }) { routine ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        Modifier.fillMaxWidth().selectable(routine == active, role = Role.RadioButton) { write { db.settings().edit { it.copy(activeRoutineId = routine.id) } } }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(routine == active, onClick = null, Modifier.padding(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(routine.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                count(workouts.count { it.routineId == routine.id }, "workout") + if (routine == active) " · Active" else "",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton({ open(routine.id) }) { Icon(painterResource(R.drawable.ic_next), "Open ${routine.name}") }
                    }
                }
            }
        }
    }
    if (naming) NewRoutineDialog(db, write, { naming = false }, open)
}

/** One routine: its name, and its workouts in order. It opens locked, unless you asked to [edit] it. */
@Composable
fun RoutineScreen(gym: GymDao, id: Long, write: Write, back: () -> Unit, openWorkout: (Long) -> Unit, edit: Boolean = false) {
    val routines by remember { gym.observeRoutines() }.collectAsState(null)
    val workouts by remember { gym.observeWorkouts() }.collectAsState(null)
    val read = rememberPlans(gym)
    val routine = routines?.find { it.id == id } ?: return
    val all = workouts ?: return
    val plans = read ?: return
    val muscles = rememberMuscles(gym) ?: return
    val mine = all.filter { it.routineId == id }
    var editing by rememberEditing(edit || mine.isEmpty())
    var order by remember(mine) { mutableStateOf(mine) } // follows the finger; stored when it is lifted
    var name by rememberSaveable { mutableStateOf(routine.name) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    val drag = rememberReorderableLazyListState(list) { from, to ->
        val a = order.indexOfFirst { it.id == from.key }
        val b = order.indexOfFirst { it.id == to.key }
        if (a >= 0 && b >= 0) order = order.toMutableList().apply { add(b, removeAt(a)) }
    }

    // Reads the order when the finger is lifted, not when the drag began.
    val drop: (Long) -> Unit = { workout ->
        val from = mine.indexOfFirst { it.id == workout }
        val to = order.indexOfFirst { it.id == workout }
        if (from != to) write { gym.moveWorkout(id, from, to) }
    }

    Page(
        if (editing) "Edit routine" else routine.name, back, actions = { EditButton(editing) { editing = it } },
        button = { if (editing) BigButton("Workout", "New workout") { naming = true } },
    ) { padding ->
        LazyColumn(Modifier.padding(padding), list, PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (editing) item { NameField(name) { name = it; if (it.isNotBlank()) write { gym.update(routine.copy(name = it.trim())) } } }
            if (mine.isEmpty()) item { Empty(R.drawable.ic_workout, "No workout yet", "Add one for each day of this routine, such as Upper or Legs.") }
            items(order, key = { it.id }) { workout ->
                ReorderableItem(drag, workout.id) {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { openWorkout(workout.id) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (editing) IconButton({}, Modifier.draggableHandle(onDragStopped = { drop(workout.id) })) {
                                Icon(painterResource(R.drawable.ic_drag), "Move ${workout.name}")
                            }
                            Column(Modifier.weight(1f).padding(if (editing) 0.dp else 8.dp, 8.dp)) {
                                Text(workout.name, style = MaterialTheme.typography.titleMedium)
                                Text(plans[workout.id].orEmpty().summary(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(painterResource(R.drawable.ic_next), null, Modifier.padding(end = 8.dp), MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
            val sets = mine.flatMap { plans[it.id].orEmpty().flatten() }
            if (sets.isNotEmpty()) item { BalanceBlock(sets, muscles) }
            if (sets.isNotEmpty()) item { MuscleBlock(sets, muscles, "Sets per muscle", "With each workout done once.") }
            if (editing) item { DeleteButton("Delete this routine") { deleting = true } }
        }
    }
    if (naming) NameDialog("New workout", "Upper", { naming = false }) { name -> write { openWorkout(gym.addWorkout(id, name)) } }
    if (deleting) ConfirmDialog("Delete ${routine.name}?", "Its workouts are deleted too. What you logged stays in your history.", "Delete", { deleting = false }) {
        write { gym.delete(routine) }
        back()
    }
}

/** A name must not be empty: whoever stores it checks. */
@Composable
fun NameField(name: String, change: (String) -> Unit) = OutlinedTextField(
    name, change, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true,
    isError = name.isBlank(), supportingText = if (name.isBlank()) ({ Text("Give it a name") }) else null,
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
)

@Composable
fun DeleteButton(text: String, delete: () -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.Center) {
    TextButton(delete) { Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}
