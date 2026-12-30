package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Flagship Studio Palette — Inspired by modern fintech systems (Wise, Revolut, Linear) + Warm Coral & Obsidian

// Signature Coral-Tangerine Accent Pair (high-energy, warm, crisp contrast)
val CoralAccent = Color(0xFFFF8C61)
val CoralGradientEnd = Color(0xFFFF5F40)
val CoralDeep = Color(0xFFE05A33)
val CoralContainer = Color(0xFFFFEFE8)
val OnCoralContainer = Color(0xFF561D09)

// Light Mode — Airy Pearl Canvas + Crisp Pure White Cards + Midnight Ink
val CharcoalInk = Color(0xFF11151E)
val CharcoalDock = Color(0xFF0E1219)
val WarmStoneText = Color(0xFF667085)

val WarmCreamBg = Color(0xFFF4F5F8)
val PureWhiteSurface = Color(0xFFFFFFFF)
val SoftCreamSurface = Color(0xFFF9FAFC)
val WarmSandSurface = Color(0xFFEBEEF3)
val WarmSandTrack = Color(0xFFE3E7EE)
val WarmBorder = Color(0xFFE4E8EF)
val WarmOutlineStrong = Color(0xFFCFD6E2)

val SoftSageSuccess = Color(0xFF0D9468)
val SoftSageContainer = Color(0xFFE6F7F0)
val OnSoftSageContainer = Color(0xFF074732)

val SlateInfo = Color(0xFF2563EB)
val SlateInfoContainer = Color(0xFFEBF2FF)
val OnSlateInfoContainer = Color(0xFF12337D)

val SoftCrimsonError = Color(0xFFDC2626)
val SoftCrimsonContainer = Color(0xFFFEECEC)
val OnSoftCrimsonContainer = Color(0xFF681111)

// Dark Mode — True Multi-Surface Obsidian Slate (ZERO flat grey, ZERO harsh #000000!)
val DarkBg = Color(0xFF0B0E14)            // Level 0 Base Canvas
val DarkOnBg = Color(0xFFF3F5F9)          // Crisp Alabaster Ink
val DarkSurface = Color(0xFF141923)       // Level 1 Cards
val DarkSurfaceLow = Color(0xFF10141D)    // Subtle Recess
val DarkSurfaceMid = Color(0xFF1C2330)    // Level 2 Pills / Inputs / Subcards
val DarkSurfaceHigh = Color(0xFF252E3E)   // Level 3 Elevated Controls / Inactive Gauge
val DarkMuted = Color(0xFF8F9BB0)         // Readable Slate Secondary
val DarkOutline = Color(0xFF333E52)       // Active Stroke
val DarkHairline = Color(0x14FFFFFF)      // Crisp 8% white specular hairline!

val DarkCoralContainer = Color(0xFF3B1E14)
val DarkOnCoralContainer = Color(0xFFFFCFC0)
val DarkDock = Color(0xFF0E1219)

val DarkSageSuccess = Color(0xFF34D399)
val DarkSageContainer = Color(0xFF0D3327)
val DarkOnSageContainer = Color(0xFFB3F7DC)

val DarkSlateInfo = Color(0xFF60A5FA)
val DarkSlateInfoContainer = Color(0xFF13284A)
val DarkOnSlateInfoContainer = Color(0xFFC9E0FF)

val DarkCrimsonError = Color(0xFFF87171)
val DarkCrimsonContainer = Color(0xFF3D161A)
val DarkOnCrimsonContainer = Color(0xFFFFD0D4)

// Exported compatibility aliases
val EmeraldPrimary = CharcoalInk
val OnEmeraldPrimary = PureWhiteSurface
val EmeraldContainer = CoralContainer
val OnEmeraldContainer = OnCoralContainer

val AmberSecondary = CoralDeep
val OnAmberSecondary = PureWhiteSurface
val AmberContainer = CoralContainer
val OnAmberContainer = OnCoralContainer

val SlateTertiary = SlateInfo
val OnSlateTertiary = PureWhiteSurface
val SlateContainer = SlateInfoContainer
val OnSlateTertiaryContainer = OnSlateInfoContainer

val CrimsonError = SoftCrimsonError
val OnCrimsonError = PureWhiteSurface
val CrimsonContainer = SoftCrimsonContainer
val OnCrimsonErrorContainer = OnSoftCrimsonContainer

val IvoryBackground = WarmCreamBg
val IvoryOnBackground = CharcoalInk
val PureSurface = PureWhiteSurface
val SurfaceLow = SoftCreamSurface
val SurfaceMid = WarmSandSurface
val SurfaceHigh = WarmSandTrack
val MutedOnSurface = WarmStoneText
val WarmOutline = WarmOutlineStrong
val SubtleOutline = WarmBorder

val DarkEmeraldPrimary = CoralAccent
val DarkOnEmeraldPrimary = CharcoalDock
val DarkEmeraldContainer = DarkCoralContainer
val DarkOnEmeraldContainer = DarkOnCoralContainer

val DarkAmberSecondary = CoralAccent
val DarkOnAmberSecondary = CharcoalDock
val DarkAmberContainer = DarkCoralContainer
val DarkOnAmberContainer = DarkOnCoralContainer

val DarkSlateTertiary = DarkSlateInfo
val DarkOnSlateTertiary = CharcoalDock
val DarkSlateContainer = DarkSlateInfoContainer
val DarkOnSlateTertiaryContainer = DarkOnSlateInfoContainer

val ObsidianBackground = DarkBg
val ObsidianOnBackground = DarkOnBg
val ObsidianSurface = DarkSurface
val ObsidianSurfaceLow = DarkSurfaceLow
val ObsidianSurfaceMid = DarkSurfaceMid
val ObsidianSurfaceHigh = DarkSurfaceHigh
val ObsidianMuted = DarkMuted
val ObsidianOutline = DarkOutline
val ObsidianSubtleOutline = DarkHairline

val HeroEmeraldStart = CharcoalDock
val HeroEmeraldEnd = Color(0xFF1E2636)
val DarkHeroEmeraldStart = Color(0xFF171E2C)
val DarkHeroEmeraldEnd = Color(0xFF111621)
val GoldAccent = CoralAccent
