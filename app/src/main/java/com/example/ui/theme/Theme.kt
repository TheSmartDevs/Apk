package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val LexoraLightColors = lightColorScheme(
    primary = LexoraPurple,
    onPrimary = Color.White,
    primaryContainer = LexoraLavenderPill,
    onPrimaryContainer = LexoraPurpleDeep,
    secondary = LexoraPurpleBright,
    onSecondary = Color.White,
    secondaryContainer = LexoraLavenderTrack,
    onSecondaryContainer = LightOnBackground,
    tertiary = LexoraGold,
    onTertiary = LightOnBackground,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
)

private val LexoraDarkColors = darkColorScheme(
    primary = LexoraPurpleBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B1C57),
    onPrimaryContainer = Color(0xFFE6DCFF),
    secondary = LexoraVioletSoft,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnBackground,
    tertiary = LexoraGold,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
)

private val LexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class LexoraExtendedColors(
    val isDark: Boolean,
    val textScale: Float,
)

val LocalLexoraMeta = staticCompositionLocalOf { LexoraExtendedColors(isDark = false, textScale = 1.0f) }

@Composable
fun LexoraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) LexoraDarkColors else LexoraLightColors
    val meta = LexoraExtendedColors(isDark = darkTheme, textScale = textScale)

    CompositionLocalProvider(LocalLexoraMeta provides meta) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildLexoraTypography(textScale),
            shapes = LexoraShapes,
            content = content,
        )
    }
}
