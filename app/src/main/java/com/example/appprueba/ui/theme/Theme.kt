package com.example.appprueba.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = VerdeInstitucional,
    onPrimary = Blanco,
    primaryContainer = VerdeClaro,
    onPrimaryContainer = VerdeOscuro,
    secondary = Dorado,
    onSecondary = VerdeOscuro,
    secondaryContainer = DoradoClaro,
    onSecondaryContainer = VerdeOscuro,
    background = FondoApp,
    surface = Blanco,
    surfaceVariant = VerdeClaro,
    error = RojoError,
    errorContainer = RojoClaro
)

// Esquinas más redondeadas en tarjetas, botones y diálogos.
private val Formas = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun AppPruebaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = Formas,
        content = content
    )
}
