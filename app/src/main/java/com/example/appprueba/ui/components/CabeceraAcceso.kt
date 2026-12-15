package com.example.appprueba.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.Dorado
import com.example.appprueba.ui.theme.VerdeInstitucional

/** Mismo degradado de fondo que la pantalla de bienvenida. */
val FondoAcceso = Brush.verticalGradient(listOf(VerdeInstitucional, Color(0xFF05301F)))

/** Logo con aro dorado y textos de encabezado, igual que la bienvenida. */
@Composable
fun CabeceraAcceso(titulo: String, subtitulo: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(84.dp).clip(CircleShape).background(Dorado),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(76.dp).clip(CircleShape).background(Blanco),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VerdeInstitucional, modifier = Modifier.size(42.dp))
            }
        }
        Text(titulo, color = Blanco, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(subtitulo, color = Blanco.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
