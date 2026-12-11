package com.example.appprueba

import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.data.RubricaRepository
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.viewmodel.RubricasViewModel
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

/** Lista, formulario y eliminación de rúbricas. Unconfined: viewModelScope corre de inmediato. */
@OptIn(ExperimentalCoroutinesApi::class)
class RubricasViewModelTest {

    private val api = FakeRubricaApi()
    private val correo = FakeRubricaApi.CORREO

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun vmIniciado() = RubricasViewModel(RubricaRepository(api)).also { it.iniciar(correo) }

    /** Formulario nuevo con los datos mínimos para que sea válido. */
    private fun vmConFormularioValido(): RubricasViewModel {
        val vm = vmIniciado()
        vm.abrirNueva()
        vm.onNombreCambio("Exposición oral")
        vm.onNombreCriterioCambio(0, "Claridad")
        return vm
    }

    // ----- Cargar -----

    @Test
    fun iniciar_carga_las_rubricas_del_docente() {
        api.sembrar()

        val vm = vmIniciado()

        assertEquals(1, vm.rubricas.size)
        assertFalse(vm.cargando)
        assertNull(vm.errorGeneral)
    }

    @Test
    fun iniciar_sin_conexion_muestra_el_error() {
        api.excepcion = IOException("sin red")

        val vm = vmIniciado()

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertFalse(vm.cargando)
        assertTrue(vm.rubricas.isEmpty())
    }

    @Test
    fun reintentar_recupera_las_rubricas_cuando_vuelve_la_conexion() {
        api.sembrar()
        api.excepcion = IOException("sin red")
        val vm = vmIniciado()

        api.excepcion = null
        vm.reintentar()

        assertEquals(1, vm.rubricas.size)
        assertNull(vm.errorGeneral)
    }

    @Test
    fun alternar_expandido_abre_y_cierra_la_tarjeta() {
        val vm = vmIniciado()

        vm.alternarExpandido(7L)
        assertEquals(7L, vm.expandidoId)

        vm.alternarExpandido(7L)
        assertNull(vm.expandidoId)
    }

    // ----- Formulario: apertura -----

    @Test
    fun abrir_nueva_deja_un_criterio_con_tres_niveles() {
        val vm = vmIniciado()

        vm.abrirNueva()

        assertTrue(vm.formularioAbierto)
        assertNull(vm.rubricaEnEdicion)
        assertEquals(1, vm.criterios.size)
        assertEquals(3, vm.criterios[0].niveles.size)
    }

    @Test
    fun abrir_edicion_carga_los_datos_de_la_rubrica() {
        api.sembrar()
        val vm = vmIniciado()

        vm.abrirEdicion(vm.rubricas[0])

        assertEquals("Exposición oral", vm.nombre)
        assertEquals("Evaluación oral", vm.descripcion)
        assertEquals(2, vm.criterios.size)
        assertEquals("3", vm.criterios[0].niveles[0].puntaje)
        assertNotNull(vm.rubricaEnEdicion)
    }

    @Test
    fun cerrar_formulario_descarta_la_edicion() {
        api.sembrar()
        val vm = vmIniciado()
        vm.abrirEdicion(vm.rubricas[0])

        vm.cerrarFormulario()

        assertFalse(vm.formularioAbierto)
        assertNull(vm.rubricaEnEdicion)
    }

    // ----- Formulario: criterios y niveles -----

    @Test
    fun agregar_y_quitar_criterios_respeta_los_limites() {
        val vm = vmIniciado()
        vm.abrirNueva()

        vm.agregarCriterio()
        assertEquals(2, vm.criterios.size)

        vm.quitarCriterio(0)
        assertEquals(1, vm.criterios.size)

        vm.quitarCriterio(0) // siempre queda al menos uno
        assertEquals(1, vm.criterios.size)

        repeat(12) { vm.agregarCriterio() }
        assertEquals(RubricaLogica.MAX_CRITERIOS, vm.criterios.size)
    }

    @Test
    fun agregar_y_quitar_niveles_respeta_los_limites() {
        val vm = vmIniciado()
        vm.abrirNueva()

        repeat(5) { vm.agregarNivel(0) }
        assertEquals(RubricaLogica.MAX_NIVELES, vm.criterios[0].niveles.size)

        repeat(6) { vm.quitarNivel(0, 0) }
        assertEquals(RubricaLogica.MIN_NIVELES, vm.criterios[0].niveles.size)
    }

