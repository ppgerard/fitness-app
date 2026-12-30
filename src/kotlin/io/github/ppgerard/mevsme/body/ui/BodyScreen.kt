package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.body.BodyWeight
import io.github.ppgerard.mevsme.body.label
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.convert
import io.github.ppgerard.mevsme.gym.roughWeight
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.DayChart
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import kotlinx.coroutines.flow.flowOf

/** What concerns the body and not one sport: its weight, and its pains by body part. */
@Composable
fun BodyScreen(db: AppDatabase, write: Write, frame: Frame, enterWeight: () -> Unit, notePain: () -> Unit, openPain: (Long) -> Unit, openNoFap: () -> Unit) {
    val body = db.body()
    val weights by remember { body.observeWeights() }.collectAsState(null)
    val settings by remember { db.settings().observe() }.collectAsState(null)
    val pains by remember { body.observePains() }.collectAsState(null)
    val answers by remember { body.observeAnswers() }.collectAsState(emptyList())
    val last by remember { db.gym().observeLastFinished() }.collectAsState(null)
    val questions by remember(last) { last?.let { body.observeQuestions(it) } ?: flowOf(emptyList()) }.collectAsState(emptyList())
    val relapses by remember { body.observeRelapses() }.collectAsState(emptyList())
    Page("Body", frame = frame) { padding ->
        val all = weights ?: return@Page
        val noted = pains ?: return@Page
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { WeightBlock(all, settings?.unit ?: WeightUnit.KG, enterWeight) }
            if (settings?.showNoFap == true) item {
                Block("No fap", null) {
                    DaysSince(relapses, LocalToday.current)
                    Button(openNoFap, Modifier.padding(top = 12.dp)) { Text("Calendar") }
                }
            }
            item {
                Block("Pain and injuries", if (noted.isEmpty()) "After each workout, run and swim, the app asks if a pain noted here came back, until it is resolved." else null) {
                    Button(notePain, Modifier.padding(top = 12.dp)) { Text("Note a pain") }
                }
            }
            // The body parts that hurt now come first, then the last ones that did.
            noted.groupBy { it.part }.entries.sortedWith(compareBy({ (_, same) -> same.all { it.resolvedOn != null } }, { (_, same) -> -same.maxOf { it.start }.toEpochDay() })).forEach { (part, same) ->
                item(part.name) { Text(part.label, Modifier.padding(4.dp, 12.dp, 4.dp, 0.dp), style = MaterialTheme.typography.titleLarge) }
                items(same.sortedBy { it.resolvedOn != null }, key = { it.id }) { pain ->
                    PainCard(pain, answers.filter { it.painId == pain.id }, questions.find { it.pain.id == pain.id && pain.resolvedOn == null }, body, write) { openPain(pain.id) }
                }
            }
        }
    }
}

@Composable
private fun WeightBlock(weights: List<BodyWeight>, unit: WeightUnit, enter: () -> Unit) = Block("Body weight", null) {
    if (weights.isEmpty()) Text("Enter it now and then: its curve will show here.", Modifier.padding(top = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    else DayChart(remember(weights, unit) { weights.asReversed().map { it.day to convert(it.weight, it.unit, unit) } }, { roughWeight(it, unit) }, Modifier.padding(top = 12.dp)) { listOf("Lowest" to it.min(), "Highest" to it.max()) }
    Button(enter, Modifier.padding(top = 12.dp)) { Text("Enter weight") }
}
