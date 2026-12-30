package io.github.ppgerard.mevsme.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.ui.BodyScreen
import io.github.ppgerard.mevsme.body.ui.NoFapScreen
import io.github.ppgerard.mevsme.body.ui.PainForm
import io.github.ppgerard.mevsme.body.ui.PainScreen
import io.github.ppgerard.mevsme.body.ui.UrgeScreen
import io.github.ppgerard.mevsme.body.ui.WeightScreen
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.gym.ui.ExerciseHistoryScreen
import io.github.ppgerard.mevsme.gym.ui.ExercisePage
import io.github.ppgerard.mevsme.gym.ui.ExerciseScreen
import io.github.ppgerard.mevsme.gym.ui.ExercisesScreen
import io.github.ppgerard.mevsme.gym.ui.HistoryScreen
import io.github.ppgerard.mevsme.gym.ui.PickScreen
import io.github.ppgerard.mevsme.gym.ui.ReplaceScreen
import io.github.ppgerard.mevsme.gym.ui.ResumeBar
import io.github.ppgerard.mevsme.gym.ui.RoutineScreen
import io.github.ppgerard.mevsme.gym.ui.RoutinesScreen
import io.github.ppgerard.mevsme.gym.ui.SessionScreen
import io.github.ppgerard.mevsme.gym.ui.WorkoutScreen
import io.github.ppgerard.mevsme.gym.ui.WorkoutsScreen
import io.github.ppgerard.mevsme.run.ui.MapScreen
import io.github.ppgerard.mevsme.run.ui.PacesScreen
import io.github.ppgerard.mevsme.run.ui.RunScreen
import io.github.ppgerard.mevsme.run.ui.RunsScreen
import io.github.ppgerard.mevsme.swim.ui.SwimScreen
import io.github.ppgerard.mevsme.swim.ui.SwimsScreen
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.watch.AutomaticImport
import io.github.ppgerard.mevsme.watch.IntervalsIcu
import io.github.ppgerard.mevsme.watch.WatchImport
import io.github.ppgerard.mevsme.watch.ui.AutomaticImportScreen
import io.github.ppgerard.mevsme.watch.ui.ToldRunScreen
import io.github.ppgerard.mevsme.watch.ui.ToldSwimScreen
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.map

/** The main sections, in the bar at the bottom. */
enum class Tab(@DrawableRes val icon: Int) {
    WORKOUT(R.drawable.ic_workout), RUNNING(R.drawable.ic_run), SWIMMING(R.drawable.ic_swim), HISTORY(R.drawable.ic_history), BODY(R.drawable.ic_body), EXERCISES(R.drawable.ic_exercises);

    val label get() = when (this) {
        WORKOUT -> tr("Workout", "Séance"); RUNNING -> tr("Running", "Course"); SWIMMING -> tr("Swimming", "Natation"); HISTORY -> tr("History", "Historique"); BODY -> tr("Body", "Corps"); EXERCISES -> tr("Exercises", "Exercices")
    }
}

/** The tabs that are not shown. */
val Settings.hidden: Set<Tab> get() = hiddenTabs.split(",").let { names -> Tab.entries.filter { it.name in names }.toSet() }
/** With a tab [shown] or not. The last one stays. */
fun Settings.with(tab: Tab, shown: Boolean): Settings = (if (shown) hidden - tab else hidden + tab).let { new -> if (new.size == Tab.entries.size) this else copy(hiddenTabs = new.joinToString(",") { it.name }) }

/** The day it is, for every screen. The app can stay in the memory of the phone overnight: it is read again each time the app shows. */
val LocalToday = compositionLocalOf<LocalDate> { error("Given by Screens") }

/** What surrounds a main section: the tabs, and the way to the settings. */
class Frame(val openSettings: () -> Unit, val bar: @Composable () -> Unit)

