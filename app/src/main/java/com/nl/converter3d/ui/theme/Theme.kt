package com.nl.converter3d.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Pink = Color(0xFFE91E63)
val Charcoal = Color(0xFF1E1E1E)
val CharcoalSurface = Color(0xFF2A2A2A)

private val NLColors = darkColorScheme(
    primary = Pink,
    onPrimary = Color.White,
    background = Charcoal,
    onBackground = Color.White,
    surface = CharcoalSurface,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF353535),
    onSurfaceVariant = Color(0xFFBDBDBD)
)

@Composable
fun NL3DTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NLColors, content = content)
}
