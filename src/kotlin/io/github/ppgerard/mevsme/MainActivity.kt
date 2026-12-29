package io.github.ppgerard.mevsme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.ppgerard.mevsme.ui.MeVsMeTheme
import io.github.ppgerard.mevsme.ui.Screens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MeVsMeApp
        setContent { MeVsMeTheme { Screens(app.db, app::write) } }
    }
}
