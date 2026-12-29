package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Okabe-Ito blue and sky blue. Colour is decoration only: every meaning also has a label, a shape or a position.
private val Light = lightColorScheme(primary = Color(0xFF0072B2))
private val Dark = darkColorScheme(primary = Color(0xFF56B4E9))

@Composable
fun MeVsMeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
