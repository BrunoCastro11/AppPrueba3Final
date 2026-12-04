package com.example.appprueba

import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.logic.CalificacionLogica
import com.example.appprueba.viewmodel.CalificacionesViewModel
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

/** Pruebas de CalificacionesViewModel con calificaciones-service falso. */
@OptIn(ExperimentalCoroutinesApi::class)
class CalificacionesViewModelTest {

    private val api = FakeCalificacionApi()
    private val correo = FakeCalificacionApi.CORREO

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm(): CalificacionesViewModel {
        val vm = CalificacionesViewModel(CalificacionRepository(api))
        vm.iniciar(correo)
        return vm
    }

    // ----- Carga -----

    @Test
    fun iniciar_carga_alumnos_y_notas() {
        val (alumno, nota) = api.sembrar()

        val vm = crearVm()

        assertEquals(listOf(alumno), vm.alumnos)
        assertEquals(listOf(nota), vm.notasDe(alumno.id))
        assertFalse(vm.cargando)
        assertNull(vm.errorGeneral)
    }

    @Test
    fun servidor_caido_muestra_error_y_reintentar_recupera_los_datos() {
        api.sembrar()
        api.excepcion = IOException("sin red")
        val vm = crearVm()

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertTrue(vm.alumnos.isEmpty())
        assertFalse(vm.cargando)

        api.excepcion = null
        vm.reintentar()

        assertNull(vm.errorGeneral)
        assertEquals(1, vm.alumnos.size)
    }

    @Test
    fun iniciar_dos_veces_solo_consulta_una_vez() {
        api.sembrar()
        val vm = crearVm()
        val llamadas = api.llamadas

        vm.iniciar(correo)

        assertEquals(llamadas, api.llamadas)
    }

    // ----- Alumnos -----

    @Test
    fun agregar_alumno_limpia_el_campo_y_recarga_la_lista() {
        val vm = crearVm()
        var avisado = false
        vm.onNombreCambio("Pedro Gomez")

        vm.agregarAlumno { avisado = true }

        assertTrue(avisado)
        assertEquals("", vm.nombreNuevo)
        assertEquals(listOf("Pedro Gomez"), vm.alumnos.map { it.nombre })
        assertFalse(vm.ocupado)
    }

    @Test
    fun agregar_alumno_con_nombre_invalido_muestra_error_y_no_avisa() {
        val vm = crearVm()
        var avisado = false
        vm.onNombreCambio("ab")

        vm.agregarAlumno { avisado = true }

        assertNotNull(vm.errorNombre)
        assertFalse(avisado)
        assertTrue(vm.alumnos.isEmpty())
    }

    @Test
    fun agregar_alumno_repetido_muestra_el_error_del_servidor_en_el_campo() {
        val vm = crearVm()
        api.fallo = 409 to """{"errores":{"nombre":"Ya registraste un alumno con ese nombre"}}"""
        vm.onNombreCambio("Pedro Gomez")

        vm.agregarAlumno { }

        assertEquals("Ya registraste un alumno con ese nombre", vm.errorNombre)
        assertEquals("Pedro Gomez", vm.nombreNuevo)
    }

    @Test
    fun escribir_en_el_campo_limpia_su_error() {
        val vm = crearVm()
        vm.onNombreCambio("ab")
        vm.agregarAlumno { }
        assertNotNull(vm.errorNombre)

        vm.onNombreCambio("abc")

        assertNull(vm.errorNombre)
    }

    @Test
    fun eliminar_alumno_pide_confirmacion_y_lo_borra_con_sus_notas() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        var avisado = false

        vm.pedirEliminarAlumno(alumno)
        assertEquals(alumno, vm.alumnoPorEliminar)

        vm.confirmarEliminarAlumno { avisado = true }

