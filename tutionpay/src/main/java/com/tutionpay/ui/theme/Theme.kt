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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Brand palette inspired by the Tution Pay emerald & gold identity
val EmeraldPrimary = Color(0xFF0A4A28)
val EmeraldForest = Color(0xFF06301A)
val EmeraldBright = Color(0xFF147542)
val EmeraldSoftLight = Color(0xFFDCEFE2)
val EmeraldSoftDark = Color(0xFF143825)
val GoldAccent = Color(0xFFF5C518)
val GoldSoftLight = Color(0xFFFFF4C7)
val GoldSoftDark = Color(0xFF3A300B)
val MintBackground = Color(0xFFF4FAF6)
val NavyInk = Color(0xFF0D1B2A)

// Semantic status colors (exact match to approved PDF spec)
val StatusPaid = Color(0xFF12823F)
val StatusPartial = Color(0xFFB96F00)
val StatusDue = Color(0xFFC81E1E)
val StatusUpcoming = Color(0xFF1668C4)
val StatusInactive = Color(0xFF62686E)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftLight,
    onPrimaryContainer = EmeraldForest,
    secondary = Color(0xFF9C7800),
    onSecondary = Color.White,
    secondaryContainer = GoldSoftLight,
    onSecondaryContainer = Color(0xFF3B2E00),
    tertiary = StatusUpcoming,
    onTertiary = Color.White,
    background = MintBackground,
    onBackground = Color(0xFF112018),
    surface = Color.White,
    onSurface = Color(0xFF112018),
    surfaceVariant = Color(0xFFE7F2EB),
    onSurfaceVariant = Color(0xFF3B5245),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FCF9),
    surfaceContainer = Color(0xFFEDF6F0),
    surfaceContainerHigh = Color(0xFFE2EFE7),
    surfaceContainerHighest = Color(0xFFD6E7DC),
    outline = Color(0xFF9AB4A4),
    outlineVariant = Color(0xFFCADCD1),
    error = StatusDue,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = EmeraldForest,
    primaryContainer = EmeraldSoftDark,
    onPrimaryContainer = Color(0xFFC6F6D5),
    secondary = GoldAccent,
    onSecondary = Color(0xFF281F00),
    secondaryContainer = GoldSoftDark,
    onSecondaryContainer = Color(0xFFFFE680),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0A2540),
    background = Color(0xFF08140E),
    onBackground = Color(0xFFEDF7F1),
    surface = Color(0xFF0E1F16),
    onSurface = Color(0xFFEDF7F1),
    surfaceVariant = Color(0xFF173022),
    onSurfaceVariant = Color(0xFFB5CFC0),
    surfaceContainerLowest = Color(0xFF06100B),
    surfaceContainerLow = Color(0xFF0E1F16),
    surfaceContainer = Color(0xFF13291D),
    surfaceContainerHigh = Color(0xFF193525),
    surfaceContainerHighest = Color(0xFF21422F),
    outline = Color(0xFF3D634E),
    outlineVariant = Color(0xFF244332),
    error = Color(0xFFF87171),
    onError = Color(0xFF3F0808)
)

@Immutable
data class TutionPayExtendedColors(
    val isDark: Boolean,
    val heroStart: Color,
    val heroEnd: Color,
    val gold: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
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
    val cardBorder: Color,
    val subtleText: Color,
    val dockSurface: Color
)

private val LightExtendedColors = TutionPayExtendedColors(
    isDark = false,
    heroStart = EmeraldPrimary,
    heroEnd = EmeraldForest,
    gold = GoldAccent,
    goldContainer = GoldSoftLight,
    onGoldContainer = Color(0xFF3B2E00),
    paid = StatusPaid,
    paidSoft = Color(0xFFE3F5EA),
    partial = StatusPartial,
    partialSoft = Color(0xFFFFF1DB),
    due = StatusDue,
    dueSoft = Color(0xFFFCE8E8),
    upcoming = StatusUpcoming,
    upcomingSoft = Color(0xFFE4F0FC),
    inactive = StatusInactive,
    inactiveSoft = Color(0xFFECEFF1),
    cardBorder = Color(0xFFCCE0D4),
    subtleText = Color(0xFF475F52),
    dockSurface = Color.White
)

private val DarkExtendedColors = TutionPayExtendedColors(
    isDark = true,
    heroStart = Color(0xFF0E5C33),
    heroEnd = Color(0xFF072B17),
    gold = GoldAccent,
    goldContainer = GoldSoftDark,
    onGoldContainer = Color(0xFFFFE680),
    paid = Color(0xFF4ADE80),
    paidSoft = Color(0xFF103622),
    partial = Color(0xFFFBBF24),
    partialSoft = Color(0xFF3A2A0A),
    due = Color(0xFFF87171),
    dueSoft = Color(0xFF3B1515),
    upcoming = Color(0xFF60A5FA),
    upcomingSoft = Color(0xFF122844),
    inactive = Color(0xFF9CA3AF),
    inactiveSoft = Color(0xFF1F2933),
    cardBorder = Color(0xFF224231),
    subtleText = Color(0xFFB5CFC0),
    dockSurface = Color(0xFF0C1C14)
)

val LocalTutionColors = staticCompositionLocalOf { LightExtendedColors }

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
