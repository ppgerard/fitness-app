package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.ui.PainLine
import io.github.ppgerard.mevsme.body.ui.PainQuestions
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.gym.ui.DeleteButton
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.Track
import io.github.ppgerard.mevsme.run.Vma
import io.github.ppgerard.mevsme.run.clock
import io.github.ppgerard.mevsme.run.distance
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.step
import io.github.ppgerard.mevsme.run.summary
import io.github.ppgerard.mevsme.run.title
import io.github.ppgerard.mevsme.run.track
import io.github.ppgerard.mevsme.ui.Badge
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.ROUND_TIMES
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.marks
import io.github.ppgerard.mevsme.ui.ticks
import io.github.ppgerard.mevsme.ui.tints
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map

private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)
private val HOUR = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val HERO = 340.dp
/** The sheet with the numbers covers the bottom of the map. */
private val OVER = 28.dp

/** One run: its map and its totals at once, then its details, read from its file. */
@Composable
fun RunScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, openMap: () -> Unit, notePain: () -> Unit, openPain: (Long) -> Unit) = RunTheme {
    val past by remember { db.run().observeRun(id) }.collectAsState(null)
    val pains by remember { db.body().observePains() }.collectAsState(emptyList())
    val questions by remember { db.body().observeQuestions(id) }.collectAsState(emptyList())
    val showMap by remember { db.settings().observe().map { (it ?: Settings()).showMap } }.collectAsState(null) // null as long as it is not known: nothing is asked to the map before
    val vma = rememberVma(db)
    var deleting by rememberSaveable { mutableStateOf(false) }
    var read by remember { mutableStateOf(false) }
    val track by produceState<Track?>(null, id) { value = db.track(id, ZoneId.systemDefault()); read = true }
    val run = past ?: return@RunTheme
    val scroll = rememberScrollState()
    val clock = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val hasRoute = !run.run.outline.isNullOrEmpty()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(scroll)) {
            if (hasRoute) Box(Modifier.fillMaxWidth().height(HERO + clock).background(MaterialTheme.colorScheme.surfaceVariant)) {
                val known = track
                val map = showMap
                var onMap by remember { mutableStateOf(false) }
                if (known != null && map != null) {
                    RouteMap(known, map, PaddingValues(36.dp, clock + 44.dp, 36.dp, OVER + 36.dp), Modifier.fillMaxSize()) { onMap = it }
                    // Over the map, which would take the finger.
                    Box(Modifier.fillMaxSize().clickable(enabled = onMap, onClickLabel = "Open the map", onClick = openMap))
                    if (onMap) Credit(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = OVER + 4.dp))
                }
            }
            Surface(
                Modifier.fillMaxWidth().offset(y = if (hasRoute) -OVER else 0.dp).padding(top = if (hasRoute) 0.dp else clock + BAR),
                if (hasRoute) RoundedCornerShape(topStart = OVER, topEnd = OVER) else RoundedCornerShape(0.dp), MaterialTheme.colorScheme.background,
            ) {
                Column(Modifier.padding(16.dp, if (hasRoute) 20.dp else 4.dp, 16.dp, 8.dp), Arrangement.spacedBy(10.dp)) {
                    Head(run, track?.let { it.start.atZone(it.zone).format(HOUR) })
                    pains.filter { it.sessionId == id }.forEach { PainLine(it) { openPain(it.id) } }
                    if (questions.isNotEmpty()) PainQuestions(questions, db.body(), write)
                    track?.let { Details(it, vma) { Zones(db, remember(it) { it.hearts() }, null, write) } }
                    if (read) { // not before: the details would push the buttons away from under the finger
                        if (!run.run.isTrail) SixMinutes(run.run) { test -> write { db.run().setTest(id, test) } }
                        TrailSwitch(run.run.isTrail) { trail -> write { db.run().setTrail(id, trail) } }
                        OutlinedButton(notePain, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Note a pain") }
                        DeleteButton("Delete this run") { deleting = true }
                    }
                }
            }
            Box(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
        }
        TopBar(run, if (hasRoute) HERO - BAR - OVER else null, scroll::value, clock, back)
    }
    if (deleting) ConfirmDialog("Delete this run?", "${run.session.day.format(DAY)}, ${run.run.summary}. It can be imported again from its file.", "Delete", { deleting = false }) {
        write { db.gym().delete(run.session) }
        back()
    }
}

private val BAR = 56.dp

