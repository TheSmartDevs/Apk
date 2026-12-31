package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Tutor Pay — Premium International EdTech + FinTech Brand Palette

// Exact Brand Core
val PrimaryNavy = Color(0xFF101827)
val DeepMidnightBg = Color(0xFF0B0F19)
val RoyalNavyHeroStart = Color(0xFF0D2558)
val RoyalNavyHeroMid = Color(0xFF0C1A3A)
val RoyalNavyHeroEnd = Color(0xFF080F22)

val CoralOrange = Color(0xFFFF6848)
val CoralOrangeLightStart = Color(0xFFFF9A3D)
val CoralOrangeEnd = Color(0xFFF24B2B)
val CoralDeep = Color(0xFFD64526)          // High-contrast coral ink for Light Mode text/icons
val CoralContainer = Color(0xFFFFECE6)
val OnCoralContainer = Color(0xFF5A190B)

val PremiumGold = Color(0xFFF5B942)
val PremiumGoldDeep = Color(0xFFB47807)      // AA-contrast gold text on Light Mode surfaces
val PremiumGoldContainer = Color(0xFFFFF5DC)
val DarkGoldContainer = Color(0xFF33260C)

val EmeraldBrand = Color(0xFF20B486)
val EmeraldDeep = Color(0xFF0B7A57)          // AA-contrast emerald text/icon on Light Mode
val EmeraldContainer = Color(0xFFE1F8F0)
val OnEmeraldContainer = Color(0xFF064B35)

val RoyalBlueAccent = Color(0xFF3B82F6)
val RoyalBlueDeep = Color(0xFF1D4ED8)
val RoyalBlueContainer = Color(0xFFE3EDFF)
val OnRoyalBlueContainer = Color(0xFF17367A)

val IndigoAccent = Color(0xFF7C5CFC)
val IndigoDeep = Color(0xFF5B3CD1)
val IndigoContainer = Color(0xFFEEE8FF)
val DarkIndigoContainer = Color(0xFF231D3D)

// Light Mode — Crisp Bright Porcelain Hierarchy
val LightBg = Color(0xFFF5F6FA)              // Level 0 Requested Light Background
val LightSurface = Color(0xFFFFFFFF)         // Level 1 Pure White Cards & Light Bottom Dock
val LightSurfaceLow = Color(0xFFF0F2F8)      // Subtle Nested Surface
val LightSurfaceMid = Color(0xFFE6EAF2)      // Level 2 Pills / Recessed Inputs
val LightSurfaceHigh = Color(0xFFD8DFEC)     // Level 3 Progress Tracks
val LightInk = Color(0xFF0F172A)             // Deep authoritative Navy Ink
val LightMuted = Color(0xFF334155)           // Crisp Slate Secondary (WCAG AA+ on white)
val LightBorder = Color(0xFFD0D8E6)          // Crisp 1dp visible outline separating shapes/fills
val LightOutlineStrong = Color(0xFF94A3B8)

val LightError = Color(0xFFDC2626)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF7F1D1D)

// Dark Mode — Layered Deep Midnight Navy
val DarkBg = DeepMidnightBg                  // #0B0F19 Level 0 Deep Background
val DarkSurface = Color(0xFF121B2E)          // Level 1 Cards (distinctly elevated from #0B0F19)
val DarkSurfaceLow = Color(0xFF0E1526)       // Level 1 Recessed
val DarkSurfaceMid = Color(0xFF1A2540)       // Level 2 Chips / Inputs / Secondary Buttons
val DarkSurfaceHigh = Color(0xFF253454)      // Level 3 Progress Tracks / Elevated Controls
val DarkInk = Color(0xFFF8FAFC)              // Crisp White Typography
val DarkMuted = Color(0xFFBCC9DE)            // High-legibility Cool Slate Secondary
val DarkBorder = Color(0x2E9AB8EB)           // Luminous subtle midnight rim border
val DarkOutlineStrong = Color(0xFF3E547F)

val DarkCoralContainer = Color(0xFF3B1B15)
val DarkOnCoralContainer = Color(0xFFFFD0C4)

val DarkEmerald = Color(0xFF34D399)
val DarkEmeraldContainer = Color(0xFF0C3027)
val DarkOnEmeraldContainer = Color(0xFFB5F7DF)

val DarkRoyalBlue = Color(0xFF60A5FA)
val DarkRoyalBlueContainer = Color(0xFF14284A)
val DarkOnRoyalBlueContainer = Color(0xFFCDE2FF)

val DarkError = Color(0xFFF87171)
val DarkErrorContainer = Color(0xFF3D171B)
val DarkOnErrorContainer = Color(0xFFFFD1D5)

// Compatibility aliases preserved for existing components
val CharcoalInk = LightInk
val CharcoalDock = Color(0xFF0D1322)
val WarmStoneText = LightMuted
val WarmCreamBg = LightBg
val PureWhiteSurface = LightSurface
val SoftCreamSurface = LightSurfaceLow
val WarmSandSurface = LightSurfaceMid
val WarmSandTrack = LightSurfaceHigh
val WarmBorder = LightBorder
val WarmOutlineStrong = LightOutlineStrong

val CoralAccent = CoralOrange
val CoralGradientEnd = CoralOrangeEnd

val SoftSageSuccess = EmeraldDeep
val SoftSageContainer = EmeraldContainer
val OnSoftSageContainer = OnEmeraldContainer

val SlateInfo = RoyalBlueDeep
val SlateInfoContainer = RoyalBlueContainer
val OnSlateInfoContainer = OnRoyalBlueContainer

val DarkSageSuccess = DarkEmerald
val DarkSageContainer = DarkEmeraldContainer
val DarkOnSageContainer = DarkOnEmeraldContainer

val DarkSlateInfo = DarkRoyalBlue
val DarkSlateInfoContainer = DarkRoyalBlueContainer
val DarkOnSlateInfoContainer = DarkOnRoyalBlueContainer

val HeroEmeraldStart = RoyalNavyHeroStart
val HeroEmeraldEnd = RoyalNavyHeroEnd
val DarkHeroEmeraldStart = Color(0xFF102A5E)
val DarkHeroEmeraldEnd = Color(0xFF091224)
val GoldAccent = PremiumGold
