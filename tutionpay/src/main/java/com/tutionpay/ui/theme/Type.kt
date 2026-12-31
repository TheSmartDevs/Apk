package com.tutionpay.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tutionpay.R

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

val LobsterBrandFamily = FontFamily(Font(R.font.lobster, FontWeight.Normal))
val GreatVibesFamily = FontFamily(Font(R.font.great_vibes, FontWeight.Normal))
val PlayfairFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Bold))
val CinzelFamily = FontFamily(Font(R.font.cinzel, FontWeight.Bold))

fun buildTutionPayTypography(bengali: Boolean): Typography {
    val display = if (bengali) BengaliFontFamily else JakartaFontFamily
    val body = if (bengali) BengaliFontFamily else ManropeFontFamily
    return Typography(
        displayLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = display, fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp
        ),
        displaySmall = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.25).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display, fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 19.sp, lineHeight = 25.sp
        ),
        titleLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 18.sp, lineHeight = 24.sp
        ),
        titleMedium = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 15.sp, lineHeight = 21.sp
        ),
        titleSmall = TextStyle(
            fontFamily = display, fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp, lineHeight = 19.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Medium,
            fontSize = 15.sp, lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp, lineHeight = 19.sp
        ),
        bodySmall = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Medium,
            fontSize = 12.sp, lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 14.sp, lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 12.sp, lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = body, fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp, lineHeight = 14.sp
        )
    )
}
