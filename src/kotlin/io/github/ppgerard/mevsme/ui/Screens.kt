package io.github.ppgerard.mevsme.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.ui.ExerciseScreen
import io.github.ppgerard.mevsme.gym.ui.ExercisesScreen

/** All the screens of the app, and how one leads to another. */
@Composable
fun Screens(db: AppDatabase) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    // No animation between screens: at the gym, the next one must be there at once.
    NavHost(nav, "home", enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None }) {
        composable("home") { HomeScreen(openExercises = { nav.navigate("exercises") }) }
        composable("exercises") { ExercisesScreen(db.gym(), back, open = { nav.navigate("exercise/$it") }) }
        composable("exercise/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
            ExerciseScreen(db.gym(), it.arguments!!.getLong("id"), back)
        }
    }
}

/** The frame of every screen: a title, a way back, and the actions on the right. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(title: String, back: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (back != null) IconButton(back) { Icon(painterResource(R.drawable.ic_back), "Back") }
                },
                actions = actions,
            )
        },
        content = content,
    )
}
