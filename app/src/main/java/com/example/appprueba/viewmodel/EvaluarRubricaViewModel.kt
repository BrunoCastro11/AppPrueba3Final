package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.RubricaRepository
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.logic.PruebaLogica
import com.example.appprueba.network.CalificacionDto
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.network.RubricaDto
import kotlinx.coroutines.launch

// Estado de la ventana "Evaluar con rúbrica": el docente elige una rúbrica, marca un nivel por criterio
// y la app calcula el puntaje y la nota antes de guardarla.
class EvaluarRubricaViewModel(
    private val rubricasRepo: RubricaRepository = RubricaRepository(),
    private val notasRepo: CalificacionRepository = CalificacionRepository()
) : ViewModel() {

    private var correo = ""

    // Alumno que se evalúa (null = ventana cerrada).
    var alumno by mutableStateOf<AlumnoDto?>(null)
        private set
    var rubricas by mutableStateOf<List<RubricaDto>>(emptyList())
        private set
    var cargando by mutableStateOf(false)
        private set

    var rubricaElegida by mutableStateOf<RubricaDto?>(null)
        private set

    // Por posición de criterio, la posición del nivel elegido.
    var seleccion by mutableStateOf<Map<Int, Int>>(emptyMap())
        private set

    var evaluacion by mutableStateOf("")
        private set
    var comentario by mutableStateOf("")
        private set
    var errorEvaluacion by mutableStateOf<String?>(null)
        private set
    var errorComentario by mutableStateOf<String?>(null)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set
    var ocupado by mutableStateOf(false)
        private set

    // Resultado en vivo: cambia cada vez que se marca un nivel.
    val puntajeObtenido: Int
        get() = rubricaElegida?.let { RubricaLogica.puntajeObtenido(it, seleccion) } ?: 0
    val puntajeMaximo: Int
        get() = rubricaElegida?.let { RubricaLogica.puntajeMaximo(it.criterios) } ?: 0
    val nota: Double
        get() = RubricaLogica.calcularNota(puntajeObtenido, puntajeMaximo)
    val completa: Boolean
        get() = rubricaElegida?.let { RubricaLogica.evaluacionCompleta(it, seleccion) } ?: false

    fun iniciar(correo: String) {
        this.correo = correo
    }

    private var notasPrevias: List<CalificacionDto> = emptyList()

    fun abrir(alumno: AlumnoDto, notas: List<CalificacionDto> = emptyList(), prueba: String = "") {
        notasPrevias = notas
        rubricaElegida = null
        seleccion = emptyMap()
        evaluacion = prueba
        comentario = ""
        errorEvaluacion = null
        errorComentario = null
        errorGeneral = null
        this.alumno = alumno
        cargando = true
        viewModelScope.launch {
            val r = rubricasRepo.cargar(correo)
            rubricas = r.rubricas
            errorGeneral = r.errorGeneral
            cargando = false
        }
    }

    fun cerrar() { alumno = null }

    fun elegirRubrica(rubrica: RubricaDto) {
        rubricaElegida = rubrica
        seleccion = emptyMap()
        errorGeneral = null
    }

    fun elegirNivel(criterio: Int, nivel: Int) {
        seleccion = seleccion + (criterio to nivel)
        errorGeneral = null
    }

    fun onEvaluacionCambio(valor: String) { evaluacion = valor; errorEvaluacion = null }

    fun onComentarioCambio(valor: String) { comentario = valor; errorComentario = null }

    fun guardar(onListo: () -> Unit) {
        val alumnoActual = alumno ?: return
        if (ocupado) return
        val rubrica = rubricaElegida
        if (rubrica == null) {
            errorGeneral = "Elige una rúbrica"
            return
        }
        if (PruebaLogica.yaTieneNota(notasPrevias, alumnoActual.id, evaluacion)) {
            errorEvaluacion = "Ya tiene nota en esta prueba"
            return
        }
        viewModelScope.launch {
            ocupado = true
            try {
                val r = notasRepo.guardarNotaConRubrica(alumnoActual.id, evaluacion, rubrica, seleccion, comentario)
                errorEvaluacion = r.errorEvaluacion
                errorComentario = r.errorComentario
                errorGeneral = r.errorGeneral
                if (r.exito) {
                    alumno = null
                    onListo()
                }
            } finally {
                ocupado = false
            }
        }
    }
}
