package io.github.ppgerard.mevsme.gym.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.ui.PainLine
import io.github.ppgerard.mevsme.body.ui.PainQuestions
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.Count
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.Field
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.PinnedComment
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.SessionEntry
import io.github.ppgerard.mevsme.gym.SetComment
import io.github.ppgerard.mevsme.gym.SetInput
import io.github.ppgerard.mevsme.gym.SetRef
import io.github.ppgerard.mevsme.gym.end
import io.github.ppgerard.mevsme.gym.entry
import io.github.ppgerard.mevsme.gym.input
import io.github.ppgerard.mevsme.gym.label
import io.github.ppgerard.mevsme.gym.rest.RestBar
import io.github.ppgerard.mevsme.gym.short
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import java.time.Instant
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The time since the start, in minutes. */
@Composable
private fun minutes(since: Instant): String {
    val now by produceState(Instant.now()) { while (true) { delay(10_000); value = Instant.now() } }
    return duration(since, now)
}

/** Leads back to the open session from the main sections. */
@Composable
fun ResumeBar(session: Session, resume: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(colors.primaryContainer).clickable(onClick = resume).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(sessionName(session.name), color = colors.onPrimaryContainer, style = MaterialTheme.typography.titleMedium)
            Text(tr("In progress · ${minutes(session.startedAt)}", "En cours · ${minutes(session.startedAt)}"), color = colors.onPrimaryContainer, style = MaterialTheme.typography.bodySmall)
        }
        Button(resume) { Text(tr("Resume", "Reprendre")) }
    }
}

/**
 * A workout being done. Each set is stored when it is checked, so closing the app loses nothing.
 * A finished one opens locked, and "Edit" gives the same lines to correct it.
 */
