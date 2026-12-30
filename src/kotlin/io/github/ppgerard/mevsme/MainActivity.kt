package io.github.ppgerard.mevsme

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import io.github.ppgerard.mevsme.data.Theme
import io.github.ppgerard.mevsme.ui.MeVsMeTheme
import io.github.ppgerard.mevsme.ui.Screens
import io.github.ppgerard.mevsme.ui.isDark
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MeVsMeApp
        setContent {
            // Nothing is drawn until the theme is known, so that the other one never flashes.
            val theme by remember { app.db.settings().observe().map { it?.theme ?: Theme.PHONE } }.collectAsState(null)
            val dark = theme?.isDark() ?: return@setContent
            LaunchedEffect(dark) { bars(dark) }
            MeVsMeTheme(dark) { Screens(app.db, app::write) }
        }
    }

    /** The clock and the buttons of the phone, readable on our background. The veils are the usual ones of Android. */
    private fun bars(dark: Boolean) = enableEdgeToEdge(
        SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        SystemBarStyle.auto(Color.argb(0xe6, 0xff, 0xff, 0xff), Color.argb(0x80, 0x1b, 0x1b, 0x1b)) { dark },
    )
}
