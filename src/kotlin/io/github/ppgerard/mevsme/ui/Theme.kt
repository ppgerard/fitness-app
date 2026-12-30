package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ppgerard.mevsme.data.Theme

// Neutral greys and one blue accent (Okabe-Ito). Colour is decoration only: every meaning also has a label, a shape
// or a position, and the accent is much darker (light theme) or lighter (dark theme) than what surrounds it.
private val Light = lightColorScheme(
    primary = Color(0xFF005A8F), onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE6F6), onPrimaryContainer = Color(0xFF00324F),
    secondary = Color(0xFF005A8F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE6F6), onSecondaryContainer = Color(0xFF00324F),
    background = Color(0xFFF3F5F7), onBackground = Color(0xFF14181B),
    surface = Color(0xFFF3F5F7), onSurface = Color(0xFF14181B),
    surfaceVariant = Color(0xFFE3E7EB), onSurfaceVariant = Color(0xFF515B63),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFE3E7EB),
    inverseSurface = Color(0xFF2A3137), inverseOnSurface = Color(0xFFEDF1F4), inversePrimary = Color(0xFF6FC1F0),
    outline = Color(0xFF7B868F), outlineVariant = Color(0xFFD3D9DE),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF6FC1F0), onPrimary = Color(0xFF00273D),
    primaryContainer = Color(0xFF0B4364), onPrimaryContainer = Color(0xFFD3ECFB),
    secondary = Color(0xFF6FC1F0), onSecondary = Color(0xFF00273D),
    secondaryContainer = Color(0xFF0B4364), onSecondaryContainer = Color(0xFFD3ECFB),
    background = Color(0xFF0D1013), onBackground = Color(0xFFEDF1F4),
    surface = Color(0xFF0D1013), onSurface = Color(0xFFEDF1F4),
    surfaceVariant = Color(0xFF2A3137), onSurfaceVariant = Color(0xFFA4AFB8),
    surfaceContainerLowest = Color(0xFF0D1013), surfaceContainerLow = Color(0xFF181D21), surfaceContainer = Color(0xFF262D33),
    surfaceContainerHigh = Color(0xFF20262B), surfaceContainerHighest = Color(0xFF2A3137),
    inverseSurface = Color(0xFFEDF1F4), inverseOnSurface = Color(0xFF14181B), inversePrimary = Color(0xFF005A8F),
    outline = Color(0xFF7F8B94), outlineVariant = Color(0xFF30383F),
)

private val Type = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(letterSpacing = 0.1.sp),
    )
}

@Composable
fun Theme.isDark() = if (this == Theme.PHONE) isSystemInDarkTheme() else this == Theme.DARK

@Composable
fun MeVsMeTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = Type,
        shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp)),
    ) {
        // Behind every screen: without it the dark window shows while a screen reads its data.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
    }
}
