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
    primary = LexoraRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6FF),
    onPrimaryContainer = LexoraNavyDeep,
    secondary = LexoraCyanDark,
    onSecondary = Color.White,
    secondaryContainer = LexoraTealContainer,
    onSecondaryContainer = Color(0xFF003B4A),
    tertiary = LexoraGold,
    onTertiary = LexoraNavyDeep,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFDCE4F2),
)

private val LexoraDarkColors = darkColorScheme(
    primary = LexoraCyan,
    onPrimary = LexoraNavyDeep,
    primaryContainer = Color(0xFF0E347A),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = Color(0xFF5CE1FF),
    onSecondary = LexoraNavyDeep,
    secondaryContainer = Color(0xFF073B52),
    onSecondaryContainer = Color(0xFFBDF2FF),
    tertiary = LexoraGoldSoft,
    onTertiary = LexoraNavyDeep,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1A3163),
)

private val LexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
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
