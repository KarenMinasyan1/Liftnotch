package com.liftnotch.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFC93A06),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE3D9),
    onPrimaryContainer = Color(0xFF7A2200),
    secondaryContainer = Color(0xFFFFE3D9),
    onSecondaryContainer = Color(0xFF7A2200),
    background = Color(0xFFF7F2F0),
    onBackground = Color(0xFF211A17),
    surface = Color(0xFFF7F2F0),
    onSurface = Color(0xFF211A17),
    onSurfaceVariant = Color(0xFF6B5A53),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1EAE7),
    surfaceContainerHigh = Color(0xFFF1EAE7),
    surfaceContainerHighest = Color(0xFFEBE2DE),
    outlineVariant = Color(0xFFDDD0CA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8B5E),
    onPrimary = Color(0xFF3A0E00),
    primaryContainer = Color(0xFF4A2214),
    onPrimaryContainer = Color(0xFFFFC9B3),
    secondaryContainer = Color(0xFF4A2214),
    onSecondaryContainer = Color(0xFFFFC9B3),
    background = Color(0xFF17110F),
    onBackground = Color(0xFFF1E5E0),
    surface = Color(0xFF17110F),
    onSurface = Color(0xFFF1E5E0),
    onSurfaceVariant = Color(0xFFC4B2AA),
    surfaceContainerLowest = Color(0xFF241C19),
    surfaceContainerLow = Color(0xFF241C19),
    surfaceContainer = Color(0xFF2B2220),
    surfaceContainerHigh = Color(0xFF342A27),
    surfaceContainerHighest = Color(0xFF3F3430),
    outlineVariant = Color(0xFF52453F),
)

@Composable
fun LiftnotchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
