package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.PastSession
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.title
import io.github.ppgerard.mevsme.run.ui.icon
import io.github.ppgerard.mevsme.swim.pace
import io.github.ppgerard.mevsme.swim.swum
import io.github.ppgerard.mevsme.ui.Badge
import io.github.ppgerard.mevsme.ui.DayCell
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Mark
import io.github.ppgerard.mevsme.ui.MonthCalendar
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.ui.tints
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.distance
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** "Tue 29 Dec": the year is in the title of the month. */
fun LocalDate.short(): String = format(DAY)

/** "45 min", "1 h 8 min". */
fun Duration.text(): String = toMinutes().coerceAtLeast(0).let { if (it < 60) "$it min" else "${it / 60} h ${it % 60} min" }
fun duration(from: Instant, to: Instant): String = Duration.between(from, to).text()

/** The day of a finished session, how long it took and its sets. */
fun Session.summary(sets: Int) = listOfNotNull(day.short(), endedAt?.let { duration(startedAt, it) }, count(sets, "set")).joinToString(" · ")

/** What was done, of all sports: day by day, and what it adds up to over a period. */
@Composable
fun HistoryScreen(gym: GymDao, frame: Frame, open: (Long) -> Unit) {
    val past by remember { gym.observePast() }.collectAsState(null)
    var totals by rememberSaveable { mutableStateOf(false) }
    Page("History", frame = frame) { padding ->
        val all = past ?: return@Page
        if (all.isEmpty()) Empty(R.drawable.ic_history, "No workout done yet", "Each workout you finish is kept here, and each run and swim you import. You can open it, correct it or delete it.", Modifier.padding(padding))
        else Column(Modifier.padding(padding)) {
            Box(Modifier.padding(horizontal = 16.dp)) { Segments(listOf(false, true), totals, { if (it) "Totals" else "Calendar" }) { totals = it } }
            if (totals) Totals(gym, all) else Calendar(all, open)
        }
    }
}

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val WHOLE_DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** One month, the last one with a session at first. Under it, the sessions of the chosen day, or of the month. */
@Composable
private fun Calendar(all: List<PastSession>, open: (Long) -> Unit) {
    val months = all.map { YearMonth.from(it.session.day) }
    val last = months.max()
    var back by rememberSaveable(last.toString()) { mutableIntStateOf(0) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val month = last.minusMonths(back.toLong())
    val today = LocalToday.current
    val same = all.filter { YearMonth.from(it.session.day) == month }
    val day = chosen?.let(LocalDate::parse)?.takeIf { day -> same.any { it.session.day == day } }
    LazyColumn(contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item("month") {
            val total = same.groupBy { it.session.sport }.toSortedMap().map { (sport, done) -> count(done.size, sport.one) }.joinToString(" · ").ifEmpty { "Nothing done" }
            Steps(month.format(MONTH), total, "Month before", "Month after", { back++; chosen = null }.takeIf { month > months.min() }, { back--; chosen = null }.takeIf { back > 0 })
        }
        item("calendar") {
            val days = same.asReversed().groupBy { it.session.day }
            MonthCalendar(month) { here ->
                val done = days[here].orEmpty()
                val sports = done.map { it.session.sport }.toSet()
                DayCell(
                    here, if (done.isEmpty()) null else done.joinToString(", ") { it.title }, here == day, here == today,
                    if (Sport.GYM in sports) MaterialTheme.colorScheme.background else if (done.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    done.isNotEmpty(), { chosen = if (here == day) null else here.toString() }, raised = Sport.SWIM in sports,
                ) { if (done.isNotEmpty()) Mark(sports, 38.dp) }
            }
        }
        val sports = all.map { it.session.sport }.distinct().sorted()
        if (sports.size > 1) item("key") {
            Row(Modifier.padding(start = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                sports.forEach { sport ->
                    Mark(setOf(sport), 18.dp, hasNumber = false)
                    Text(sport.one.replaceFirstChar(Char::uppercase), Modifier.padding(end = 12.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (day != null) item("day") {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                OneLine(day.format(WHOLE_DAY), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, align = TextAlign.Start)
                TextButton({ chosen = null }) { Text("Whole month") }
            }
        }
        items(if (day == null) same else same.filter { it.session.day == day }.asReversed(), key = { it.session.id }) { PastCard(it) { open(it.session.id) } }
    }
}

/** The way to what is before and after, around what is shown. */
@Composable
fun Steps(title: String, note: String, beforeName: String, afterName: String, before: (() -> Unit)?, after: (() -> Unit)?) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    IconButton({ before?.invoke() }, enabled = before != null) { Icon(painterResource(R.drawable.ic_next), beforeName, Modifier.rotate(180f)) }
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        OneLine(title, style = MaterialTheme.typography.titleLarge)
        OneLine(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    IconButton({ after?.invoke() }, enabled = after != null) { Icon(painterResource(R.drawable.ic_next), afterName) }
}

private val Sport.one get() = if (this == Sport.GYM) "workout" else name.lowercase()

private val PastSession.title get() = run?.title ?: session.name

@Composable
private fun PastCard(past: PastSession, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tints = MaterialTheme.tints
    val (run, swim) = past.run to past.swim
    val outing = { seconds: Int, distance: String -> "${past.session.day.short()} · ${clock(seconds.toDouble())} · $distance" }
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Row(Modifier.padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            if (run != null) Badge(run.icon, tints.run, 40.dp) else if (swim != null) Badge(R.drawable.ic_swim, tints.swim, 40.dp) else Badge(R.drawable.ic_workout, tints.gym, 40.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(past.title, style = MaterialTheme.typography.titleMedium)
                Text(if (run != null) outing(run.seconds, distance(run.metres)) else if (swim != null) outing(swim.seconds, swum(swim.metres)) else past.session.summary(past.sets), style = MaterialTheme.typography.bodyMedium)
                val more = if (run != null) listOfNotNull(run.pace, run.heart?.let { "$it bpm" }).joinToString(" · ") else if (swim != null) listOfNotNull(swim.pace, swim.stroke?.label).joinToString(" · ") else past.exercises
                if (more != null) Text(more, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(painterResource(R.drawable.ic_next), null, tint = colors.outline)
        }
    }
}
