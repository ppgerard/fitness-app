package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Page

@Composable
fun WorkoutsScreen(bar: @Composable () -> Unit) {
    Page("Workout", bar = bar) { padding ->
        Empty(R.drawable.ic_workout, "No routine yet", "Your routines and their workouts will be here.", Modifier.padding(padding))
    }
}