        assertTrue(avisado)
        assertNull(vm.alumnoPorEliminar)
        assertTrue(vm.alumnos.isEmpty())
        assertTrue(vm.notas.isEmpty())
    }

    @Test
    fun cancelar_eliminar_no_llama_al_servidor() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        val llamadas = api.llamadas

        vm.pedirEliminarAlumno(alumno)
        vm.cancelarEliminarAlumno()

        assertNull(vm.alumnoPorEliminar)
        assertEquals(llamadas, api.llamadas)
        assertEquals(1, vm.alumnos.size)
    }

    @Test
    fun eliminar_alumno_con_error_del_servidor_muestra_el_mensaje_y_conserva_la_lista() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        api.fallo = 500 to ""

        vm.pedirEliminarAlumno(alumno)
        vm.confirmarEliminarAlumno { }

        assertEquals("Error del servidor (500)", vm.errorGeneral)
        assertEquals(1, vm.alumnos.size)
        assertNull(vm.alumnoPorEliminar)
    }

    @Test
    fun alternar_expandido_abre_y_cierra_la_tarjeta() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()

        vm.alternarExpandido(alumno.id)
        assertEquals(alumno.id, vm.expandidoId)

        vm.alternarExpandido(alumno.id)
        assertNull(vm.expandidoId)
    }

    // ----- Notas -----

    @Test
    fun guardar_nota_nueva_cierra_el_dialogo_y_la_agrega_a_la_lista() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        var avisado = false

        vm.abrirDialogoNota(alumno)
        vm.onEvaluacionCambio("Prueba 2")
        vm.onNotaCambio("6,5")
        vm.guardarNota { avisado = true }

        assertTrue(avisado)
        assertNull(vm.alumnoParaNota)
        assertEquals(alumno.id, vm.expandidoId)
        assertEquals(2, vm.notasDe(alumno.id).size)
    }

    @Test
    fun guardar_nota_invalida_muestra_errores_y_no_cierra_el_dialogo() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        val llamadas = api.llamadas

        vm.abrirDialogoNota(alumno)
        vm.onNotaCambio("9")
        vm.guardarNota { }

        assertNotNull(vm.errorEvaluacion)
        assertNotNull(vm.errorNota)
        assertEquals(alumno, vm.alumnoParaNota)
        assertEquals(llamadas, api.llamadas)
    }

    @Test
    fun editar_nota_precarga_el_formulario_y_actualiza_la_misma_nota() {
        val (alumno, nota) = api.sembrar()
        val vm = crearVm()

        vm.abrirDialogoEditarNota(nota)

        assertEquals(alumno, vm.alumnoParaNota)
        assertEquals(nota, vm.notaEnEdicion)
        assertEquals("Prueba 1", vm.evaluacion)
        assertEquals(5.5, CalificacionLogica.convertirNota(vm.notaTexto)!!, 0.0001)
        assertEquals("Bien", vm.comentario)

        vm.onNotaCambio("6,5")
        vm.guardarNota { }

        assertNull(vm.alumnoParaNota)
        assertNull(vm.notaEnEdicion)
        assertEquals(1, vm.notas.size)
        assertEquals(6.5, vm.notas[0].nota, 0.0001)
    }

    @Test
    fun cancelar_el_dialogo_olvida_la_nota_en_edicion() {
        val (_, nota) = api.sembrar()
        val vm = crearVm()

        vm.abrirDialogoEditarNota(nota)
        vm.cerrarDialogoNota()

        assertNull(vm.alumnoParaNota)
        assertNull(vm.notaEnEdicion)
    }

    @Test
    fun abrir_dialogo_de_nota_nueva_despues_de_editar_deja_el_formulario_vacio() {
        val (alumno, nota) = api.sembrar()
        val vm = crearVm()
        vm.abrirDialogoEditarNota(nota)
        vm.cerrarDialogoNota()

        vm.abrirDialogoNota(alumno)

        assertNull(vm.notaEnEdicion)
        assertEquals("", vm.evaluacion)
        assertEquals("", vm.notaTexto)
    }

    @Test
    fun eliminar_nota_la_quita_de_la_lista() {
        val (alumno, nota) = api.sembrar()
        val vm = crearVm()

        vm.eliminarNota(nota)

        assertTrue(vm.notasDe(alumno.id).isEmpty())
        assertNull(vm.errorGeneral)
    }

    @Test
    fun eliminar_nota_sin_conexion_muestra_el_error_y_conserva_la_nota() {
        val (alumno, nota) = api.sembrar()
        val vm = crearVm()
        api.excepcion = IOException("sin red")

        vm.eliminarNota(nota)

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertEquals(1, vm.notasDe(alumno.id).size)
    }
}