@Composable
fun SessionScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, addExercises: () -> Unit, openHistory: (Long) -> Unit, editExercise: (Long) -> Unit, replace: (Long) -> Unit, notePain: (entry: Long, set: Int) -> Unit, openPain: (Long) -> Unit) {
    val gym = db.gym()
    val session by remember { gym.observeSession(id) }.collectAsState(null)
    val entries by remember { gym.observeEntries(id) }.collectAsState(null)
    val pinned by remember { gym.observePinned() }.collectAsState(emptyList())
    val known by remember { db.settings().observe().map { it ?: Settings() } }.collectAsState(null)
    val read = rememberExercises(gym)
    val questions by remember { db.body().observeQuestions(id) }.collectAsState(emptyList())
    val pains by remember { db.body().observePains() }.collectAsState(emptyList())
    var finishing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<SessionEntry?>(null) }
    var grouping by rememberSaveable { mutableStateOf<List<Long>?>(null) } // the superset in the window, or the exercise to start it from
    val message = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val touched = remember { mutableMapOf<Long, Int>() } // the set removed or put back last, by exercise
    val focus = LocalFocusManager.current
    val current = session ?: return
    val past = current.endedAt != null
    var editing by rememberEditing(!past)
    // A corrected set is stored when its line is left: leaving the screen leaves the line first.
    val leave = { focus.clearFocus(); back() }
    BackHandler(onBack = leave)
    val all = entries ?: return
    val exercises = read ?: return
    val settings = known ?: return
    val logged = all.sumOf { it.sets.size }
    val records by produceState(emptyMap<Long, List<LoggedSet>>(), all, past) { value = if (past) gym.records(id) else emptyMap() }
    val log: (LoggedSet, Exercise) -> Unit = { set, exercise -> write {
        gym.logSet(set)
        if (!past && gym.records(id)[exercise.id].orEmpty().any { it.sessionExerciseId == set.sessionExerciseId && it.number == set.number }) scope.launch {
            message.currentSnackbarData?.dismiss()
            message.showSnackbar(tr("★ New record: ${set.short(exercise.shownIn(settings.unit), exercise.kind.load)}", "★ Nouveau record : ${set.short(exercise.shownIn(settings.unit), exercise.kind.load)}"))
        }
    } }
    val removeSet: (SessionEntry, String, Int) -> Unit = { entry, label, number -> write {
        gym.removeSet(entry.row.id, number)?.let { removed ->
            touched[entry.row.id] = number
            scope.launch {
                message.currentSnackbarData?.dismiss()
                if (message.showSnackbar(tr("$label: set $number removed", "$label : série $number retirée"), tr("Undo", "Annuler"), duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) write {
                    touched[entry.row.id] = number
                    gym.putBack(removed)
                }
            }
        }
    } }

    val blocks = all.groupBy { it.row.block }.toSortedMap().values.toList()
    Page(
        sessionName(current.name), leave, message = { SnackbarHost(message) }, bar = { if (!past) RestBar(settings, db.settings(), write) },
        actions = {
            if (past) EditButton(editing) { focus.clearFocus(); editing = it }
            else Button({ focus.clearFocus(); finishing = true }, Modifier.padding(end = 12.dp)) { Text(tr("Finish", "Terminer")) }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).consumeWindowInsets(padding).imePadding(), contentPadding = PaddingValues(12.dp, 0.dp, 12.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val text = if (past) current.summary(logged) else minutes(current.startedAt) + if (all.isEmpty()) "" else tr(" · $logged of ${count(all.sumOf { it.count }, "set")}", " · $logged sur ${count(all.sumOf { it.count }, "série")}")
                Text(text, Modifier.padding(start = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(pains.filter { it.sessionId == id }, key = { "pain ${it.id}" }) { pain -> PainLine(pain) { openPain(pain.id) } }
            if (records.isNotEmpty() && !editing) item { RecordsCard(records, exercises, settings.unit) }
            if (questions.isNotEmpty() && !editing) item { PainQuestions(tr("workout", "séance"), questions, db.body(), write) }
            if (all.isEmpty()) item { Empty(R.drawable.ic_exercises, tr("No exercise yet", "Pas encore d'exercice"), tr("Add the exercises as you do them.", "Ajoute les exercices au fur et à mesure.")) }
            items(blocks, key = { it.first().row.id }) { block ->
                Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.animateContentSize().padding(12.dp).bracket(block.size > 1)) {
                        val group = { focus.clearFocus(); grouping = block.map { it.row.id } }
                        if (block.size > 1 && editing) SupersetTitle(group)
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { block.forEachIndexed { place, entry -> key(entry.row.id, entry.row.exerciseId) {
                            val row = entry.row
                            val exercise = exercises[row.exerciseId] ?: return@forEachIndexed
                            val label = label(blocks.indexOf(block), place, block.size)
                            if (!editing) { DoneExercise(label, exercise, entry, settings.unit) { openHistory(row.exerciseId) }; return@forEachIndexed }
                            val last by produceState(emptyList<LoggedSet>(), row.id) { value = gym.lastSets(row.id) }
                            val lastComments by produceState(emptyList<SetComment>(), row.id) { value = gym.lastComments(row.id) }
                            val notes = Notes(
                                entry.comments.associate { it.number to it.text }, lastComments.associate { it.number to it.text },
                                pinned.filter { it.exerciseId == row.exerciseId }.associate { it.setNumber to it.text },
                                { number, text -> write { gym.save(SetComment(row.id, number, text)) } }, { number, text -> write { gym.save(PinnedComment(row.exerciseId, number, text)) } },
                            )
                            ExerciseLog(
                                label, exercise, entry, exercise.shownIn(settings.unit), last, notes, touched[row.id], current.endedAt,
                                log = { log(it, exercise) }, unlog = { write { gym.deleteSet(row.id, it) } },
                                addSet = { touched.remove(row.id); write { gym.addSet(row.id) } }, removeSet = { removeSet(entry, label, it) },
                                history = { openHistory(row.exerciseId) }, edit = { editExercise(row.exerciseId) }, replace = { replace(row.id) }, remove = { removing = entry }, pain = { notePain(row.id, it) },
                                superset = if (block.size > 1) tr("Edit superset", "Modifier le superset") else tr("Make a superset", "Faire un superset"), group = group.takeIf { all.size > 1 },
                            )
                        } } }
                    }
                }
            }
            if (editing) item { OutlinedButton(addExercises, Modifier.fillMaxWidth()) { Text(tr("Add exercises to this session", "Ajouter des exercices à cette séance")) } }
            item { OutlinedButton({ notePain(0, 0) }, Modifier.fillMaxWidth()) { Text(tr("Note a pain", "Noter une douleur")) } }
            if (past && editing) item { DeleteButton(tr("Delete this workout", "Supprimer cette séance")) { deleting = true } }
        }
    }

    if (deleting) ConfirmDialog(tr("Delete ${sessionName(current.name)} of ${current.day.short()}?", "Supprimer ${sessionName(current.name)} du ${current.day.short()} ?"), tr("${count(logged, "logged set")} will be deleted for good. The routine does not change.", "${count(logged, "série notée")} : suppression définitive. Le programme ne change pas."), tr("Delete", "Supprimer"), { deleting = false }) {
        write { gym.delete(current) }
        back()
    }
    grouping?.let { now ->
        val entries = blocks.flatMapIndexed { b, block -> block.mapIndexed { p, it -> Candidate(it.row.id, label(b, p, block.size), exercises[it.row.exerciseId]?.name.orEmpty()) } }
        SupersetDialog(entries, now, tr("The routine does not change.", "Le programme ne change pas."), { grouping = null }) { chosen -> write { gym.groupInSession(id, now.first(), chosen) } }
    }
    removing?.let { entry ->
        val text = (if (entry.sets.isNotEmpty()) tr("${count(entry.sets.size, "logged set")} will be deleted. ", "${count(entry.sets.size, "série notée")} à supprimer. ") else "") + tr("The routine does not change.", "Le programme ne change pas.")
        ConfirmDialog(tr("Remove ${exercises[entry.row.exerciseId]?.name}?", "Retirer ${exercises[entry.row.exerciseId]?.name} ?"), text, tr("Remove", "Retirer"), { removing = null }) { write { gym.delete(entry.row) } }
    }
    if (finishing) {
        val left = all.sumOf { it.count - it.sets.size }
        when {
            logged == 0 && all.all { it.comments.isEmpty() } -> ConfirmDialog(tr("Nothing was logged", "Rien n'a été noté"), tr("This session will not be kept.", "Cette séance ne sera pas gardée."), tr("Discard", "Ne pas garder"), { finishing = false }) { write { gym.delete(current) }; back() }
            else -> {
                val now = remember { Instant.now() }
                val end = current.end(all.flatMap { it.sets }, now)
                val text = listOfNotNull(
                    if (left == 0) tr("All the sets are logged.", "Toutes les séries sont notées.") else tr("${count(left, "set")} not logged: they will not count.", "${count(left, "série")} sans rien de noté : elles ne compteront pas."),
                    if (end < now) tr("It ends at your last set, after ${duration(current.startedAt, end)}.", "Elle se termine à ta dernière série, après ${duration(current.startedAt, end)}.") else null,
                )
                // The screen stays: it now shows what was done, locked, with the records beaten.
                ConfirmDialog(tr("Finish ${sessionName(current.name)}?", "Terminer ${sessionName(current.name)} ?"), text.joinToString(" "), tr("Finish", "Terminer"), { finishing = false }) { editing = false; write { gym.finish(id, end) } }
            }
        }
    }
}

