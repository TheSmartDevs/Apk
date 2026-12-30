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
    val hairline: Color
)

private val LightExtendedColors = LedgerExtendedColors(
    success = EmeraldPrimary,
    successContainer = EmeraldContainer,
    onSuccessContainer = OnEmeraldContainer,
    warning = AmberSecondary,
    warningContainer = AmberContainer,
    onWarningContainer = OnAmberContainer,
    info = SlateTertiary,
    infoContainer = SlateContainer,
    onInfoContainer = OnSlateTertiaryContainer,
    heroStart = HeroEmeraldStart,
    heroEnd = HeroEmeraldEnd,
    goldAccent = GoldAccent,
    mutedText = MutedOnSurface,
    hairline = SubtleOutline
)

private val DarkExtendedColors = LedgerExtendedColors(
    success = DarkEmeraldPrimary,
    successContainer = DarkEmeraldContainer,
    onSuccessContainer = DarkOnEmeraldContainer,
    warning = DarkAmberSecondary,
    warningContainer = DarkAmberContainer,
    onWarningContainer = DarkOnAmberContainer,
    info = DarkSlateTertiary,
    infoContainer = DarkSlateContainer,
    onInfoContainer = DarkOnSlateTertiaryContainer,
    heroStart = DarkHeroEmeraldStart,
    heroEnd = DarkHeroEmeraldEnd,
    goldAccent = GoldAccent,
    mutedText = ObsidianMuted,
    hairline = ObsidianSubtleOutline
)

val LocalLedgerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = AmberSecondary,
    onSecondary = OnAmberSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = SlateTertiary,
    onTertiary = OnSlateTertiary,
    tertiaryContainer = SlateContainer,
    onTertiaryContainer = OnSlateTertiaryContainer,
    error = CrimsonError,
    onError = OnCrimsonError,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonErrorContainer,
    background = IvoryBackground,
    onBackground = IvoryOnBackground,
    surface = PureSurface,
    onSurface = IvoryOnBackground,
    surfaceVariant = SurfaceMid,
    onSurfaceVariant = MutedOnSurface,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceMid,
    surfaceContainerHigh = SurfaceHigh,
    outline = WarmOutline,
    outlineVariant = SubtleOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmeraldPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = DarkAmberSecondary,
    onSecondary = DarkOnAmberSecondary,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = DarkOnAmberContainer,
    tertiary = DarkSlateTertiary,
    onTertiary = DarkOnSlateTertiary,
    tertiaryContainer = DarkSlateContainer,
    onTertiaryContainer = DarkOnSlateTertiaryContainer,
    error = DarkCrimsonError,
    onError = DarkOnCrimsonError,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = DarkOnCrimsonErrorContainer,
    background = ObsidianBackground,
    onBackground = Color(0xFFEAEFEC),
    surface = ObsidianSurface,
    onSurface = Color(0xFFEAEFEC),
    surfaceVariant = ObsidianSurfaceMid,
    onSurfaceVariant = ObsidianMuted,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceMid,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianSubtleOutline
)

val TutorLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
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