    @Test
    fun editar_textos_cambia_solo_el_criterio_y_nivel_indicados() {
        val vm = vmIniciado()
        vm.abrirNueva()
        vm.agregarCriterio()

        vm.onNombreCriterioCambio(1, "Contenido")
        vm.onNombreNivelCambio(1, 0, "Excelente")
        vm.onPuntajeNivelCambio(1, 0, "5")

        assertEquals("", vm.criterios[0].nombre)
        assertEquals("Contenido", vm.criterios[1].nombre)
        assertEquals("Excelente", vm.criterios[1].niveles[0].nombre)
        assertEquals("5", vm.criterios[1].niveles[0].puntaje)
        assertEquals("Logrado", vm.criterios[0].niveles[0].nombre)
    }

    // ----- Guardar -----

    @Test
    fun guardar_una_rubrica_valida_la_crea_y_cierra_el_formulario() {
        val vm = vmConFormularioValido()
        var guardada = false

        vm.guardar { guardada = true }

        assertTrue(guardada)
        assertFalse(vm.formularioAbierto)
        assertEquals(1, api.rubricas.size)
        assertEquals(1, vm.rubricas.size)
        assertFalse(vm.ocupado)
    }

    @Test
    fun guardar_sin_datos_muestra_errores_y_no_llama_al_servidor() {
        val vm = vmIniciado()
        vm.abrirNueva()
        val llamadasAntes = api.llamadas
        var guardada = false

        vm.guardar { guardada = true }

        assertNotNull(vm.errores.nombre)
        assertNotNull(vm.errores.porCriterio[0].nombre)
        assertTrue(vm.formularioAbierto)
        assertFalse(guardada)
        assertEquals(llamadasAntes, api.llamadas)
    }

    @Test
    fun escribir_limpia_los_errores_del_campo() {
        val vm = vmIniciado()
        vm.abrirNueva()
        vm.guardar { }
        assertNotNull(vm.errores.nombre)
        assertNotNull(vm.errores.porCriterio[0].nombre)

        vm.onNombreCambio("Exposición oral")
        vm.onNombreCriterioCambio(0, "Claridad")

        assertNull(vm.errores.nombre)
        assertNull(vm.errores.porCriterio[0].nombre)
    }

    @Test
    fun guardar_una_edicion_actualiza_la_rubrica_existente() {
        api.sembrar()
        val vm = vmIniciado()
        vm.abrirEdicion(vm.rubricas[0])
        vm.onNombreCambio("Exposición final")

        vm.guardar { }

        assertEquals(1, api.rubricas.size)
        assertEquals("Exposición final", api.rubricas[0].nombre)
        assertEquals("Exposición final", vm.rubricas[0].nombre)
        assertFalse(vm.formularioAbierto)
    }

    @Test
    fun guardar_con_nombre_repetido_deja_el_formulario_abierto_con_el_error() {
        val vm = vmConFormularioValido()
        api.fallo = 409 to """{"errores":{"nombre":"Ya tienes una rúbrica con ese nombre"}}"""

        vm.guardar { }

        assertEquals("Ya tienes una rúbrica con ese nombre", vm.errores.nombre)
        assertTrue(vm.formularioAbierto)
    }

    @Test
    fun guardar_sin_conexion_muestra_error_general_y_conserva_el_formulario() {
        val vm = vmConFormularioValido()
        api.excepcion = IOException("sin red")

        vm.guardar { }

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertTrue(vm.formularioAbierto)
        assertEquals("Exposición oral", vm.nombre)
    }

    // ----- Eliminar -----

    @Test
    fun pedir_y_cancelar_eliminar_no_borra_nada() {
        api.sembrar()
        val vm = vmIniciado()

        vm.pedirEliminar(vm.rubricas[0])
        assertNotNull(vm.rubricaPorEliminar)

        vm.cancelarEliminar()
        assertNull(vm.rubricaPorEliminar)
        assertEquals(1, api.rubricas.size)
    }

    @Test
    fun confirmar_eliminar_borra_la_rubrica_y_avisa() {
        api.sembrar()
        val vm = vmIniciado()
        var avisado = false
        vm.pedirEliminar(vm.rubricas[0])

        vm.confirmarEliminar { avisado = true }

        assertTrue(avisado)
        assertTrue(api.rubricas.isEmpty())
        assertTrue(vm.rubricas.isEmpty())
        assertNull(vm.rubricaPorEliminar)
    }

    @Test
    fun confirmar_eliminar_sin_pedirlo_antes_no_hace_nada() {
        api.sembrar()
        val vm = vmIniciado()
        var avisado = false

        vm.confirmarEliminar { avisado = true }

        assertFalse(avisado)
        assertEquals(1, api.rubricas.size)
    }

    @Test
    fun eliminar_sin_conexion_muestra_el_error_y_conserva_la_rubrica() {
        api.sembrar()
        val vm = vmIniciado()
        vm.pedirEliminar(vm.rubricas[0])
        api.excepcion = IOException("sin red")

        vm.confirmarEliminar { }

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertEquals(1, api.rubricas.size)
    }
}