/** All the screens of the app, and how one leads to another. [shared] are the files given by another app, to read once. [website] gives the account of a key, and [releases] tells the last version. */
@Composable
fun Screens(db: AppDatabase, write: Write, shared: List<Uri> = emptyList(), clock: () -> LocalDate = LocalDate::now, website: (String) -> IntervalsIcu = ::IntervalsIcu, releases: String? = null, sharedRead: () -> Unit = {}) {
    var today by remember { mutableStateOf(clock()) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val automatic = remember { AutomaticImport(db, context.getSharedPreferences("automatic-import", Context.MODE_PRIVATE), write, scope, website) }
    val newVersion = remember { NewVersion(context.version, context.getSharedPreferences("new-version", Context.MODE_PRIVATE), scope, releases) }
    LifecycleResumeEffect(Unit) { today = clock(); Instant.now().let { automatic.checkAgain(it); newVersion.checkAgain(it) }; onPauseOrDispose {} }
    automatic.news?.let { news -> LaunchedEffect(news) { Toast.makeText(context, news, Toast.LENGTH_LONG).show(); automatic.news = null } }
    val gym = db.gym()
    val hidden = remember { db.settings().observe().map { it?.hidden.orEmpty() } }.collectAsState(null).value ?: return
    val tabs = Tab.entries.filter { it !in hidden }
    val first = remember { tabs.first() } // it stays the same until the app starts again: the way back goes through it
    val nav = rememberNavController()
    var picked by rememberSaveable { mutableStateOf(emptyList<Long>()) } // from the list to the workout that asked for exercises
    val go: (Tab) -> Unit = { nav.navigate(it.name) { popUpTo(first.name) { saveState = true }; launchSingleTop = true; restoreState = true } }
    val back: () -> Unit = { nav.popBackStack() }
    val import = remember { WatchImport(db, context.contentResolver, write) }
    val setUp = { nav.navigate("automatic-import") }
    LaunchedEffect(shared) { if (shared.isNotEmpty()) { import.read(shared); sharedRead() } }
    import.report?.let { report ->
        val single = report.single
        if (single != null) LaunchedEffect(report) { import.report = null; nav.navigate("session/$single") }
        else AlertDialog({ import.report = null }, { TextButton({ import.report = null }) { Text("OK") } }, title = { Text("Import") }, text = { Text(report.text) })
    }
    val openSession by remember { gym.observeOpenSession() }.collectAsState(null)
    val resume: (Long) -> Unit = { nav.navigate("session/$it") { launchSingleTop = true } }
    val openExercise: (Long) -> Unit = { nav.navigate("exercise/$it") }
    val openHistory: (Long) -> Unit = { nav.navigate("exercise-history/$it") }
    val openPain: (Long) -> Unit = { nav.navigate("pain/$it") }
    val editExercise: (Long) -> Unit = { nav.navigate("edit-exercise/$it") } // 0 for a new one
    val frame: (Tab) -> Frame = { current -> Frame({ nav.navigate("settings") }) { Column {
        val session = openSession
        if (session != null) ResumeBar(session) { resume(session.id) }
        else newVersion.release?.takeIf { newVersion.isShown }?.let { NewVersionBar(it) { newVersion.later(Instant.now()) } }
        if (tabs.size > 1) TabBar(tabs, current, go)
    } } }
    val activity = LocalActivity.current
    fun NavGraphBuilder.main(tab: Tab, content: @Composable (Frame) -> Unit) = composable(tab.name) {
        if (tab !in tabs) LaunchedEffect(Unit) { go(tabs.first()) } // just hidden in the settings
        else {
            if (first !in tabs && tab == tabs.first()) BackHandler { activity?.finish() }
            content(frame(tab))
        }
    }
    // No animation between screens: at the gym, the next one must be there at once.
    CompositionLocalProvider(LocalToday provides today) { NavHost(nav, first.name, enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None }) {
        main(Tab.WORKOUT) { frame ->
            WorkoutsScreen(db, write, frame, resume, openRoutines = { nav.navigate("routines") }, editRoutine = { nav.navigate("edit-routine/$it") }, openWorkout = { nav.navigate("workout/$it") })
        }
        main(Tab.RUNNING) { frame -> RunsScreen(db, import, write, frame, setUp, tell = { nav.navigate("told-run/0") }, open = { nav.navigate("session/$it") }, openPaces = { nav.navigate("paces") }) }
        composable("paces") { PacesScreen(db, back) }
        main(Tab.SWIMMING) { frame -> SwimsScreen(db, import, frame, setUp, tell = { nav.navigate("told-swim/0") }, open = { nav.navigate("session/$it") }) }
        screen("told-run") { id -> ToldRunScreen(db, id, write, back) }
        screen("told-swim") { id -> ToldSwimScreen(db, id, write, back) }
        screen("map") { id -> MapScreen(db, id, back) }
        main(Tab.HISTORY) { frame -> HistoryScreen(gym, frame, open = { nav.navigate("session/$it") }) }
        main(Tab.BODY) { frame -> BodyScreen(db, write, frame, enterWeight = { nav.navigate("weight") }, notePain = { nav.navigate("new-pain/0/0/0") }, openPain, openNoFap = { nav.navigate("no-fap") }, openUrge = { nav.navigate("urge") }) }
        composable("no-fap") { NoFapScreen(db, write, back, openUrge = { nav.navigate("urge") }) }
        composable("urge") { UrgeScreen(db, write, back) }
        screen("pain") { id -> PainScreen(db, id, write, back, edit = { nav.navigate("edit-pain/$id") }, openSession = { nav.navigate("session/$it") }) }
        screen("edit-pain") { id -> PainForm(db, id, write, back, deleted = { nav.popBackStack("pain/{id}", inclusive = true) }) }
        composable("new-pain/{session}/{entry}/{set}", listOf("session", "entry", "set").map { navArgument(it) { type = NavType.LongType } }) {
            val from = it.arguments!!
            PainForm(db, 0, write, back, sessionId = from.getLong("session"), entryId = from.getLong("entry"), set = from.getLong("set").toInt())
        }
        composable("weight") { WeightScreen(db, write, back) }
        main(Tab.EXERCISES) { frame -> ExercisesScreen(gym, frame, open = { if (it == 0L) editExercise(0) else openExercise(it) }) }
        screen("exercise") { id -> ExercisePage(gym, id, back, edit = { editExercise(id) }, history = { openHistory(id) }) }
        screen("exercise-history") { id -> ExerciseHistoryScreen(db, id, back, openSession = { nav.navigate("session/$it") }) }
        screen("edit-exercise") { id -> ExerciseScreen(gym, id, back) }
        composable("routines") { RoutinesScreen(db, write, back, open = { nav.navigate("routine/$it") }) }
        screen("routine") { id -> RoutineScreen(gym, id, write, back, openWorkout = { nav.navigate("workout/$it") }) }
        screen("edit-routine") { id -> RoutineScreen(gym, id, write, back, openWorkout = { nav.navigate("workout/$it") }, edit = true) }
        screen("workout") { id ->
            WorkoutScreen(gym, id, write, back, picked, taken = { picked = emptyList() }, addExercises = { nav.navigate("pick") }, openExercise, editExercise)
        }
        composable("settings") { SettingsScreen(db, write, back, automatic.isConnected, setUp, newVersion.release, openLicences = { nav.navigate("licences") }) }
        composable("licences") { LicencesScreen(back, open = { nav.navigate("licence/${it.ordinal}") }) }
        screen("licence") { LicenceScreen(Licence.entries[it.toInt()], back) }
        composable("automatic-import") { AutomaticImportScreen(automatic, back) }
        screen("session") { id ->
            val sport by remember { gym.observeSession(id).map { it?.sport } }.collectAsState(null)
            when (sport) {
                Sport.RUN -> RunScreen(db, id, write, back, openMap = { nav.navigate("map/$id") }, correct = { nav.navigate("told-run/$id") }, notePain = { nav.navigate("new-pain/$id/0/0") }, openPain)
                Sport.SWIM -> SwimScreen(db, id, write, back, correct = { nav.navigate("told-swim/$id") }, notePain = { nav.navigate("new-pain/$id/0/0") }, openPain)
                Sport.GYM -> SessionScreen(db, id, write, back, addExercises = { nav.navigate("pick-for-session/$id") }, openHistory, editExercise, replace = { nav.navigate("replace/$it") }, notePain = { entry, set -> nav.navigate("new-pain/$id/$entry/$set") }, openPain)
                null -> {}
            }
        }
        screen("replace") { id -> ReplaceScreen(gym, id, back, newExercise = { editExercise(0) }) { new -> write { gym.replaceExercise(id, new) }; back() } }
        screen("pick-for-session") { id ->
            PickScreen(gym, back, newExercise = { editExercise(0) }) { picked -> write { gym.addToSession(id, picked) }; back() }
        }
        composable("pick") { PickScreen(gym, back, newExercise = { editExercise(0) }) { picked = it; back() } }
    } }
}

