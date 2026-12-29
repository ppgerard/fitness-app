package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.Field
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.PinnedComment
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.SessionExercise
import io.github.ppgerard.mevsme.gym.SetComment
import io.github.ppgerard.mevsme.gym.SetInput
import io.github.ppgerard.mevsme.gym.SetRef
import io.github.ppgerard.mevsme.gym.entry
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.gym.label
import io.github.ppgerard.mevsme.gym.nextSet
import io.github.ppgerard.mevsme.gym.rest.RestBar
import io.github.ppgerard.mevsme.gym.short
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlinx.coroutines.delay

/** The time since the start, in minutes. */
@Composable
private fun minutes(since: Instant): String {
    val now by produceState(Instant.now()) { while (true) { delay(10_000); value = Instant.now() } }
    val minutes = Duration.between(since, now).toMinutes().coerceAtLeast(0)
    return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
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
            Text(session.name, color = colors.onPrimaryContainer, style = MaterialTheme.typography.titleMedium)
            Text("In progress · ${minutes(session.startedAt)}", color = colors.onPrimaryContainer, style = MaterialTheme.typography.bodySmall)
        }
        Button(resume) { Text("Resume") }
    }
}

/** A workout being done. Each set is stored when it is checked, so closing the app loses nothing. */
@Composable
fun SessionScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, addExercises: () -> Unit, openExercise: (Long) -> Unit) {
    val gym = db.gym()
    val session by remember { gym.observeSession(id) }.collectAsState(null)
    val rows by remember { gym.observeSessionExercises(id) }.collectAsState(null)
    val sets by remember { gym.observeSets(id) }.collectAsState(emptyList())
    val comments by remember { gym.observeComments(id) }.collectAsState(emptyList())
    val pinned by remember { gym.observePinned() }.collectAsState(emptyList())
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val exercises = rememberExercises(gym)
    var finishing by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<SessionExercise?>(null) }
    val current = session ?: return
    val all = rows ?: return
    val unit = settings?.unit ?: WeightUnit.KG
    val next = remember(all, sets) { nextSet(all, sets) }
    val planned = all.sumOf { it.plannedSets }

    Page(current.name, back, bar = { RestBar(settings ?: Settings(), db.settings(), write) }, actions = { Button({ finishing = true }, Modifier.padding(end = 12.dp)) { Text("Finish") } }) { padding ->
        LazyColumn(
            Modifier.padding(padding).consumeWindowInsets(padding).imePadding(), contentPadding = PaddingValues(12.dp, 0.dp, 12.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("${minutes(current.startedAt)} · ${sets.size} of ${count(planned, "set")}", Modifier.padding(start = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
            val blocks = all.groupBy { it.block }.toSortedMap().values.toList()
            items(blocks, key = { it.first().id }) { block ->
                val superset = block.size > 1
                Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.height(IntrinsicSize.Min).padding(12.dp)) {
                        if (superset) Bracket()
                        Column(Modifier.padding(start = if (superset) 8.dp else 0.dp), Arrangement.spacedBy(20.dp)) {
                            block.forEachIndexed { place, row -> key(row.id) {
                                val exercise = exercises[row.exerciseId] ?: return@forEachIndexed
                                val last by produceState(emptyList<LoggedSet>(), row.id) { value = gym.lastSets(row.exerciseId, id) }
                                val lastComments by produceState(emptyList<SetComment>(), row.id) { value = gym.lastComments(row.exerciseId, id) }
                                val notes = Notes(
                                    comments.filter { it.sessionExerciseId == row.id }.associate { it.number to it.text }, lastComments.associate { it.number to it.text },
                                    pinned.filter { it.exerciseId == row.exerciseId }.associate { it.setNumber to it.text },
                                    { number, text -> write { gym.save(SetComment(row.id, number, text)) } }, { number, text -> write { gym.save(PinnedComment(row.exerciseId, number, text)) } },
                                )
                                ExerciseLog(
                                    label(blocks.indexOf(block), place, block.size), exercise, row, exercise.unit ?: unit, sets.filter { it.sessionExerciseId == row.id }, last, notes,
                                    next?.takeIf { it.sessionExerciseId == row.id }?.number,
                                    log = { write { gym.logSet(it) } }, unlog = { write { gym.deleteSet(row.id, it) } }, changeSets = { write { gym.changePlannedSets(row.id, it) } },
                                    edit = { openExercise(row.exerciseId) }, remove = { removing = row },
                                )
                            } }
                        }
                    }
                }
            }
            item { OutlinedButton(addExercises, Modifier.fillMaxWidth()) { Text("Add exercises to this session") } }
        }
    }

    removing?.let { row ->
        val logged = sets.count { it.sessionExerciseId == row.id }
        val text = (if (logged > 0) "${count(logged, "logged set")} will be deleted. " else "") + "The routine does not change."
        ConfirmDialog("Remove ${exercises[row.exerciseId]?.name}?", text, "Remove", { removing = null }) { write { gym.delete(row) } }
    }
    if (finishing) {
        val left = all.sumOf { row -> (1..row.plannedSets).count { n -> sets.none { it.sessionExerciseId == row.id && it.number == n } } }
        when {
            sets.isEmpty() && comments.isEmpty() -> ConfirmDialog("Nothing was logged", "This session will not be kept.", "Discard", { finishing = false }) { write { gym.delete(current) }; back() }
            else -> ConfirmDialog(
                "Finish ${current.name}?", if (left == 0) "All the sets are logged." else "${count(left, "set")} not logged: they will not count.", "Finish", { finishing = false },
            ) { write { gym.finish(id, Instant.now()) }; back() }
        }
    }
}

