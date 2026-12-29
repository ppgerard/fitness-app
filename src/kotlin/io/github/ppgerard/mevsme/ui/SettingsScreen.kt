package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.WeightUnit

@Composable
fun SettingsScreen(db: AppDatabase, write: Write, back: () -> Unit) {
    val stored by remember { db.settings().observe() }.collectAsState(null)
    val settings = stored ?: Settings()
    Page("Settings", back) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(16.dp)) {
            Block("Weights in", "An exercise can use the other unit. A logged set keeps the unit it was entered in.") {
                Segments(WeightUnit.entries, settings.unit, { it.name.lowercase() }) { unit -> write { db.settings().edit { it.copy(unit = unit) } } }
            }
        }
    }
}
