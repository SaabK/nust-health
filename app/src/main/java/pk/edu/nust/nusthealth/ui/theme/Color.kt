package pk.edu.nust.nusthealth.ui.theme

import androidx.compose.ui.graphics.Color

// Fixed NUST palette. Navy is the main brand colour (it matches the launcher
// icon background, #102840), a bright blue is the accent, and gold is kept for
// "prestige" moments like high Walker Ratings and podium finishes.
// To fine-tune the brand, change the hex values here; everything else follows.

// ---- Brand anchors ----
val NustNavy = Color(0xFF12355B)
val NustBlue = Color(0xFF0088B9)
val NustGold = Color(0xFF8A6100)

// ---- Light scheme ----
val LightPrimary = NustNavy
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD3E4FF)
val LightOnPrimaryContainer = Color(0xFF001C38)

val LightSecondary = NustBlue
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFC5E7FF)
val LightOnSecondaryContainer = Color(0xFF001E2D)

val LightTertiary = NustGold
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDEA6)
val LightOnTertiaryContainer = Color(0xFF2B1D00)

val LightBackground = Color(0xFFF8F9FC)
val LightOnBackground = Color(0xFF191C20)
val LightSurface = Color(0xFFF8F9FC)
val LightOnSurface = Color(0xFF191C20)
val LightSurfaceVariant = Color(0xFFDFE2EB)
val LightOnSurfaceVariant = Color(0xFF43474E)
val LightOutline = Color(0xFF73777F)
val LightOutlineVariant = Color(0xFFC3C6CF)

// Cards use surfaceContainerHighest by default, so these decide how cards look.
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF2F3F7)
val LightSurfaceContainer = Color(0xFFECEEF2)
val LightSurfaceContainerHigh = Color(0xFFE6E8EC)
val LightSurfaceContainerHighest = Color(0xFFE0E2E7)

// ---- Dark scheme ----
val DarkPrimary = Color(0xFFA4C9FF)
val DarkOnPrimary = Color(0xFF00315D)
val DarkPrimaryContainer = Color(0xFF1D4876)
val DarkOnPrimaryContainer = Color(0xFFD3E4FF)

val DarkSecondary = Color(0xFF7FD0FF)
val DarkOnSecondary = Color(0xFF00344A)
val DarkSecondaryContainer = Color(0xFF004C69)
val DarkOnSecondaryContainer = Color(0xFFC5E7FF)

val DarkTertiary = Color(0xFFF0BF48)
val DarkOnTertiary = Color(0xFF412D00)
val DarkTertiaryContainer = Color(0xFF5E4200)
val DarkOnTertiaryContainer = Color(0xFFFFDEA6)

val DarkBackground = Color(0xFF10141A)
val DarkOnBackground = Color(0xFFE0E2E8)
val DarkSurface = Color(0xFF10141A)
val DarkOnSurface = Color(0xFFE0E2E8)
val DarkSurfaceVariant = Color(0xFF43474E)
val DarkOnSurfaceVariant = Color(0xFFC3C6CF)
val DarkOutline = Color(0xFF8D9199)
val DarkOutlineVariant = Color(0xFF43474E)

val DarkSurfaceContainerLowest = Color(0xFF0B0E13)
val DarkSurfaceContainerLow = Color(0xFF181C22)
val DarkSurfaceContainer = Color(0xFF1C2026)
val DarkSurfaceContainerHigh = Color(0xFF272A30)
val DarkSurfaceContainerHighest = Color(0xFF32353B)