package com.tutionpay.ui.theme

import androidx.compose.ui.graphics.Color

// Tution Pay — Signature Emerald, Forest & Gold EdTech + FinTech Brand Palette
// Completely distinct brand identity while matching Tutor Pay's high-contrast elevation & polish.

// Core Brand — Deep Emerald & Gold
val EmeraldPrimary = Color(0xFF0A4A28)
val EmeraldForest = Color(0xFF06301A)
val EmeraldHeroMid = Color(0xFF083D21)
val EmeraldBright = Color(0xFF147542)
val EmeraldVibrant = Color(0xFF1D9A5A)
val EmeraldSoftLight = Color(0xFFDCEFE3)
val EmeraldOnContainerLight = Color(0xFF052E18)
val EmeraldSoftDark = Color(0xFF103421)
val EmeraldDarkAccent = Color(0xFF34D399)
val EmeraldOnContainerDark = Color(0xFFBDF7DA)

val GoldAccent = Color(0xFFF5C518)
val GoldStart = Color(0xFFFFD84D)
val GoldEnd = Color(0xFFE0A800)
val GoldDeep = Color(0xFF8F6A00)             // AA+ contrast gold ink on light surfaces
val GoldSoftLight = Color(0xFFFFF5CE)
val GoldOnContainerLight = Color(0xFF423100)
val GoldSoftDark = Color(0xFF352B0A)
val GoldOnContainerDark = Color(0xFFFFE999)

val NavyInk = Color(0xFF0D1B2A)

// Semantic Status & Category Accents (crisp in both themes)
val StatusPaid = Color(0xFF0F7A3E)
val StatusPaidSoftLight = Color(0xFFDEF6E8)
val StatusPaidDark = Color(0xFF34D399)
val StatusPaidSoftDark = Color(0xFF0C3321)

val StatusPartial = Color(0xFFB06800)
val StatusPartialSoftLight = Color(0xFFFFF1D6)
val StatusPartialDark = Color(0xFFFBBF24)
val StatusPartialSoftDark = Color(0xFF382708)

val StatusDue = Color(0xFFC81E1E)
val StatusDueSoftLight = Color(0xFFFEE4E2)
val StatusDueDark = Color(0xFFF87171)
val StatusDueSoftDark = Color(0xFF3C1618)

val StatusUpcoming = Color(0xFF155CC2)
val StatusUpcomingSoftLight = Color(0xFFE2EEFF)
val StatusUpcomingDark = Color(0xFF60A5FA)
val StatusUpcomingSoftDark = Color(0xFF112848)

val StatusInactive = Color(0xFF52606D)
val StatusInactiveSoftLight = Color(0xFFEBEFF2)
val StatusInactiveDark = Color(0xFF9FB0BE)
val StatusInactiveSoftDark = Color(0xFF1D2930)

val VioletAccent = Color(0xFF6D4AFF)
val VioletSoftLight = Color(0xFFEEEAFF)
val VioletDark = Color(0xFFA78BFA)
val VioletSoftDark = Color(0xFF251C44)

val TealAccent = Color(0xFF0D7C72)
val TealSoftLight = Color(0xFFDDF6F3)
val TealDark = Color(0xFF2DD4BF)
val TealSoftDark = Color(0xFF0C2F2D)

// Light Mode — Crisp Porcelain-Mint Elevation Ladder
val LightBg = Color(0xFFF4F8F5)              // Level 0 Base canvas
val LightSurface = Color(0xFFFFFFFF)         // Level 1 Pure white cards & light dock
val LightSurfaceLow = Color(0xFFF8FBF9)      // Subtle nested card
val LightSurfaceMid = Color(0xFFEAF2ED)      // Level 2 Recessed inputs / pills
val LightSurfaceHigh = Color(0xFFD9E6DF)     // Level 3 Progress tracks
val LightInk = Color(0xFF0D1B2A)             // Authoritative deep navy ink
val LightMuted = Color(0xFF334A40)           // Crisp high-contrast secondary (WCAG AA+)
val LightBorder = Color(0xFFC6DBD0)          // Crisp 1dp visible outline separating shapes/fills
val LightOutlineStrong = Color(0xFF8AA898)

// Dark Mode — Layered Obsidian-Emerald Elevation Ladder
val DarkBg = Color(0xFF07110C)               // Level 0 Deep obsidian emerald
val DarkSurface = Color(0xFF0E1F17)          // Level 1 Cards (distinctly elevated)
val DarkSurfaceLow = Color(0xFF0A1811)       // Level 1 Recessed
val DarkSurfaceMid = Color(0xFF162C21)       // Level 2 Chips / inputs / secondary buttons
val DarkSurfaceHigh = Color(0xFF203D2F)      // Level 3 Progress tracks / controls
val DarkDock = Color(0xFF0A1811)             // Bottom dock
val DarkInk = Color(0xFFF4FAF6)              // Crisp white-mint typography
val DarkMuted = Color(0xFFB8D1C4)            // High-legibility cool mint slate
val DarkBorder = Color(0x3070D6A0)           // Subtle luminous emerald rim border
val DarkDockRim = Color(0x3D6BE2A5)          // Specular rim on dark dock
val DarkOutlineStrong = Color(0xFF3B6650)

// Hero Gradients (rich emerald depth in both themes)
val LightHeroStart = EmeraldPrimary
val LightHeroMid = EmeraldHeroMid
val LightHeroEnd = EmeraldForest

val DarkHeroStart = Color(0xFF0F6035)
val DarkHeroMid = Color(0xFF0A4224)
val DarkHeroEnd = Color(0xFF052212)

// Legacy compatibility aliases
val MintBackground = LightBg
