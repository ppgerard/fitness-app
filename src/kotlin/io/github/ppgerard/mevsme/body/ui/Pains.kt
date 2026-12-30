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
import io.github.ppgerard.mevsme.body.BodyDao
import io.github.ppgerard.mevsme.body.Pain
import io.github.ppgerard.mevsme.body.PainAnswer
import io.github.ppgerard.mevsme.body.PainQuestion
import io.github.ppgerard.mevsme.body.PastAnswer
import io.github.ppgerard.mevsme.body.name
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import java.time.LocalDate

/** Asks about each pain after a session. The answers stay on the screen, to be corrected. */
@Composable
fun PainQuestions(questions: List<PainQuestion>, body: BodyDao, write: Write) = Block(if (questions.size == 1) "Did this pain come back?" else "Did these pains come back?", null) {
    questions.forEach { question ->
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(question.pain.name, fontWeight = FontWeight.Bold)
                Text("Since " + question.pain.start.long(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            val resolved = question.pain.resolvedOn != null
            TextButton({ write { if (resolved) body.resolve(question.pain.id, null) else body.resolve(question, LocalDate.now()) } }) { Text(if (resolved) "✓ Resolved" else "It is resolved") }
        }
        Answer(question, body, write)
    }
}

@Composable
private fun Answer(question: PainQuestion, body: BodyDao, write: Write) =
    Segments(listOf<Boolean?>(false, true), question.cameBack, { if (it == true) "Yes" else "No" }) { came -> write { body.save(PainAnswer(question.pain.id, question.session, came!!)) } }

/** A pain noted during a workout, on that workout. */
@Composable
fun PainLine(pain: Pain, open: () -> Unit) = Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
    Row(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text("Pain", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Text(pain.name + if (pain.comment.isEmpty()) "" else ": ${pain.comment}", Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.outline)
    }
}

/** One pain in short: how long, what it came from, how often it came back, and the [question] about the last workout when it waits for an answer. */
@Composable
fun PainCard(pain: Pain, answers: List<PastAnswer>, question: PainQuestion?, body: BodyDao, write: Write, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pain.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (pain.resolvedOn != null) Text("✓ Resolved", color = colors.onSurfaceVariant)
                Icon(painterResource(R.drawable.ic_next), null, Modifier.padding(start = 8.dp), colors.outline)
            }
            Text(if (pain.resolvedOn == null) "Since ${pain.start.long()}" else "${pain.start.long()} to ${pain.resolvedOn.long()}", style = MaterialTheme.typography.bodyMedium)
            listOfNotNull(pain.origin?.let { "After $it" }, answers.summary(), pain.comment.ifEmpty { null }).forEach { Text(it, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            if (question != null && question.cameBack == null) {
                Text("After ${question.sessionName}, ${question.sessionDay.long()}: did it come back?", Modifier.padding(top = 10.dp), fontWeight = FontWeight.Bold)
                Answer(question, body, write)
            }
        }
    }
}

/** "Came back after 2 of 5 sessions", of any sport, or null when nothing was answered yet. */
private fun List<PastAnswer>.summary(): String? = if (isEmpty()) null else "Came back after ${count { it.cameBack }} of $size session" + if (size == 1) "" else "s"