/**
 * An identity for each line of sets. It follows the line when another one is removed or put back at the number [at], and
 * so does what is typed in it: the numbers change, the identities do not.
 */
fun List<Int>.resized(count: Int, at: Int?): List<Int> = toMutableList().apply {
    while (size > count) removeAt(if (at != null && at in 1..size) at - 1 else lastIndex)
    while (size < count) add(if (at != null && at in 1..size) at - 1 else size, (maxOrNull() ?: 0) + 1)
}

/** One exercise of a finished session, to read: the sets that were done and what was said about them. */
@Composable
private fun DoneExercise(label: String, exercise: Exercise, entry: SessionEntry, unit: WeightUnit, history: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Title(label, exercise.name, Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClickLabel = tr("History", "Historique"), onClick = history))
    DoneSets(entry, exercise.shownIn(unit), exercise.kind.load)
}

/** The records beaten in a session, to be proud of. */
@Composable
private fun RecordsCard(records: Map<Long, List<LoggedSet>>, exercises: Map<Long, Exercise>, unit: WeightUnit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, colors.primaryContainer, colors.onPrimaryContainer) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Text(tr("★ New ", "★ Nouveau ") + if (records.values.sumOf { it.size } == 1) "record" else "records", style = MaterialTheme.typography.titleMedium)
            records.forEach { (id, sets) -> exercises[id]?.let { exercise ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(exercise.name, Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) { sets.forEach { Text(it.short(exercise.shownIn(unit), exercise.kind.load), fontWeight = FontWeight.Bold) } }
                }
            } }
        }
    }
}

