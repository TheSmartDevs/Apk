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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

@Immutable
data class LedgerExtendedColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val goldAccent: Color,
    val mutedText: Color,
    val hairline: Color,
    val coral: Color,
    val coralEnd: Color,
    val onCoral: Color,
    val coralText: Color,
    val coralContainer: Color,
    val sandSurface: Color,
    val sandTrack: Color,
    val dockBg: Color,
    val dockIcon: Color,
    val cardBorder: Color,
    val dockRim: Color,
    val isDark: Boolean
) {
    val coralBrush: Brush
        get() = Brush.linearGradient(listOf(coral, coralEnd))
}

private val LightExtendedColors = LedgerExtendedColors(
    success = SoftSageSuccess,
    successContainer = SoftSageContainer,
    onSuccessContainer = OnSoftSageContainer,
    warning = CoralDeep,
    warningContainer = CoralContainer,
    onWarningContainer = OnCoralContainer,
    info = SlateInfo,
    infoContainer = SlateInfoContainer,
    onInfoContainer = OnSlateInfoContainer,
    heroStart = HeroEmeraldStart,
    heroEnd = HeroEmeraldEnd,
    goldAccent = CoralDeep,
    mutedText = WarmStoneText,
    hairline = WarmBorder,
    coral = LightCoralStart,
    coralEnd = LightCoralEnd,
    onCoral = PureWhiteSurface,
    coralText = CoralDeep,
    coralContainer = CoralContainer,
    sandSurface = WarmSandSurface,
    sandTrack = WarmSandTrack,
    dockBg = PureWhiteSurface,
    dockIcon = WarmStoneText,
    cardBorder = WarmBorder,
    dockRim = WarmBorder,
    isDark = false
)

private val DarkExtendedColors = LedgerExtendedColors(
    success = DarkSageSuccess,
    successContainer = DarkSageContainer,
    onSuccessContainer = DarkOnSageContainer,
    warning = CoralAccent,
    warningContainer = DarkCoralContainer,
    onWarningContainer = DarkOnCoralContainer,
    info = DarkSlateInfo,
    infoContainer = DarkSlateInfoContainer,
    onInfoContainer = DarkOnSlateInfoContainer,
    heroStart = DarkHeroEmeraldStart,
    heroEnd = DarkHeroEmeraldEnd,
    goldAccent = CoralAccent,
    mutedText = DarkMuted,
    hairline = DarkHairline,
    coral = CoralAccent,
    coralEnd = CoralGradientEnd,
    onCoral = Color(0xFF14100E),
    coralText = CoralAccent,
    coralContainer = DarkCoralContainer,
    sandSurface = DarkSurfaceMid,
    sandTrack = DarkSurfaceHigh,
    dockBg = DarkDock,
    dockIcon = Color(0xFF9FB0C7),
    cardBorder = DarkHairline,
    dockRim = Color(0x26FFFFFF),
    isDark = true
)

val LocalLedgerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = CharcoalInk,
    onPrimary = PureWhiteSurface,
    primaryContainer = CoralContainer,
    onPrimaryContainer = OnCoralContainer,
    secondary = CoralAccent,
    onSecondary = CharcoalDock,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = OnCoralContainer,
    tertiary = SlateInfo,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = SlateInfoContainer,
    onTertiaryContainer = OnSlateInfoContainer,
    error = SoftCrimsonError,
    onError = PureWhiteSurface,
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = OnSoftCrimsonContainer,
    background = WarmCreamBg,
    onBackground = CharcoalInk,
    surface = PureWhiteSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSandSurface,
    onSurfaceVariant = WarmStoneText,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = SoftCreamSurface,
    surfaceContainer = WarmSandSurface,
    surfaceContainerHigh = WarmSandTrack,
    outline = WarmOutlineStrong,
    outlineVariant = WarmBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralAccent,
    onPrimary = CharcoalDock,
    primaryContainer = DarkCoralContainer,
    onPrimaryContainer = DarkOnCoralContainer,
    secondary = CoralAccent,
    onSecondary = CharcoalDock,
    secondaryContainer = DarkCoralContainer,
    onSecondaryContainer = DarkOnCoralContainer,
    tertiary = DarkSlateInfo,
    onTertiary = CharcoalDock,
    tertiaryContainer = DarkSlateInfoContainer,
    onTertiaryContainer = DarkOnSlateInfoContainer,
    error = DarkCrimsonError,
    onError = CharcoalDock,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = DarkOnCrimsonContainer,
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceMid,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceMid,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkHairline
)

val TutorLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun TutorLedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalLedgerColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TutorLedgerTypography,
            shapes = TutorLedgerShapes,
            content = content
        )
    }
}

object LedgerTheme {
    val colors: LedgerExtendedColors
        @Composable get() = LocalLedgerColors.current
}
