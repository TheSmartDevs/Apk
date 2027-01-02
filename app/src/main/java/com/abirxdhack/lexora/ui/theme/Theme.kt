package com.abirxdhack.lexora.ui.theme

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
import com.abirxdhack.lexora.data.ThemeMode

private val LexoraLightColors = lightColorScheme(
    primary = LexoraPurple,
    onPrimary = Color.White,
    primaryContainer = LexoraLavenderPill,
    onPrimaryContainer = LexoraPurpleDeep,
    secondary = Color(0xFF835CE0),
    onSecondary = Color.White,
    secondaryContainer = LexoraSoftLavender,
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
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF8E1B1B),
)

private val LexoraDarkColors = darkColorScheme(
    primary = LexoraPurpleBright,
    onPrimary = Color(0xFF130829),
    primaryContainer = Color(0xFF2D1E57),
    onPrimaryContainer = Color(0xFFE9DEFF),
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
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF3E0A0A),
    errorContainer = Color(0xFF3B1926),
    onErrorContainer = Color(0xFFFFD6DF),
)

private val LexoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class LexoraExtendedColors(
    val isDark: Boolean,
    val textScale: Float,
    val softLavender: Color,
    val exampleSurface: Color,
    val exampleAccentBar: Color,
    val chipSurface: Color,
    val chipBorder: Color,
    val chipText: Color,
    val dividerColor: Color,
    val headerTop: Color,
    val headerMid: Color,
    val headerBottom: Color,
    val circleButtonBg: Color,
    val circleButtonBorder: Color,
    val exploreStart: Color,
    val exploreEnd: Color,
    val footerStart: Color,
    val footerEnd: Color,
    val bookCoverPrimary: Color,
    val bookCoverSecondary: Color,
    val bookPages: Color,
    val bottomBarBg: Color,
)

private val LightExtended = LexoraExtendedColors(
    isDark = false,
    textScale = 1.0f,
    softLavender = LexoraSoftLavender,
    exampleSurface = LexoraSoftLavender,
    exampleAccentBar = LexoraPurple,
    chipSurface = LightChipSurface,
    chipBorder = LightChipBorder,
    chipText = LightChipText,
    dividerColor = LightOutlineSubtle,
    headerTop = LightHeaderTop,
    headerMid = LightHeaderMid,
    headerBottom = LightHeaderBottom,
    circleButtonBg = Color.White.copy(alpha = 0.92f),
    circleButtonBorder = LightOutlineSubtle,
    exploreStart = LightExploreStart,
    exploreEnd = LightExploreEnd,
    footerStart = Color(0xFF6B42CC),
    footerEnd = Color(0xFF8A5AF5),
    bookCoverPrimary = Color(0xFF7048CF),
    bookCoverSecondary = Color(0xFF9E7DF2),
    bookPages = Color(0xFFFAF8FF),
    bottomBarBg = Color.White,
)

private val DarkExtended = LexoraExtendedColors(
    isDark = true,
    textScale = 1.0f,
    softLavender = DarkSurfaceVariant,
    exampleSurface = LexoraDarkExampleSurface,
    exampleAccentBar = LexoraPurpleBright,
    chipSurface = DarkChipSurface,
    chipBorder = DarkChipBorder,
    chipText = DarkChipText,
    dividerColor = LexoraDarkDivider,
    headerTop = DarkHeaderTop,
    headerMid = DarkHeaderMid,
    headerBottom = DarkHeaderBottom,
    circleButtonBg = Color(0xFF1E1736),
    circleButtonBorder = Color(0xFF342A54),
    exploreStart = DarkExploreStart,
    exploreEnd = DarkExploreEnd,
    footerStart = Color(0xFF5D2EC2),
    footerEnd = Color(0xFF8B4CFF),
    bookCoverPrimary = Color(0xFF8D54FF),
    bookCoverSecondary = Color(0xFFB58BFF),
    bookPages = Color(0xFFE7DEFF),
    bottomBarBg = Color(0xFF120E22),
)

val LocalLexoraMeta = staticCompositionLocalOf { LightExtended }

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
    val meta = (if (darkTheme) DarkExtended else LightExtended).copy(textScale = textScale)

    CompositionLocalProvider(LocalLexoraMeta provides meta) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildLexoraTypography(textScale),
            shapes = LexoraShapes,
            content = content,
        )
    }
}
