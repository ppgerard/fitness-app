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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.ui.PainLine
import io.github.ppgerard.mevsme.body.ui.PainQuestions
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.gym.ui.DeleteButton
import io.github.ppgerard.mevsme.run.PastRun
import io.github.ppgerard.mevsme.run.Run
import io.github.ppgerard.mevsme.run.Track
import io.github.ppgerard.mevsme.run.Vma
import io.github.ppgerard.mevsme.run.pace
import io.github.ppgerard.mevsme.run.step
import io.github.ppgerard.mevsme.run.summary
import io.github.ppgerard.mevsme.run.title
import io.github.ppgerard.mevsme.run.track
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Choice
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.ROUND_TIMES
import io.github.ppgerard.mevsme.ui.RunTheme
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.marks
import io.github.ppgerard.mevsme.ui.ticks
import io.github.ppgerard.mevsme.ui.tints
import io.github.ppgerard.mevsme.watch.clock
import io.github.ppgerard.mevsme.watch.distance
import io.github.ppgerard.mevsme.watch.ui.FILE_AGAIN
import io.github.ppgerard.mevsme.watch.ui.Head
import io.github.ppgerard.mevsme.watch.ui.Small
import io.github.ppgerard.mevsme.watch.ui.TOLD_AGAIN
import io.github.ppgerard.mevsme.watch.ui.ToldNote
import io.github.ppgerard.mevsme.watch.ui.hour
import io.github.ppgerard.mevsme.watch.ui.whole
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map

private val HERO = 340.dp
/** The sheet with the numbers covers the bottom of the map. */
private val OVER = 28.dp

/** One run: its map and its totals at once, then its details, read from its file. */
@Composable
fun RunScreen(db: AppDatabase, id: Long, write: Write, back: () -> Unit, openMap: () -> Unit, correct: () -> Unit, notePain: () -> Unit, openPain: (Long) -> Unit) = RunTheme {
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
                    Box(Modifier.fillMaxSize().clickable(enabled = onMap, onClickLabel = tr("Open the map", "Ouvrir la carte"), onClick = openMap))
                    if (onMap) Credit(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = OVER + 4.dp))
                }
            }
            Surface(
                Modifier.fillMaxWidth().offset(y = if (hasRoute) -OVER else 0.dp).padding(top = if (hasRoute) 0.dp else clock + BAR),
                if (hasRoute) RoundedCornerShape(topStart = OVER, topEnd = OVER) else RoundedCornerShape(0.dp), MaterialTheme.colorScheme.background,
            ) {
                Column(Modifier.padding(16.dp, if (hasRoute) 20.dp else 4.dp, 16.dp, 8.dp), Arrangement.spacedBy(10.dp)) {
                    Head(run, track?.let { hour(it.start, it.zone) })
                    pains.filter { it.sessionId == id }.forEach { PainLine(it) { openPain(it.id) } }
                    if (questions.isNotEmpty()) PainQuestions(tr("run", "course"), questions, db.body(), write)
                    track?.let { Details(it, vma) { Zones(db, remember(it) { it.hearts() }, null, write) } }
                    if (read) { // not before: the details would push the buttons away from under the finger
                        if (track == null) ToldNote(tr("run", "course"), correct)
                        AboutRun(run.run, { trail -> write { db.run().setTrail(id, trail) } }, { test -> write { db.run().setTest(id, test) } })
                        OutlinedButton(notePain, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text(tr("Note a pain", "Noter une douleur")) }
                        DeleteButton(tr("Delete this run", "Supprimer cette course")) { deleting = true }
                    }
                }
            }
            Box(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
        }
        TopBar(run, if (hasRoute) HERO - BAR - OVER else null, scroll::value, clock, back)
    }
    if (deleting) ConfirmDialog(tr("Delete this run?", "Supprimer cette course ?"), "${run.session.day.whole()}, ${run.run.summary}. ${if (track == null) TOLD_AGAIN else FILE_AGAIN}", tr("Delete", "Supprimer"), { deleting = false }) {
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
            IconButton(back, Modifier.padding(4.dp).background(if (isBar) Color.Transparent else colors.surfaceContainerLow, CircleShape).size(44.dp)) { Icon(painterResource(R.drawable.ic_back), tr("Back", "Retour")) }
            if (isBar) Text(if (until == null) run.run.title else "${run.run.title} · ${distance(run.run.metres)}", style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
    }
}

