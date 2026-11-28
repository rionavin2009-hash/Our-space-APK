package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val UsPurple = Color(0xFF7B2FF7)
val UsPurpleDeep = Color(0xFF5B1FD6)
val UsBlue = Color(0xFF2F80ED)
val UsBlueBright = Color(0xFF38BDF8)
val UsRoseAccent = Color(0xFFF472B6)

// Sleek Dark Mode palette (deep navy & violet tones)
val DarkNavyBackground = Color(0xFF0A0D1A)
val DarkNavySurface = Color(0xFF121629)
val DarkVioletSurfaceVariant = Color(0xFF1D1B38)
val DarkNavyElevated = Color(0xFF181D36)
val DarkOutline = Color(0xFF2E2C54)
val DarkTextPrimary = Color(0xFFF4F3FF)
val DarkTextSecondary = Color(0xFFB4B2D8)

// Crisp Light Mode palette (pearl lavender)
val LightBackground = Color(0xFFFAF8FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0EBFF)
val LightOutline = Color(0xFFDCD3F8)
val LightTextPrimary = Color(0xFF15122B)
val LightTextSecondary = Color(0xFF5F5A82)

val UsBrandGradient = Brush.linearGradient(
    colors = listOf(UsPurple, UsBlue)
)

val UsStoryRingGradient = Brush.sweepGradient(
    colors = listOf(UsPurple, UsRoseAccent, UsBlue, UsPurple)
)

val UsSentBubbleGradient = Brush.linearGradient(
    colors = listOf(UsPurple, UsBlue)
)

val UsReceivedBubbleLight = Brush.linearGradient(
    colors = listOf(Color(0xFFEDE8FF), Color(0xFFE3EEFF))
)

val UsReceivedBubbleDark = Brush.linearGradient(
    colors = listOf(Color(0xFF231F44), Color(0xFF19274A))
)
