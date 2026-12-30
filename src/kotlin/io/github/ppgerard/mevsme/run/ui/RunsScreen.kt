package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.run.Run
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.watch.WatchImport
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.ui.OutingCard
import io.github.ppgerard.mevsme.watch.ui.OutingsScreen
import io.github.ppgerard.mevsme.watch.ui.RUNS

/** The icon of a run on the road, or on a trail. */
val Run.icon get() = if (isTrail) R.drawable.ic_trail else R.drawable.ic_run

@Composable
fun RunsScreen(db: AppDatabase, import: WatchImport, write: Write, frame: Frame, setUp: (() -> Unit)?, tell: () -> Unit, open: (Long) -> Unit, openPaces: () -> Unit) {
    val runs by remember { db.run().observeRuns() }.collectAsState(null)
    OutingsScreen(RUNS, runs, import, frame, setUp, tell, { RunTheme(it) }, { Progress(db, it, write, open, openPaces) }) { past ->
        val run = past.run
        val color = MaterialTheme.colorScheme.primary
        OutingCard(RUNS, past, { open(past.session.id) }, {
            Box(Modifier.size(68.dp).background(color.copy(alpha = 0.1f), MaterialTheme.shapes.small), Alignment.Center) {
                val outline = run.outline
                if (outline.isNullOrEmpty()) Icon(painterResource(run.icon), null, Modifier.size(28.dp), color) else Thumbnail(outline, Modifier.fillMaxSize())
            }
        }) {
            Text(listOfNotNull(clock(run.seconds.toDouble()), run.pace, run.heart?.let { "$it bpm" }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            if (run.isTrail) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_trail), null, Modifier.size(16.dp), color)
                Text(listOfNotNull("Trail", run.ascent?.let { tr("$it m of climb", "$it m de dénivelé") }).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
