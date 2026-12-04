package com.example.appprueba

import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.viewmodel.CalificacionesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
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

/** Edición del nombre de un alumno (PUT /api/alumnos/{id}): repositorio y ViewModel. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditarAlumnoTest {

    private val api = FakeCalificacionApi()
    private val repo = CalificacionRepository(api)
    private val correo = FakeCalificacionApi.CORREO

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = CalificacionesViewModel(repo).also { it.iniciar(correo) }

    // ----- Repositorio -----

    @Test
    fun repo_editar_envia_el_nombre_sin_espacios_y_actualiza_el_alumno() = runTest {
        val (alumno, _) = api.sembrar()

        val r = repo.editarAlumno(alumno.id, correo, "  Pedro Soto  ")

        assertTrue(r.exito)
        assertEquals("Pedro Soto", api.ultimoAlumno?.nombre)
        assertEquals("Pedro Soto", api.alumnos.first { it.id == alumno.id }.nombre)
    }

    @Test
    fun repo_editar_con_nombre_invalido_no_llama_al_servidor() = runTest {
        val (alumno, _) = api.sembrar()

        val r = repo.editarAlumno(alumno.id, correo, "ab")

        assertNotNull(r.errorNombre)
        assertFalse(r.exito)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun repo_editar_nombre_repetido_muestra_el_error_en_el_campo() = runTest {
        val (alumno, _) = api.sembrar()
        api.fallo = 409 to """{"errores":{"nombre":"Ya registraste un alumno con ese nombre"}}"""

        val r = repo.editarAlumno(alumno.id, correo, "Ana Lopez")

        assertEquals("Ya registraste un alumno con ese nombre", r.errorNombre)
        assertNull(r.errorGeneral)
        assertFalse(r.exito)
    }

    @Test
    fun repo_editar_alumno_inexistente_informa_error_general() = runTest {
        val r = repo.editarAlumno(999L, correo, "Pedro Soto")

        assertEquals("Alumno no encontrado", r.errorGeneral)
        assertFalse(r.exito)
    }

    @Test
    fun repo_editar_sin_conexion_informa_error_general() = runTest {
        val (alumno, _) = api.sembrar()
        api.excepcion = IOException("sin red")

        val r = repo.editarAlumno(alumno.id, correo, "Pedro Soto")

        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
        assertFalse(r.exito)
    }

    // ----- ViewModel -----

    @Test
    fun vm_abrir_el_dialogo_carga_el_nombre_actual() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()

        vm.abrirDialogoEditarAlumno(alumno)

        assertEquals(alumno, vm.alumnoEnEdicion)
        assertEquals("Pedro Gomez", vm.nombreEdicion)
        assertNull(vm.errorNombreEdicion)
    }

    @Test
    fun vm_guardar_actualiza_la_lista_cierra_el_dialogo_y_avisa() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        var avisado = false
        vm.abrirDialogoEditarAlumno(alumno)
        vm.onNombreEdicionCambio("Pedro Soto")

        vm.guardarAlumno { avisado = true }

        assertTrue(avisado)
        assertNull(vm.alumnoEnEdicion)
        assertEquals("Pedro Soto", vm.alumnos.first { it.id == alumno.id }.nombre)
        assertFalse(vm.ocupado)
    }

    @Test
    fun vm_guardar_con_nombre_invalido_deja_el_dialogo_abierto_con_error() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        var avisado = false
        vm.abrirDialogoEditarAlumno(alumno)
        vm.onNombreEdicionCambio("")

        vm.guardarAlumno { avisado = true }

        assertNotNull(vm.errorNombreEdicion)
        assertNotNull(vm.alumnoEnEdicion)
        assertFalse(avisado)
    }

    @Test
    fun vm_escribir_limpia_el_error_del_campo() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        vm.abrirDialogoEditarAlumno(alumno)
        vm.onNombreEdicionCambio("")
        vm.guardarAlumno { }
        assertNotNull(vm.errorNombreEdicion)

        vm.onNombreEdicionCambio("Pedro")

        assertNull(vm.errorNombreEdicion)
    }

    @Test
    fun vm_cerrar_el_dialogo_descarta_la_edicion() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        vm.abrirDialogoEditarAlumno(alumno)

        vm.cerrarDialogoEditarAlumno()

        assertNull(vm.alumnoEnEdicion)
    }

    @Test
    fun vm_guardar_sin_abrir_el_dialogo_no_hace_nada() {
        api.sembrar()
        val vm = crearVm()
        val llamadasAntes = api.llamadas

        vm.guardarAlumno { }

        assertEquals(llamadasAntes, api.llamadas)
    }

    @Test
    fun vm_servidor_caido_muestra_error_general_y_no_cierra_el_dialogo() {
        val (alumno, _) = api.sembrar()
        val vm = crearVm()
        vm.abrirDialogoEditarAlumno(alumno)
        vm.onNombreEdicionCambio("Pedro Soto")
        api.excepcion = IOException("sin red")

        vm.guardarAlumno { }

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertNotNull(vm.alumnoEnEdicion)
    }
}