/** The sets that were done and their comments, to read. */
@Composable
fun DoneSets(entry: SessionEntry, unit: WeightUnit, load: Load) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (entry.sets.isEmpty()) Text(tr("Not done", "Pas fait"), color = muted)
    val comments = entry.comments.associate { it.number to it.text }
    for (number in 1..entry.count) {
        val set = entry.sets.find { it.number == number }
        if (set != null) Row(Modifier.padding(start = 28.dp), Arrangement.spacedBy(12.dp)) {
            Text("$number", Modifier.width(16.dp), muted)
            Text(set.short(unit, load), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            set.rir?.let { Text("RIR $it", color = muted) }
        }
        comments[number]?.let { NoteLine(if (set == null) tr("Set $number", "Série $number") else tr("Comment", "Commentaire"), it, null) }
    }
}

/** One exercise of the session: a line per set. */
@Composable
private fun ExerciseLog(
    label: String, exercise: Exercise, entry: SessionEntry, unit: WeightUnit, last: List<LoggedSet>, notes: Notes, touched: Int?, endedAt: Instant?,
    log: (LoggedSet) -> Unit, unlog: (Int) -> Unit, addSet: () -> Unit, removeSet: (Int) -> Unit,
    history: () -> Unit, edit: () -> Unit, replace: () -> Unit, remove: () -> Unit, pain: (Int) -> Unit, superset: String, group: (() -> Unit)?,
) {
    val body = exercise.kind.load == Load.BODYWEIGHT
    var menu by remember { mutableStateOf(false) }
    var chosenHelp by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var commented by rememberSaveable { mutableStateOf<Int?>(null) } // the set whose comments are being written
    val assisted = body && chosenHelp ?: ((entry.sets.lastOrNull() ?: last.firstOrNull())?.weight ?: 0.0).let { it < 0 }
    val count = entry.count
    var lines by rememberSaveable { mutableStateOf(emptyList<Int>().resized(count, null)) }
    if (lines.size != count) lines = lines.resized(count, touched)
    // Without a set, an exercise has nothing to do here: removing the only one asks to remove the exercise.
    val focus = LocalFocusManager.current
    val takeOut: (Int) -> Unit = { number -> focus.clearFocus(); if (count > 1) { commented = null; removeSet(number) } else remove() }
    // Once all its sets are checked, an exercise folds: what is left to do stays in sight. Opened again, it stays open until a set is missing.
    val done = endedAt == null && entry.sets.size == count
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(done) { if (!done) opened = false }
    if (done && !opened && commented == null) return Folded(label, exercise, entry, unit) { opened = true }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(onClickLabel = tr("History", "Historique"), onClick = history).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.padding(end = 8.dp), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(exercise.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium)
                Icon(painterResource(R.drawable.ic_history), null, Modifier.padding(start = 8.dp).size(18.dp), MaterialTheme.colorScheme.outline)
            }
            Box {
                IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_more), tr("Options for $label", "Options de $label")) }
                DropdownMenu(menu, { menu = false }) {
                    val item: @Composable (String, () -> Unit) -> Unit = { text, action -> DropdownMenuItem({ Text(text) }, { menu = false; action() }) }
                    if (body) item(if (assisted) tr("The weight is added", "Le poids est ajouté") else tr("The weight is a help", "Le poids est une aide")) { chosenHelp = !assisted }
                    if (group != null) item(superset, group)
                    item(tr("Note a pain", "Noter une douleur")) { pain(0) }
                    item(tr("Replace", "Remplacer"), replace)
                    item(tr("Edit the exercise", "Modifier l'exercice"), edit)
                    item(tr("Remove from this session", "Retirer de cette séance"), remove)
                }
            }
        }
        notes.pinned[0]?.let { NoteLine(tr("Pinned", "Épinglé"), it, edit) } // written on the exercise itself
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val name = unit.name.lowercase()
            Head(tr("Set", "Série"), Modifier.width(30.dp))
            Head(tr("Last time", "Dernière fois"), Modifier.weight(1.4f))
            Head(if (!body) name else if (assisted) "− $name" else "+ $name", Modifier.weight(1.1f))
            Head(if (exercise.kind.count == Count.TIME) tr("Seconds", "Secondes") else "Reps", Modifier.weight(0.95f))
            Head("RIR", Modifier.weight(0.7f))
            Head("", Modifier.width(48.dp))
        }
        lines.forEachIndexed { i, line -> key(line) {
            val number = i + 1
            Removable(tr("$label set $number", "$label série $number"), { takeOut(number); count > 1 }) {
                SetRow(label, SetRef(entry.row.id, number), exercise.kind, unit, entry.sets.find { it.number == number }, last.find { it.number == number }, assisted, endedAt, number in notes.today || number in notes.pinned, log, { unlog(number) }) {
                    commented = if (commented == number) null else number
                }
            }
            val edit = { commented = number }
            if (commented == number) {
                notes.last[number]?.let { NoteLine(tr("Last time", "Dernière fois"), it, null) }
                NoteField(tr("Comment, shown next time", "Commentaire, affiché la prochaine fois"), notes.today[number], { notes.comment(number, it) }, focus = true) { commented = null }
                NoteField(tr("Pinned to set $number, every time", "Épinglé à la série $number, à chaque fois"), notes.pinned[number], { notes.pin(number, it) }, focus = false) { commented = null }
                TextButton({ pain(number) }) { Text(tr("Note a pain with this set", "Noter une douleur avec cette série")) }
            } else {
                notes.pinned[number]?.let { NoteLine(tr("Pinned", "Épinglé"), it, edit) }
                notes.last[number]?.let { NoteLine(tr("Last time", "Dernière fois"), it, edit) }
                notes.today[number]?.let { NoteLine(if (endedAt == null) tr("Today", "Aujourd'hui") else tr("Comment", "Commentaire"), it, edit) }
            }
        } }
        // Last time had more sets than today: what was said about them is not lost.
        notes.last.filterKeys { it > count }.forEach { (number, text) -> NoteLine(tr("Last time, set $number", "Dernière fois, série $number"), text, null) }
        Row(Modifier.align(Alignment.CenterHorizontally)) {
            TextButton(addSet) { Text(tr("+ Add a set", "+ Ajouter une série")) }
            if (done) TextButton({ focus.clearFocus(); commented = null; opened = false }) { Text(tr("Fold", "Replier")) }
        }
    }
}

