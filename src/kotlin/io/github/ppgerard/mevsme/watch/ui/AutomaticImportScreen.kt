package io.github.ppgerard.mevsme.watch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.ui.ago
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.watch.AutomaticImport
import java.time.Instant
import java.time.ZoneId

/** The new runs and swims without a file to share: how it works, how to set it up, and how it goes. */
@Composable
fun AutomaticImportScreen(import: AutomaticImport, back: () -> Unit) = Page("Automatic import", back) { padding ->
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
        Block("How it works", null, R.drawable.ic_swap) {
            Text("Your watch sends each run and swim to its own app: Suunto, Garmin, Polar, Coros... From there they go to intervals.icu, a free website. MeVsMe reads the new ones there each time you open it.", Modifier.padding(top = 8.dp))
            Text("MeVsMe sends nothing: your workouts, weight and pains stay on this phone.", Modifier.padding(top = 8.dp), muted)
        }
        if (import.isConnected) Block("Connected", null, R.drawable.ic_check) {
            Text(import.doing ?: import.told.orEmpty(), Modifier.padding(top = 8.dp))
            import.at?.atZone(ZoneId.systemDefault())?.let { at -> Text("Last check: ${ago(at.toLocalDate(), LocalToday.current).lowercase()} at ${hour(at.toInstant(), at.zone)}", Modifier.padding(top = 4.dp), muted, style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Button({ import.check(Instant.now()) }, enabled = import.doing == null) { Text("Check now") }
                TextButton(import::disconnect, enabled = import.doing == null) { Text("Disconnect") }
            }
        } else SetUp(import) { key -> import.connect(key, Instant.now()) }
    }
}

@Composable
private fun SetUp(import: AutomaticImport, connect: (String) -> Unit) = Block("Set it up once", null, R.drawable.ic_flag) {
    val website = LocalUriHandler.current
    var key by rememberSaveable { mutableStateOf("") }
    Step(1, "Create a free account on intervals.icu, with an email address.")
    OutlinedButton({ website.openUri("https://intervals.icu") }, Modifier.padding(start = 28.dp, top = 6.dp)) { Text("Open intervals.icu") }
    Step(2, "In its settings, connect the app of your watch, for example Suunto. Not Strava: it does not let the files out.")
    Step(3, "At the bottom of the same settings, under Developer Settings, create an API key. Copy it here.")
    OutlinedTextField(
        key, { key = it }, Modifier.fillMaxWidth().padding(start = 28.dp, top = 6.dp), label = { Text("API key") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
    )
    Text("The key opens your account there: it stays on this phone, and out of the backups.", Modifier.padding(start = 28.dp, top = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    (import.doing ?: import.told)?.let { Text(it, Modifier.padding(top = 12.dp), fontWeight = FontWeight.Bold) }
    Button({ connect(key) }, Modifier.fillMaxWidth().padding(top = 12.dp), enabled = key.isNotBlank() && import.doing == null) { Text("Connect") }
}

@Composable
private fun Step(number: Int, text: String) = Row(Modifier.padding(top = 14.dp)) {
    Text("$number", Modifier.width(28.dp), MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    Text(text)
}
