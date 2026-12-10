package org.staacks.alpharemote.ui.selfie

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.staacks.alpharemote.R
import org.staacks.alpharemote.ui.appearance.AppSkin

// Simple skin: one dark "viewfinder" palette for all four pages and the tab bar, like a camera's own display.
// It ignores the system light/dark setting on purpose. No per-device dynamic colors.
private val FinderColors = darkColorScheme(
    primary = Color(0xFFFFB020), onPrimary = Color(0xFF0D0E0F),
    primaryContainer = Color(0xFF3A2C0E), onPrimaryContainer = Color(0xFFFFD98A),
    secondary = Color(0xFFB9B9B0), onSecondary = Color(0xFF0D0E0F),
    secondaryContainer = Color(0xFF24262A), onSecondaryContainer = Color(0xFFEDEDE8),
    background = Color(0xFF0D0E0F), onBackground = Color(0xFFEDEDE8),
    surface = Color(0xFF151618), onSurface = Color(0xFFEDEDE8),
    surfaceContainerLowest = Color(0xFF0D0E0F), surfaceContainerLow = Color(0xFF151618),
    surfaceContainer = Color(0xFF1B1D20), surfaceContainerHigh = Color(0xFF202226),
    surfaceContainerHighest = Color(0xFF24262A), onSurfaceVariant = Color(0xFF9A9A92),
    outline = Color(0xFF55585C), outlineVariant = Color(0xFF2C2E30),
    error = Color(0xFFFF4D4D), onError = Color(0xFF0D0E0F),
)

/** Fonts of the Simple (viewfinder) look, shared by all pages. */
object FinderFonts {
    val Display = FontFamily(Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold), Font(R.font.barlow_condensed_bold, FontWeight.Bold))
    val Mono = FontFamily(Font(R.font.ibm_plex_mono_medium, FontWeight.Medium), Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold))
}

val LocalSelfieSkin = staticCompositionLocalOf { AppSkin.SIMPLE }

// Match the original SELFIE and manual: bright purikura colors in every system theme.
private val KawaiiColors = lightColorScheme(
    primary = Kawaii.DeepPlum, onPrimary = Color.White,
    primaryContainer = Kawaii.Background, onPrimaryContainer = Kawaii.Plum,
    secondary = Kawaii.Purple, onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3D6FF), onSecondaryContainer = Kawaii.Plum,
    background = Kawaii.Background, onBackground = Kawaii.Plum,
    surface = Color.White, onSurface = Kawaii.Plum,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFFFE9F4), surfaceContainerHigh = Color(0xFFFFE9F4),
    surfaceContainerHighest = Kawaii.Background, onSurfaceVariant = Kawaii.DeepPlum,
    outline = Kawaii.Plum, outlineVariant = Kawaii.Plum,
    error = Color(0xFFB3261E), onError = Color.White,
)
private val SimpleTypography = Typography()
private val KawaiiTypography = SimpleTypography.copy(
    headlineLarge = SimpleTypography.headlineLarge.copy(fontFamily = Kawaii.Pop, fontWeight = FontWeight.Normal),
    headlineSmall = SimpleTypography.headlineSmall.copy(fontFamily = Kawaii.Pop, fontWeight = FontWeight.Normal),
    titleLarge = SimpleTypography.titleLarge.copy(fontFamily = Kawaii.Pop, fontWeight = FontWeight.Normal),
    titleMedium = SimpleTypography.titleMedium.copy(fontFamily = Kawaii.Pop, fontWeight = FontWeight.Normal),
    titleSmall = SimpleTypography.titleSmall.copy(fontWeight = FontWeight.Black),
    labelLarge = SimpleTypography.labelLarge.copy(fontWeight = FontWeight.Black),
    bodyLarge = SimpleTypography.bodyLarge.copy(fontWeight = FontWeight.Bold),
    bodyMedium = SimpleTypography.bodyMedium.copy(fontWeight = FontWeight.Bold),
    bodySmall = SimpleTypography.bodySmall.copy(fontWeight = FontWeight.Bold),
)
private val KawaiiShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SelfieTheme(darkTheme: Boolean = isSystemInDarkTheme(), skin: AppSkin = AppSkin.SIMPLE,
                content: @Composable () -> Unit) {
    val colors = when (skin) {
        AppSkin.SIMPLE -> FinderColors
        AppSkin.KAWAII -> KawaiiColors
    }
    CompositionLocalProvider(LocalSelfieSkin provides skin) {
        MaterialTheme(colorScheme = colors,
            typography = if (skin == AppSkin.KAWAII) KawaiiTypography else SimpleTypography,
            shapes = if (skin == AppSkin.KAWAII) KawaiiShapes else Shapes(), content = content)
    }
}
