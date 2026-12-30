package io.github.ppgerard.mevsme.swim.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.ui.PainLine
import io.github.ppgerard.mevsme.body.ui.PainQuestions
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.DeleteButton
import io.github.ppgerard.mevsme.swim.Lengths
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.swim.SwimSet
import io.github.ppgerard.mevsme.swim.lengths
import io.github.ppgerard.mevsme.swim.pace
import io.github.ppgerard.mevsme.swim.pace100
import io.github.ppgerard.mevsme.swim.poolSize
import io.github.ppgerard.mevsme.swim.summary
import io.github.ppgerard.mevsme.swim.swum
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Chips
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.ROUND_TIMES
import io.github.ppgerard.mevsme.ui.SpeedBar
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.SwimTheme
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.marks
import io.github.ppgerard.mevsme.ui.ticks
import io.github.ppgerard.mevsme.ui.tints
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.ui.FILE_AGAIN
import io.github.ppgerard.mevsme.watch.ui.Head
import io.github.ppgerard.mevsme.watch.ui.Small
import io.github.ppgerard.mevsme.watch.ui.TOLD_AGAIN
import io.github.ppgerard.mevsme.watch.ui.ToldNote
import io.github.ppgerard.mevsme.watch.ui.hour
import io.github.ppgerard.mevsme.watch.ui.whole
import java.time.ZoneId

/** One swim: its totals at once, then its sets and its pace, read from its file. */
@Composable
fun SwimScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, correct: () -> Unit, notePain: () -> Unit, openPain: (Long) -> Unit) {
    val past by remember { db.swim().observeSwim(id) }.collectAsState(null)
    val pains by remember { db.body().observePains() }.collectAsState(emptyList())
    val questions by remember { db.body().observeQuestions(id) }.collectAsState(emptyList())
    var deleting by rememberSaveable { mutableStateOf(false) }
    var isRead by remember { mutableStateOf(false) }
    val lengths by produceState<Lengths?>(null, id) { value = db.lengths(id, ZoneId.systemDefault()); isRead = true }
    Page("Swim", back) { padding -> SwimTheme {
        val (session, swim) = past ?: return@SwimTheme
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
            val tint = MaterialTheme.tints.height
            Head(
                R.drawable.ic_swim, "Pool swim", session.day, lengths?.let { hour(it.start, it.zone) }, listOf(Stat("Distance", swum(swim.metres)), Stat("Time", clock(swim.seconds.toDouble())), Stat("Pace", swim.pace)),
                listOfNotNull(swim.pool?.let { Small(R.drawable.ic_swim, tint, "Pool", poolSize(it)) }, lengths?.takeIf { it.all.isNotEmpty() }?.let { Small(R.drawable.ic_history, tint, "Rest", clock(it.rest)) }),
            )
            pains.filter { it.sessionId == id }.forEach { PainLine(it) { openPain(it.id) } }
            if (questions.isNotEmpty()) PainQuestions(questions, db.body(), write)
            Block("Stroke", if (swim.stroke == null) "Choose it here: the watch can be wrong. The best times are kept for each stroke." else null, R.drawable.ic_swim) {
                Chips(Stroke.entries, swim.stroke, { it.label }) { stroke -> write { db.swim().setStroke(id, stroke.takeIf { it != swim.stroke }) } } // the same again: not chosen
            }
            if (!isRead) return@Column // the buttons come with the details, which would push them away from under the finger
            val read = lengths
            if (read == null) ToldNote("swim", correct) else if (read.all.isEmpty()) Block("Sets", "The file holds the totals only: the lengths, the sets and the best times are not known.", R.drawable.ic_flag) {} else {
                Sets(remember(read) { read.sets() })
                Pace(read, swim.seconds / swim.metres * 100)
            }
            OutlinedButton(notePain, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Note a pain") }
            DeleteButton("Delete this swim") { deleting = true }
        }
    } }
    if (deleting) past?.let { (session, swim) ->
        ConfirmDialog("Delete this swim?", "${session.day.whole()}, ${swim.summary}. ${if (lengths == null) TOLD_AGAIN else FILE_AGAIN}", "Delete", { deleting = false }) {
            write { db.gym().delete(session) }
            back()
        }
    }
}

/** What was swum between two rests. A longer bar is a faster set, and the fastest one is full. */
@Composable
private fun Sets(sets: List<SwimSet>) = Block("Sets", null, R.drawable.ic_flag) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.bodyMedium
    val fastest = sets.minBy { it.pace }
    @Composable
    fun line(name: String, time: String, rest: String, color: Color, bar: @Composable () -> Unit) =
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            OneLine(name, Modifier.width(58.dp), color, style, TextAlign.Start)
            Box(Modifier.weight(1f), Alignment.CenterStart) { bar() }
            OneLine(time, Modifier.width(50.dp), color, style, TextAlign.End)
            OneLine(rest, Modifier.width(44.dp), muted, style, TextAlign.End)
        }
    Column(Modifier.padding(top = 12.dp)) {
        line("swum", "time", "rest", muted) { OneLine("pace /100 m", Modifier.padding(start = 10.dp), muted, style) }
        sets.forEach { set -> line(swum(set.metres), clock(set.seconds), set.rest?.let(::clock) ?: "–", Color.Unspecified) { SpeedBar(clock(set.pace), (fastest.pace / set.pace).toFloat(), "fastest set".takeIf { set === fastest }) } }
    }
}

@Composable
private fun Pace(lengths: Lengths, mean: Double) {
    val paces = remember(lengths) { lengths.paces() }
    if (paces.size < 2) return
    val usual = paces.map { it.second }.sorted()[paces.size / 2]
    // A turn that the watch missed makes one length of two: it would flatten all the rest.
    val slowest = minOf(paces.maxOf { it.second }, usual * 1.6)
    Block("Pace", null, R.drawable.ic_pace) {
        LineChart(
            paces, ::pace100, ::swum, marks(lengths.metres).drop(1).map { it to swum(it) }, Modifier.padding(top = 12.dp),
            listOf(Stat("Average", pace100(mean), isLine = true), Stat("Fastest", pace100(paces.minOf { it.second }))),
            mean, axis = ::clock, scale = ticks(paces.minOf { it.second }, slowest, ROUND_TIMES), down = true,
        )
    }
}
