package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppLanguage

/**
 * REAL multi-weight static TTF families (verified OS/2 usWeightClass = 400..800).
 * Replaces previous single-weight Regular-only files that prevented bold rendering.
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

val NotoSansBengaliFontFamily = FontFamily(
    Font(R.font.noto_sans_bengali_400, FontWeight.Normal),
    Font(R.font.noto_sans_bengali_500, FontWeight.Medium),
    Font(R.font.noto_sans_bengali_600, FontWeight.SemiBold),
    Font(R.font.noto_sans_bengali_700, FontWeight.Bold),
    Font(R.font.noto_sans_bengali_800, FontWeight.ExtraBold)
)

// Exported family aliases matching existing screen references
val OutfitFontFamily = JakartaFontFamily
val BricolageFontFamily = JakartaFontFamily
val DisplaySerifFamily = JakartaFontFamily
val SansFamily = ManropeFontFamily
val MonoFamily = JakartaFontFamily

/**
 * Builds deliberate high-authority FinTech typography with true font weights
 * and generous vertical line-heights when Bangla is active (so conjuncts/কার never clip).
 */
fun typographyFor(language: AppLanguage): Typography {
    val isBn = language == AppLanguage.BANGLA
    val display = if (isBn) NotoSansBengaliFontFamily else JakartaFontFamily
    val body = if (isBn) NotoSansBengaliFontFamily else ManropeFontFamily
    val lsTight = if (isBn) 0.sp else (-0.8).sp
    val lsMed = if (isBn) 0.sp else (-0.35).sp
    val lsSub = if (isBn) 0.sp else (-0.2).sp
    val lhBump = if (isBn) 4 else 0

    return Typography(
        // Hero financial values: 38sp ExtraBold (36–44sp target)
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 38.sp,
            lineHeight = (44 + lhBump).sp,
            letterSpacing = if (isBn) 0.sp else (-1.1).sp,
            fontFeatureSettings = "tnum"
        ),
        // Main page headings / welcome greeting: 30sp ExtraBold (28–34sp target)
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            lineHeight = (36 + lhBump).sp,
            letterSpacing = lsTight
        ),
        // Card values / large headings: 28sp ExtraBold (28–34sp target)
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            lineHeight = (34 + lhBump).sp,
            letterSpacing = if (isBn) 0.sp else (-0.6).sp
        ),
        // Section headings: 21sp Bold (20–24sp target)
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
        // Card titles: 16sp SemiBold/Bold (15–17sp target)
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
        // Body text: 15.5sp Medium (15–16sp target)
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
        // Supporting info / metadata: 13.5sp Medium (13–14sp target)
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            lineHeight = (19 + lhBump).sp
        ),
        // Buttons & strong action labels: Bold/SemiBold 14.5sp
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
        // Navigation labels: 12.5sp SemiBold (12–14sp target)
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = (16 + lhBump).sp
        )
    )
}

val TutorLedgerTypography: Typography = typographyFor(AppLanguage.ENGLISH)
