package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.ServicioLocal
import com.example.appprueba.data.ServicioOffline
import com.example.appprueba.logic.FotoLogica
import com.example.appprueba.network.AlumnoDto
import kotlinx.coroutines.launch

// Estado de la foto de cada alumno y de la ventana "Foto del alumno" (cámara / galería).
// La imagen se procesa y se guarda en la interfaz (necesita Context); aquí solo se lleva la cuenta
// de qué foto tiene cada alumno y el estado de la ventana, para poder probarlo sin emulador.
class FotoAlumnoViewModel(
    private val servicio: ServicioOffline? = ServicioLocal.actual
) : ViewModel() {

    // Ruta de la foto de cada alumno (por id).
    var fotos by mutableStateOf<Map<Long, String>>(emptyMap())
        private set

    // Alumno cuya ventana de foto está abierta (null = cerrada).
    var alumnoEnFoto by mutableStateOf<AlumnoDto?>(null)
        private set

    var procesando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var permisoDenegado by mutableStateOf(false)
        private set

    /** Lee las fotos guardadas de los alumnos que se están mostrando. */
    fun cargar(alumnos: List<AlumnoDto>) {
        val s = servicio ?: return
        viewModelScope.launch {
            fotos = alumnos.mapNotNull { a -> s.rutaFoto(a.id)?.let { a.id to it } }.toMap()
        }
    }

    fun abrir(alumno: AlumnoDto) {
        error = null
        permisoDenegado = false
        procesando = false
        alumnoEnFoto = alumno
    }

    fun cerrar() { alumnoEnFoto = null }

    fun empezarProcesamiento() {
        procesando = true
        error = null
        permisoDenegado = false
    }

    /** La foto ya está guardada en el teléfono. [alEliminar] borra el archivo de la foto anterior, si había. */
    fun fotoGuardada(alumnoId: Long, ruta: String, alEliminar: (String) -> Unit) {
        viewModelScope.launch {
            val anterior = fotos[alumnoId]
            servicio?.guardarRutaFoto(alumnoId, ruta)
            fotos = fotos + (alumnoId to ruta)
            procesando = false
            error = null
            permisoDenegado = false
            if (anterior != null && anterior != ruta) alEliminar(anterior)
        }
    }

    fun errorAlGuardar(mensaje: String = FotoLogica.MENSAJE_ERROR) {
        procesando = false
        error = mensaje
    }

    fun permisoCamaraDenegado() {
        procesando = false
        permisoDenegado = true
    }

    fun quitar(alumnoId: Long, alEliminar: (String) -> Unit) {
        viewModelScope.launch {
            val anterior = fotos[alumnoId]
            servicio?.guardarRutaFoto(alumnoId, null)
            fotos = fotos - alumnoId
            anterior?.let(alEliminar)
        }
    }
}
