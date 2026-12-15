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

/** Inicio de sesión sin conexión: solo si ya se entró antes en este teléfono. */
class LoginOfflineTest {

    private val e = EscenarioOffline()
    private val api = FakeUsuarioApi()
    private val repo = UsuarioRepository(api, e.servicio)

    private val correo = "docente.demo@gmail.com"
    private val contrasena = "docente123"

    @Test
    fun iniciar_sesion_con_red_guarda_la_sesion_sin_la_contrasena() = runTest {
        val r = repo.iniciarSesion(correo, contrasena)

        assertNotNull(r.usuario)
        val guardada = e.almacen.sesiones[correo]
        assertNotNull(guardada)
        assertFalse(guardada!!.credencial.contains(contrasena)) // solo se guarda el hash con sal
    }

    @Test
    fun sin_red_se_puede_entrar_con_la_misma_contrasena() = runTest {
        repo.iniciarSesion(correo, contrasena)
        api.excepcion = IOException("sin red")

        val r = repo.iniciarSesion(correo, contrasena)

        assertNotNull(r.usuario)
        assertEquals("Docente Demo", r.usuario?.nombre)
        assertEquals(1L, r.usuario?.id)
        assertNull(r.errorGeneral)
    }

    @Test
    fun sin_red_una_contrasena_incorrecta_es_rechazada() = runTest {
        repo.iniciarSesion(correo, contrasena)
        api.excepcion = IOException("sin red")

        val r = repo.iniciarSesion(correo, "otraClave1")

        assertNull(r.usuario)
        assertNotNull(r.errorContrasena)
    }

    @Test
    fun sin_red_y_sin_sesion_guardada_se_pide_iniciar_con_internet() = runTest {
        api.excepcion = IOException("sin red")

        val r = repo.iniciarSesion(correo, contrasena)

        assertNull(r.usuario)
        assertTrue(r.errorGeneral!!.contains("Inicia sesión una vez con internet"))
    }

    @Test
    fun un_servidor_que_todavia_despierta_tambien_permite_entrar() = runTest {
        repo.iniciarSesion(correo, contrasena)
        api.respuesta = FakeUsuarioApi.error(503)

        val r = repo.iniciarSesion(correo, contrasena)

        assertNotNull(r.usuario)
    }

    @Test
    fun con_conexion_una_contrasena_incorrecta_sigue_siendo_rechazada_por_el_servidor() = runTest {
        repo.iniciarSesion(correo, contrasena)
        api.respuesta = FakeUsuarioApi.error(401, """{"errores":{"contrasena":"Contraseña incorrecta"}}""")

        val r = repo.iniciarSesion(correo, "otraClave1")

        assertNull(r.usuario)
        assertEquals("Contraseña incorrecta", r.errorContrasena)
    }

    @Test
    fun sin_servicio_offline_el_mensaje_es_el_de_siempre() = runTest {
        val soloEnLinea = UsuarioRepository(api, null)
        api.excepcion = IOException("sin red")

        assertEquals(MENSAJE_SIN_CONEXION, soloEnLinea.iniciarSesion(correo, contrasena).errorGeneral)
    }
}
