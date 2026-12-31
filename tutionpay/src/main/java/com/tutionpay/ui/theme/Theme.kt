package com.tutionpay.ui.theme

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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = GoldDeep,
    onSecondary = Color.White,
    secondaryContainer = GoldSoftLight,
    onSecondaryContainer = GoldOnContainerLight,
    tertiary = StatusUpcoming,
    onTertiary = Color.White,
    tertiaryContainer = StatusUpcomingSoftLight,
    onTertiaryContainer = Color(0xFF0F2D5E),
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
    surfaceContainerHighest = Color(0xFFC9DCD1),
    outline = LightOutlineStrong,
    outlineVariant = LightBorder,
    error = StatusDue,
    onError = Color.White,
    errorContainer = StatusDueSoftLight,
    onErrorContainer = Color(0xFF7A1212)
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkAccent,
    onPrimary = EmeraldForest,
    primaryContainer = EmeraldSoftDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = GoldAccent,
    onSecondary = Color(0xFF281F00),
    secondaryContainer = GoldSoftDark,
    onSecondaryContainer = GoldOnContainerDark,
    tertiary = StatusUpcomingDark,
    onTertiary = Color(0xFF09203A),
    tertiaryContainer = StatusUpcomingSoftDark,
    onTertiaryContainer = Color(0xFFCDE2FF),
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
    surfaceContainerHighest = Color(0xFF284C3B),
    outline = DarkOutlineStrong,
    outlineVariant = DarkBorder,
    error = StatusDueDark,
    onError = Color(0xFF3F0808),
    errorContainer = StatusDueSoftDark,
    onErrorContainer = Color(0xFFFFD0D4)
)

@Immutable
data class TutionPayExtendedColors(
    val isDark: Boolean,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val gold: Color,
    val goldStart: Color,
    val goldEnd: Color,
    val goldText: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val emeraldAccent: Color,
    val emeraldContainer: Color,
    val paid: Color,
    val paidSoft: Color,
    val partial: Color,
    val partialSoft: Color,
    val due: Color,
    val dueSoft: Color,
    val upcoming: Color,
    val upcomingSoft: Color,
    val inactive: Color,
    val inactiveSoft: Color,
    val violet: Color,
    val violetSoft: Color,
    val teal: Color,
    val tealSoft: Color,
    val cardBorder: Color,
    val hairline: Color,
    val mutedText: Color,
    val subtleText: Color,
    val sandSurface: Color,
    val sandTrack: Color,
    val dockSurface: Color,
    val dockIcon: Color,
    val dockRim: Color
) {
    val heroBrush: Brush
        get() = Brush.linearGradient(listOf(heroStart, heroMid, heroEnd))

    val emeraldCtaBrush: Brush
        get() = Brush.linearGradient(
            if (isDark) listOf(Color(0xFF147A46), Color(0xFF0C5A32), Color(0xFF083F22))
            else listOf(Color(0xFF127240), EmeraldPrimary, EmeraldForest)
        )

    val goldBrush: Brush
        get() = Brush.linearGradient(listOf(goldStart, gold, goldEnd))

    val goldProgressBrush: Brush
        get() = Brush.linearGradient(listOf(goldEnd, gold, goldStart))
}

private val LightExtendedColors = TutionPayExtendedColors(
    isDark = false,
    heroStart = LightHeroStart,
    heroMid = LightHeroMid,
    heroEnd = LightHeroEnd,
    gold = GoldAccent,
    goldStart = GoldStart,
    goldEnd = GoldEnd,
    goldText = GoldDeep,
    goldContainer = GoldSoftLight,
    onGoldContainer = GoldOnContainerLight,
    emeraldAccent = EmeraldPrimary,
    emeraldContainer = EmeraldSoftLight,
    paid = StatusPaid,
    paidSoft = StatusPaidSoftLight,
    partial = StatusPartial,
    partialSoft = StatusPartialSoftLight,
    due = StatusDue,
    dueSoft = StatusDueSoftLight,
    upcoming = StatusUpcoming,
    upcomingSoft = StatusUpcomingSoftLight,
    inactive = StatusInactive,
    inactiveSoft = StatusInactiveSoftLight,
    violet = VioletAccent,
    violetSoft = VioletSoftLight,
    teal = TealAccent,
    tealSoft = TealSoftLight,
    cardBorder = LightBorder,
    hairline = LightBorder,
    mutedText = LightMuted,
    subtleText = LightMuted,
    sandSurface = LightSurfaceMid,
    sandTrack = LightSurfaceHigh,
    dockSurface = LightSurface,
    dockIcon = LightMuted,
    dockRim = LightBorder
)

private val DarkExtendedColors = TutionPayExtendedColors(
    isDark = true,
    heroStart = DarkHeroStart,
    heroMid = DarkHeroMid,
    heroEnd = DarkHeroEnd,
    gold = GoldAccent,
    goldStart = GoldStart,
    goldEnd = GoldEnd,
    goldText = GoldAccent,
    goldContainer = GoldSoftDark,
    onGoldContainer = GoldOnContainerDark,
    emeraldAccent = EmeraldDarkAccent,
    emeraldContainer = EmeraldSoftDark,
    paid = StatusPaidDark,
    paidSoft = StatusPaidSoftDark,
    partial = StatusPartialDark,
    partialSoft = StatusPartialSoftDark,
    due = StatusDueDark,
    dueSoft = StatusDueSoftDark,
    upcoming = StatusUpcomingDark,
    upcomingSoft = StatusUpcomingSoftDark,
    inactive = StatusInactiveDark,
    inactiveSoft = StatusInactiveSoftDark,
    violet = VioletDark,
    violetSoft = VioletSoftDark,
    teal = TealDark,
    tealSoft = TealSoftDark,
    cardBorder = DarkBorder,
    hairline = DarkBorder,
    mutedText = DarkMuted,
    subtleText = DarkMuted,
    sandSurface = DarkSurfaceMid,
    sandTrack = DarkSurfaceHigh,
    dockSurface = DarkDock,
    dockIcon = Color(0xFF9AC2AE),
    dockRim = DarkDockRim
)

val LocalTutionColors = staticCompositionLocalOf { LightExtendedColors }

// Exact shape radius parity with Tutor Pay
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TutionPayTheme(
    darkTheme: Boolean,
    bengali: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val typography = buildTutionPayTypography(bengali)

    CompositionLocalProvider(LocalTutionColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}

object TutionTheme {
    val colors: TutionPayExtendedColors
        @Composable get() = LocalTutionColors.current
}
