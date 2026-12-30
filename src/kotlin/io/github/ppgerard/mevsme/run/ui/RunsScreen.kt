package io.github.ppgerard.mevsme.run.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.count
import io.github.ppgerard.mevsme.gym.ui.short
import io.github.ppgerard.mevsme.gym.ui.text
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.Run
import io.github.ppgerard.mevsme.run.RunImport
import io.github.ppgerard.mevsme.run.clock
import io.github.ppgerard.mevsme.run.distance
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.weeks
import io.github.ppgerard.mevsme.ui.BigButton
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.Write
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** The icon of a run on the road, or on a trail. */
val Run.icon get() = if (isTrail) R.drawable.ic_trail else R.drawable.ic_run

/** The runs, by month, and what they say together. They come from the files of the watch. */
@Composable
fun RunsScreen(db: AppDatabase, import: RunImport, write: Write, frame: Frame, open: (Long) -> Unit, openPaces: () -> Unit) {
    val runs by remember { db.run().observeRuns() }.collectAsState(null)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { import.read(it) }
    var progress by rememberSaveable { mutableStateOf(false) }
    val button = @Composable { RunTheme { if (!progress) BigButton(if (import.busy) "Reading..." else "Import", "Import runs") { if (!import.busy) pick.launch(arrayOf("*/*")) } } }
    Page("Running", frame = frame, button = button) { padding -> RunTheme {
        val all = runs ?: return@RunTheme
        if (all.isEmpty()) Empty(
            R.drawable.ic_run, "No run yet",
            "In the Suunto app, open a run, then the three dots, and export it as a FIT file. Share it with MeVsMe, or save it and tap Import.", Modifier.padding(padding),
        ) else Column(Modifier.padding(padding)) {
            Box(Modifier.padding(horizontal = 16.dp)) { Segments(listOf(false, true), progress, { if (it) "Progress" else "Runs" }) { progress = it } }
            if (progress) Progress(db, all, write, open, openPaces) else Months(all, open)
        }
    } }
}

@Composable
private fun Months(all: List<PastRun>, open: (Long) -> Unit) {
    val list = rememberLazyListState()
    // A new run shows, even when the list was lower. Coming back from a run, the list keeps its place.
    val newest = all.first().session.id
    var seen by rememberSaveable { mutableLongStateOf(newest) }
    LaunchedEffect(newest) { if (seen != newest) { list.scrollToItem(0); seen = newest } }
    LazyColumn(state = list, contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item("week") { ThisWeek(all, LocalDate.now()) }
        all.groupBy { YearMonth.from(it.session.day) }.forEach { (month, same) ->
            item("$month") {
                Row(Modifier.fillMaxWidth().padding(4.dp, 14.dp, 4.dp, 2.dp), Arrangement.spacedBy(12.dp), Alignment.Bottom) {
                    Text(month.format(MONTH), style = MaterialTheme.typography.titleLarge)
                    OneLine("${count(same.size, "run")} · ${distance(same.sumOf { it.run.metres })}", Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant, align = TextAlign.End)
                }
            }
            items(same, key = { it.session.id }) { RunCard(it) { open(it.session.id) } }
        }
    }
}

/** The distance of each day of this week, and their sum. */
@Composable
private fun ThisWeek(all: List<PastRun>, today: LocalDate) {
    val (now, before) = remember(all, today) { weeks(all, today, 2).let { it[1] to it[0] } }
    val days = remember(all, today) { (0L..6).map { day -> all.filter { it.session.day == now.monday.plusDays(day) }.sumOf { it.run.metres } } }
    val colors = MaterialTheme.colorScheme
    Block("This week", null, R.drawable.ic_calendar) {
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
            Total("Distance", distance(now.metres), 1.1f, MaterialTheme.typography.displaySmall)
            Total("Time", Duration.ofSeconds(now.seconds.toLong()).text(), 1.1f, MaterialTheme.typography.displaySmall)
        }
        Text((if (now.runs == 0) "No run yet" else count(now.runs, "run")) + if (before.runs > 0) ". Last week: ${distance(before.metres)}, ${count(before.runs, "run")}." else ".", Modifier.padding(top = 6.dp), colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.Bottom) {
            days.forEachIndexed { i, metres ->
                val isToday = now.monday.plusDays(i.toLong()) == today
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (metres > 0) OneLine(String.format(Locale.ROOT, "%.1f", metres / 1000), style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.padding(vertical = 3.dp).fillMaxWidth().height(if (metres > 0) maxOf(6.dp, 52.dp * (metres / days.max()).toFloat()) else 4.dp).background(if (metres > 0) colors.primary else colors.surfaceContainerHighest, RoundedCornerShape(6.dp)))
                    Text(DayOfWeek.of(i + 1).getDisplayName(TextStyle.NARROW, Locale.ENGLISH), color = if (isToday) colors.onSurface else colors.onSurfaceVariant, fontWeight = if (isToday) FontWeight.Bold else null, textDecoration = if (isToday) TextDecoration.Underline else null, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun RunCard(past: PastRun, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val run = past.run
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Row(Modifier.padding(12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Box(Modifier.size(68.dp).background(colors.primary.copy(alpha = 0.1f), MaterialTheme.shapes.small), Alignment.Center) {
                val outline = run.outline
                if (outline.isNullOrEmpty()) Icon(painterResource(run.icon), null, Modifier.size(28.dp), colors.primary) else Thumbnail(outline, Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(distance(run.metres), style = MaterialTheme.typography.headlineSmall)
                    Text(past.session.day.short(), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Text(listOfNotNull(clock(run.seconds.toDouble()), run.pace, run.heart?.let { "$it bpm" }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                if (run.isTrail) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_trail), null, Modifier.size(16.dp), colors.primary)
                    Text(listOfNotNull("Trail", run.ascent?.let { "$it m of climb" }).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
