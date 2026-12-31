package com.tutionpay.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tutionpay.R

/**
 * Multi-weight static TTF families (400..800) matching Tutor Pay's exact typography benchmark.
 */
val JakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_400, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_500, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_600, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_700, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_800, FontWeight.ExtraBold)
)

val ManropeFontFamily = FontFamily(
    Font(R.font.manrope_400, FontWeight.Normal),
    Font(R.font.manrope_500, FontWeight.Medium),
    Font(R.font.manrope_600, FontWeight.SemiBold),
    Font(R.font.manrope_700, FontWeight.Bold),
    Font(R.font.manrope_800, FontWeight.ExtraBold)
)

val BengaliFontFamily = FontFamily(
    Font(R.font.noto_sans_bengali_400, FontWeight.Normal),
    Font(R.font.noto_sans_bengali_500, FontWeight.Medium),
    Font(R.font.noto_sans_bengali_600, FontWeight.SemiBold),
    Font(R.font.noto_sans_bengali_700, FontWeight.Bold),
    Font(R.font.noto_sans_bengali_800, FontWeight.ExtraBold)
)

// Brand mark & PDF report display families
val LobsterBrandFamily = FontFamily(Font(R.font.lobster, FontWeight.Normal))
val GreatVibesFamily = FontFamily(Font(R.font.great_vibes, FontWeight.Normal))
val PlayfairFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Bold))
val CinzelFamily = FontFamily(Font(R.font.cinzel, FontWeight.Bold))

val TabularNumberFamily = JakartaFontFamily

/**
 * Exact parity with Tutor Pay's high-authority FinTech typography hierarchy:
 * crisp tracking, tabular numerals, true bold/extrabold weights, and +4sp Bangla line-height bump
 * so conjuncts/কার never clip vertically.
 */
fun buildTutionPayTypography(bengali: Boolean): Typography {
    val display = if (bengali) BengaliFontFamily else JakartaFontFamily
    val body = if (bengali) BengaliFontFamily else ManropeFontFamily
    val lsTight = if (bengali) 0.sp else (-0.8).sp
    val lsMed = if (bengali) 0.sp else (-0.35).sp
    val lsSub = if (bengali) 0.sp else (-0.2).sp
    val lhBump = if (bengali) 4 else 0

    return Typography(
        // Hero financial values: 38sp ExtraBold with tabular numerals
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 38.sp,
            lineHeight = (44 + lhBump).sp,
            letterSpacing = if (bengali) 0.sp else (-1.1).sp,
            fontFeatureSettings = "tnum"
        ),
        // Main page headings / welcome greeting: 30sp ExtraBold
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            lineHeight = (36 + lhBump).sp,
            letterSpacing = lsTight
        ),
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = (32 + lhBump).sp,
            letterSpacing = if (bengali) 0.sp else (-0.55).sp
        ),
        // Card values / large headings: 28sp ExtraBold
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            lineHeight = (34 + lhBump).sp,
            letterSpacing = if (bengali) 0.sp else (-0.6).sp
        ),
        // Section headings: 21sp Bold
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            lineHeight = (27 + lhBump).sp,
            letterSpacing = lsMed
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = (25 + lhBump).sp,
            letterSpacing = lsSub
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = (24 + lhBump).sp,
            letterSpacing = lsSub
        ),
        // Card titles: 16sp Bold
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = (22 + lhBump).sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = (21 + lhBump).sp
        ),
        // Body text: 15.5sp Medium
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 15.5.sp,
            lineHeight = (22 + lhBump).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = (21 + lhBump).sp
        ),
        // Supporting info / metadata: 13.5sp Medium
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            lineHeight = (19 + lhBump).sp
        ),
        // Buttons & strong action labels: 14.5sp Bold
        labelLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp,
            lineHeight = (19 + lhBump).sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            lineHeight = (17 + lhBump).sp
        ),
        // Navigation labels: 12.5sp SemiBold
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = (16 + lhBump).sp
        )
    )
}
