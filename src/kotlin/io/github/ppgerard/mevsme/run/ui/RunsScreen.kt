package io.github.ppgerard.mevsme.run.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.RunImport
import io.github.ppgerard.mevsme.run.clock
import io.github.ppgerard.mevsme.run.distance
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.ui.BigButton
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.MonthTitle
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import java.time.YearMonth

/** The runs, by month, and what they say together. They come from the files of the watch. */
@Composable
fun RunsScreen(db: AppDatabase, import: RunImport, write: Write, bar: @Composable () -> Unit, open: (Long) -> Unit, openPaces: () -> Unit) {
    val runs by remember { db.run().observeRuns() }.collectAsState(null)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { import.read(it) }
    var progress by rememberSaveable { mutableStateOf(false) }
    val button = @Composable { if (!progress) BigButton(if (import.busy) "Reading..." else "Import", "Import runs") { if (!import.busy) pick.launch(arrayOf("*/*")) } }
    Page("Running", bar = bar, button = button) { padding ->
        val all = runs ?: return@Page
        if (all.isEmpty()) Empty(
            R.drawable.ic_run, "No run yet",
            "In the Suunto app, open a run, then the three dots, and export it as a FIT file. Share it with MeVsMe, or save it and tap Import.", Modifier.padding(padding),
        ) else Column(Modifier.padding(padding)) {
            Box(Modifier.padding(horizontal = 16.dp)) { Segments(listOf(false, true), progress, { if (it) "Progress" else "Runs" }) { progress = it } }
            if (progress) Progress(db, all, write, open, openPaces) else Months(all, open)
        }
    }
}

@Composable
private fun Months(all: List<PastRun>, open: (Long) -> Unit) {
    val list = rememberLazyListState()
    // A new run shows, even when the list was lower. Coming back from a run, the list keeps its place.
    val newest = all.first().session.id
    var seen by rememberSaveable { mutableLongStateOf(newest) }
    LaunchedEffect(newest) { if (seen != newest) { list.scrollToItem(0); seen = newest } }
    LazyColumn(state = list, contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        all.groupBy { YearMonth.from(it.session.day) }.forEach { (month, same) ->
            item("$month") { MonthTitle(month, distance(same.sumOf { it.run.metres })) }
            items(same, key = { it.session.id }) { RunCard(it) { open(it.session.id) } }
        }
    }
}

@Composable
private fun RunCard(past: PastRun, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val run = past.run
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(distance(run.metres), style = MaterialTheme.typography.titleMedium)
                Text(listOfNotNull(clock(run.seconds.toDouble()), run.pace, run.heart?.let { "$it bpm" }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                Text(past.session.day.long(), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_next), null, tint = colors.outline)
        }
    }
}
