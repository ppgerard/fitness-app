package io.github.ppgerard.mevsme.watch.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.capital
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Badge
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.Total
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val DAY get() = dates("EEEE d MMMM yyyy")
private val HOUR get() = dates("HH:mm")

/** "Tuesday 29 December 2026". */
fun LocalDate.whole(): String = format(DAY).capital()
/** "18:05". */
fun hour(start: Instant, zone: ZoneId): String = start.atZone(zone).format(HOUR)

val FILE_AGAIN get() = tr("It can be imported again from its file.", "Elle peut être importée à nouveau depuis son fichier.")
val TOLD_AGAIN get() = tr("It has no file: it is lost for good.", "Elle n'a pas de fichier : elle est perdue pour de bon.")

/** On the page of an outing without a file: why there is no more, and the way to edit it. */
@Composable
fun ToldNote(one: String, correct: () -> Unit) = Block(tr("Entered by hand", "Entrée à la main"), tr("Only the totals of this $one are known. For the best times, it counts over its whole distance only.", "Seuls les totaux de cette $one sont connus. Pour les meilleurs temps, elle ne compte que sur sa distance entière."), R.drawable.ic_edit) {
    OutlinedButton(correct, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(tr("Edit", "Modifier")) }
}

/** A total of the second rank, with its icon. */
class Small(@DrawableRes val icon: Int, val tint: Color, val label: String, val value: String)

/** What an outing is, and its totals: the three that count, then the others. */
@Composable
fun Head(@DrawableRes icon: Int, title: String, day: LocalDate, hour: String?, totals: List<Stat>, others: List<Small>) = Column(Modifier.padding(4.dp, 0.dp, 4.dp, 6.dp), Arrangement.spacedBy(16.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Badge(icon, MaterialTheme.colorScheme.primary, 44.dp)
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(day.whole() + hour?.let { ", $it" }.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        totals.zip(listOf(1.1f, 1f, 1.2f)).forEach { (total, weight) -> Total(total.label, total.value, weight, MaterialTheme.typography.displaySmall) }
    }
    others.chunked(3).forEach { line ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            line.forEach { small ->
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(small.icon), null, Modifier.padding(top = 5.dp).size(18.dp), small.tint)
                    Total(small.label, small.value, style = MaterialTheme.typography.titleLarge)
                }
            }
            repeat(3 - line.size) { Box(Modifier.weight(1f)) }
        }
    }
}