/** The way back floats on the map. Once the map has gone up by [until], a bar with the distance is behind it: at once when it is null. */
@Composable
private fun TopBar(run: PastRun, until: Dp?, scrolled: () -> Int, clock: Dp, back: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val limit = with(LocalDensity.current) { (until ?: 0.dp).toPx() }
    val isBar by remember(limit) { derivedStateOf { until == null || scrolled() > limit } }
    Box(Modifier.fillMaxWidth().height(clock + BAR)) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (isBar) 1f else 0f }.background(colors.background))
        Row(Modifier.padding(top = clock).height(BAR).padding(horizontal = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            IconButton(back, Modifier.padding(4.dp).background(if (isBar) Color.Transparent else colors.surfaceContainerLow, CircleShape).size(44.dp)) { Icon(painterResource(R.drawable.ic_back), "Back") }
            if (isBar) Text(if (until == null) run.run.title else "${run.run.title} · ${distance(run.run.metres)}", style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
    }
}

/** What the run is, and its totals: the three that count, then the others. */
@Composable
private fun Head(past: PastRun, hour: String?) = Column(Modifier.padding(4.dp, 0.dp, 4.dp, 6.dp), Arrangement.spacedBy(16.dp)) {
    val run = past.run
    val tints = MaterialTheme.tints
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Badge(run.icon, MaterialTheme.colorScheme.primary, 44.dp)
        Column {
            Text(run.title, style = MaterialTheme.typography.titleLarge)
            Text(past.session.day.format(DAY) + hour?.let { ", $it" }.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val style = MaterialTheme.typography.displaySmall
        Total("Distance", distance(run.metres), 1.1f, style)
        Total("Time", clock(run.seconds.toDouble()), style = style)
        run.pace?.let { Total("Pace", it, 1.2f, style) }
    }
    val climb = run.ascent?.let { Small(R.drawable.ic_height, tints.height, "Climb", "$it m") }
    listOfNotNull(
        climb.takeIf { run.isTrail }, // the first thing asked about a trail
        run.heart?.let { Small(R.drawable.ic_heart, tints.heart, "Heart rate", "$it bpm") }, run.maxHeart?.let { Small(R.drawable.ic_heart, tints.heart, "Highest", "$it bpm") },
        run.cadence?.let { Small(R.drawable.ic_steps, tints.steps, "Step rate", "$it /min") }, run.step?.let { Small(R.drawable.ic_steps, tints.steps, "Step length", step(it)) },
        climb.takeUnless { run.isTrail }, run.calories?.let { Small(R.drawable.ic_bolt, tints.height, "Energy", "$it kcal") },
    ).chunked(3).forEach { line ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            line.forEach { small ->
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(small.icon), null, Modifier.padding(top = 5.dp).size(18.dp), small.tint)
                    Total(small.label, small.value, style = MaterialTheme.typography.titleLarge)
                }
            }
            repeat(3 - line.size) { Box(Modifier.weight(1f)) }
        }
    }
}

private class Small(val icon: Int, val tint: Color, val label: String, val value: String)

@Composable
private fun Details(track: Track, vma: Vma?, zones: @Composable () -> Unit) {
    val tints = MaterialTheme.tints
    Parts(track, vma)
    val moments = remember(track) { track.moments() }
    if (moments.isEmpty()) return
    val place = { metres: Double -> distance(metres) }
    val marks = marks(track.points.last().metres / 1000).map { it * 1000 to if (it == 0.0) "0" else "${it.toInt()} km" }
    val whole = { value: Double -> "${value.roundToInt()}" }
    @Composable
    fun curve(title: String, icon: Int, tint: Color, values: List<Pair<Double, Double>>, unit: String, average: Int?, stats: List<Stat>) {
        if (values.size > 1) Block(title, null, icon, tint) {
            LineChart(values, { whole(it) + unit }, place, marks, Modifier.padding(top = 12.dp), stats, average?.toDouble(), tint, whole, WHOLE)
        }
    }

    val usual = moments.map { it.pace }.sorted()[moments.size / 2]
    // A stop would flatten all the rest: slower than a walk between two efforts, the line leaves at the bottom.
    val slowest = minOf(moments.maxOf { it.pace }, usual * 1.6)
    val mean = track.moving / track.metres * 1000
    Block("Pace", null, R.drawable.ic_pace) {
        LineChart(
            moments.map { it.metres to it.pace }, { clock(it) + " /km" }, place, marks, Modifier.padding(top = 12.dp),
            listOf(Stat("Average", pace(track.metres, track.moving.toDouble())!!, isLine = true), Stat("Fastest", clock(moments.minOf { it.pace }) + " /km")),
            mean, axis = { clock(it) }, scale = ticks(moments.minOf { it.pace }, slowest, ROUND_TIMES), down = true,
        )
    }
    val hearts = moments.mapNotNull { moment -> moment.heart?.let { moment.metres to it.toDouble() } }
    curve("Heart rate", R.drawable.ic_heart, tints.heart, hearts, " bpm", track.heart, listOfNotNull(track.heart?.let { Stat("Average", "$it bpm", isLine = true) }, track.maxHeart?.let { Stat("Highest", "$it bpm") }))
    val steps = moments.mapNotNull { moment -> moment.cadence?.let { moment.metres to it.toDouble() } }
    curve("Step rate", R.drawable.ic_steps, tints.steps, steps, " /min", track.cadence, listOfNotNull(track.cadence?.let { Stat("Average", "$it /min", isLine = true) }, steps.maxOfOrNull { it.second }?.let { Stat("Highest", whole(it) + " /min") }))
    if (hearts.size > 1) zones()
    val heights = moments.mapNotNull { moment -> moment.altitude?.let { moment.metres to it } }
    if (heights.isNotEmpty()) curve("Altitude", R.drawable.ic_height, tints.height, heights, " m", null, listOfNotNull(track.ascent?.let { Stat("Climb", "$it m") }, Stat("Lowest", whole(heights.minOf { it.second }) + " m"), Stat("Highest", whole(heights.maxOf { it.second }) + " m")))
}

@Composable
private fun TrailSwitch(isTrail: Boolean, set: (Boolean) -> Unit) = Block("Trail run", "It counts in your weeks and your zones. It is left out of the best times and the VMA, as the hills slow you down.", R.drawable.ic_trail) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(if (isTrail) "This run is a trail" else "This run is on the road", fontWeight = FontWeight.SemiBold)
        Switch(isTrail, set, Modifier.semantics { contentDescription = "Trail run" })
    }
}
