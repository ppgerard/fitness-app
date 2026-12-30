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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ppgerard.mevsme.R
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

// Digits of one width: the numbers of a table line up, and a countdown does not shake.
private const val EVEN_DIGITS = "tnum"

@OptIn(ExperimentalTextApi::class)
private val Texts = FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { Font(R.font.figtree, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight))) })
/** Narrow and strong: for the numbers that a screen is about, and the titles. */
private val Numbers = FontFamily(Font(R.font.barlow_semi_condensed, FontWeight.SemiBold))

private val Type = Typography().run {
    fun TextStyle.text() = copy(fontFamily = Texts, fontFeatureSettings = EVEN_DIGITS)
    fun TextStyle.number() = copy(fontFamily = Numbers, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, fontFeatureSettings = EVEN_DIGITS)
    Typography(
        displayLarge.number(), displayMedium.number(), displaySmall.number(),
        headlineLarge.number(), headlineMedium.number().copy(fontSize = 30.sp), headlineSmall.number().copy(fontSize = 26.sp),
        titleLarge.text().copy(fontWeight = FontWeight.Bold, fontSize = 20.sp), titleMedium.text().copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp), titleSmall.text(),
        bodyLarge.text().copy(letterSpacing = 0.sp), bodyMedium.text().copy(letterSpacing = 0.sp), bodySmall.text().copy(letterSpacing = 0.1.sp),
        labelLarge.text().copy(fontWeight = FontWeight.SemiBold), labelMedium.text().copy(letterSpacing = 0.1.sp), labelSmall.text(),
    )
}

/** Each sport and each measure has its colour, on top of its name and its icon: never the only sign. */
class Tints(val gym: Color, val run: Color, val swim: Color, val heart: Color, val steps: Color, val height: Color)
private val LightTints = Tints(gym = Color(0xFF005A8F), run = Color(0xFFBF4A00), swim = Color(0xFF006B5E), heart = Color(0xFFA62C68), steps = Color(0xFF00735A), height = Color(0xFF55636E))
private val DarkTints = Tints(gym = Color(0xFF6FC1F0), run = Color(0xFFFF9D5C), swim = Color(0xFF5FD4BC), heart = Color(0xFFF291BC), steps = Color(0xFF5CD0AE), height = Color(0xFFA9B9C5))
private val LocalTints = staticCompositionLocalOf { LightTints }
val MaterialTheme.tints: Tints @Composable @ReadOnlyComposable get() = LocalTints.current

/** The pages of a sport: the same theme, with the colour of the sport as its accent. */
@Composable
private fun SportTheme(tint: Color, onTint: Color, box: Color, onBox: Color, content: @Composable () -> Unit) = MaterialTheme(MaterialTheme.colorScheme.copy(
    primary = tint, onPrimary = onTint, primaryContainer = box, onPrimaryContainer = onBox, secondary = tint, secondaryContainer = box, onSecondaryContainer = onBox,
), content = content)

private val isDark @Composable @ReadOnlyComposable get() = MaterialTheme.tints === DarkTints

@Composable
fun RunTheme(content: @Composable () -> Unit) =
    if (isDark) SportTheme(MaterialTheme.tints.run, Color(0xFF331400), Color(0xFF5C2A08), Color(0xFFFFE3D1), content)
    else SportTheme(MaterialTheme.tints.run, Color.White, Color(0xFFFFDFCB), Color(0xFF4A1C00), content)

@Composable
fun SwimTheme(content: @Composable () -> Unit) =
    if (isDark) SportTheme(MaterialTheme.tints.swim, Color(0xFF00332B), Color(0xFF0B4B41), Color(0xFFCBF5EC), content)
    else SportTheme(MaterialTheme.tints.swim, Color.White, Color(0xFFC5ECE4), Color(0xFF00382F), content)

@Composable
fun Theme.isDark() = if (this == Theme.PHONE) isSystemInDarkTheme() else this == Theme.DARK

@Composable
fun MeVsMeTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTints provides if (dark) DarkTints else LightTints) { MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = Type,
        shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp)),
    ) {
        // Behind every screen: without it the dark window shows while a screen reads its data.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
    } }
}
