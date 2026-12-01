package com.localcallblocker.ui.theme

import androidx.compose.ui.graphics.Color

// Local Call Blocker identity — dark only, red accent on near-black. No dynamic color.
val Background = Color(0xFF0A0A0B) // general background, near black
val Surface = Color(0xFF141416) // cards
val SurfaceHigh = Color(0xFF1E1E21) // raised cards, dialogs
val Outline = Color(0xFF2A2A2E)

val Primary = Color(0xFFE01B24) // main red, actions and accents
val PrimaryDim = Color(0xFF8B0F16) // pressed states, active borders
val Danger = Color(0xFFFF3B30) // REJECT, destructive
val Warning = Color(0xFFFF9500) // SILENCE
val Success = Color(0xFF30D158) // ALLOW (the only non-red color assumed)

val OnBackground = Color(0xFFF2F2F3)
val OnMuted = Color(0xFF8E8E93)
