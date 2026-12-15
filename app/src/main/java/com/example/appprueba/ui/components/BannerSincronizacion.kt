package com.example.appprueba.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appprueba.data.ServicioOffline
import com.example.appprueba.ui.theme.DoradoClaro
import com.example.appprueba.ui.theme.RojoClaro
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeClaro
import com.example.appprueba.ui.theme.VerdeOscuro

/**
 * Franja bajo la barra superior que informa el estado de la sincronización: sin conexión, cambios
 * pendientes, sincronizando o cambios que el servidor rechazó. Se oculta sola cuando todo está al día.
 */
@Composable
fun BannerSincronizacion(
    servicio: ServicioOffline,
    onSincronizar: () -> Unit,
    onDescartar: () -> Unit
) {
    val aviso = servicio.aviso
    val sinRed = servicio.sinConexion
    val visible = aviso != null || sinRed || servicio.pendientes > 0 || servicio.sincronizando

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val fondo = when {
            aviso != null -> RojoClaro
            sinRed -> DoradoClaro
            else -> VerdeClaro
        }
        val color = if (aviso != null) RojoError else VerdeOscuro
        val texto = when {
            aviso != null -> aviso
            servicio.sincronizando -> "Sincronizando cambios..."
            sinRed && servicio.pendientes > 0 ->
                "Sin conexión · ${servicio.pendientes} cambio(s) guardados en el teléfono"
            sinRed -> "Sin conexión · usando los datos guardados en el teléfono"
            else -> "${servicio.pendientes} cambio(s) por sincronizar"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(fondo)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (aviso != null || sinRed) Icons.Filled.Warning else Icons.Filled.Refresh,
                contentDescription = null,
                tint = color
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = texto,
                color = color,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (aviso != null) {
                TextButton(onClick = onDescartar) { Text("Entendido", color = color) }
            } else if (servicio.pendientes > 0 && !servicio.sincronizando) {
                TextButton(onClick = onSincronizar) { Text("Sincronizar", color = color) }
            }
        }
    }
}
