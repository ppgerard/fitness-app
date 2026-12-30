package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import io.github.ppgerard.mevsme.gym.ui.sessionName
import io.github.ppgerard.mevsme.swim.swum
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Chips
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.DayButton
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.watch.distance
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** The story of a pain: when it started, after what, how it was with each session, when it healed. */
@Composable
fun PainScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, edit: () -> Unit, openSession: (Long) -> Unit) {
    val body = db.body()
    val today = LocalToday.current
    val pains by remember { body.observePains() }.collectAsState(null)
    val answers by remember { body.observeAnswers() }.collectAsState(emptyList())
    val pain = (pains ?: return).find { it.id == id } ?: return
    Page(pain.name, back, actions = { EditButton(false) { edit() } }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            if (pain.comment.isNotEmpty()) Block(tr("Comment", "Commentaire"), null) { Text(pain.comment, Modifier.padding(top = 4.dp)) }
            Block(tr("History", "Historique"), null) {
                Step(pain.start, tr("Started", "Début"), pain.origin?.let { tr("after $it", "après $it") }, pain.sessionId?.let { { openSession(it) } })
                answers.filter { it.painId == id }.forEach { Step(it.day, if (it.cameBack) tr("It hurt", "J'ai eu mal") else tr("No pain", "Pas de douleur"), sessionName(it.name)) { openSession(it.sessionId) } }
                pain.resolvedOn?.let { Step(it, tr("Healed", "Guérie"), null, null) }
            }
            if (pain.resolvedOn == null) Button({ write { body.heal(id, today) } }, Modifier.fillMaxWidth()) { Text(tr("It is healed", "Elle est guérie")) }
            else OutlinedButton({ write { body.heal(id, null) } }, Modifier.fillMaxWidth()) { Text(tr("It is not healed", "Elle n'est pas guérie")) }
        }
    }
}

/** A day of the story. A tap opens the session, when it is still there. */
@Composable
private fun Step(day: LocalDate, what: String, after: String?, open: (() -> Unit)?) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).then(if (open == null) Modifier else Modifier.clickable(onClickLabel = tr("Open the session", "Ouvrir la séance"), onClick = open)).padding(vertical = 8.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(what, fontWeight = FontWeight.Bold)
        Text(day.long() + after?.let { ", $it" }.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    if (open != null) Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.outline)
}

/** What a pain comes from, in words: the run, the swim, or the workout, and maybe the exercise and the set. */
private suspend fun AppDatabase.origin(sessionId: Long, entryId: Long, set: Int): String? {
    val name = gym().session(sessionId)?.name?.let(::sessionName) ?: return null
    run().observeRun(sessionId).first()?.let { return "$name · ${distance(it.run.metres)}" }
    swim().observeSwim(sessionId).first()?.let { return "$name · ${swum(it.swim.metres)}" }
    val entry = gym().entry(entryId) ?: return name
    val exercise = gym().exercise(entry.row.exerciseId)!!
    val logged = entry.sets.find { it.number == set }?.let { " (${it.short(exercise.shownIn(settings().get().unit), exercise.kind.load)})" }.orEmpty()
    return "$name · ${exercise.name}" + if (set > 0) tr(", set $set$logged", ", série $set$logged") else ""
}

/** Notes a pain, or corrects it. A new one can come from a session, an exercise of it and a set: 0 for none. */
@Composable
fun PainForm(db: AppDatabase, id: Long, write: Write, back: () -> Unit, deleted: () -> Unit = back, sessionId: Long = 0, entryId: Long = 0, set: Int = 0) {
    val body = db.body()
    val today = LocalToday.current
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

    Page(if (id == 0L) tr("Note a pain", "Noter une douleur") else tr("Edit the pain", "Modifier la douleur"), back, actions = { Button(save, Modifier.padding(end = 12.dp), enabled = loaded && part != null) { Text(tr("Save", "Enregistrer")) } }) { padding ->
        Column(Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            origin?.let { Block(tr("After", "Après"), null) { Text(it, Modifier.padding(top = 4.dp)) } }
            Block(tr("Where", "Où"), null) {
                Chips(BodyPart.entries, part, { it.label }) { part = it }
                Text(tr("Side, if there is one", "Côté, s'il y en a un"), Modifier.padding(top = 12.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                Chips(Side.entries, side, { it.label }) { side = if (side == it) null else it }
            }
            Block(tr("Since", "Depuis"), null) { DayButton(start, today) { start = it } }
            OutlinedTextField(
                comment, { comment = it }, Modifier.fillMaxWidth(), label = { Text(tr("Comment", "Commentaire")) }, placeholder = { Text(tr("What it feels like, what makes it worse", "Ce que tu ressens, ce qui l'aggrave")) }, minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            if (id != 0L) DeleteButton(tr("Delete this pain", "Supprimer cette douleur")) { deleting = true }
        }
    }
    if (deleting) ConfirmDialog(tr("Delete ${stored!!.name}?", "Supprimer ${stored!!.name} ?"), tr("Its history will be deleted for good. If it is over, mark it as healed instead.", "Son historique sera supprimé définitivement. Si elle est passée, marque-la plutôt comme guérie."), tr("Delete", "Supprimer"), { deleting = false }) {
        write { body.delete(stored!!) }
        deleted()
    }
}
