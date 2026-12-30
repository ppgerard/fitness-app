package io.github.ppgerard.mevsme.run.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.run.Track
import io.github.ppgerard.mevsme.run.track
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.RunTheme
import java.time.ZoneId

/** The map of a run on the whole screen, to move with the fingers. */
@Composable
fun MapScreen(db: AppDatabase, id: Long, back: () -> Unit) = RunTheme {
    val track by produceState<Track?>(null, id) { value = db.track(id, ZoneId.systemDefault()) }
    val colors = MaterialTheme.colorScheme
    val links = LocalUriHandler.current
    Box(Modifier.fillMaxSize().background(colors.surfaceVariant)) {
        track?.let { RouteMap(it, map = true, PaddingValues(48.dp, 120.dp), Modifier.fillMaxSize(), moves = true) }
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(10.dp)) {
            IconButton(back, Modifier.background(colors.surfaceContainerLow, CircleShape).size(44.dp)) { Icon(painterResource(R.drawable.ic_back), tr("Back", "Retour")) }
            Credit(Modifier.align(Alignment.BottomStart).clickable(onClickLabel = tr("Licence of the map", "Licence de la carte")) { links.openUri(MAP_LICENCE) }.padding(vertical = 8.dp))
        }
    }
}

/** Who made the map. */
@Composable
fun Credit(modifier: Modifier) = Surface(modifier, MaterialTheme.shapes.small, MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f)) {
    OneLine(MAP_CREDIT, Modifier.padding(6.dp, 2.dp), MaterialTheme.colorScheme.onSurface, MaterialTheme.typography.labelSmall)
}
