package com.cutbypham.gon.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GonDarkColors = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    background = Color(0xFF0A0A0A),
    surface = Color(0xFF121212),
    onBackground = Color(0xFFF5F5F5),
    onSurface = Color(0xFFF5F5F5),
)

@Composable
fun GonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GonDarkColors,
        content = content
    )
}