@Composable
private fun TabBar(tabs: List<Tab>, current: Tab, go: (Tab) -> Unit) = BoxWithConstraints {
    // The names share one size, the largest at which the longest one fits.
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val room = with(LocalDensity.current) { (maxWidth / tabs.size - 6.dp).toPx() }
    val widest = tabs.maxOf { measurer.measure(it.label, style, maxLines = 1).size.width }
    val size = style.fontSize * minOf(1f, room / widest)
    NavigationBar {
        tabs.forEach { tab -> NavigationBarItem(tab == current, { go(tab) }, { Icon(painterResource(tab.icon), null) }, label = { Text(tab.label, fontSize = size, maxLines = 1, softWrap = false) }) }
    }
}

/** A screen about one thing, named by its id. */
private fun NavGraphBuilder.screen(route: String, content: @Composable (Long) -> Unit) =
    composable("$route/{id}", listOf(navArgument("id") { type = NavType.LongType })) { content(it.arguments!!.getLong("id")) }

/** Every screen. A main section has a [frame] and no way back; the other screens have a way back, and can have a [bar] at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(
    title: String,
    back: (() -> Unit)? = null,
    frame: Frame? = null,
    bar: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    button: @Composable () -> Unit = {},
    message: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { if (back == null) Text(title, style = MaterialTheme.typography.headlineMedium) else Text(title, autoSize = TextAutoSize.StepBased(12.sp, 22.sp, 1.sp), maxLines = 2, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 1.2.em)) },
                navigationIcon = { if (back != null) IconButton(back) { Icon(painterResource(R.drawable.ic_back), tr("Back", "Retour")) } },
                actions = { actions(); frame?.let { IconButton(it.openSettings) { Icon(painterResource(R.drawable.ic_settings), tr("Settings", "Réglages")) } } },
            )
        },
        bottomBar = { frame?.bar() ?: bar() },
        floatingActionButton = button,
        snackbarHost = message,
        content = content,
    )
}
