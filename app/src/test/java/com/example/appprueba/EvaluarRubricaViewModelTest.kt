package com.example.appprueba

import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.data.RubricaRepository
import com.example.appprueba.viewmodel.EvaluarRubricaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Ventana "Evaluar con rúbrica": elegir rúbrica, marcar niveles, calcular y guardar la nota. */
@OptIn(ExperimentalCoroutinesApi::class)
class EvaluarRubricaViewModelTest {

    private val apiRubricas = FakeRubricaApi()
    private val apiNotas = FakeCalificacionApi()
    private val correo = FakeRubricaApi.CORREO

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = EvaluarRubricaViewModel(
        RubricaRepository(apiRubricas),
        CalificacionRepository(apiNotas)
    ).also { it.iniciar(correo) }

    /** Ventana abierta sobre un alumno, con la rúbrica de ejemplo ya elegida. */
    private fun vmConRubricaElegida(): EvaluarRubricaViewModel {
        apiRubricas.sembrar()
        val (alumno, _) = apiNotas.sembrar()
        val vm = crearVm()
        vm.abrir(alumno)
        vm.elegirRubrica(vm.rubricas[0])
        return vm
    }

    /** Marca el mejor nivel de cada criterio (6 de 6 puntos). */
    private fun marcarTodoLogrado(vm: EvaluarRubricaViewModel) {
        vm.elegirNivel(0, 0)
        vm.elegirNivel(1, 0)
    }

    // ----- Abrir -----

    @Test
    fun abrir_carga_las_rubricas_del_docente() {
        apiRubricas.sembrar()
        val (alumno, _) = apiNotas.sembrar()
        val vm = crearVm()

        vm.abrir(alumno)

        assertEquals(alumno, vm.alumno)
        assertEquals(1, vm.rubricas.size)
        assertFalse(vm.cargando)
        assertNull(vm.rubricaElegida)
    }

    @Test
    fun abrir_sin_conexion_muestra_el_error() {
        val (alumno, _) = apiNotas.sembrar()
        apiRubricas.excepcion = IOException("sin red")
        val vm = crearVm()

        vm.abrir(alumno)

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertTrue(vm.rubricas.isEmpty())
        assertFalse(vm.cargando)
    }

    @Test
    fun abrir_de_nuevo_limpia_lo_que_se_habia_escrito() {
        val vm = vmConRubricaElegida()
        marcarTodoLogrado(vm)
        vm.onEvaluacionCambio("Exposición")

        vm.abrir(vm.alumno!!)

        assertNull(vm.rubricaElegida)
        assertTrue(vm.seleccion.isEmpty())
        assertEquals("", vm.evaluacion)
    }

    @Test
    fun cerrar_deja_la_ventana_sin_alumno() {
        val vm = vmConRubricaElegida()

        vm.cerrar()

        assertNull(vm.alumno)
    }

    // ----- Elegir y calcular -----

    @Test
    fun elegir_otra_rubrica_reinicia_la_seleccion() {
        val vm = vmConRubricaElegida()
        vm.elegirNivel(0, 0)

        vm.elegirRubrica(vm.rubricas[0])

        assertTrue(vm.seleccion.isEmpty())
    }

    @Test
    fun el_resultado_se_calcula_a_medida_que_se_marcan_niveles() {
        val vm = vmConRubricaElegida()
        assertFalse(vm.completa)
        assertEquals(0, vm.puntajeObtenido)
        assertEquals(6, vm.puntajeMaximo)

        vm.elegirNivel(0, 0) // Claridad: Logrado (3)
        assertFalse(vm.completa)
        assertEquals(3, vm.puntajeObtenido)

        vm.elegirNivel(1, 0) // Contenido: Logrado (3)
        assertTrue(vm.completa)
        assertEquals(6, vm.puntajeObtenido)
        assertEquals(7.0, vm.nota, 0.0)
    }

    @Test
    fun cambiar_el_nivel_de_un_criterio_reemplaza_el_anterior() {
        val vm = vmConRubricaElegida()
        marcarTodoLogrado(vm)

        vm.elegirNivel(0, 2) // Claridad: No logrado (0)

        assertEquals(3, vm.puntajeObtenido)
        assertEquals(2, vm.seleccion[0])
    }

    // ----- Guardar -----

    @Test
    fun guardar_sin_elegir_rubrica_pide_elegir_una() {
        val (alumno, _) = apiNotas.sembrar()
        val vm = crearVm()
        vm.abrir(alumno)
        var guardada = false

        vm.guardar { guardada = true }

        assertNotNull(vm.errorGeneral)
        assertFalse(guardada)
        assertEquals(0, apiNotas.llamadas)
    }

    @Test
    fun guardar_con_criterios_sin_marcar_no_llama_al_servidor() {
        val vm = vmConRubricaElegida()
        vm.onEvaluacionCambio("Exposición")
        vm.elegirNivel(0, 0)

        vm.guardar { }

        assertNotNull(vm.errorGeneral)
        assertNotNull(vm.alumno)
        assertEquals(0, apiNotas.llamadas)
    }

    @Test
    fun guardar_sin_nombre_de_evaluacion_muestra_el_error() {
        val vm = vmConRubricaElegida()
        marcarTodoLogrado(vm)

        vm.guardar { }

        assertNotNull(vm.errorEvaluacion)
        assertNotNull(vm.alumno)
    }

    @Test
    fun escribir_limpia_los_errores_de_los_campos() {
        val vm = vmConRubricaElegida()
        marcarTodoLogrado(vm)
        vm.onComentarioCambio("a".repeat(121))
        vm.guardar { }
        assertNotNull(vm.errorEvaluacion)
        assertNotNull(vm.errorComentario)

        vm.onEvaluacionCambio("Exposición")
        vm.onComentarioCambio("Bien")

        assertNull(vm.errorEvaluacion)
        assertNull(vm.errorComentario)
    }

    @Test
    fun guardar_una_evaluacion_completa_crea_la_nota_con_su_detalle() {
        val vm = vmConRubricaElegida()
        marcarTodoLogrado(vm)
        vm.onEvaluacionCambio("Exposición")
        vm.onComentarioCambio("Muy bien")
        var guardada = false

        vm.guardar { guardada = true }

        assertTrue(guardada)
        assertNull(vm.alumno)
        assertFalse(vm.ocupado)
        val nota = apiNotas.notas.first()
        assertEquals("Exposición", nota.evaluacion)
        assertEquals(7.0, nota.nota, 0.0)
        assertEquals("Exposición oral", nota.rubricaNombre)
        assertEquals(6, nota.puntajeObtenido)
        assertEquals(6, nota.puntajeMaximo)
        assertNotNull(nota.detalle)
    }

    @Test
    fun guardar_sin_conexion_conserva_la_ventana_y_lo_marcado() {
        val vm = vmConRubricaElegida()
        marcarTodoLogrado(vm)
        vm.onEvaluacionCambio("Exposición")
        apiNotas.excepcion = IOException("sin red")
        var guardada = false

        vm.guardar { guardada = true }

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertNotNull(vm.alumno)
        assertTrue(vm.completa)
        assertFalse(guardada)
    }
}
