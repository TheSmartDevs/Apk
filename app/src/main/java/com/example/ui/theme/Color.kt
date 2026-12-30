package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Flagship Studio Palette — Crisp Light Porcelain & Multi-Surface Obsidian Slate

// Signature Coral-Tangerine Accent Pair (high-energy, warm, sharp contrast in both themes)
val CoralAccent = Color(0xFFFF8C61)          // Luminous coral (Dark mode primary accent)
val CoralGradientEnd = Color(0xFFFF5F40)     // Deep tangerine gradient end (Dark)
val LightCoralStart = Color(0xFFF2643A)      // Rich coral-orange (Light mode fills/buttons)
val LightCoralEnd = Color(0xFFD94420)        // Deep vermilion end (Light mode gradients, AA white text!)
val CoralDeep = Color(0xFFC93D1A)            // High-contrast coral ink for Light Mode text/icons
val CoralContainer = Color(0xFFFFEAE2)
val OnCoralContainer = Color(0xFF561D09)

// Light Mode — Distinct Porcelain Hierarchy (Canvas < Surface < Recessed < Strong Border)
val CharcoalInk = Color(0xFF0F172A)          // Crisp Midnight Slate ink
val CharcoalDock = Color(0xFF0E1219)         // Deep Obsidian (used by Dark mode dock & hero)
val WarmStoneText = Color(0xFF475467)        // Readable Slate secondary (AA+ contrast!)

val WarmCreamBg = Color(0xFFEEF1F6)          // Level 0 Pearl Canvas (cards pop cleanly!)
val PureWhiteSurface = Color(0xFFFFFFFF)     // Level 1 Cards & Light Mode Bottom Dock
val SoftCreamSurface = Color(0xFFF4F6FA)     // Subtle Recessed Nested Surface
val WarmSandSurface = Color(0xFFE4E9F2)      // Level 2 Pills / Chips / Action Buttons
val WarmSandTrack = Color(0xFFD5DCE8)        // Level 3 Inactive Tracks & Gauge Segments
val WarmBorder = Color(0xFFCBD5E1)           // Crisp, visible 1dp outline separating shapes & fills!
val WarmOutlineStrong = Color(0xFF94A3B8)    // Strong active border

val SoftSageSuccess = Color(0xFF047857)      // Deep emerald for crisp readability on light fills
val SoftSageContainer = Color(0xFFDDF5EB)
val OnSoftSageContainer = Color(0xFF064E3B)

val SlateInfo = Color(0xFF1D4ED8)            // Crisp royal blue on light fills
val SlateInfoContainer = Color(0xFFE0ECFF)
val OnSlateInfoContainer = Color(0xFF1E3A8A)

val SoftCrimsonError = Color(0xFFB91C1C)
val SoftCrimsonContainer = Color(0xFFFEE2E2)
val OnSoftCrimsonContainer = Color(0xFF7F1D1D)

// Dark Mode — True Multi-Surface Obsidian Slate (ZERO flat grey, ZERO harsh #000000!)
val DarkBg = Color(0xFF0B0E14)               // Level 0 Base Canvas
val DarkOnBg = Color(0xFFF3F5F9)             // Crisp Alabaster Ink
val DarkSurface = Color(0xFF141923)          // Level 1 Cards
val DarkSurfaceLow = Color(0xFF10141D)       // Subtle Recess
val DarkSurfaceMid = Color(0xFF1C2330)       // Level 2 Pills / Inputs / Subcards
val DarkSurfaceHigh = Color(0xFF283244)      // Level 3 Elevated Controls / Inactive Gauge
val DarkMuted = Color(0xFF98A6BD)            // Readable Slate Secondary
val DarkOutline = Color(0xFF3E4B63)          // Active Stroke
val DarkHairline = Color(0x1FFFFFFF)         // Crisp 12% white specular hairline!

val DarkCoralContainer = Color(0xFF3D1E13)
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