@Composable
private fun Head(past: PastRun, hour: String?) {
    val run = past.run
    val tints = MaterialTheme.tints
    val climb = run.ascent?.let { Small(R.drawable.ic_height, tints.height, tr("Climb", "Dénivelé +"), "$it m") }
    Head(
        run.icon, run.title, past.session.day, hour, listOfNotNull(Stat("Distance", distance(run.metres)), Stat(tr("Time", "Temps"), clock(run.seconds.toDouble())), run.pace?.let { Stat(tr("Pace", "Allure"), it) }),
        listOfNotNull(
            climb.takeIf { run.isTrail }, // the first thing asked about a trail
            run.heart?.let { Small(R.drawable.ic_heart, tints.heart, tr("Heart rate", "Fréquence cardiaque"), "$it bpm") }, run.maxHeart?.let { Small(R.drawable.ic_heart, tints.heart, tr("Highest", "Maximale"), "$it bpm") },
            run.cadence?.let { Small(R.drawable.ic_steps, tints.steps, tr("Step rate", "Cadence"), "$it /min") }, run.step?.let { Small(R.drawable.ic_steps, tints.steps, tr("Step length", "Longueur du pas"), step(it)) },
            climb.takeUnless { run.isTrail }, run.calories?.let { Small(R.drawable.ic_bolt, tints.height, tr("Energy", "Énergie"), "$it kcal") },
        ),
    )
}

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
    Block(tr("Pace", "Allure"), null, R.drawable.ic_pace) {
        LineChart(
            moments.map { it.metres to it.pace }, { clock(it) + " /km" }, place, marks, Modifier.padding(top = 12.dp),
            listOf(Stat(tr("Average", "Moyenne"), pace(track.metres, track.moving.toDouble())!!, isLine = true), Stat(tr("Fastest", "Plus rapide"), clock(moments.minOf { it.pace }) + " /km")),
            mean, axis = { clock(it) }, scale = ticks(moments.minOf { it.pace }, slowest, ROUND_TIMES), down = true,
        )
    }
    val hearts = moments.mapNotNull { moment -> moment.heart?.let { moment.metres to it.toDouble() } }
    curve(tr("Heart rate", "Fréquence cardiaque"), R.drawable.ic_heart, tints.heart, hearts, " bpm", track.heart, listOfNotNull(track.heart?.let { Stat(tr("Average", "Moyenne"), "$it bpm", isLine = true) }, track.maxHeart?.let { Stat(tr("Highest", "Maximale"), "$it bpm") }))
    val steps = moments.mapNotNull { moment -> moment.cadence?.let { moment.metres to it.toDouble() } }
    curve(tr("Step rate", "Cadence"), R.drawable.ic_steps, tints.steps, steps, " /min", track.cadence, listOfNotNull(track.cadence?.let { Stat(tr("Average", "Moyenne"), "$it /min", isLine = true) }, steps.maxOfOrNull { it.second }?.let { Stat(tr("Highest", "Maximale"), whole(it) + " /min") }))
    if (hearts.size > 1) zones()
    val heights = moments.mapNotNull { moment -> moment.altitude?.let { moment.metres to it } }
    if (heights.isNotEmpty()) curve("Altitude", R.drawable.ic_height, tints.height, heights, " m", null, listOfNotNull(track.ascent?.let { Stat(tr("Climb", "Dénivelé +"), "$it m") }, Stat(tr("Lowest", "Minimum"), whole(heights.minOf { it.second }) + " m"), Stat(tr("Highest", "Maximale"), whole(heights.maxOf { it.second }) + " m")))
}

/** What you say about a run. The lines are always there and keep their words, so that none moves under the finger. */
@Composable
private fun AboutRun(run: Run, setTrail: (Boolean) -> Unit, setTest: (Boolean) -> Unit) = Block(tr("About this run", "À propos de cette course"), null, R.drawable.ic_flag) {
    TrailChoice(run.isTrail, setTrail)
    run.sixMinutes?.let { metres ->
        Choice(R.drawable.ic_bolt, tr("6-minute test", "Test de 6 minutes"), run.isTest, tr("Your fastest 6 minutes: ${distance(metres)}. If you ran them all out, they give your VMA: ${speed(metres / 100)}.", "Tes 6 minutes les plus rapides : ${distance(metres)}. Si tu les as courues à fond, elles donnent ta VMA : ${speed(metres / 100)}."), enabled = !run.isTrail, set = setTest)
    }
}

@Composable
fun TrailChoice(isTrail: Boolean, set: (Boolean) -> Unit) = Choice(R.drawable.ic_trail, tr("Trail run", "Trail"), isTrail, tr("Left out of the best times and the VMA, as the hills slow you down.", "Ne compte pas dans les meilleurs temps ni la VMA, car les côtes te ralentissent."), set = set)
