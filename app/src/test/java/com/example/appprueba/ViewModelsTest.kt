package com.example.appprueba

import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.data.UsuarioRepository
import com.example.appprueba.network.UsuarioDto
import com.example.appprueba.viewmodel.EditarViewModel
import com.example.appprueba.viewmodel.InicioViewModel
import com.example.appprueba.viewmodel.LoginViewModel
import com.example.appprueba.viewmodel.RegistroViewModel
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

/** Pruebas de los ViewModels con una API falsa. Unconfined: viewModelScope corre de inmediato. */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    private val api = FakeUsuarioApi()
    private val repo = UsuarioRepository(api)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    // ----- LoginViewModel -----

    @Test
    fun login_exitoso_entrega_el_usuario_y_borra_la_contrasena() {
        val vm = LoginViewModel(repo)
        var recibido: UsuarioDto? = null
        vm.onCorreoCambio("docente.demo@gmail.com")
        vm.onContrasenaCambio("docente123")

        vm.iniciarSesion { recibido = it }

        assertEquals(api.usuarioDemo, recibido)
        assertEquals("", vm.contrasena)
        assertFalse(vm.cargando)
    }

    @Test
    fun login_con_datos_invalidos_muestra_errores_y_no_navega() {
        val vm = LoginViewModel(repo)
        var navego = false
        vm.onCorreoCambio("abc")
        vm.onContrasenaCambio("1")

        vm.iniciarSesion { navego = true }

        assertNotNull(vm.errorCorreo)
        assertNotNull(vm.errorContrasena)
        assertFalse(navego)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun login_con_contrasena_incorrecta_muestra_el_error_del_servidor() {
        api.respuesta = FakeUsuarioApi.error(401, """{"errores":{"contrasena":"Contraseña incorrecta"}}""")
        val vm = LoginViewModel(repo)
        vm.onCorreoCambio("docente.demo@gmail.com")
        vm.onContrasenaCambio("mala123")

        vm.iniciarSesion { }

        assertEquals("Contraseña incorrecta", vm.errorContrasena)
    }

    @Test
    fun login_sin_conexion_muestra_error_general() {
        api.excepcion = IOException()
        val vm = LoginViewModel(repo)
        vm.onCorreoCambio("docente.demo@gmail.com")
        vm.onContrasenaCambio("docente123")

        vm.iniciarSesion { }

        assertEquals(MENSAJE_SIN_CONEXION, vm.errorGeneral)
        assertFalse(vm.cargando)
    }

    @Test
    fun escribir_en_un_campo_limpia_su_error() {
        val vm = LoginViewModel(repo)
        vm.iniciarSesion { }
        assertNotNull(vm.errorCorreo)

        vm.onCorreoCambio("a")

        assertNull(vm.errorCorreo)
    }

    // ----- RegistroViewModel -----

    @Test
    fun registro_exitoso_avisa_a_la_pantalla() {
        val vm = RegistroViewModel(repo)
        var exito = false
        vm.onNombreCambio("Ana Perez")
        vm.onCorreoCambio("ana@gmail.com")
        vm.onContrasenaCambio("clave123")
        vm.onConfirmacionCambio("clave123")
        vm.onRolCambio("INSTRUCTOR")

        vm.registrar { exito = true }

        assertTrue(exito)
        assertEquals("INSTRUCTOR", api.ultimoRegistro?.rol)
    }

    @Test
    fun registro_con_correo_repetido_muestra_error_y_no_avisa() {
        api.respuesta = FakeUsuarioApi.error(409, """{"errores":{"correo":"Ya existe una cuenta con este correo"}}""")
        val vm = RegistroViewModel(repo)
        var exito = false
        vm.onNombreCambio("Ana Perez")
        vm.onCorreoCambio("ana@gmail.com")
        vm.onContrasenaCambio("clave123")
        vm.onConfirmacionCambio("clave123")

        vm.registrar { exito = true }

        assertEquals("Ya existe una cuenta con este correo", vm.errorCorreo)
        assertFalse(exito)
    }

    @Test
    fun registro_vacio_marca_todos_los_errores() {
        val vm = RegistroViewModel(repo)
        vm.registrar { }
        assertNotNull(vm.errorNombre)
        assertNotNull(vm.errorCorreo)
        assertNotNull(vm.errorContrasena)
        assertNotNull(vm.errorConfirmacion)
    }

    @Test
    fun registro_rol_por_defecto_es_docente() {
        assertEquals("DOCENTE", RegistroViewModel(repo).rol)
    }

    // ----- EditarViewModel -----

    @Test
    fun editar_carga_los_datos_una_sola_vez() {
        val vm = EditarViewModel(repo)
        vm.iniciar(5L, "ana@gmail.com", "Ana Perez")
        vm.onNombreCambio("Ana Soto")

        vm.iniciar(5L, "ana@gmail.com", "Ana Perez") // p. ej. al girar la pantalla

        assertEquals("Ana Soto", vm.nombre)
        assertEquals(5L, vm.id)
    }

    @Test
    fun editar_guarda_y_entrega_el_nombre_sin_espacios() {
        val vm = EditarViewModel(repo)
        var nombreGuardado: String? = null
        vm.iniciar(5L, "ana@gmail.com", "Ana Perez")
        vm.onNombreCambio("  Ana Soto ")

        vm.guardar { nombreGuardado = it }

        assertEquals("Ana Soto", nombreGuardado)
        assertEquals(5L, api.ultimaActualizacionId)
    }

    @Test
    fun editar_con_error_del_servidor_no_cierra_la_pantalla() {
        api.respuesta = FakeUsuarioApi.error(404, """{"errores":{"id":"Usuario no encontrado"}}""")
        val vm = EditarViewModel(repo)
        var guardado = false
        vm.iniciar(99L, "ana@gmail.com", "Ana Perez")

        vm.guardar { guardado = true }

        assertEquals("Usuario no encontrado", vm.errorGeneral)
        assertFalse(guardado)
    }

    // ----- InicioViewModel -----

    @Test
    fun inicio_guarda_los_datos_del_login_una_sola_vez() {
        val vm = InicioViewModel()
        vm.iniciar(1L, "Docente Demo", "docente.demo@gmail.com", "DOCENTE")
        vm.iniciar(2L, "Otro", "otro@gmail.com", "INSTRUCTOR")

        assertEquals(1L, vm.id)
        assertEquals("Docente Demo", vm.nombre)
        assertEquals("DOCENTE", vm.rol)
    }

    @Test
    fun inicio_cambia_de_seccion_y_actualiza_el_nombre() {
        val vm = InicioViewModel()
        vm.irA("calificar")
        vm.actualizarNombre("Nuevo Nombre")

        assertEquals("calificar", vm.seccion)
        assertEquals("Nuevo Nombre", vm.nombre)
    }
}
