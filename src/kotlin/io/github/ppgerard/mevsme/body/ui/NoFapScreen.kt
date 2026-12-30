package io.github.ppgerard.mevsme.body.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.GOALS
import io.github.ppgerard.mevsme.body.Goal
import io.github.ppgerard.mevsme.body.Relapse
import io.github.ppgerard.mevsme.body.Streak
import io.github.ppgerard.mevsme.body.days
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.count
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayCell
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.MonthCalendar
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Ring
import io.github.ppgerard.mevsme.ui.Slides
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.Stats
import io.github.ppgerard.mevsme.ui.Steps
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.ui.rememberSlides
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** "3 days to 2 weeks". */
val Streak.toNext get() = "${(next.days - now).days()} to ${next.name}"

/** In the section Body: the days, the next goal, and the way to the rest. */
@Composable
fun NoFapBlock(relapses: List<Relapse>, open: () -> Unit, openUrge: () -> Unit) = Block("No fap", null, R.drawable.ic_shield) {
    val today = LocalToday.current
    val streak = remember(relapses, today) { if (relapses.isEmpty()) null else Streak(relapses, today) }
    if (streak == null) Text("Count your days, and get help when it is hard.", Modifier.padding(top = 8.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    else Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        DaysRing(streak, large = false)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(streak.toNext, style = MaterialTheme.typography.titleMedium)
            Text(streak.message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(12.dp)) {
        Button(open, Modifier.weight(1f)) { Text(if (streak == null) "Start" else "Open") }
        if (streak != null) OutlinedButton(openUrge, Modifier.weight(1f)) { OneLine("I feel an urge") }
    }
}

/** The days since the last relapse, in a ring that is full at the next goal. */
@Composable
private fun DaysRing(streak: Streak, large: Boolean) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val part by animateFloatAsState(if (shown) streak.now.toFloat() / streak.next.days else 0f, tween(700))
    Box(Modifier.clearAndSetSemantics { contentDescription = "${streak.now.days()} since the last relapse, ${streak.last.long()}" }) {
        Ring(part, if (large) 204.dp else 76.dp, if (large) 16.dp else 8.dp) {
            Column(Modifier.padding(if (large) 28.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                OneLine("${streak.now}", style = if (large) MaterialTheme.typography.displayLarge.let { it.copy(fontSize = it.fontSize * 1.4f, lineHeight = it.lineHeight * 1.3f) } else MaterialTheme.typography.headlineMedium)
                if (large) OneLine(if (streak.now == 1) "day" else "days", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** What keeps you going: the days, the next goal, your own reason, what you already reached. Below, the calendar: a tap on a day chooses it, and a relapse is logged or removed there. */
@Composable
fun NoFapScreen(db: AppDatabase, write: Write, back: () -> Unit, openUrge: () -> Unit) {
    val stored by remember { db.body().observeRelapses() }.collectAsState(null)
    val saved by remember { db.settings().observe() }.collectAsState(null)
    val today = LocalToday.current
    val relapses = stored ?: return
    val settings = saved ?: return
    val streak = remember(relapses, today) { if (relapses.isEmpty()) null else Streak(relapses, today) }
    Page("No fap", back) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
            if (streak == null) Block("Your first day", "Start from today. If you already hold for some time, choose the day of your last relapse in the calendar below, and log it: your days count from there.", R.drawable.ic_shield) {
                Button({ write { db.body().save(Relapse(today)) } }, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text("Start today") }
            } else {
                Days(streak, settings.urgesHeld)
                Button(openUrge, Modifier.fillMaxWidth().height(52.dp)) { Text("I feel an urge") }
            }
            Reason(settings.noFapReason) { text -> write { db.settings().edit { it.copy(noFapReason = text) } } }
            if (streak != null) Goals(streak)
            RelapseCalendar(relapses, today, write, db)
        }
    }
}

@Composable
private fun Days(streak: Streak, urges: Int) = Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
    Column(Modifier.padding(16.dp, 22.dp, 16.dp, 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        DaysRing(streak, large = true)
        Text(streak.toNext, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleLarge)
        Text(streak.message, Modifier.padding(16.dp, 4.dp), MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Stats(
            listOfNotNull(
                Stat(if (streak.isRecord) "Longest: now" else "Longest", streak.longest.days()),
                if (streak.recent > 0) Stat("Held, of the last ${streak.recent}", streak.held.days()) else null,
                if (urges > 0) Stat(if (urges == 1) "Urge held" else "Urges held", "$urges") else null,
            ), Modifier.padding(top = 18.dp),
        )
    }
}

/** What was reached once stays, even after a relapse: a full disc with a check mark. The next one is a ring that fills up. */
@Composable
private fun Goals(streak: Streak) = Block("Goals", "What you reached stays yours, even after a relapse.", R.drawable.ic_trophy) {
    // After a year, the last one shown is the next year.
    val goals = if (streak.next in GOALS) GOALS else GOALS.drop(1) + streak.next
    Column(Modifier.padding(top = 14.dp), Arrangement.spacedBy(14.dp)) { goals.chunked(3).forEach { line -> Row { line.forEach { goal -> GoalMark(goal, streak, Modifier.weight(1f)) } } } }
}

@Composable
private fun GoalMark(goal: Goal, streak: Streak, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val reached = goal.days <= streak.longest
    val isNext = goal == streak.next
    Column(modifier.clearAndSetSemantics { contentDescription = "${goal.name}: " + if (reached) "reached" else if (isNext) "next" else "to come" }, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        if (reached) Box(Modifier.size(52.dp).background(colors.primary, CircleShape), Alignment.Center) { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(28.dp), colors.onPrimary) }
        else Ring(if (isNext) streak.now.toFloat() / goal.days else 0f, 52.dp, 5.dp) { OneLine("${goal.days}", Modifier.width(32.dp), colors.onSurfaceVariant, MaterialTheme.typography.labelLarge) }
        OneLine(goal.name, color = if (reached || isNext) colors.onSurface else colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall.let { if (isNext) it.copy(fontWeight = FontWeight.Bold) else it })
    }
}

/** A relapse can be logged up to ten years ago. */
private const val MONTHS = 120

/** The days held make a chain. A relapse is a gap in it, with an empty ring. */
@Composable
private fun RelapseCalendar(relapses: List<Relapse>, today: LocalDate, write: Write, db: AppDatabase) {
    var chosen by rememberSaveable(today) { mutableStateOf(today) }
    val now = YearMonth.from(today)
    val slides = rememberSlides(MONTHS, now)
    val colors = MaterialTheme.colorScheme
    val days = remember(relapses) { relapses.map { it.day }.toSet() }
    val first = days.minOrNull()
    val held = { day: LocalDate -> first != null && day > first && day <= today && day !in days }
    val month = now.minusMonths(slides.ago.toLong())
    Steps(month.format(MONTH), (1..month.lengthOfMonth()).count { held(month.atDay(it)) }.let { "${it.days()} held" }, "Month before", "Month after", slides)
    Slides(slides) { ago -> MonthCalendar(now.minusMonths(ago.toLong()), gap = 0.dp) { day ->
        val relapse = day in days
        DayCell(
            day, if (day > today) null else if (relapse) "relapse" else if (held(day)) "held" else "nothing logged", day == chosen, day == today,
            if (held(day)) colors.onPrimary else colors.onSurfaceVariant, held(day), { chosen = day },
        ) {
            if (relapse) Canvas(Modifier.size(30.dp)) { drawCircle(colors.outline, (size.width - 2.dp.toPx()) / 2, style = Stroke(2.dp.toPx())) }
            if (held(day)) Chain(starts = day.dayOfWeek == DayOfWeek.MONDAY || day.dayOfMonth == 1 || !held(day.minusDays(1)), ends = day.dayOfWeek == DayOfWeek.SUNDAY || day.dayOfMonth == day.lengthOfMonth() || !held(day.plusDays(1)))
        }
    } }
    val name = if (chosen == today) "today" else "on ${chosen.long()}"
    if (chosen in days) OutlinedButton({ write { db.body().delete(Relapse(chosen)) } }, Modifier.fillMaxWidth()) { Text("Remove the relapse $name") }
    else OutlinedButton({ write { db.body().save(Relapse(chosen)) } }, Modifier.fillMaxWidth()) { Text("Log a relapse $name") }
}

/** One link of the chain, round where the chain [starts] and [ends]. */
@Composable
private fun Chain(starts: Boolean, ends: Boolean) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(30.dp)) {
        val round = CornerRadius(size.height / 2)
        val left = if (starts) round else CornerRadius.Zero
        val right = if (ends) round else CornerRadius.Zero
        drawPath(Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, left, right, right, left)) }, color)
    }
}

/** Your own words, large. They are written on the spot. */
@Composable
private fun Reason(now: String, save: (String) -> Unit) = Block("Why I do it", if (now.isEmpty()) "Write your reason. You will read it again here, and when it is hard." else null, R.drawable.ic_heart) {
    var writing by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable(now) { mutableStateOf(now) }
    if (writing) OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("In your own words") }, minLines = 2, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
    else if (now.isNotEmpty()) Text(now, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge)
    TextButton({ if (writing) save(text.trim()); writing = !writing }, Modifier.align(Alignment.End)) { Text(if (writing) "Save" else if (now.isEmpty()) "Write it" else "Change") }
}
