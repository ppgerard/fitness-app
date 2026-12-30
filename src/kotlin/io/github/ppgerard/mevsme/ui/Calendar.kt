package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** The days of a month, by week from Monday. Null for those of the months around it. */
fun YearMonth.weeks(): List<List<LocalDate?>> =
    (List(atDay(1).dayOfWeek.value - 1) { null } + (1..lengthOfMonth()).map { atDay(it) }).chunked(7).map { it + List(7 - it.size) { null } }

/** A month. The [marked] days, with what was done, are full circles that open; today has an outline. */
@Composable
fun MonthCalendar(month: YearMonth, marked: Map<LocalDate, String>, today: LocalDate, open: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.clearAndSetSemantics {}) {
                DayOfWeek.entries.forEach {
                    Text(it.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), Modifier.weight(1f), colors.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
            month.weeks().forEach { week -> Row {
                week.forEach { day -> Box(Modifier.weight(1f).padding(vertical = 2.dp), Alignment.Center) { if (day != null) {
                    val done = marked[day]
                    val shape = Modifier.size(34.dp).clip(CircleShape)
                    Box(
                        when {
                            done != null -> shape.background(colors.primary).clickable { open(day) }.clearAndSetSemantics { contentDescription = "${day.dayOfMonth} ${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}: $done"; onClick { open(day); true } }
                            else -> shape
                        }.then(if (day == today) Modifier.border(2.dp, if (done != null) colors.onSurface else colors.outline, CircleShape) else Modifier),
                        Alignment.Center,
                    ) {
                        Text("${day.dayOfMonth}", color = if (done != null) colors.onPrimary else colors.onSurfaceVariant, fontWeight = if (done != null) FontWeight.Bold else null, style = MaterialTheme.typography.bodyMedium)
                    }
                } } }
            } }
        }
    }
}
