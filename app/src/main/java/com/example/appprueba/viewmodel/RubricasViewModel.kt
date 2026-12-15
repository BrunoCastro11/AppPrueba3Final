package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.RubricaRepository
import com.example.appprueba.logic.BorradorCriterio
import com.example.appprueba.logic.BorradorNivel
import com.example.appprueba.logic.ErroresCriterio
import com.example.appprueba.logic.ErroresRubrica
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.RubricaDto
import kotlinx.coroutines.launch

// Estado y acciones de la sección "Rúbricas": lista, formulario de creación/edición y eliminación.
class RubricasViewModel(
    private val repositorio: RubricaRepository = RubricaRepository()
) : ViewModel() {

    private var correo = ""
    private var iniciado = false

    var rubricas by mutableStateOf<List<RubricaDto>>(emptyList())
        private set
    var cargando by mutableStateOf(true)
        private set

    // Hay una llamada al servidor en curso (evita enviar dos veces el mismo formulario).
    var ocupado by mutableStateOf(false)
        private set

    // Error que no pertenece a un campo: sin conexión, error del servidor, etc.
    var errorGeneral by mutableStateOf<String?>(null)
        private set

    // Rúbrica cuya tarjeta está desplegada.
    var expandidoId by mutableStateOf<Long?>(null)
        private set

    // Formulario: abierto/cerrado, rúbrica que se edita (null = nueva) y sus campos.
    var formularioAbierto by mutableStateOf(false)
        private set
    var rubricaEnEdicion by mutableStateOf<RubricaDto?>(null)
        private set
    var nombre by mutableStateOf("")
        private set
    var descripcion by mutableStateOf("")
        private set
    var criterios by mutableStateOf<List<BorradorCriterio>>(emptyList())
        private set
    var errores by mutableStateOf(ErroresRubrica())
        private set

    // Rúbrica que espera confirmación para ser eliminada.
    var rubricaPorEliminar by mutableStateOf<RubricaDto?>(null)
        private set

    fun iniciar(correo: String) {
        if (iniciado) return
        iniciado = true
        this.correo = correo
        viewModelScope.launch { recargar() }
    }

    // Vuelve a pedir las rúbricas sin mostrar "Cargando" (p. ej. después de sincronizar).
    fun actualizar() {
        viewModelScope.launch { recargar() }
    }

    fun reintentar() {
        viewModelScope.launch {
            cargando = true
            recargar()
        }
    }

    private suspend fun recargar() {
        val r = repositorio.cargar(correo)
        if (r.errorGeneral == null) rubricas = r.rubricas
        errorGeneral = r.errorGeneral
        cargando = false
    }

    fun alternarExpandido(id: Long) {
        expandidoId = if (expandidoId == id) null else id
    }

    // ----- Formulario -----

    fun abrirNueva() {
        rubricaEnEdicion = null
        nombre = ""
        descripcion = ""
        criterios = listOf(BorradorCriterio.nuevo())
        errores = ErroresRubrica()
        errorGeneral = null
        formularioAbierto = true
    }

    fun abrirEdicion(rubrica: RubricaDto) {
        rubricaEnEdicion = rubrica
        nombre = rubrica.nombre
        descripcion = rubrica.descripcion.orEmpty()
        criterios = RubricaLogica.aBorradores(rubrica.criterios)
        errores = ErroresRubrica()
        errorGeneral = null
        formularioAbierto = true
    }

    fun cerrarFormulario() {
        formularioAbierto = false
        rubricaEnEdicion = null
        errorGeneral = null
    }

    fun onNombreCambio(valor: String) { nombre = valor; errores = errores.copy(nombre = null) }

    fun onDescripcionCambio(valor: String) { descripcion = valor; errores = errores.copy(descripcion = null) }

    fun agregarCriterio() {
        if (criterios.size >= RubricaLogica.MAX_CRITERIOS) return
        criterios = criterios + BorradorCriterio.nuevo()
        errores = ErroresRubrica()
    }

    fun quitarCriterio(indice: Int) {
        if (criterios.size <= 1 || indice !in criterios.indices) return
        criterios = criterios.filterIndexed { i, _ -> i != indice }
        errores = ErroresRubrica()
    }

    fun onNombreCriterioCambio(indice: Int, valor: String) {
        modificarCriterio(indice) { it.copy(nombre = valor) }
        limpiarErroresDe(indice)
    }

    fun agregarNivel(indice: Int) {
        val criterio = criterios.getOrNull(indice) ?: return
        if (criterio.niveles.size >= RubricaLogica.MAX_NIVELES) return
        modificarCriterio(indice) { it.copy(niveles = it.niveles + BorradorNivel()) }
        limpiarErroresDe(indice)
    }

    fun quitarNivel(indice: Int, nivel: Int) {
        val criterio = criterios.getOrNull(indice) ?: return
        if (criterio.niveles.size <= RubricaLogica.MIN_NIVELES || nivel !in criterio.niveles.indices) return
        modificarCriterio(indice) { c -> c.copy(niveles = c.niveles.filterIndexed { j, _ -> j != nivel }) }
        limpiarErroresDe(indice)
    }

    fun onNombreNivelCambio(indice: Int, nivel: Int, valor: String) {
        modificarNivel(indice, nivel) { it.copy(nombre = valor) }
        limpiarErroresDe(indice)
    }

    fun onPuntajeNivelCambio(indice: Int, nivel: Int, valor: String) {
        modificarNivel(indice, nivel) { it.copy(puntaje = valor) }
        limpiarErroresDe(indice)
    }

    private fun modificarCriterio(indice: Int, cambio: (BorradorCriterio) -> BorradorCriterio) {
        criterios = criterios.mapIndexed { i, c -> if (i == indice) cambio(c) else c }
    }

    private fun modificarNivel(indice: Int, nivel: Int, cambio: (BorradorNivel) -> BorradorNivel) {
        modificarCriterio(indice) { c ->
            c.copy(niveles = c.niveles.mapIndexed { j, n -> if (j == nivel) cambio(n) else n })
        }
    }

    // Al escribir, desaparecen los errores de ese criterio y el mensaje general de criterios.
    private fun limpiarErroresDe(indice: Int) {
        errores = errores.copy(
            criterios = null,
            porCriterio = errores.porCriterio.mapIndexed { i, e -> if (i == indice) ErroresCriterio() else e }
        )
    }

    fun guardar(onListo: () -> Unit) {
        if (ocupado) return
        viewModelScope.launch {
            ocupado = true
            try {
                val r = repositorio.guardar(rubricaEnEdicion?.id, correo, nombre, descripcion, criterios)
                errores = r.errores
                errorGeneral = r.errorGeneral
                if (r.exito) {
                    formularioAbierto = false
                    rubricaEnEdicion = null
                    recargar()
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }

    // ----- Eliminar -----

    fun pedirEliminar(rubrica: RubricaDto) { rubricaPorEliminar = rubrica }

    fun cancelarEliminar() { rubricaPorEliminar = null }

    fun confirmarEliminar(onListo: () -> Unit) {
        val rubrica = rubricaPorEliminar ?: return
        if (ocupado) return
        viewModelScope.launch {
            ocupado = true
            try {
                val error = repositorio.eliminar(rubrica.id)
                errorGeneral = error
                rubricaPorEliminar = null
                if (error == null) {
                    recargar()
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }
}
