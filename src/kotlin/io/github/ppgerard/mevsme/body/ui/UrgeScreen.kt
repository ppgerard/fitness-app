package io.github.ppgerard.mevsme.body.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.Streak
import io.github.ppgerard.mevsme.body.reason
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.rest.clock
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Ring
import io.github.ppgerard.mevsme.ui.Write
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

/** How long to wait, and one breath in and out, in seconds. */
private const val WAIT = 600
private const val IN = 4
private const val OUT = 6

/** To open when it is hard: something to do for ten minutes, and why. */
@Composable
fun UrgeScreen(db: AppDatabase, write: Write, back: () -> Unit) {
    val relapses by remember { db.body().observeRelapses() }.collectAsState(null)
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val today = LocalToday.current
    var start by rememberSaveable { mutableStateOf(Instant.now()) }
    val gone by produceState(0, start) { while (true) { value = Duration.between(start, Instant.now()).seconds.toInt().coerceAtLeast(0); if (value >= WAIT) break; delay(200) } }
    val streak = remember(relapses, today) { relapses?.takeIf { it.isNotEmpty() }?.let { Streak(it, today) } }
    val held = { write { db.settings().edit { it.copy(urgesHeld = it.urgesHeld + 1) } }; back() }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Page(tr("Let it pass", "Laisse passer"), back) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Text(
                if (gone < WAIT) tr("An urge is like a wave: it rises, then it falls. Wait ten minutes before you decide anything.", "Une envie est comme une vague : elle monte, puis elle retombe. Attends dix minutes avant de décider quoi que ce soit.") else tr("Ten minutes, and you are still here. Well done.", "Dix minutes, et tu es toujours là. Bravo."),
                Modifier.padding(horizontal = 12.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge,
            )
            if (gone < WAIT) Breath(gone) else TextButton({ start = Instant.now() }) { Text(tr("Ten more minutes", "Dix minutes de plus")) }
            Button(held, Modifier.fillMaxWidth().height(52.dp)) { Text(tr("It passed, I held", "C'est passé, j'ai tenu")) }
            settings?.reason?.let { Block(tr("Why I do it", "Pourquoi je le fais"), null, R.drawable.ic_heart) { Text(it, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge) } }
            if (streak != null) Block(tr("What you hold", "Ce que tu tiens"), null, R.drawable.ic_shield) {
                Text(streak.toNext, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge)
                Text(streak.message, color = muted)
            }
            Block(tr("Do one of these now", "Fais une de ces choses maintenant"), null, R.drawable.ic_bolt) {
                Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
                    listOf(tr("Leave the room, and leave the phone there.", "Sors de la pièce, et laisses-y le téléphone."), tr("Do push-ups or squats until you are out of breath.", "Fais des pompes ou des squats jusqu'à être à bout de souffle."), tr("Put cold water on your face, or take a cold shower.", "Passe-toi de l'eau froide sur le visage, ou prends une douche froide."), tr("Call or write to someone.", "Appelle quelqu'un, ou écris-lui."), tr("Go outside and walk.", "Sors marcher.")).forEach { Text("•  $it") }
                }
            }
        }
    }
}

/** The time left, around a disc to breathe with: it grows, then it shrinks. */
@Composable
private fun Breath(gone: Int) {
    val isIn = gone % (IN + OUT) < IN
    val size by animateFloatAsState(if (isIn) 1f else 0.62f, tween((if (isIn) IN else OUT) * 1000, easing = LinearEasing))
    val color = MaterialTheme.colorScheme.primaryContainer
    Ring(1 - gone.toFloat() / WAIT, 220.dp, 12.dp) {
        Canvas(Modifier.fillMaxSize().padding(22.dp)) { drawCircle(color, this.size.minDimension / 2 * size) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(clock(WAIT - gone), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.displaySmall)
            Text(if (isIn) tr("Breathe in", "Inspire") else tr("Breathe out", "Expire"), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
