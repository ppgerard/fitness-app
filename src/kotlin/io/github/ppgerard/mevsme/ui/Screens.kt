package io.github.ppgerard.mevsme.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.ExerciseScreen
import io.github.ppgerard.mevsme.gym.ui.ExercisesScreen
import io.github.ppgerard.mevsme.gym.ui.WorkoutsScreen

/** The main sections, in the bar at the bottom. */
enum class Tab(val label: String, @DrawableRes val icon: Int) {
    WORKOUT("Workout", R.drawable.ic_workout),
    EXERCISES("Exercises", R.drawable.ic_exercises),
}

/** All the screens of the app, and how one leads to another. */
@Composable
fun Screens(db: AppDatabase) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val bar: @Composable (Tab) -> Unit = { current ->
        NavigationBar {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == current,
                    onClick = {
                        nav.navigate(tab.name) {
                            popUpTo(Tab.WORKOUT.name) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(painterResource(tab.icon), null) },
                    label = { Text(tab.label) },
                )
            }
        }
    }
    // No animation between screens: at the gym, the next one must be there at once.
    NavHost(nav, Tab.WORKOUT.name, enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None }) {
        composable(Tab.WORKOUT.name) { WorkoutsScreen(bar = { bar(Tab.WORKOUT) }) }
        composable(Tab.EXERCISES.name) {
            ExercisesScreen(db.gym(), bar = { bar(Tab.EXERCISES) }, open = { nav.navigate("exercise/$it") })
        }
        composable("exercise/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
            ExerciseScreen(db.gym(), it.arguments!!.getLong("id"), back)
        }
    }
}

/** The frame of every screen. A main section has a [bar] and no way back; the other screens have a way back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(
    title: String,
    back: (() -> Unit)? = null,
    bar: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    button: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, style = if (back == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge) },
                navigationIcon = { if (back != null) IconButton(back) { Icon(painterResource(R.drawable.ic_back), "Back") } },
                actions = actions,
            )
        },
        bottomBar = bar,
        floatingActionButton = button,
        content = content,
    )
}

/** What a screen shows when it has nothing yet: what will be there, and how to begin. */
@Composable
fun Empty(@DrawableRes icon: Int, title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(40.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Icon(painterResource(icon), null, Modifier.size(56.dp), MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
