package io.github.ppgerard.mevsme

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.IntentCompat
import io.github.ppgerard.mevsme.data.Theme
import io.github.ppgerard.mevsme.ui.GITHUB
import io.github.ppgerard.mevsme.ui.MeVsMeTheme
import io.github.ppgerard.mevsme.ui.Screens
import io.github.ppgerard.mevsme.ui.isDark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    /** The files another app has just shared or opened with this one. */
    private val shared = MutableStateFlow<List<Uri>>(emptyList())

    /** The apps made to test have another name, and are not published. */
    private val isTheRealOne get() = javaClass.`package`?.name == packageName

    /** What Android writes itself, such as the names in its calendar, follows the language of the app. */
    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(language.locale) }))

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shared.value = intent.files()
    }

    private fun Intent.files(): List<Uri> = when (action) {
        Intent.ACTION_VIEW -> listOfNotNull(data)
        Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java))
        Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(this, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        else -> emptyList()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Else already read: the screen only turned, or the app is opened again from the list of recent apps.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) shared.value = intent.files()
        val app = application as MeVsMeApp
        setContent {
            // Nothing is drawn until the theme is known, so that the other one never flashes.
            val theme by remember { app.db.settings().observe().map { it?.theme ?: Theme.PHONE } }.collectAsState(null)
            val dark = theme?.isDark() ?: return@setContent
            LaunchedEffect(dark) { bars(dark) }
            val files by shared.collectAsState()
            MeVsMeTheme(dark) { Screens(app.db, app::write, files, releases = GITHUB.takeIf { isTheRealOne }) { shared.value = emptyList() } }
        }
    }

    /** The clock and the buttons of the phone, readable on our background. The veils are the usual ones of Android. */
    private fun bars(dark: Boolean) = enableEdgeToEdge(
        SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        SystemBarStyle.auto(Color.argb(0xe6, 0xff, 0xff, 0xff), Color.argb(0x80, 0x1b, 0x1b, 0x1b)) { dark },
    )
}
