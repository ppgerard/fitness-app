package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.PastSession
import io.github.ppgerard.mevsme.gym.SetCount
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.gym.monday
import io.github.ppgerard.mevsme.gym.setsPerMuscle
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.OneLine
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/** One week at a time, from the first workout to this week. */
@Composable
fun Weeks(gym: GymDao, past: List<PastSession>) {
    val counts by remember { gym.observeSetCounts() }.collectAsState(null)
    val muscles = rememberMuscles(gym)
    val thisWeek = LocalDate.now().monday
    var ago by rememberSaveable { mutableIntStateOf(0) }
    val monday = thisWeek.minusWeeks(ago.toLong())
    val first = past.minOf { it.session.day }.monday
    val done = counts?.filter { it.day.monday == monday } ?: return

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp, 8.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            IconButton({ ago++ }, enabled = monday > first) { Icon(painterResource(R.drawable.ic_next), "Week before", Modifier.rotate(180f)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(when (ago) { 0 -> "This week"; 1 -> "Last week"; else -> "$ago weeks ago" }, style = MaterialTheme.typography.titleLarge)
                Text("${monday.format(DAY)} – ${monday.plusDays(6).format(DAY)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton({ ago-- }, enabled = ago > 0) { Icon(painterResource(R.drawable.ic_next), "Week after") }
        }
        val sessions = past.filter { it.session.day.monday == monday }
        Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(Modifier.padding(8.dp, 16.dp)) {
                Total(if (sessions.size == 1) "Workout" else "Workouts", "${sessions.size}")
                Total("Time", sessions.fold(Duration.ZERO) { sum, it -> sum + Duration.between(it.session.startedAt, it.session.endedAt!!) }.text(), 1.6f)
                Total("Sets", "${sessions.sumOf { it.sets }}")
            }
        }
        MuscleBlock(done, muscles)
    }
}

/** A number of the week, large, and what it counts. */
@Composable
private fun RowScope.Total(label: String, value: String, weight: Float = 1f) = Column(Modifier.weight(weight).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
    OneLine(value, style = MaterialTheme.typography.headlineSmall)
    OneLine(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The sets of each muscle, always in the same order, from the chest to the calves: two weeks compare at a glance, and a muscle left out shows. */
@Composable
private fun MuscleBlock(done: List<SetCount>, muscles: Map<Long, List<ExerciseMuscle>>) {
    val sets = setsPerMuscle(done, muscles)
    val worked = done.flatMap { muscles[it.exerciseId].orEmpty() }
    val primary = worked.filter { it.isPrimary }.map { it.muscle }.toSet()
    val most = maxOf(10.0, sets.values.maxOrNull() ?: 0.0) // one set alone does not fill the width
    Block("Sets per muscle", "A set counts 1 for a primary muscle, ½ for a secondary one.") {
        BodyMap(primary, sets.keys - primary, Modifier.fillMaxWidth().height(170.dp).padding(vertical = 12.dp))
        MuscleGroup.entries.forEach { group ->
            group.muscles.forEach { muscle -> Bar(muscle.label, sets[muscle] ?: 0.0, most) }
            if (group != MuscleGroup.entries.last()) Spacer(Modifier.height(10.dp))
        }
    }
}

/** A bar and its number: the length of a full one is [most]. */
@Composable
private fun Bar(label: String, value: Double, most: Double) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    val colors = MaterialTheme.colorScheme
    val part = (value / most).toFloat()
    Text(label, Modifier.width(100.dp), if (value > 0) colors.onSurface else colors.onSurfaceVariant, TextAutoSize.StepBased(8.sp, 14.sp, 1.sp), maxLines = 1)
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        if (part > 0) Box(Modifier.weight(part).height(14.dp).background(colors.primary, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)))
        // The number has a fixed width: else the bars would not share one scale.
        Text(formatWeight(value), Modifier.width(44.dp).padding(start = 6.dp), if (value > 0) colors.onSurface else colors.onSurfaceVariant, fontWeight = if (value > 0) FontWeight.Bold else null, maxLines = 1)
        if (part < 1) Spacer(Modifier.weight(1 - part))
    }
}
