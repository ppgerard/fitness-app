package io.github.ppgerard.mevsme.gym.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.Plan
import io.github.ppgerard.mevsme.gym.Routine
import io.github.ppgerard.mevsme.gym.RoutineWorkout
import io.github.ppgerard.mevsme.gym.toPlan
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.NameDialog
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** "Today", "3 days ago", then the date after a month. */
fun ago(day: LocalDate, today: LocalDate): String = when (val days = ChronoUnit.DAYS.between(day, today)) {
    0L -> tr("Today", "Aujourd'hui")
    1L -> tr("Yesterday", "Hier")
    in 2L..30L -> tr("$days days ago", "Il y a $days jours")
    else -> day.format(dates("d MMM yyyy"))
}


fun Plan.summary() = if (isEmpty()) tr("No exercise yet", "Pas encore d'exercice") else count(sumOf { it.size }, tr("exercise", "exercice")) + " · " + count(sumOf { block -> block.sumOf { it.sets } }, tr("set", "série"))

/** The active routine: the one chosen, else the first. */
fun active(routines: List<Routine>, chosen: Long?): Routine? = routines.find { it.id == chosen } ?: routines.firstOrNull()

/** The routine in use and its workouts. */
@Composable
fun WorkoutsScreen(
    db: AppDatabase, write: Write, frame: Frame, openSession: (Long) -> Unit,
    openRoutines: () -> Unit, editRoutine: (Long) -> Unit, openWorkout: (Long) -> Unit,
) {
    val gym = db.gym()
    val routines by remember { gym.observeRoutines() }.collectAsState(null)
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val workouts by remember { gym.observeWorkouts() }.collectAsState(null)
    val lastDone by remember { gym.observeLastDone() }.collectAsState(null)
    val plans = rememberPlans(gym)
    val exercises = rememberExercises(gym)
    val muscles = rememberMuscles(gym)
    val open by remember { gym.observeOpenSession() }.collectAsState(null)
    var naming by rememberSaveable { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) } // against a double tap
    val start: (Long?) -> Unit = { workout ->
        if (!starting) {
            starting = true
            write { openSession(gym.openSession()?.id ?: gym.startSession(workout, Instant.now(), ZoneId.systemDefault())); starting = false }
        }
    }

    Page(tr("Workout", "Séance"), frame = frame) { padding ->
        val all = routines ?: return@Page
        val routine = active(all, settings?.activeRoutineId)
        if (routine == null) {
            Empty(R.drawable.ic_workout, tr("No routine yet", "Pas encore de programme"), tr("A routine holds the workouts you repeat, such as Push, Pull and Legs.", "Un programme contient les séances que tu répètes, comme Push, Pull et Legs."), Modifier.padding(padding)) {
                Button({ naming = true }, Modifier.padding(top = 12.dp)) { Text(tr("Create a routine", "Créer un programme")) }
                if (open == null) TextButton({ start(null) }) { Text(tr("Start an empty workout", "Commencer une séance vide")) }
            }
            return@Page
        }
        val mine = workouts?.filter { it.routineId == routine.id } ?: return@Page
        val done = lastDone ?: return@Page
        if (plans == null || exercises == null || muscles == null) return@Page
        LazyColumn(
            Modifier.padding(padding), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { RoutineHeader(routine, switch = openRoutines, edit = { editRoutine(routine.id) }) }
            if (mine.isEmpty()) item {
                Empty(R.drawable.ic_workout, tr("No workout yet", "Pas encore de séance"), tr("Add the workouts of this routine.", "Ajoute les séances de ce programme.")) {
                    Button({ editRoutine(routine.id) }, Modifier.padding(top = 12.dp)) { Text(tr("Add workouts", "Ajouter des séances")) }
                }
            }
            items(mine, key = { it.id }) { workout ->
                WorkoutCard(workout, plans[workout.id].orEmpty(), exercises, muscles, done.find { it.workoutId == workout.id }?.day, { openWorkout(workout.id) }, { start(workout.id) }.takeIf { open == null })
            }
            if (open == null) item { OutlinedButton({ start(null) }, Modifier.fillMaxWidth()) { Text(tr("Start an empty workout", "Commencer une séance vide")) } }
            settings?.lastExportAt?.let { last ->
                item { TextButton(frame.openSettings, Modifier.fillMaxWidth()) { Text(tr("Last backup: ", "Dernière sauvegarde : ") + ago(last.atZone(ZoneId.systemDefault()).toLocalDate(), LocalToday.current).lowercase()) } }
            }
        }
    }
    if (naming) NewRoutineDialog(db, write, { naming = false }, editRoutine)
}

