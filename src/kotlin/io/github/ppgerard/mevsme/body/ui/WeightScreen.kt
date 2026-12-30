package io.github.ppgerard.mevsme.body.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.body.BodyWeight
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.gym.parseWeight
import io.github.ppgerard.mevsme.gym.shownWeight
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.ConfirmDialog
import io.github.ppgerard.mevsme.ui.DayButton
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.ui.Write
import io.github.ppgerard.mevsme.ui.long
import java.time.LocalDate
import kotlinx.coroutines.flow.map

/** Enters the weight of a day, today at first. Below, all those entered: a tap corrects one. */
@Composable
fun WeightScreen(db: AppDatabase, write: Write, back: () -> Unit) {
    val body = db.body()
    val weights by remember { body.observeWeights() }.collectAsState(null)
    val settings by remember { db.settings().observe().map { it ?: Settings() } }.collectAsState(null)
    val all = weights ?: return
    val unit = (settings ?: return).unit
    val today = LocalToday.current
    var day by rememberSaveable(today) { mutableStateOf(today) }
    var deleting by remember { mutableStateOf<BodyWeight?>(null) }
    val stored = all.find { it.day == day }
    val shown = { entry: BodyWeight -> formatWeight(shownWeight(entry.weight, entry.unit, unit)) }
    // All selected: typing replaces the number.
    var text by rememberSaveable(day, stored, unit, stateSaver = TextFieldValue.Saver) { mutableStateOf(stored?.let(shown).orEmpty().let { TextFieldValue(it, TextRange(0, it.length)) }) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(day) { focus.requestFocus() }
    val weight = parseWeight(text.text)?.takeIf { it > 0 }
    // Left as it was shown, a weight of the other unit stays the one that was typed.
    val save = { if (weight != null) { if (text.text != stored?.let(shown)) write { body.save(BodyWeight(day, weight, unit)) }; back() } }

    Page(tr("Body weight", "Poids du corps"), back) { padding ->
        LazyColumn(Modifier.padding(padding).consumeWindowInsets(padding).imePadding(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Block(if (stored == null) tr("Weight of the day", "Poids du jour") else tr("Correct the weight", "Corriger le poids"), null) {
                    DayButton(day, today) { day = it }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        OutlinedTextField(
                            text, { text = it }, Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = tr("Weight", "Poids") },
                            placeholder = { all.firstOrNull()?.takeIf { it.unit == unit }?.let { Text(formatWeight(it.weight)) } }, suffix = { Text(unit.name.lowercase()) }, singleLine = true,
                            textStyle = MaterialTheme.typography.headlineSmall, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions { save() },
                        )
                        Button(save, enabled = weight != null) { Text(tr("Save", "Enregistrer")) }
                    }
                }
            }
            items(all, key = { it.day.toString() }) { entry ->
                Surface(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClickLabel = tr("Correct", "Corriger")) { day = entry.day }, MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Text(entry.day.long(), Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${shown(entry)} ${unit.name.lowercase()}", fontWeight = FontWeight.Bold)
                        IconButton({ deleting = entry }) { Icon(painterResource(R.drawable.ic_clear), tr("Delete the weight of ${entry.day.long()}", "Supprimer le poids du ${entry.day.long()}")) }
                    }
                }
            }
        }
    }
    deleting?.let { entry -> ConfirmDialog(tr("Delete this weight?", "Supprimer ce poids ?"), "${shown(entry)} ${unit.name.lowercase()}, ${entry.day.long()}.", tr("Delete", "Supprimer"), { deleting = null }) { write { body.delete(entry) } } }
}
