package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.body.Pain
import io.github.ppgerard.mevsme.body.Side
import io.github.ppgerard.mevsme.body.label
import io.github.ppgerard.mevsme.body.name
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.short
import io.github.ppgerard.mevsme.gym.ui.DeleteButton
import io.github.ppgerard.mevsme.gym.ui.EditButton
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.DayButton
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.watch.distance
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** The story of a pain: when it started, after what, when it came back, when it ended. */
@Composable
fun PainScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, edit: () -> Unit, openSession: (Long) -> Unit) {
    val body = db.body()
    val pains by remember { body.observePains() }.collectAsState(null)
    val answers by remember { body.observeAnswers() }.collectAsState(emptyList())
    val pain = (pains ?: return).find { it.id == id } ?: return
    Page(pain.name, back, actions = { EditButton(false) { edit() } }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            if (pain.comment.isNotEmpty()) Block("Comment", null) { Text(pain.comment, Modifier.padding(top = 4.dp)) }
            Block("History", null) {
                Step(pain.start, "Started", pain.origin, pain.sessionId?.let { { openSession(it) } })
                answers.filter { it.painId == id }.forEach { Step(it.day, if (it.cameBack) "Came back" else "Did not come back", it.name) { openSession(it.sessionId) } }
                pain.resolvedOn?.let { Step(it, "Resolved", null, null) }
            }
            if (pain.resolvedOn == null) Button({ write { body.resolve(id, LocalDate.now()) } }, Modifier.fillMaxWidth()) { Text("It is resolved") }
            else OutlinedButton({ write { body.resolve(id, null) } }, Modifier.fillMaxWidth()) { Text("It is not resolved") }
        }
    }
}

/** A day of the story. A tap opens the session, when it is still there. */
@Composable
private fun Step(day: LocalDate, what: String, after: String?, open: (() -> Unit)?) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).then(if (open == null) Modifier else Modifier.clickable(onClickLabel = "Open the session", onClick = open)).padding(vertical = 8.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(what, fontWeight = FontWeight.Bold)
        Text(day.long() + after?.let { ", after $it" }.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    if (open != null) Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.outline)
}

/** What a pain comes from, in words: the run, or the workout, and maybe the exercise and the set. */
private suspend fun AppDatabase.origin(sessionId: Long, entryId: Long, set: Int): String? {
    val name = gym().session(sessionId)?.name ?: return null
    run().observeRun(sessionId).first()?.let { return "$name · ${distance(it.run.metres)}" }
    val entry = gym().entry(entryId) ?: return name
    val exercise = gym().exercise(entry.row.exerciseId)!!
    val logged = entry.sets.find { it.number == set }?.let { " (${it.short(null, exercise.kind.load)})" }.orEmpty()
    return "$name · ${exercise.name}" + if (set > 0) ", set $set$logged" else ""
}

/** Notes a pain, or corrects it. A new one can come from a session, an exercise of it and a set: 0 for none. */
@Composable
fun PainForm(db: AppDatabase, id: Long, write: Write, back: () -> Unit, deleted: () -> Unit = back, sessionId: Long = 0, entryId: Long = 0, set: Int = 0) {
    val body = db.body()
    val today = remember { LocalDate.now() }
    var stored by remember { mutableStateOf<Pain?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var part by rememberSaveable { mutableStateOf<BodyPart?>(null) }
    var side by rememberSaveable { mutableStateOf<Side?>(null) }
    var start by rememberSaveable { mutableStateOf(today) }
    var comment by rememberSaveable { mutableStateOf("") }
    var origin by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(id) {
        stored = if (id == 0L) null else body.pain(id) ?: return@LaunchedEffect back()
        if (loaded) return@LaunchedEffect
        stored?.let { part = it.part; side = it.side; start = it.start; comment = it.comment; origin = it.origin }
        if (sessionId != 0L) { origin = db.origin(sessionId, entryId, set); start = db.gym().session(sessionId)?.day ?: today }
        loaded = true
    }
    if (id != 0L && (!loaded || stored == null)) return
    val save = {
        val where = part
        if (where != null) {
            val old = stored ?: Pain(part = where, start = start, origin = origin, sessionId = sessionId.takeIf { it != 0L }, notedAt = Instant.now())
            write { body.save(old.copy(part = where, side = side, start = start, comment = comment.trim(), resolvedOn = old.resolvedOn?.let { maxOf(it, start) })) }
            back()
        }
    }

    Page(if (id == 0L) "Note a pain" else "Edit the pain", back, actions = { Button(save, Modifier.padding(end = 12.dp), enabled = loaded && part != null) { Text("Save") } }) { padding ->
        Column(Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            origin?.let { Block("After", null) { Text(it, Modifier.padding(top = 4.dp)) } }
            Block("Where", null) {
                Chips(BodyPart.entries, part, { it.label }) { part = it }
                Text("Side, if there is one", Modifier.padding(top = 12.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                Chips(Side.entries, side, { it.label }) { side = if (side == it) null else it }
            }
            Block("Since", null) { DayButton(start, today) { start = it } }
            OutlinedTextField(
                comment, { comment = it }, Modifier.fillMaxWidth(), label = { Text("Comment") }, placeholder = { Text("What it feels like, what makes it worse") }, minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            if (id != 0L) DeleteButton("Delete this pain") { deleting = true }
        }
    }
    if (deleting) ConfirmDialog("Delete ${stored!!.name}?", "Its history will be deleted for good. If it is over, mark it as resolved instead.", "Delete", { deleting = false }) {
        write { body.delete(stored!!) }
        deleted()
    }
}

/** One choice among many. The chosen one has a check mark. */
@Composable
private fun <T> Chips(options: List<T>, chosen: T?, label: (T) -> String, choose: (T) -> Unit) = FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
    options.forEach { FilterChip(it == chosen, { choose(it) }, { Text(label(it)) }, leadingIcon = if (it == chosen) { { Text("✓", fontWeight = FontWeight.Bold) } } else null) }
}
