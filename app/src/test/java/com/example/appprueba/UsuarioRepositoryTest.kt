package com.example.appprueba

import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.data.UsuarioRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UsuarioRepositoryTest {

    private val api = FakeUsuarioApi()
    private val repo = UsuarioRepository(api)

    // ----- Login -----

    @Test
    fun login_correcto_devuelve_el_usuario() = runTest {
        // Arrange: la API responde con el usuario demo (por defecto).
        // Act
        val r = repo.iniciarSesion("docente.demo@gmail.com", "docente123")
        // Assert
        assertEquals(api.usuarioDemo, r.usuario)
        assertNull(r.errorCorreo)
        assertNull(r.errorContrasena)
        assertEquals(1, api.llamadas)
    }

    @Test
    fun login_con_correo_invalido_no_llama_a_la_api() = runTest {
        val r = repo.iniciarSesion("abc", "docente123")
        assertNotNull(r.errorCorreo)
        assertNull(r.usuario)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun login_con_contrasena_corta_no_llama_a_la_api() = runTest {
        val r = repo.iniciarSesion("docente.demo@gmail.com", "123")
        assertEquals("Debe tener al menos 6 caracteres", r.errorContrasena)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun login_normaliza_el_correo_antes_de_enviar() = runTest {
        repo.iniciarSesion("  Docente.Demo@Gmail.com ", "docente123")
        assertEquals("docente.demo@gmail.com", api.ultimoLogin?.correo)
    }

    @Test
    fun login_con_contrasena_incorrecta_muestra_error_en_la_contrasena() = runTest {
        api.respuesta = FakeUsuarioApi.error(401, """{"errores":{"contrasena":"Contraseña incorrecta"}}""")
        val r = repo.iniciarSesion("docente.demo@gmail.com", "mala123")
        assertEquals("Contraseña incorrecta", r.errorContrasena)
        assertNull(r.errorGeneral)
        assertNull(r.usuario)
    }

    @Test
    fun login_con_correo_inexistente_muestra_error_en_el_correo() = runTest {
        api.respuesta = FakeUsuarioApi.error(404, """{"errores":{"correo":"No existe una cuenta con este correo"}}""")
        val r = repo.iniciarSesion("nadie@gmail.com", "123456")
        assertEquals("No existe una cuenta con este correo", r.errorCorreo)
        assertNull(r.errorGeneral)
    }

    @Test
    fun login_sin_conexion_informa_error_general() = runTest {
        api.excepcion = IOException("sin red")
        val r = repo.iniciarSesion("docente.demo@gmail.com", "docente123")
        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
        assertNull(r.usuario)
    }

    @Test
    fun error_500_sin_cuerpo_informa_el_codigo() = runTest {
        api.respuesta = FakeUsuarioApi.error(500)
        val r = repo.iniciarSesion("docente.demo@gmail.com", "docente123")
        assertEquals("Error del servidor (500)", r.errorGeneral)
    }

    @Test
    fun excepcion_inesperada_no_cierra_la_app() = runTest {
        api.excepcion = IllegalStateException("algo raro")
        val r = repo.iniciarSesion("docente.demo@gmail.com", "docente123")
        assertEquals("Ocurrió un error inesperado", r.errorGeneral)
    }

    // ----- Registro -----

    @Test
    fun registro_correcto() = runTest {
        val r = repo.registrar("Ana Perez", "ana@gmail.com", "clave123", "clave123", "DOCENTE")
        assertTrue(r.exito)
        assertEquals("Ana Perez", api.ultimoRegistro?.nombre)
        assertEquals("DOCENTE", api.ultimoRegistro?.rol)
    }

    @Test
    fun registro_normaliza_nombre_y_correo() = runTest {
        repo.registrar("  Ana Perez ", " ANA@Gmail.com ", "clave123", "clave123", "INSTRUCTOR")
        assertEquals("Ana Perez", api.ultimoRegistro?.nombre)
        assertEquals("ana@gmail.com", api.ultimoRegistro?.correo)
    }

    @Test
    fun registro_con_confirmacion_distinta_no_llama_a_la_api() = runTest {
        val r = repo.registrar("Ana Perez", "ana@gmail.com", "clave123", "otra123", "DOCENTE")
        assertEquals("Las contraseñas no coinciden", r.errorConfirmacion)
        assertFalse(r.exito)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun registro_con_todos_los_campos_vacios_marca_cada_error() = runTest {
        val r = repo.registrar("", "", "", "", "DOCENTE")
        assertNotNull(r.errorNombre)
        assertNotNull(r.errorCorreo)
        assertNotNull(r.errorContrasena)
        assertNotNull(r.errorConfirmacion)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun registro_con_correo_repetido_muestra_error_en_el_correo() = runTest {
        api.respuesta = FakeUsuarioApi.error(409, """{"errores":{"correo":"Ya existe una cuenta con este correo"}}""")
        val r = repo.registrar("Ana Perez", "ana@gmail.com", "clave123", "clave123", "DOCENTE")
        assertEquals("Ya existe una cuenta con este correo", r.errorCorreo)
        assertFalse(r.exito)
    }

    @Test
    fun registro_sin_conexion_informa_error_general() = runTest {
        api.excepcion = IOException()
        val r = repo.registrar("Ana Perez", "ana@gmail.com", "clave123", "clave123", "DOCENTE")
        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
        assertFalse(r.exito)
    }

    // ----- Editar -----

    @Test
    fun editar_solo_nombre_no_envia_contrasena() = runTest {
        val r = repo.editarDatos(7L, "Ana Soto", "", "")
        assertTrue(r.exito)
        assertEquals(7L, api.ultimaActualizacionId)
        assertEquals("Ana Soto", api.ultimaActualizacion?.nombre)
        assertNull(api.ultimaActualizacion?.contrasena)
    }

    @Test
    fun editar_con_contrasena_nueva_la_envia() = runTest {
        repo.editarDatos(7L, "Ana Soto", "nueva123", "nueva123")
        assertEquals("nueva123", api.ultimaActualizacion?.contrasena)
    }

    @Test
    fun editar_con_confirmacion_distinta_no_llama_a_la_api() = runTest {
        val r = repo.editarDatos(7L, "Ana Soto", "nueva123", "distinta1")
        assertEquals("Las contraseñas no coinciden", r.errorConfirmacion)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun editar_con_nombre_invalido_no_llama_a_la_api() = runTest {
        val r = repo.editarDatos(7L, "A", "", "")
        assertNotNull(r.errorNombre)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun editar_usuario_inexistente_informa_el_mensaje_del_servidor() = runTest {
        api.respuesta = FakeUsuarioApi.error(404, """{"errores":{"id":"Usuario no encontrado"}}""")
        val r = repo.editarDatos(99L, "Ana Soto", "", "")
        assertEquals("Usuario no encontrado", r.errorGeneral)
        assertFalse(r.exito)
    }
}
