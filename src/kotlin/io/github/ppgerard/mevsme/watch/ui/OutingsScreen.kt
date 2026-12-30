package io.github.ppgerard.mevsme.watch.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.capital
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.gym.ui.short
import io.github.ppgerard.mevsme.many
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.BigButton
import io.github.ppgerard.mevsme.ui.Empty
import io.github.ppgerard.mevsme.ui.Frame
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Sides
import io.github.ppgerard.mevsme.watch.Outing
import io.github.ppgerard.mevsme.watch.WatchImport
import java.time.YearMonth

private val MONTH get() = dates("MMMM yyyy")

/** The outings of a sport, by month, and what they say together. They come from the files of the watch. Null [all]: not read yet. */
@Composable
fun <T : Outing> OutingsScreen(
    look: Look, all: List<T>?, import: WatchImport, frame: Frame, setUp: (() -> Unit)?, tell: () -> Unit, theme: @Composable (@Composable () -> Unit) -> Unit,
    progress: @Composable (List<T>) -> Unit, card: @Composable (T) -> Unit,
) {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { import.read(it) }
    val pager = rememberPagerState { 2 }
    val button = @Composable { theme { if (pager.currentPage == 0) Box {
        var choosing by remember { mutableStateOf(false) }
        BigButton(if (import.busy) tr("Reading...", "Lecture...") else tr("Add", "Ajouter"), tr("Add a ${look.one}", "Ajouter une ${look.one}")) { if (!import.busy) choosing = true }
        DropdownMenu(choosing, { choosing = false }) {
            DropdownMenuItem({ Text(tr("Import a file of the watch", "Importer un fichier de la montre")) }, { choosing = false; pick.launch(arrayOf("*/*")) }, leadingIcon = { Icon(painterResource(R.drawable.ic_history), null) })
            DropdownMenuItem({ Text(tr("Enter by hand", "Entrer à la main")) }, { choosing = false; tell() }, leadingIcon = { Icon(painterResource(R.drawable.ic_edit), null) })
            if (setUp != null) DropdownMenuItem({ Text(tr("Automatic import", "Import automatique")) }, { choosing = false; setUp() }, leadingIcon = { Icon(painterResource(R.drawable.ic_swap), null) })
        }
    } } }
    Page(look.name, frame = frame, button = button) { padding -> theme {
        if (all == null) return@theme
        if (all.isEmpty()) Empty(
            look.icon, tr("No ${look.one} yet", "Pas encore de ${look.one}"),
            tr("Get the FIT file of a ${look.one} from the app or the website of your watch. In the Suunto app: open the ${look.one}, then the three dots. Share it with MeVsMe, or save it and tap Add. Without a watch, enter it by hand.", "Prends le fichier FIT d'une ${look.one} dans l'application ou sur le site de ta montre. Dans l'application Suunto : ouvre la ${look.one}, puis les trois points. Partage-le avec MeVsMe, ou enregistre-le et touche Ajouter. Sans montre, entre-la à la main."), Modifier.padding(padding),
        ) { if (setUp != null) TextButton(setUp) { Text(tr("Set up the automatic import", "Configurer l'import automatique")) } } else Sides(listOf(many(look.one).capital(), tr("Progress", "Progrès")), Modifier.padding(padding), pager) { if (it == 0) Months(look, all, card) else progress(all) }
    } }
}

@Composable
private fun <T : Outing> Months(look: Look, all: List<T>, card: @Composable (T) -> Unit) {
    val list = rememberLazyListState()
    // A new one shows, even when the list was lower. Coming back from one, the list keeps its place.
    val newest = all.first().session.id
    var seen by rememberSaveable { mutableLongStateOf(newest) }
    LaunchedEffect(newest) { if (seen != newest) { list.scrollToItem(0); seen = newest } }
    LazyColumn(state = list, contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item("week") { WeekByWeek(look, all, LocalToday.current) }
        all.groupBy { YearMonth.from(it.session.day) }.forEach { (month, same) ->
            item("$month") {
                Row(Modifier.fillMaxWidth().padding(4.dp, 14.dp, 4.dp, 2.dp), Arrangement.spacedBy(12.dp), Alignment.Bottom) {
                    Text(month.format(MONTH).capital(), style = MaterialTheme.typography.titleLarge)
                    OneLine("${count(same.size, look.one)} · ${look.distance(same.sumOf { it.metres })}", Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant, align = TextAlign.End)
                }
            }
            items(same, key = { it.session.id }) { card(it) }
        }
    }
}

/** One outing of the list: something about it [before] its distance and its day, then [lines]. */
@Composable
fun OutingCard(look: Look, outing: Outing, open: () -> Unit, before: @Composable () -> Unit, lines: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = open), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Row(Modifier.padding(12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            before()
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(look.distance(outing.metres), style = MaterialTheme.typography.headlineSmall)
                    Text(outing.session.day.short(), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                lines()
            }
        }
    }
}