/** An exercise whose sets are all done, on two lines. Tap to open it again. */
@Composable
private fun Folded(label: String, exercise: Exercise, entry: SessionEntry, unit: WeightUnit, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClickLabel = tr("Show the sets", "Montrer les séries"), onClick = open).padding(vertical = 4.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Title(label, exercise.name)
            Text(entry.sets.joinToString(", ") { it.short(unit, exercise.kind.load, named = false) }, Modifier.padding(start = 28.dp), colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(painterResource(R.drawable.ic_check), tr("All the sets of $label are done", "Toutes les séries de $label sont faites"), tint = colors.primary)
    }
}

/** How far a line must be slid to be removed, as a part of its width. A quick short move is not enough. */
private const val SLIDE = 0.4f

/**
 * A line that is removed by sliding it to the left or to the right. When [remove] says no, it comes back.
 * It sees the finger before what it holds: a number field would keep the slide for itself.
 */
@Composable
private fun Removable(name: String, remove: () -> Boolean, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val removeNow by rememberUpdatedState(remove)
    val shift = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    val side by remember { derivedStateOf { sign(shift.value) } }
    val far by remember { derivedStateOf { abs(shift.value) > SLIDE * width } }
    Box(
        Modifier.clip(MaterialTheme.shapes.small).onSizeChanged { width = it.width }
            .semantics { customActions = listOf(CustomAccessibilityAction(tr("Remove $name", "Retirer $name")) { removeNow() }) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val finger = awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial).id
                    var moved = Offset.Zero
                    var slid = 0f
                    var sliding = false
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.find { it.id == finger }?.takeIf { it.pressed } ?: break
                        val move = change.positionChange()
                        moved += move
                        if (!sliding && abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) >= abs(moved.x)) break // the list scrolls
                        if (sliding) slid += move.x else sliding = abs(moved.x) > viewConfiguration.touchSlop
                        if (sliding) {
                            change.consume()
                            val to = slid
                            scope.launch { shift.snapTo(to) }
                        }
                    }
                    if (sliding) scope.launch {
                        val removed = abs(slid) > SLIDE * width && run { shift.animateTo(sign(slid) * width); removeNow() }
                        if (!removed) shift.animateTo(0f)
                    }
                }
            },
    ) {
        if (side != 0f) Row(
            Modifier.matchParentSize().background(if (far) colors.inverseSurface else colors.surfaceVariant).padding(horizontal = 16.dp),
            if (side > 0) Arrangement.Start else Arrangement.End, Alignment.CenterVertically,
        ) { Text(tr("Remove", "Retirer"), color = if (far) colors.inverseOnSurface else colors.onSurfaceVariant, fontWeight = if (far) FontWeight.Bold else FontWeight.Normal) }
        Box(Modifier.offset { IntOffset(shift.value.roundToInt(), 0) }) { content() }
    }
}

