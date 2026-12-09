package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Visual Identity matching attached UI designs:
// Deep Twilight & Glowing Lavender aesthetic
val TwilightDark = Color(0xFF0D0622)         // Deep dark midnight violet
val TwilightSurface = Color(0xFF170D36)      // Sleek violet card surface
val TwilightSurfaceElevated = Color(0xFF22144E) // Highlighted card container
val TwilightBorder = Color(0xFF33206E)       // Subtle luminescent violet border

// Soft Lavenders, Lilacs and Purples
val LilacPrimary = Color(0xFFA78BFA)         // Primary glowing lavender
val LilacLight = Color(0xFFC4B5FD)           // Pastel lilac
val LilacAccent = Color(0xFF8B5CF6)          // Vivid purple
val LilacDark = Color(0xFF6D28D9)            // Deep purple
val LilacContainer = Color(0xFF2E1A63)       // Soft pill background

// Text Colors
val TextWhite = Color(0xFFFFFFFF)            // Clean white
val TextMutedLavender = Color(0xFFB8A9D9)    // Lavender grey subtitle
val TextSoftViolet = Color(0xFF8F7DB8)       // Tertiary text

// Glowing Badges & Functional Accents
val NeonEmerald = Color(0xFF22C55E)          // "Done" task checkmark green
val NeonEmeraldGlow = Color(0xFF86EFAC)
val GlowAmber = Color(0xFFFBBF24)            // Mood: Neutral / Streak flame
val GlowCoral = Color(0xFFF87171)            // Mood: Discomfort / Alert
val GlowSky = Color(0xFF38BDF8)              // Hydration blue
val GlowRose = Color(0xFFF472B6)             // Mood / Heart pink

// Backwards-compatible aliases used across the codebase
val RedPrimary = GlowCoral
val RedLight = GlowCoral
val RedDark = Color(0xFFDC2626)
val RedContainer = Color(0xFF450A0A)
val RedContainerDark = Color(0xFF450A0A)

val BluePrimary = LilacPrimary
val BlueLight = LilacLight
val BlueDark = LilacDark
val BlueContainer = LilacContainer
val BlueContainerDark = TwilightSurfaceElevated

val WhitePure = Color(0xFFFFFFFF)
val WhiteSoft = Color(0xFFF5F3FF)
val SlateBorderLight = Color(0xFFE2E8F0)
val SlateBorderDark = TwilightBorder

val ObsidianNavyDark = TwilightDark
val SurfaceDark = TwilightSurface
val SurfaceVariantDark = TwilightSurfaceElevated
val TextPrimaryDark = TextWhite
val TextSecondaryDark = TextMutedLavender

val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF5F3FF)
val TextPrimaryLight = Color(0xFF1E1B4B)
val TextSecondaryLight = Color(0xFF4C1D95)

val EmeraldSuccess = NeonEmerald
val AmberGlow = GlowAmber
val AmberUnderload = GlowAmber
val CoralWarning = GlowCoral
val CoralContainer = RedContainer
val EmeraldPrimary = NeonEmerald
val EmeraldLight = NeonEmeraldGlow
val EmeraldDark = Color(0xFF15803D)
val EmeraldContainer = Color(0xFF14532D)
val IndigoScience = LilacPrimary
val SkyShield = GlowSky
val PurpleBadge = LilacAccent
