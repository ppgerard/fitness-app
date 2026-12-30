package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.tr

/** What others made and the app contains. The [file] of the folder "licences" holds the terms, which must come with the app. */
enum class Licence(val file: String, val label: String) {
    APACHE("apache-2.0.txt", "Apache 2.0"), MAPLIBRE("maplibre.txt", "MapLibre"), FIGTREE("figtree.txt", "Figtree"), BARLOW("barlow-semi-condensed.txt", "Barlow");

    val used get() = when (this) {
        APACHE -> tr("Jetpack Compose, Room and the other Android libraries, Kotlin, OkHttp, Okio, Gson, Timber, Reorderable", "Jetpack Compose, Room et les autres bibliothèques d'Android, Kotlin, OkHttp, Okio, Gson, Timber, Reorderable")
        MAPLIBRE -> tr("The map, and the libraries it is made with", "La carte, et les bibliothèques dont elle est faite")
        FIGTREE -> tr("The letters of the texts", "Les lettres des textes")
        BARLOW -> tr("The letters of the titles and the numbers", "Les lettres des titres et des chiffres")
    }
}

@Composable
fun LicencesScreen(back: () -> Unit, open: (Licence) -> Unit) = Page("Licences", back) { padding ->
    Column(Modifier.padding(padding)) {
        Text(tr("MeVsMe is made with the free work of others.", "MeVsMe est fait avec le travail libre d'autres personnes."), Modifier.padding(16.dp))
        Licence.entries.forEach { ListItem({ open(it) }, supportingContent = { Text(it.used) }) { Text(it.label) } }
    }
}

/** The terms as their authors wrote them. They are long: one paragraph after the other. */
@Composable
fun LicenceScreen(licence: Licence, back: () -> Unit) = Page(licence.label, back) { padding ->
    val assets = LocalContext.current.assets
    val paragraphs = remember { assets.open("licences/${licence.file}").bufferedReader().use { it.readText() }.trim().split(Regex("\n\\s*\n")) }
    LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp)) {
        items(paragraphs) { Text(it, Modifier.fillMaxWidth().padding(bottom = 12.dp), style = MaterialTheme.typography.bodySmall) }
    }
}
