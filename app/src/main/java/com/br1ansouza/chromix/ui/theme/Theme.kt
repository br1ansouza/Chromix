package com.br1ansouza.chromix.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ChromixColorScheme = darkColorScheme(
    primary = Color(0xFF60E2C6),
    onPrimary = Color(0xFF072C2B),
    secondary = Color(0xFFFFC369),
    onSecondary = Color(0xFF331D06),
    background = Color(0xFF081320),
    onBackground = Color(0xFFF4F8FF),
    surface = Color(0xFF172839),
    onSurface = Color(0xFFF4F8FF),
    onSurfaceVariant = Color(0xFFB5C5D6),
    outline = Color(0xFF4F677C),
    error = Color(0xFFFF797F),
)

@Composable
fun ChromixTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ChromixColorScheme) {
        Surface(color = ChromixColorScheme.background, content = content)
    }
}
