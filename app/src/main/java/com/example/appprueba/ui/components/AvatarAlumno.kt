package com.example.appprueba.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.FotoLogica
import com.example.appprueba.ui.theme.Dorado
import com.example.appprueba.ui.theme.VerdeClaro
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.ui.theme.VerdeOscuro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Foto del alumno dentro de un círculo con borde dorado. Sin foto muestra su inicial.
 * La imagen se lee fuera del hilo principal para no trabar la pantalla.
 */
@Composable
fun AvatarAlumno(
    nombre: String,
    ruta: String?,
    tamano: Dp,
    modifier: Modifier = Modifier,
    mostrarAgregar: Boolean = false
) {
    val imagen by produceState<ImageBitmap?>(initialValue = null, ruta) {
        value = if (ruta == null) null else withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(ruta)?.asImageBitmap()
        }
    }

    Box(modifier = modifier.size(tamano)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(VerdeClaro)
                .border(2.dp, Dorado, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val foto = imagen
            if (foto != null) {
                Image(
                    bitmap = foto,
                    contentDescription = "Foto de $nombre",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    FotoLogica.inicial(nombre),
                    color = VerdeInstitucional,
                    style = if (tamano > 80.dp) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleMedium
                )
            }
        }

        // Pista visual de que se puede agregar una foto.
        if (mostrarAgregar && ruta == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(tamano / 3)
                    .clip(CircleShape)
                    .background(Dorado),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = VerdeOscuro, modifier = Modifier.size(tamano / 4))
            }
        }
    }
}
