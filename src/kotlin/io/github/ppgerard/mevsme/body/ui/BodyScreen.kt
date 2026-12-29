package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.convert
import io.github.ppgerard.mevsme.gym.roughWeight
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.Page

/** What concerns the body and not one sport: its weight. */
@Composable
fun BodyScreen(db: AppDatabase, bar: @Composable () -> Unit, enterWeight: () -> Unit) {
    val weights by remember { db.body().observeWeights() }.collectAsState(null)
    val settings by remember { db.settings().observe() }.collectAsState(null)
    Page("Body", bar = bar) { padding ->
        val all = weights ?: return@Page
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { WeightBlock(all, settings?.unit ?: WeightUnit.KG, enterWeight) }
        }
    }
}

@Composable
private fun WeightBlock(weights: List<BodyWeight>, unit: WeightUnit, enter: () -> Unit) = Block("Body weight", null) {
    if (weights.isEmpty()) Text("Enter it now and then: its curve will show here.", Modifier.padding(top = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    else LineChart(remember(weights, unit) { weights.asReversed().map { it.day to convert(it.weight, it.unit, unit) } }, { roughWeight(it, unit) }, Modifier.padding(top = 8.dp))
    Button(enter, Modifier.padding(top = 12.dp)) { Text("Enter weight") }
}
