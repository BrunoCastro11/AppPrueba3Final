package com.example.appprueba.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.appprueba.data.ProcesadorFoto
import com.example.appprueba.logic.FotoLogica
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.ui.components.AvatarAlumno
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.FotoAlumnoViewModel
import kotlinx.coroutines.launch

/**
 * Ventana para poner o cambiar la foto de un alumno, con dos recursos nativos del teléfono:
 *  - Cámara: pide el permiso CAMERA solo al tocar "Tomar foto" y entrega la foto mediante un FileProvider.
 *  - Galería: usa el selector de fotos del sistema (Photo Picker), que no necesita permiso de almacenamiento
 *    porque la app solo recibe la imagen que el usuario elige.
 * La foto queda en el almacenamiento interno de la app.
 */
@Composable
fun DialogoFotoAlumno(vm: FotoAlumnoViewModel, alumno: AlumnoDto) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var uriCamara by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Procesa la imagen (cuadrada, derecha, liviana) y la guarda; si falla, se avisa al usuario.
    fun guardar(origen: Uri) {
        vm.empezarProcesamiento()
        alcance.launch {
            val ruta = ProcesadorFoto.guardar(contexto, origen)
            ProcesadorFoto.eliminarTemporal(contexto)
            if (ruta == null) vm.errorAlGuardar()
            else vm.fotoGuardada(alumno.id, ruta) { ProcesadorFoto.eliminar(it) }
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) guardar(uri)
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val uri = uriCamara
        if (tomada && uri != null) guardar(uri)
    }

    fun abrirCamara() {
        try {
            val archivo = ProcesadorFoto.archivoTemporal(contexto)
            val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
            uriCamara = uri
            camara.launch(uri)
        } catch (e: ActivityNotFoundException) {
            vm.errorAlGuardar(FotoLogica.MENSAJE_SIN_CAMARA)
        } catch (e: IllegalArgumentException) {
            vm.errorAlGuardar()
        }
    }

    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) abrirCamara() else vm.permisoCamaraDenegado()
    }

    // Si el permiso ya fue concedido se abre la cámara; si no, se pide en ese momento.
    fun tomarFoto() {
        val concedido = ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (concedido) abrirCamara() else permisoCamara.launch(Manifest.permission.CAMERA)
    }

    fun abrirAjustes() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null))
        contexto.startActivity(intent)
    }

    val ruta = vm.fotos[alumno.id]

    AlertDialog(
        onDismissRequest = { vm.cerrar() },
        title = { Text("Foto de ${alumno.nombre}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarAlumno(alumno.nombre, ruta, 140.dp)

                if (vm.procesando) {
                    CircularProgressIndicator(color = VerdeInstitucional, modifier = Modifier.size(28.dp))
                    Text("Guardando foto...", style = MaterialTheme.typography.bodyMedium)
                }

                vm.error?.let {
                    Text(it, color = RojoError, style = MaterialTheme.typography.bodyMedium)
                }

                if (vm.permisoDenegado) {
                    Text(FotoLogica.MENSAJE_SIN_PERMISO, color = RojoError, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { abrirAjustes() }) {
                        Text("Abrir ajustes", color = VerdeInstitucional)
                    }
                }

                Button(
                    onClick = { tomarFoto() },
                    enabled = !vm.procesando,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
                ) {
                    Text("Tomar foto")
                }
                OutlinedButton(
                    onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !vm.procesando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Elegir de la galería", color = VerdeInstitucional)
                }
                if (ruta != null) {
                    TextButton(onClick = { vm.quitar(alumno.id) { ProcesadorFoto.eliminar(it) } }) {
                        Text("Quitar foto", color = RojoError)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.cerrar() }) {
                Text("Listo")
            }
        }
    )
}