/** The comments of an exercise by set number: today's, last time's, and the pinned ones (0 is the exercise itself). */
private class Notes(
    val today: Map<Int, String>, val last: Map<Int, String>, val pinned: Map<Int, String>,
    val comment: (Int, String) -> Unit, val pin: (Int, String) -> Unit,
)

/** A comment, with where it comes from. Tap to edit, unless [edit] is null. */
@Composable
fun NoteLine(origin: String, text: String, edit: (() -> Unit)?) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface).then(if (edit == null) Modifier else Modifier.clickable(onClick = edit)).padding(horizontal = 10.dp, vertical = 8.dp),
    Arrangement.spacedBy(8.dp),
) {
    Text(origin, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

/** Stores the comment as it is typed. Emptied, it is removed. */
@Composable
private fun NoteField(label: String, stored: String?, save: (String) -> Unit, focus: Boolean = true, close: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(stored.orEmpty()) }
    val requester = remember { FocusRequester() }
    if (focus) LaunchedEffect(Unit) { requester.requestFocus() }
    OutlinedTextField(
        text, { text = it; save(it) }, Modifier.fillMaxWidth().focusRequester(requester), label = { Text(label) }, maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions { close() },
        trailingIcon = { IconButton(close) { Icon(painterResource(R.drawable.ic_check), tr("Close: $label", "Fermer : $label")) } },
    )
}

@Composable
private fun Head(text: String, modifier: Modifier) =
    OneLine(text, modifier, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.typography.labelMedium)

/**
 * One set. Not logged: outlined box, last time's values in grey. Logged: full box with a check mark, tinted line.
 * A logged set that is typed over is stored again when it is checked again, or when its line is left.
 */
@Composable
private fun SetRow(
    label: String, ref: SetRef, kind: ExerciseKind, unit: WeightUnit, logged: LoggedSet?, last: LoggedSet?, assisted: Boolean, endedAt: Instant?,
    hasComment: Boolean, log: (LoggedSet) -> Unit, unlog: () -> Unit, comment: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val fields = remember { Field.entries.associateWith { FocusRequester() } }
    val stored = logged?.input(unit)
    val weight = rememberTextFieldState(stored?.weight.orEmpty())
    val amount = rememberTextFieldState(stored?.amount.orEmpty())
    val rir = rememberTextFieldState(stored?.rir.orEmpty())
    LaunchedEffect(stored) {
        stored?.let {
            weight.setTextAndPlaceCursorAtEnd(it.weight)
            amount.setTextAndPlaceCursorAtEnd(it.amount)
            rir.setTextAndPlaceCursorAtEnd(it.rir)
        }
    }
    val input = SetInput(weight.text.toString(), amount.text.toString(), rir.text.toString())
    var missing by remember(input) { mutableStateOf<Field?>(null) } // typing clears the warning
    val checked = logged != null && stored == input
    // What an empty field stands for: last time's value. Hidden once the set is logged.
    val hint = if (logged == null) last?.input(unit) else null
    val read = { entry(ref, kind, unit, input, last.takeIf { logged == null }, assisted, logged?.loggedAt ?: endedAt ?: Instant.now(), logged) }
    var active by remember { mutableStateOf(false) }
    val left = { if (logged != null && !checked) read().set?.let(log) }
    val check = {
        val entry = read()
        missing = entry.missing
        if (entry.missing != null) fields.getValue(entry.missing).requestFocus()
        entry.set?.let { focus.clearFocus(); log(it) }
        Unit
    }
    Row(
        Modifier.fillMaxWidth().onFocusChanged { if (active && !it.hasFocus) left(); active = it.hasFocus }.background(if (checked) colors.primaryContainer else colors.surfaceContainerLow).padding(vertical = 3.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        val name = tr("$label set ${ref.number}", "$label série ${ref.number}")
        // The number and the way to its comment, one button: a bubble, full once something is written.
        Column(
            Modifier.width(30.dp).height(46.dp).clip(MaterialTheme.shapes.small).clickable(onClickLabel = tr("Comment", "Commentaire"), onClick = comment)
                .semantics { contentDescription = tr("Comment on $name", "Commentaire sur $name"); stateDescription = if (hasComment) tr("Written", "Écrit") else tr("Empty", "Vide") },
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            OneLine("${ref.number}", style = MaterialTheme.typography.labelLarge)
            Icon(painterResource(if (hasComment) R.drawable.ic_comment_full else R.drawable.ic_comment), null, Modifier.size(18.dp), colors.primary)
        }
        Column(Modifier.weight(1.4f), horizontalAlignment = Alignment.CenterHorizontally) {
            OneLine(last?.short(unit, kind.load, named = false) ?: "–", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            last?.rir?.let { Text("RIR $it", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant) }
        }
        val sameUnit = last?.unit == unit
        NumberField(weight, hint?.weight?.takeIf { sameUnit }, tr("Weight, $name", "Poids, $name"), 1.1f, fields.getValue(Field.WEIGHT), missing == Field.WEIGHT, KeyboardType.Decimal, null)
        NumberField(amount, hint?.amount, (if (kind.count == Count.TIME) tr("Seconds, ", "Secondes, ") else "Reps, ") + name, 0.95f, fields.getValue(Field.AMOUNT), missing == Field.AMOUNT, KeyboardType.Number, null)
        NumberField(rir, null, "RIR, $name", 0.7f, fields.getValue(Field.RIR), missing == Field.RIR, KeyboardType.Number, check)
        Surface(
            onClick = { if (checked) unlog() else check() }, Modifier.size(48.dp).padding(3.dp), shape = MaterialTheme.shapes.small,
            color = if (checked) colors.primary else colors.surface, border = BorderStroke(2.dp, if (checked) colors.primary else colors.outline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (checked) Icon(painterResource(R.drawable.ic_check), tr("$name is logged: undo", "$name est notée : annuler"), tint = colors.onPrimary)
                else Icon(painterResource(R.drawable.ic_check), tr("Log $name", "Noter $name"), tint = colors.outlineVariant)
            }
        }
    }
}

/** Digits, a point or a comma, six at most. */
private val digits = InputTransformation.byValue { before, typed -> if (typed.length <= 6 && typed.all { it.isDigit() || it in ".," }) typed else before }

/** A large number to type. Each touch selects it as a whole, so that typing replaces it. [done] runs from the keyboard. */
@Composable
private fun RowScope.NumberField(
    text: TextFieldState, hint: String?, description: String, width: Float, focus: FocusRequester, missing: Boolean, type: KeyboardType, done: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val touches = remember { MutableInteractionSource() }
    val focused by touches.collectIsFocusedAsState()
    LaunchedEffect(text) {
        touches.interactions.filter { it is FocusInteraction.Focus || it is PressInteraction.Release }.collect {
            withFrameNanos {} // a touch also places the cursor: the selection comes after
            text.edit { selectAll() }
        }
    }
    val normal = MaterialTheme.typography.titleMedium
    val long = text.text.ifEmpty { hint.orEmpty() }.length > 4 // "132.5" must fit, on a phone set to large text too
    val style = normal.copy(color = colors.onSurface, textAlign = TextAlign.Center, fontSize = if (long) normal.fontSize * 0.8f else normal.fontSize)
    BasicTextField(
        text,
        Modifier.weight(width).height(46.dp).focusRequester(focus).semantics { contentDescription = description },
        interactionSource = touches, inputTransformation = digits, textStyle = style, lineLimits = TextFieldLineLimits.SingleLine, cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = if (done != null) ImeAction.Done else ImeAction.Next),
        onKeyboardAction = { default -> if (done != null) done() else default() },
        decorator = { field ->
            Box(
                Modifier.background(colors.surface, MaterialTheme.shapes.small)
                    .border(if (focused || missing) 2.dp else 1.dp, if (missing) colors.error else if (focused) colors.primary else colors.outlineVariant, MaterialTheme.shapes.small),
                Alignment.Center,
            ) {
                if (text.text.isEmpty()) Text(if (missing) "?" else hint.orEmpty(), style = style, color = if (missing) colors.error else colors.onSurfaceVariant, fontWeight = FontWeight.Normal)
                field()
            }
        },
    )
}