/** The first routine becomes the active one by itself; a later one does not replace it. */
@Composable
fun NewRoutineDialog(db: AppDatabase, write: Write, close: () -> Unit, open: (Long) -> Unit) =
    NameDialog(tr("New routine", "Nouveau programme"), tr("Upper / Lower", "Haut / Bas"), close) { name ->
        write { open(db.gym().addRoutine(name)) }
    }

/** Which routine the workouts below come from, how to take another one, and how to change this one. */
@Composable
private fun RoutineHeader(routine: Routine, switch: () -> Unit, edit: () -> Unit) = Column(Modifier.padding(horizontal = 4.dp)) {
    Text(tr("Active routine", "Programme actif"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(routine.name, style = MaterialTheme.typography.titleLarge)
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
        HeaderButton(R.drawable.ic_swap, tr("Switch routine", "Changer"), switch)
        HeaderButton(R.drawable.ic_edit, tr("Edit routine", "Modifier"), edit)
    }
}

@Composable
private fun RowScope.HeaderButton(@DrawableRes icon: Int, text: String, press: () -> Unit) = OutlinedButton(press, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 12.dp)) {
    Icon(painterResource(icon), null, Modifier.size(18.dp))
    OneLine(text, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun WorkoutCard(workout: RoutineWorkout, plan: Plan, exercises: Map<Long, Exercise>, muscles: Map<Long, List<ExerciseMuscle>>, lastDone: LocalDate?, open: () -> Unit, start: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val worked = plan.flatten().flatMap { muscles[it.exerciseId].orEmpty() }
    val primary = worked.filter { it.isPrimary }.map { it.muscle }.toSet()
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Text(workout.name, style = MaterialTheme.typography.titleLarge)
                Text(plan.summary(), style = MaterialTheme.typography.bodyMedium)
                if (plan.isNotEmpty()) Text(
                    plan.flatten().mapNotNull { exercises[it.exerciseId]?.name }.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(tr("Last done: ", "Dernière fois : ") + (lastDone?.let { ago(it, LocalToday.current).lowercase() } ?: tr("never", "jamais")), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                // One session at a time: the bar at the bottom leads back to the open one.
                if (start != null) Button(start, Modifier.padding(top = 4.dp)) { Text(tr("Start", "Commencer")) }
            }
            BodyMap(primary, worked.map { it.muscle }.toSet() - primary, Modifier.size(100.dp, 105.dp))
        }
    }
}

/** These three are null as long as they are not read: a screen waits for them, else its cards would grow under the finger. */
@Composable
fun rememberPlans(gym: GymDao): Map<Long, Plan>? {
    val rows by remember { gym.observePlans() }.collectAsState(null)
    return remember(rows) { rows?.groupBy { it.workoutId }?.mapValues { it.value.toPlan() } }
}

@Composable
fun rememberExercises(gym: GymDao): Map<Long, Exercise>? {
    val rows by remember { gym.observeExercises() }.collectAsState(null)
    return remember(rows) { rows?.associateBy { it.id } }
}

@Composable
fun rememberMuscles(gym: GymDao): Map<Long, List<ExerciseMuscle>>? {
    val rows by remember { gym.observeMuscles() }.collectAsState(null)
    return remember(rows) { rows?.groupBy { it.exerciseId } }
}
