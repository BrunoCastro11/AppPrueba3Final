package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.logic.CalificacionLogica
import com.example.appprueba.logic.Prueba
import com.example.appprueba.logic.PruebaLogica
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.network.CalificacionDto
import kotlinx.coroutines.launch

// Estado y acciones de la sección para calificar alumnos (datos en calificaciones-service).
class CalificacionesViewModel(
    private val repositorio: CalificacionRepository = CalificacionRepository()
) : ViewModel() {

    private var correo = ""
    private var iniciado = false

    var alumnos by mutableStateOf<List<AlumnoDto>>(emptyList())
        private set
    var notas by mutableStateOf<List<CalificacionDto>>(emptyList())
        private set
    var cargando by mutableStateOf(true)
        private set

    // Hay una llamada al servidor en curso (evita enviar dos veces el mismo formulario).
    var ocupado by mutableStateOf(false)
        private set

    // Error que no pertenece a un campo: sin conexión, error del servidor, etc.
    var errorGeneral by mutableStateOf<String?>(null)
        private set

    // Formulario "Nuevo alumno".
    var nombreNuevo by mutableStateOf("")
        private set
    var errorNombre by mutableStateOf<String?>(null)
        private set

    // Alumno cuya tarjeta está desplegada.
    var expandidoId by mutableStateOf<Long?>(null)
        private set

    // Ventana "Editar alumno": alumno elegido (null = cerrada) y el nombre que se escribe.
    var alumnoEnEdicion by mutableStateOf<AlumnoDto?>(null)
        private set
    var nombreEdicion by mutableStateOf("")
        private set
    var errorNombreEdicion by mutableStateOf<String?>(null)
        private set

    // Ventana de nota: alumno elegido, nota que se edita (null = nota nueva) y campos del formulario.
    var alumnoParaNota by mutableStateOf<AlumnoDto?>(null)
        private set
    var notaEnEdicion by mutableStateOf<CalificacionDto?>(null)
        private set
    var evaluacion by mutableStateOf("")
        private set
    var notaTexto by mutableStateOf("")
        private set
    var comentario by mutableStateOf("")
        private set
    var errorEvaluacion by mutableStateOf<String?>(null)
        private set
    var errorNota by mutableStateOf<String?>(null)
        private set
    var errorComentario by mutableStateOf<String?>(null)
        private set

    // Alumno que espera confirmación para ser eliminado.
    var alumnoPorEliminar by mutableStateOf<AlumnoDto?>(null)
        private set

    // Vista "Por prueba".
    var verPorPrueba by mutableStateOf(false)
        private set
    var nombrePrueba by mutableStateOf("")
        private set
    var errorPrueba by mutableStateOf<String?>(null)
        private set
    private var pruebasNuevas by mutableStateOf<List<String>>(emptyList())

    val pruebas: List<Prueba>
        get() = PruebaLogica.agrupar(notas, pruebasNuevas)

    fun cambiarVista(porPrueba: Boolean) { verPorPrueba = porPrueba }

    fun onNombrePruebaCambio(valor: String) { nombrePrueba = valor; errorPrueba = null }

    fun crearPrueba() {
        val limpio = nombrePrueba.trim()
        errorPrueba = CalificacionLogica.validarEvaluacion(limpio)
            ?: if (pruebas.any { PruebaLogica.clave(it.nombre) == PruebaLogica.clave(limpio) }) "Esa prueba ya existe" else null
        if (errorPrueba != null) return
        pruebasNuevas = listOf(limpio) + pruebasNuevas
        nombrePrueba = ""
    }

    fun iniciar(correo: String) {
        if (iniciado) return
        iniciado = true
        this.correo = correo
        viewModelScope.launch { recargar() }
    }

    // Vuelve a pedir alumnos y notas sin mostrar "Cargando" (p. ej. después de evaluar con una rúbrica).
    fun actualizar() {
        viewModelScope.launch { recargar() }
    }

    fun reintentar() {
        viewModelScope.launch {
            cargando = true
            recargar()
        }
    }

    fun refrescar() {
        if (iniciado) viewModelScope.launch { recargar() }
    }

    private suspend fun recargar() {
        val r = repositorio.cargar(correo)
        if (r.errorGeneral == null) {
            alumnos = r.alumnos
            notas = r.notas
        }
        errorGeneral = r.errorGeneral
        cargando = false
    }

    // Notas de un alumno en particular.
    fun notasDe(alumnoId: Long): List<CalificacionDto> = notas.filter { it.alumnoId == alumnoId }

    // ----- Alumnos -----

    fun onNombreCambio(valor: String) { nombreNuevo = valor; errorNombre = null }

    fun agregarAlumno(onListo: () -> Unit) {
        if (ocupado) return
        viewModelScope.launch {
            ocupado = true
            try {
                val resultado = repositorio.agregarAlumno(correo, nombreNuevo)
                errorNombre = resultado.errorNombre
                errorGeneral = resultado.errorGeneral
                if (resultado.exito) {
                    nombreNuevo = ""
                    recargar()
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }

    fun alternarExpandido(alumnoId: Long) {
        expandidoId = if (expandidoId == alumnoId) null else alumnoId
    }

    fun abrirDialogoEditarAlumno(alumno: AlumnoDto) {
        nombreEdicion = alumno.nombre
        errorNombreEdicion = null
        errorGeneral = null
        alumnoEnEdicion = alumno
    }

    fun cerrarDialogoEditarAlumno() { alumnoEnEdicion = null }

    fun onNombreEdicionCambio(valor: String) { nombreEdicion = valor; errorNombreEdicion = null }

    fun guardarAlumno(onListo: () -> Unit) {
        val alumno = alumnoEnEdicion ?: return
        if (ocupado) return
        viewModelScope.launch {
            ocupado = true
            try {
                val resultado = repositorio.editarAlumno(alumno.id, correo, nombreEdicion)
                errorNombreEdicion = resultado.errorNombre
                errorGeneral = resultado.errorGeneral
                if (resultado.exito) {
                    alumnoEnEdicion = null
                    recargar()
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }

    fun pedirEliminarAlumno(alumno: AlumnoDto) { alumnoPorEliminar = alumno }

    fun cancelarEliminarAlumno() { alumnoPorEliminar = null }

    fun confirmarEliminarAlumno(onListo: () -> Unit) {
        val alumno = alumnoPorEliminar ?: return
        if (ocupado) return
        viewModelScope.launch {
            ocupado = true
            try {
                val error = repositorio.eliminarAlumno(alumno.id)
                errorGeneral = error
                alumnoPorEliminar = null
                if (error == null) {
                    recargar()
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }

    // ----- Notas -----

    fun abrirDialogoNota(alumno: AlumnoDto, prueba: String = "") {
        notaEnEdicion = null
        evaluacion = prueba
        notaTexto = ""
        comentario = ""
        limpiarErroresNota()
        alumnoParaNota = alumno
    }

    fun abrirDialogoEditarNota(nota: CalificacionDto) {
        val alumno = alumnos.firstOrNull { it.id == nota.alumnoId } ?: return
        notaEnEdicion = nota
        evaluacion = nota.evaluacion
        notaTexto = CalificacionLogica.formatearNota(nota.nota)
        comentario = nota.comentario
        limpiarErroresNota()
        alumnoParaNota = alumno
    }

    fun cerrarDialogoNota() {
        alumnoParaNota = null
        notaEnEdicion = null
    }

    private fun limpiarErroresNota() {
        errorEvaluacion = null
        errorNota = null
        errorComentario = null
    }

    fun onEvaluacionCambio(valor: String) { evaluacion = valor; errorEvaluacion = null }
    fun onNotaCambio(valor: String) { notaTexto = valor; errorNota = null }
    fun onComentarioCambio(valor: String) { comentario = valor; errorComentario = null }

    fun guardarNota(onListo: () -> Unit) {
        val alumno = alumnoParaNota ?: return
        if (ocupado) return
        if (PruebaLogica.yaTieneNota(notas, alumno.id, evaluacion, notaEnEdicion?.id)) {
            errorEvaluacion = "Ya tiene nota en esta prueba: edítala"
            return
        }
        viewModelScope.launch {
            ocupado = true
            try {
                val resultado = repositorio.guardarNota(
                    alumno.id, notaEnEdicion?.id, evaluacion, notaTexto, comentario
                )
                errorEvaluacion = resultado.errorEvaluacion
                errorNota = resultado.errorNota
                errorComentario = resultado.errorComentario
                errorGeneral = resultado.errorGeneral
                if (resultado.exito) {
                    alumnoParaNota = null
                    notaEnEdicion = null
                    expandidoId = alumno.id
                    recargar()
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }

    fun eliminarNota(nota: CalificacionDto) {
        if (ocupado) return
        viewModelScope.launch {
            ocupado = true
            try {
                val error = repositorio.eliminarNota(nota.id)
                errorGeneral = error
                if (error == null) recargar()
            } finally {
                ocupado = false
            }
        }
    }
}
