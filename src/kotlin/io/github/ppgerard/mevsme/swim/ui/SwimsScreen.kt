package io.github.ppgerard.mevsme.swim.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.swim.PastSwim
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.swim.pace
import io.github.ppgerard.mevsme.swim.pace100
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Badge
import io.github.ppgerard.mevsme.ui.Chips
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.SwimTheme
import io.github.ppgerard.mevsme.watch.WatchImport
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.ui.Bests
import io.github.ppgerard.mevsme.watch.ui.OutingCard
import io.github.ppgerard.mevsme.watch.ui.OutingsScreen
import io.github.ppgerard.mevsme.watch.ui.SWIMS
import io.github.ppgerard.mevsme.watch.ui.WeeksBlock

@Composable
fun SwimsScreen(db: AppDatabase, import: WatchImport, frame: Frame, setUp: (() -> Unit)?, tell: () -> Unit, open: (Long) -> Unit) {
    val swims by remember { db.swim().observeSwims() }.collectAsState(null)
    OutingsScreen(SWIMS, swims, import, frame, setUp, tell, { SwimTheme(it) }, { Progress(db, it, open) }) { past ->
        val swim = past.swim
        OutingCard(SWIMS, past, { open(past.session.id) }, { Badge(R.drawable.ic_swim, MaterialTheme.colorScheme.primary, 48.dp) }) {
            Text("${clock(swim.seconds.toDouble())} · ${swim.pace}", style = MaterialTheme.typography.bodyMedium)
            Text(swim.stroke?.label ?: tr("Stroke not chosen", "Style non choisi"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** What the swims say together: the weeks, and the best times of one stroke. */
@Composable
private fun Progress(db: AppDatabase, swims: List<PastSwim>, open: (Long) -> Unit) {
    val name = { stroke: Stroke? -> stroke?.label ?: tr("Not chosen", "Non choisi") }
    val all by remember { db.swim().observeBests() }.collectAsState(emptyList())
    val strokes = all.map { it.stroke }.distinct().sortedBy { it?.ordinal ?: Stroke.entries.size }.map(name)
    var picked by rememberSaveable { mutableStateOf("") }
    val stroke = picked.takeIf { it in strokes } ?: name(swims.first().swim.stroke).takeIf { it in strokes } ?: strokes.firstOrNull() // the last one swum at first
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp, 10.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
        WeeksBlock(SWIMS, swims, LocalToday.current)
        if (stroke != null) Bests(
            SWIMS, tr("The fastest whole lengths of any swim. A rest between two of them counts in the time.", "Les longueurs entières les plus rapides de toutes tes nages. Un repos entre deux compte dans le temps."), all.filter { name(it.stroke) == stroke }.map { it.best },
            { "$it m" }, { pace100(it.seconds / it.metres * 100) }, open,
        ) { if (strokes.size > 1) Chips(strokes, stroke, { it }) { picked = it } else Text(if (stroke == name(null)) tr("Stroke not chosen", "Style non choisi") else stroke, Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold) }
    }
}