/** One exercise of the session: a line per set. */
@Composable
private fun ExerciseLog(
    label: String, exercise: Exercise, row: SessionExercise, unit: WeightUnit, sets: List<LoggedSet>, last: List<LoggedSet>, notes: Notes, next: Int?,
    log: (LoggedSet) -> Unit, unlog: (Int) -> Unit, changeSets: (Int) -> Unit, edit: () -> Unit, remove: () -> Unit,
) {
    val body = exercise.kind == ExerciseKind.BODYWEIGHT
    var menu by remember { mutableStateOf(false) }
    var chosenHelp by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var pinning by rememberSaveable { mutableStateOf(false) }
    var commented by rememberSaveable { mutableStateOf<Int?>(null) } // the set whose comments are being written
    val assisted = body && chosenHelp ?: ((sets.lastOrNull() ?: last.firstOrNull())?.weight ?: 0.0).let { it < 0 }
    val count = maxOf(row.plannedSets, sets.maxOfOrNull { it.number } ?: 0)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.padding(end = 8.dp), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(exercise.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Box {
                IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_more), "Options for $label") }
                DropdownMenu(menu, { menu = false }) {
                    val item: @Composable (String, () -> Unit) -> Unit = { text, action -> DropdownMenuItem({ Text(text) }, { menu = false; action() }) }
                    item(if (notes.pinned[0] == null) "Pin a note" else "Edit the pinned note") { pinning = true }
                    if (body) item(if (assisted) "The weight is added" else "The weight is a help") { chosenHelp = !assisted }
                    if (row.plannedSets > 1 && sets.none { it.number == count }) item("Remove the last set") { changeSets(-1) }
                    item("Edit the exercise", edit)
                    item("Remove from this session", remove)
                }
            }
        }
        if (pinning) NoteField("Pinned note: seat, grip...", notes.pinned[0], { notes.pin(0, it) }) { pinning = false }
        else notes.pinned[0]?.let { NoteLine("Pinned", it) { pinning = true } }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val name = unit.name.lowercase()
            Head("Set", Modifier.width(30.dp))
            Head("Last time", Modifier.weight(1.4f))
            Head(if (!body) name else if (assisted) "− $name" else "+ $name", Modifier.weight(1.1f))
            Head(if (exercise.kind == ExerciseKind.TIMED) "Seconds" else "Reps", Modifier.weight(0.95f))
            Head("RIR", Modifier.weight(0.7f))
            Head("", Modifier.width(48.dp))
        }
        for (number in 1..count) {
            SetRow(label, SetRef(row.id, number), exercise.kind, unit, sets.find { it.number == number }, last.find { it.number == number }, assisted, number == next, log, { unlog(number) }) {
                commented = if (commented == number) null else number
            }
            val edit = { commented = number }
            if (commented == number) {
                notes.last[number]?.let { NoteLine("Last time", it) {} }
                NoteField("Comment, shown next time", notes.today[number], { notes.comment(number, it) }, focus = true) { commented = null }
                NoteField("Pinned to set $number, every time", notes.pinned[number], { notes.pin(number, it) }, focus = false) { commented = null }
            } else {
                notes.pinned[number]?.let { NoteLine("Pinned", it, edit) }
                notes.last[number]?.let { NoteLine("Last time", it, edit) }
                notes.today[number]?.let { NoteLine("Today", it, edit) }
            }
        }
        // Last time had more sets than today: what was said about them is not lost.
        notes.last.filterKeys { it > count }.forEach { (number, text) -> NoteLine("Last time, set $number", text) {} }
        TextButton({ changeSets(+1) }, Modifier.align(Alignment.CenterHorizontally)) { Text("+ Add a set") }
    }
}

/** The comments of an exercise by set number: today's, last time's, and the pinned ones (0 is the exercise itself). */
private class Notes(
    val today: Map<Int, String>, val last: Map<Int, String>, val pinned: Map<Int, String>,
    val comment: (Int, String) -> Unit, val pin: (Int, String) -> Unit,
)

/** A comment, with where it comes from. Tap to edit. */
@Composable
private fun NoteLine(origin: String, text: String, edit: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface).clickable(onClick = edit).padding(horizontal = 10.dp, vertical = 8.dp),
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
        trailingIcon = { IconButton(close) { Icon(painterResource(R.drawable.ic_check), "Close: $label") } },
    )
}

