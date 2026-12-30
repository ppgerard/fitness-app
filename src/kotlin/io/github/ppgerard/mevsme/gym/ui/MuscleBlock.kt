package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.gym.setsPer
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Bar
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Star

/** What stands face to face in the star: the chest and the back, the shoulders and the legs, the arms and the abs. */
private val AROUND = listOf(MuscleGroup.CHEST_, MuscleGroup.SHOULDERS, MuscleGroup.ARMS, MuscleGroup.BACK, MuscleGroup.LEGS, MuscleGroup.ABS_)

private fun text(weeks: Double?) = { value: Double -> if (weeks == null) formatWeight(value) else String.format(language.locale, "%.1f", value) }

/** How the sets are shared between the muscle groups, as a star: a group left behind is a dent. */
@Composable
fun BalanceBlock(sets: List<Planned>, muscles: Map<Long, List<ExerciseMuscle>>, weeks: Double? = null) {
    val counts = setsPer(sets, muscles) { it.group }
    Block(tr("Balance", "Équilibre"), tr("Sets for each muscle group", "Séries pour chaque groupe musculaire") + (if (weeks == null) "" else tr(", per week", ", par semaine")) + tr(". The rounder the shape, the more even the split.", ". Plus la forme est ronde, plus la répartition est équilibrée.")) {
        Star(AROUND.map { it.label to (counts[it] ?: 0.0) / (weeks ?: 1.0) }, text(weeks), Modifier.padding(top = 12.dp))
    }
}

private val HOW get() = tr("A set counts 1 for a primary muscle, ½ for a secondary one.", "Une série compte 1 pour un muscle principal, ½ pour un secondaire.")

/**
 * The sets of each muscle, done or planned, always in the same order, from the chest to the calves: two of them compare at a glance.
 * A muscle left out shows, except with [onlyWorked]. Over some [weeks], it is what they make per week.
 */
@Composable
fun MuscleBlock(sets: List<Planned>, muscles: Map<Long, List<ExerciseMuscle>>, title: String, note: String? = null, weeks: Double? = null, onlyWorked: Boolean = false) {
    val counts = setsPer(sets, muscles) { it }.mapValues { it.value / (weeks ?: 1.0) }
    val primary = sets.flatMap { muscles[it.exerciseId].orEmpty() }.filter { it.isPrimary }.map { it.muscle }.toSet()
    val most = maxOf(10.0, counts.values.maxOrNull() ?: 0.0) // one set alone does not fill the width
    val text = text(weeks)
    val groups = MuscleGroup.entries.map { group -> group.muscles.filter { !onlyWorked || it in counts } }.filter { it.isNotEmpty() }
    Block(title, listOfNotNull(note, HOW).joinToString(" ")) {
        BodyMap(primary, counts.keys - primary, Modifier.fillMaxWidth().height(170.dp).padding(vertical = 12.dp))
        groups.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            group.forEach { muscle -> (counts[muscle] ?: 0.0).let { Bar(muscle.label, (it / most).toFloat(), text(it)) } }
        }
    }
}
