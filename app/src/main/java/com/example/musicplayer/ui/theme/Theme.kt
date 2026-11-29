package com.example.musicplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// One fixed scheme: the petrol identity does not follow the system theme or wallpaper colors.
private val PetrolColorScheme = darkColorScheme(
    primary = Aqua,
    onPrimary = OnAqua,
    primaryContainer = CardEnd,
    onPrimaryContainer = Ice,
    secondary = IceMuted,
    onSecondary = OnAqua,
    secondaryContainer = Color(0xFF1D5A68),
    onSecondaryContainer = Ice,
    background = PetrolMiddle,
    onBackground = Ice,
    surface = PetrolMiddle,
    onSurface = Ice,
    surfaceVariant = Color(0xFF15505E),
    onSurfaceVariant = IceMuted,
    surfaceContainer = Color(0xFF0C4350),
    surfaceContainerHigh = Color(0xFF104D5B),
    surfaceContainerHighest = Color(0xFF155766),
    outline = Color(0xFF6F9CA5),
)

@Composable
fun MusicPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PetrolColorScheme,
        typography = Typography,
        content = content
    )
}