@Composable
private fun Head(text: String, modifier: Modifier) =
    Text(text, modifier, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, maxLines = 1)

private fun LoggedSet.input() = SetInput(weight?.let { formatWeight(abs(it)) }.orEmpty(), (reps ?: seconds).toString(), rir?.toString().orEmpty())

/**
 * One set. Not logged: outlined box, last time's values in grey. Logged: full box with a check mark, tinted line.
 * The next one to do has a frame. A logged set that is typed over is stored again only when it is checked again.
 */
@Composable
private fun SetRow(
    label: String, ref: SetRef, kind: ExerciseKind, unit: WeightUnit, logged: LoggedSet?, last: LoggedSet?, assisted: Boolean, isNext: Boolean,
    log: (LoggedSet) -> Unit, unlog: () -> Unit, comment: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val fields = remember { Field.entries.associateWith { FocusRequester() } }
    val weight = rememberTextFieldState()
    val amount = rememberTextFieldState()
    val rir = rememberTextFieldState()
    LaunchedEffect(logged) {
        logged?.input()?.let {
            weight.setTextAndPlaceCursorAtEnd(it.weight)
            amount.setTextAndPlaceCursorAtEnd(it.amount)
            rir.setTextAndPlaceCursorAtEnd(it.rir)
        }
    }
    val input = SetInput(weight.text.toString(), amount.text.toString(), rir.text.toString())
    var missing by remember(input) { mutableStateOf<Field?>(null) } // typing clears the warning
    val checked = logged != null && logged.input() == input
    // What an empty field stands for: last time's value. Hidden once the set is logged.
    val hint = if (logged == null) last?.input() else null
    val check = {
        val entry = entry(ref, kind, unit, input, last.takeIf { logged == null }, assisted, logged?.loggedAt ?: Instant.now())
        missing = entry.missing
        if (entry.missing != null) fields.getValue(entry.missing).requestFocus()
        entry.set?.let { focus.clearFocus(); log(it) }
        Unit
    }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(if (checked) colors.primaryContainer else Color.Transparent)
            .then(if (isNext) Modifier.border(2.dp, colors.primary, MaterialTheme.shapes.small) else Modifier).padding(vertical = 3.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        val name = "$label set ${ref.number}"
        Box(
            Modifier.width(30.dp).height(46.dp).clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Comment", onClick = comment).semantics { contentDescription = "Comment on $name" },
            Alignment.Center,
        ) {
            Box(Modifier.size(26.dp).border(1.dp, colors.outline, CircleShape), Alignment.Center) {
                Text("${ref.number}", style = MaterialTheme.typography.labelLarge, fontWeight = if (isNext) FontWeight.Black else FontWeight.Normal)
            }
        }
        Column(Modifier.weight(1.4f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(last?.short(unit) ?: "–", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
            last?.rir?.let { Text("RIR $it", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant) }
        }
        val sameUnit = last?.unit == unit
        NumberField(weight, hint?.weight?.takeIf { sameUnit }, "Weight, $name", 1.1f, fields.getValue(Field.WEIGHT), missing == Field.WEIGHT, KeyboardType.Decimal, null)
        NumberField(amount, hint?.amount, (if (kind == ExerciseKind.TIMED) "Seconds, " else "Reps, ") + name, 0.95f, fields.getValue(Field.AMOUNT), missing == Field.AMOUNT, KeyboardType.Number, null)
        NumberField(rir, null, "RIR, $name", 0.7f, fields.getValue(Field.RIR), missing == Field.RIR, KeyboardType.Number, check)
        Surface(
            onClick = { if (checked) unlog() else check() }, Modifier.size(48.dp).padding(3.dp), shape = MaterialTheme.shapes.small,
            color = if (checked) colors.primary else colors.surface, border = BorderStroke(2.dp, if (checked) colors.primary else colors.outline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (checked) Icon(painterResource(R.drawable.ic_check), "$name is logged: undo", tint = colors.onPrimary)
                else Icon(painterResource(R.drawable.ic_check), "Log $name", tint = colors.outlineVariant)
            }
        }
    }
}

/** Digits, a point or a comma, six at most. */
private val digits = InputTransformation.byValue { before, typed -> if (typed.length <= 6 && typed.all { it.isDigit() || it in ".," }) typed else before }

/** A large number to type. Selected as a whole when touched, so that typing replaces it. [done] runs from the keyboard. */
@Composable
private fun RowScope.NumberField(
    text: TextFieldState, hint: String?, description: String, width: Float, focus: FocusRequester, missing: Boolean, type: KeyboardType, done: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val style = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface, textAlign = TextAlign.Center)
    BasicTextField(
        text,
        Modifier.weight(width).height(46.dp).focusRequester(focus).semantics { contentDescription = description }
            .onFocusChanged { if (it.isFocused && !focused) text.edit { selectAll() }; focused = it.isFocused },
        inputTransformation = digits, textStyle = style, lineLimits = TextFieldLineLimits.SingleLine, cursorBrush = SolidColor(colors.primary),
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
