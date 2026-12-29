package io.github.ppgerard.mevsme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.ppgerard.mevsme.ui.HomeScreen
import io.github.ppgerard.mevsme.ui.MeVsMeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MeVsMeTheme { HomeScreen() } }
    }
}
