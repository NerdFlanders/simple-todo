package com.nerdflanders.simpletodo.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF49673C),
    secondary = Color(0xFF56624B),
    tertiary = Color(0xFF386568),
    background = Color(0xFFF8FAF2),
    surface = Color(0xFFF8FAF2),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFAFD299),
    secondary = Color(0xFFBECBB0),
    tertiary = Color(0xFFA0CFD2),
    background = Color(0xFF11140F),
    surface = Color(0xFF11140F),
)

@Composable
fun TodoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
