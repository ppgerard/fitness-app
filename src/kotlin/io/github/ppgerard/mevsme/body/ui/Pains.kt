package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.Answer
import io.github.ppgerard.mevsme.body.BodyDao
import io.github.ppgerard.mevsme.body.Pain
import io.github.ppgerard.mevsme.body.PainQuestion
import io.github.ppgerard.mevsme.body.PastAnswer
import io.github.ppgerard.mevsme.body.name
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long

/** Asks about each pain after a [session], such as "run". The answers stay on the screen, to be corrected. */
@Composable
fun PainQuestions(session: String, questions: List<PainQuestion>, body: BodyDao, write: Write) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    questions.forEach { question -> Block("${question.pain.name}: how was it with this $session?", "Since ${question.pain.start.long()}.", R.drawable.ic_body) { Answers(question, body, write) } }
}

private val ANSWERS = mapOf(Answer.HURT to "It hurt", Answer.NO_PAIN to "No pain", Answer.HEALED to "Healed")

/** One answer among three. A correction of an older session does not end the pain: it has two. */
@Composable
private fun Answers(question: PainQuestion, body: BodyDao, write: Write) {
    val today = LocalToday.current
    Segments(Answer.entries.filter { it != Answer.HEALED || question.canEnd }, question.answer, { ANSWERS.getValue(it!!) }) { after -> if (after != question.answer) write { body.answer(question, after!!, today) } }
    if (question.canEnd) Text("Healed: it is over, the app stops asking.", Modifier.padding(top = 6.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

/** A pain noted during a workout, on that workout. */
@Composable
fun PainLine(pain: Pain, open: () -> Unit) = Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
    Row(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text("Pain", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Text(pain.name + if (pain.comment.isEmpty()) "" else ": ${pain.comment}", Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.outline)
    }
}

/** One pain in short: how long, what it came from, how often it hurt again, and the [question] about the last session. Its answer stays there until the next session: nothing moves under the finger. */
@Composable
fun PainCard(pain: Pain, answers: List<PastAnswer>, question: PainQuestion?, body: BodyDao, write: Write, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pain.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (pain.resolvedOn != null) Text("✓ Healed", color = colors.onSurfaceVariant)
                Icon(painterResource(R.drawable.ic_next), null, Modifier.padding(start = 8.dp), colors.outline)
            }
            Text(if (pain.resolvedOn == null) "Since ${pain.start.long()}" else "${pain.start.long()} to ${pain.resolvedOn.long()}", style = MaterialTheme.typography.bodyMedium)
            listOfNotNull(pain.origin?.let { "After $it" }, answers.summary(), pain.comment.ifEmpty { null }).forEach { Text(it, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            if (question != null) {
                Text("How was it with ${question.sessionName}, ${question.sessionDay.long()}?", Modifier.padding(top = 10.dp), fontWeight = FontWeight.Bold)
                Answers(question, body, write)
            }
        }
    }
}

/** "It hurt in 2 of 5 sessions", of any sport, or null when nothing was answered yet. */
private fun List<PastAnswer>.summary(): String? = if (isEmpty()) null else "It hurt in ${count { it.cameBack }} of $size session" + if (size == 1) "" else "s"
