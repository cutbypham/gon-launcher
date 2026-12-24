package com.cutbypham.gon.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val OledBlack = Color(0xFF000000)
val SurfaceElevated = Color(0xFF111113)
val SubtleWhite = Color(0x66FFFFFF)
val DimWhite = Color(0x99FFFFFF)
val FullWhite = Color(0xFFFFFFFF)

private val GonDarkColors = darkColorScheme(
    primary = FullWhite,
    onPrimary = OledBlack,
    background = OledBlack,
    surface = SurfaceElevated,
    onBackground = FullWhite,
    onSurface = FullWhite,
)

@Composable
fun GonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GonDarkColors,
        content = content
    )
}
