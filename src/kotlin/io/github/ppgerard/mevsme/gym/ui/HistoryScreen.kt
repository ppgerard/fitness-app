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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.PastSession
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.run.clock
import io.github.ppgerard.mevsme.run.distance
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.MonthCalendar
import io.github.ppgerard.mevsme.ui.MonthTitle
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Segments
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

/** What was done, of all sports, by month, and what it adds up to, by week. */
@Composable
fun HistoryScreen(gym: GymDao, bar: @Composable () -> Unit, open: (Long) -> Unit) {
    val past by remember { gym.observePast() }.collectAsState(null)
    var weeks by rememberSaveable { mutableStateOf(false) }
    Page("History", bar = bar) { padding ->
        val all = past ?: return@Page
        if (all.isEmpty()) Empty(R.drawable.ic_history, "No workout done yet", "Each workout you finish is kept here, and each run you import. You can open it, correct it or delete it.", Modifier.padding(padding))
        else Column(Modifier.padding(padding)) {
            Box(Modifier.padding(horizontal = 16.dp)) { Segments(listOf(false, true), weeks, { if (it) "Weeks" else "Months" }) { weeks = it } }
            if (weeks) Weeks(gym, all) else Months(all, open)
        }
    }
}

@Composable
private fun Months(all: List<PastSession>, open: (Long) -> Unit) =
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        all.groupBy { YearMonth.from(it.session.day) }.forEach { (month, sessions) ->
            item("$month") { MonthTitle(month, sessions.partition { it.run == null }.let { (gym, runs) -> listOfNotNull(count(gym.size, "workout").takeIf { gym.isNotEmpty() }, count(runs.size, "run").takeIf { runs.isNotEmpty() }).joinToString(" · ") }) }
            item("$month calendar") {
                val days = sessions.asReversed().groupBy { it.session.day } // two on one day: the first one opens
                MonthCalendar(month, days.mapValues { (_, same) -> same.joinToString(", ") { it.session.name } }, LocalDate.now()) { open(days.getValue(it).first().session.id) }
            }
            items(sessions, key = { it.session.id }) { PastCard(it) { open(it.session.id) } }
        }
    }

@Composable
private fun PastCard(past: PastSession, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            val run = past.run
            Icon(painterResource(if (run == null) R.drawable.ic_workout else R.drawable.ic_run), null, tint = colors.primary)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(past.session.name, style = MaterialTheme.typography.titleMedium)
                Text(if (run == null) past.session.summary(past.sets) else "${past.session.day.short()} · ${clock(run.seconds.toDouble())} · ${distance(run.metres)}", style = MaterialTheme.typography.bodyMedium)
                (if (run == null) past.exercises else listOfNotNull(run.pace, run.heart?.let { "$it bpm" }).joinToString(" · "))?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            }
            Icon(painterResource(R.drawable.ic_next), null, tint = colors.outline)
        }
    }
}
