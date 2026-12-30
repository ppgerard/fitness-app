package io.github.ppgerard.mevsme.watch.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.long
import io.github.ppgerard.mevsme.watch.Best
import io.github.ppgerard.mevsme.watch.clock

/** One line for each distance, under what [choose] offers. A tap opens where it comes from. */
@Composable
fun Bests(look: Look, note: String, bests: List<Best>, name: (Int) -> String, pace: (Best) -> String, open: (Long) -> Unit, choose: @Composable () -> Unit = {}) = Block(tr("Best times", "Meilleurs temps"), note, R.drawable.ic_trophy) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    choose()
    bests.forEach { best ->
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClickLabel = tr("Open the ${look.one}", "Ouvrir la ${look.one}")) { open(best.sessionId) }.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name(best.metres), fontWeight = FontWeight.Bold)
                Text(best.day.long(), color = muted, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(clock(best.seconds), fontWeight = FontWeight.Bold)
                Text(pace(best), color = muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}
