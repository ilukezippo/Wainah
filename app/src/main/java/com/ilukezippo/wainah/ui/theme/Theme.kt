package com.ilukezippo.wainah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ilukezippo.wainah.data.ThemeMode

val Teal = Color(0xFF0E7C66)
val Amber = Color(0xFFFFC83D)

private val Light = lightColorScheme(
    primary = Teal, onPrimary = Color.White, primaryContainer = Color(0xFFCBEFE5), onPrimaryContainer = Color(0xFF00382C),
    secondary = Color(0xFF8A6100), secondaryContainer = Color(0xFFFFE6A8), onSecondaryContainer = Color(0xFF2B1D00),
    background = Color(0xFFF7FAF8), surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFE7EFEC),
    surfaceContainer = Color(0xFFF0F5F3), surfaceContainerHigh = Color(0xFFE9F0ED),
    tertiary = Color(0xFFB3261E),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF5FD8B8), onPrimary = Color(0xFF00382C), primaryContainer = Color(0xFF00513F), onPrimaryContainer = Color(0xFFCBEFE5),
    secondary = Amber, secondaryContainer = Color(0xFF5B4300), onSecondaryContainer = Color(0xFFFFE6A8),
    background = Color(0xFF0F1513), surface = Color(0xFF151C19), surfaceVariant = Color(0xFF26302C),
    surfaceContainer = Color(0xFF1A2220), surfaceContainerHigh = Color(0xFF212A27),
    tertiary = Color(0xFFFFB4AB),
)

@Composable
fun WainahTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
