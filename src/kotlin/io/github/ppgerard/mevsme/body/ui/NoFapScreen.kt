package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.Relapse
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.Steps
import io.github.ppgerard.mevsme.gym.ui.count
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayCell
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.MonthCalendar
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** The days since the last relapse, large. */
@Composable
fun DaysSince(relapses: List<Relapse>, today: LocalDate) {
    val last = relapses.maxOfOrNull { it.day }
    if (last == null) Text("Log the last relapse: the days count from it.", Modifier.padding(top = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    else Row(Modifier.padding(top = 12.dp)) { Total("since the last relapse, ${last.long()}", count(ChronoUnit.DAYS.between(last, today).toInt(), "day"), style = MaterialTheme.typography.displayMedium) }
}

/** The days since the last relapse, and the calendar of all of them. A tap on a day chooses it: a relapse is logged or removed there. */
@Composable
fun NoFapScreen(db: AppDatabase, write: Write, back: () -> Unit) {
    val stored by remember { db.body().observeRelapses() }.collectAsState(null)
    val today = LocalToday.current
    var chosen by rememberSaveable(today) { mutableStateOf(today) }
    var ago by rememberSaveable { mutableIntStateOf(0) }
    val relapses = stored ?: return
    val days = remember(relapses) { relapses.map { it.day }.toSet() }
    val first = days.minOrNull()
    val month = YearMonth.from(today).minusMonths(ago.toLong())
    Page("No fap", back) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
            Block("Days without", null, R.drawable.ic_shield) { DaysSince(relapses, today) }
            Steps(month.format(MONTH), count(days.count { YearMonth.from(it) == month }, "relapse"), "Month before", "Month after", { ago++ }, { ago--; Unit }.takeIf { ago > 0 })
            MonthCalendar(month) { day ->
                val relapse = day in days
                val without = first != null && day > first && day <= today && !relapse
                DayCell(
                    day, if (day > today) null else if (relapse) "relapse" else if (without) "without" else "nothing logged", day == chosen, day == today,
                    if (relapse) MaterialTheme.colorScheme.onPrimary else if (without) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, relapse, { chosen = day },
                ) { if (relapse || without) RelapseMark(relapse, if (relapse) 38.dp else 30.dp) }
            }
            if (days.isNotEmpty()) Row(Modifier.padding(start = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                listOf(true to "Relapse", false to "Day without").forEach { (relapse, name) ->
                    RelapseMark(relapse, if (relapse) 18.dp else 14.dp)
                    Text(name, Modifier.padding(end = 12.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            val name = if (chosen == today) "today" else "on ${chosen.long()}"
            if (chosen in days) OutlinedButton({ write { db.body().delete(Relapse(chosen)) } }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Remove the relapse $name") }
            else Button({ write { db.body().save(Relapse(chosen)) } }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Log a relapse $name") }
        }
    }
}

/** A relapse is a full dark disc (light in the dark theme), a day without is a smaller, pale one. */
@Composable
private fun RelapseMark(relapse: Boolean, size: Dp) {
    val color = if (relapse) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    Canvas(Modifier.size(size)) { drawCircle(color) }
}
