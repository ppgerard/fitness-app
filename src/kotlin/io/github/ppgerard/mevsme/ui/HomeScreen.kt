package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R

@Composable
fun HomeScreen(openExercises: () -> Unit) {
    Page(stringResource(R.string.app_name)) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            OutlinedButton(openExercises, Modifier.fillMaxWidth()) { Text("Exercises") }
        }
    }
}
