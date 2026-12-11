package com.example.appprueba.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = VerdeInstitucional,
    secondary = Dorado,
    error = RojoError,
    primaryContainer = Color(0xFFD5EBDD),
    secondaryContainer = Color(0xFFF6E9B8),
    background = Color(0xFFF1F5F2),
    surface = Color(0xFFF1F5F2),
    surfaceVariant = Color(0xFFE3ECE6),
    outline = Color(0xFF6F8277)
)

@Composable
fun AppPruebaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp)
        ),
        content = content
    )
}
