package com.example.musicplayer.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Petrol blue, from the top of the background gradient to the bottom.
val PetrolTop = Color(0xFF0E5E70)
val PetrolMiddle = Color(0xFF083A47)
val PetrolBottom = Color(0xFF03181F)

val Aqua = Color(0xFF6FDCE8)
val OnAqua = Color(0xFF00363D)
val Ice = Color(0xFFEAF7F9)
val IceMuted = Color(0xFFB4D6DC)

val CardStart = Color(0xFF17859A)
val CardEnd = Color(0xFF0C5162)

val AppGradient = Brush.verticalGradient(listOf(PetrolTop, PetrolMiddle, PetrolBottom))
val CardGradient = Brush.linearGradient(listOf(CardStart, CardEnd))
