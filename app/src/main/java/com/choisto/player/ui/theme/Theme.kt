package com.choisto.player.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// ─────────────────────────────────────────────────────────────────────────────
//  Palette sombre « Nocturne » : on aligne les rôles de fond/surface sur l'écran
//  Bibliothèque (1a) pour que toute l'app partage la même base immersive.
// ─────────────────────────────────────────────────────────────────────────────
private val NocturneBg = Color(0xFF0D0B12)
private val NocturneSurfaceLow = Color(0xFF141118)
private val NocturneSurface = Color(0xFF191621)
private val NocturneSurfaceHigh = Color(0xFF211D2A)
private val NocturneSurfaceHighest = Color(0xFF2A2533)

private val DarkColors = darkColorScheme(
    primary = Violet80,
    onPrimary = Color(0xFF1C0D3F),
    primaryContainer = VioletContainerDark,
    onPrimaryContainer = OnVioletContainerDark,
    secondary = VioletGrey80,
    onSecondary = Color(0xFF332D41),
    secondaryContainer = VioletGreyContainerDark,
    onSecondaryContainer = OnVioletGreyContainerDark,
    tertiary = Pink80,
    onTertiary = Color(0xFF4A2545),
    tertiaryContainer = PinkContainerDark,
    onTertiaryContainer = OnPinkContainerDark,
    background = NocturneBg,
    onBackground = Color(0xFFECE7F2),
    surface = NocturneBg,
    onSurface = Color(0xFFECE7F2),
    surfaceVariant = Color(0xFF332D3D),
    onSurfaceVariant = Color(0xFF9B91A8),
    outline = Color(0xFF6F6679),
    surfaceContainerLowest = Color(0xFF09080C),
    surfaceContainerLow = NocturneSurfaceLow,
    surfaceContainer = NocturneSurface,
    surfaceContainerHigh = NocturneSurfaceHigh,
    surfaceContainerHighest = NocturneSurfaceHighest,
)

private val LightColors = lightColorScheme(
    primary = Violet40,
    onPrimary = Color.White,
    primaryContainer = VioletContainerLight,
    onPrimaryContainer = OnVioletContainerLight,
    secondary = VioletGrey40,
    onSecondary = Color.White,
    secondaryContainer = VioletGreyContainerLight,
    onSecondaryContainer = OnVioletGreyContainerLight,
    tertiary = Pink40,
    onTertiary = Color.White,
    tertiaryContainer = PinkContainerLight,
    onTertiaryContainer = OnPinkContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = BackgroundLight,
    onSurface = OnBackgroundLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
)

@Composable
fun ChoistoTheme(
    // « Nocturne » est un thème sombre par essence : on force le sombre pour garder
    // l'identité immersive quelle que soit la luminosité du système. Repasse à
    // `isSystemInDarkTheme()` si tu veux de nouveau suivre le réglage du téléphone.
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
