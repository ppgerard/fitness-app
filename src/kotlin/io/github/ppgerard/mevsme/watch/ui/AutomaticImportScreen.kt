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
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Page
import io.github.ppgerard.mevsme.watch.AutomaticImport
import java.time.Instant
import java.time.ZoneId

/** The new runs and swims without a file to share: how it works, how to set it up, and how it goes. */
@Composable
fun AutomaticImportScreen(import: AutomaticImport, back: () -> Unit) = Page(tr("Automatic import", "Import automatique"), back) { padding ->
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(8.dp)) {
        Block(tr("How it works", "Comment ça marche"), null, R.drawable.ic_swap) {
            Text(tr("Your watch sends each run and swim to its own app: Suunto, Garmin, Polar, Coros... From there they go to intervals.icu, a free website. MeVsMe reads the new ones there each time you open it.", "Ta montre envoie chaque course et chaque nage à son application : Suunto, Garmin, Polar, Coros... De là, elles vont sur intervals.icu, un site gratuit. MeVsMe y lit les nouvelles à chaque ouverture."), Modifier.padding(top = 8.dp))
            Text(tr("MeVsMe sends nothing: your workouts, weight and pains stay on this phone.", "MeVsMe n'envoie rien : tes séances, ton poids et tes douleurs restent sur ce téléphone."), Modifier.padding(top = 8.dp), muted)
        }
        if (import.isConnected) Block(tr("Connected", "Connecté"), null, R.drawable.ic_check) {
            Text(import.doing ?: import.told.orEmpty(), Modifier.padding(top = 8.dp))
            import.at?.atZone(ZoneId.systemDefault())?.let { at -> Text(tr("Last check: ${ago(at.toLocalDate(), LocalToday.current).lowercase()} at ${hour(at.toInstant(), at.zone)}", "Dernière vérification : ${ago(at.toLocalDate(), LocalToday.current).lowercase()} à ${hour(at.toInstant(), at.zone)}"), Modifier.padding(top = 4.dp), muted, style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Button({ import.check(Instant.now()) }, enabled = import.doing == null) { Text(tr("Check now", "Vérifier maintenant")) }
                TextButton(import::disconnect, enabled = import.doing == null) { Text(tr("Disconnect", "Déconnecter")) }
            }
        } else SetUp(import) { key -> import.connect(key, Instant.now()) }
    }
}

@Composable
private fun SetUp(import: AutomaticImport, connect: (String) -> Unit) = Block(tr("Set it up once", "À configurer une fois"), null, R.drawable.ic_flag) {
    val website = LocalUriHandler.current
    var key by rememberSaveable { mutableStateOf("") }
    Step(1, tr("Create a free account on intervals.icu, with an email address.", "Crée un compte gratuit sur intervals.icu, avec une adresse e-mail."))
    OutlinedButton({ website.openUri("https://intervals.icu") }, Modifier.padding(start = 28.dp, top = 6.dp)) { Text(tr("Open intervals.icu", "Ouvrir intervals.icu")) }
    Step(2, tr("In its settings, connect the app of your watch, for example Suunto. Not Strava: it does not let the files out.", "Dans ses réglages, connecte l'application de ta montre, par exemple Suunto. Pas Strava : il ne laisse pas sortir les fichiers."))
    Step(3, tr("At the bottom of the same settings, under Developer Settings, create an API key. Copy it here.", "En bas des mêmes réglages, sous Developer Settings, crée une clé d'API. Copie-la ici."))
    OutlinedTextField(
        key, { key = it }, Modifier.fillMaxWidth().padding(start = 28.dp, top = 6.dp), label = { Text(tr("API key", "Clé d'API")) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
    )
    Text(tr("The key opens your account there: it stays on this phone, and out of the backups.", "La clé ouvre ton compte là-bas : elle reste sur ce téléphone, et hors des sauvegardes."), Modifier.padding(start = 28.dp, top = 4.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    (import.doing ?: import.told)?.let { Text(it, Modifier.padding(top = 12.dp), fontWeight = FontWeight.Bold) }
    Button({ connect(key) }, Modifier.fillMaxWidth().padding(top = 12.dp), enabled = key.isNotBlank() && import.doing == null) { Text(tr("Connect", "Connecter")) }
}

@Composable
private fun Step(number: Int, text: String) = Row(Modifier.padding(top = 14.dp)) {
    Text("$number", Modifier.width(28.dp), MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    Text(text)
}
