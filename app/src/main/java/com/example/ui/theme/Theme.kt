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
import com.example.domain.AppLanguage
import com.example.domain.ThemeMode
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor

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
    val indigo: Color,
    val indigoContainer: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val goldAccent: Color,
    val goldText: Color,
    val goldContainer: Color,
    val mutedText: Color,
    val hairline: Color,
    val coral: Color,
    val coralStart: Color,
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
        get() = Brush.linearGradient(listOf(coralStart, coral, coralEnd))

    val goldProgressBrush: Brush
        get() = Brush.linearGradient(listOf(coralEnd, coral, goldAccent))

    val heroNavyBrush: Brush
        get() = Brush.linearGradient(listOf(heroStart, heroMid, heroEnd))
}

private val LightExtendedColors = LedgerExtendedColors(
    success = EmeraldDeep,
    successContainer = EmeraldContainer,
    onSuccessContainer = OnEmeraldContainer,
    warning = PremiumGoldDeep,
    warningContainer = PremiumGoldContainer,
    onWarningContainer = Color(0xFF5A3B00),
    info = RoyalBlueDeep,
    infoContainer = RoyalBlueContainer,
    onInfoContainer = OnRoyalBlueContainer,
    indigo = IndigoDeep,
    indigoContainer = IndigoContainer,
    heroStart = RoyalNavyHeroStart,
    heroMid = RoyalNavyHeroMid,
    heroEnd = RoyalNavyHeroEnd,
    goldAccent = PremiumGold,
    goldText = PremiumGoldDeep,
    goldContainer = PremiumGoldContainer,
    mutedText = LightMuted,
    hairline = LightBorder,
    coral = CoralOrange,
    coralStart = CoralOrangeLightStart,
    coralEnd = CoralOrangeEnd,
    onCoral = Color.White,
    coralText = CoralDeep,
    coralContainer = CoralContainer,
    sandSurface = LightSurfaceMid,
    sandTrack = LightSurfaceHigh,
    dockBg = LightSurface,
    dockIcon = LightMuted,
    cardBorder = LightBorder,
    dockRim = LightBorder,
    isDark = false
)

private val DarkExtendedColors = LedgerExtendedColors(
    success = DarkEmerald,
    successContainer = DarkEmeraldContainer,
    onSuccessContainer = DarkOnEmeraldContainer,
    warning = PremiumGold,
    warningContainer = DarkGoldContainer,
    onWarningContainer = Color(0xFFFFE5A6),
    info = DarkRoyalBlue,
    infoContainer = DarkRoyalBlueContainer,
    onInfoContainer = DarkOnRoyalBlueContainer,
    indigo = Color(0xFFA78BFA),
    indigoContainer = DarkIndigoContainer,
    heroStart = DarkHeroEmeraldStart,
    heroMid = Color(0xFF0C1833),
    heroEnd = DarkHeroEmeraldEnd,
    goldAccent = PremiumGold,
    goldText = PremiumGold,
    goldContainer = DarkGoldContainer,
    mutedText = DarkMuted,
    hairline = DarkBorder,
    coral = CoralOrange,
    coralStart = CoralOrangeLightStart,
    coralEnd = CoralOrangeEnd,
    onCoral = Color.White,
    coralText = Color(0xFFFF8E73),
    coralContainer = DarkCoralContainer,
    sandSurface = DarkSurfaceMid,
    sandTrack = DarkSurfaceHigh,
    dockBg = CharcoalDock,
    dockIcon = Color(0xFF9FB0CC),
    cardBorder = DarkBorder,
    dockRim = Color(0x337EA6EB),
    isDark = true
)

val LocalLedgerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryNavy,
    onPrimary = Color.White,
    primaryContainer = CoralContainer,
    onPrimaryContainer = OnCoralContainer,
    secondary = CoralOrange,
    onSecondary = Color.White,
    secondaryContainer = PremiumGoldContainer,
    onSecondaryContainer = Color(0xFF5A3B00),
    tertiary = EmeraldBrand,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceMid,
    onSurfaceVariant = LightMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceMid,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutlineStrong,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralOrange,
    onPrimary = Color.White,
    primaryContainer = DarkCoralContainer,
    onPrimaryContainer = DarkOnCoralContainer,
    secondary = PremiumGold,
    onSecondary = PrimaryNavy,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFFFE5A6),
    tertiary = DarkEmerald,
    onTertiary = PrimaryNavy,
    tertiaryContainer = DarkEmeraldContainer,
    onTertiaryContainer = DarkOnEmeraldContainer,
    error = DarkError,
    onError = PrimaryNavy,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceMid,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceMid,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutlineStrong,
    outlineVariant = DarkBorder
)

val TutorLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TutorLedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors
    val strings = stringsFor(appLanguage)
    val typography = typographyFor(appLanguage)

    CompositionLocalProvider(
        LocalLedgerColors provides extendedColors,
        LocalStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = TutorLedgerShapes,
            content = content
        )
    }
}

object LedgerTheme {
    val colors: LedgerExtendedColors
        @Composable get() = LocalLedgerColors.current
}
