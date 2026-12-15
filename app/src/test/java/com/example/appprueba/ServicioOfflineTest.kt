package com.example.appprueba

import com.example.appprueba.data.ServicioOffline
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cola de cambios, copia local y sincronización con los servidores falsos. */
class ServicioOfflineTest {

    private val e = EscenarioOffline()

    @Test
    fun cambios_hechos_sin_red_quedan_en_la_cola() = runTest {
        e.sinRed()

        assertTrue(e.notas.agregarAlumno(e.correo, "Ana Perez").exito)

        assertEquals(1, e.servicio.pendientes)
        assertTrue(e.servicio.sinConexion)
        assertTrue(e.apiNotas.alumnos.isEmpty())
    }

    @Test
    fun un_alumno_y_su_nota_creados_sin_red_se_envian_en_orden_con_ids_reales() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        val temporal = e.notas.cargar(e.correo).alumnos.single().id
        assertTrue(temporal < 0)
        assertTrue(e.notas.guardarNota(temporal, null, "Prueba 1", "6", "Bien").exito)
        assertEquals(2, e.servicio.pendientes)

        e.conRed()
        assertTrue(e.servicio.sincronizar())

        assertEquals(0, e.servicio.pendientes)
        assertEquals(1, e.apiNotas.alumnos.size)
        assertEquals(1, e.apiNotas.notas.size)
        assertTrue(e.apiNotas.notas[0].alumnoId > 0)
        assertEquals(e.apiNotas.alumnos[0].id, e.apiNotas.notas[0].alumnoId)
    }

    @Test
    fun editar_algo_creado_sin_red_usa_el_id_real_al_sincronizar() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        val temporal = e.notas.cargar(e.correo).alumnos.single().id
        assertTrue(e.notas.editarAlumno(temporal, e.correo, "Ana Soto").exito)

        e.conRed()
        e.servicio.sincronizar()

        assertEquals("Ana Soto", e.apiNotas.alumnos.single().nombre)
    }

    @Test
    fun sincronizar_sin_red_conserva_la_cola() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")

        assertFalse(e.servicio.sincronizar())

        assertEquals(1, e.servicio.pendientes)
        assertTrue(e.servicio.sinConexion)
        assertEquals(0, e.servicio.version)
    }

    @Test
    fun sincronizar_con_exito_limpia_el_estado_y_avisa_a_las_pantallas() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        e.conRed()

        assertTrue(e.servicio.sincronizar())

        assertFalse(e.servicio.sinConexion)
        assertFalse(e.servicio.sincronizando)
        assertEquals(1, e.servicio.version)
        assertNull(e.servicio.aviso)
    }

    @Test
    fun el_servidor_que_rechaza_un_cambio_lo_descarta_y_avisa() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        e.conRed()
        e.apiNotas.fallo = 409 to """{"errores":{"nombre":"Ya registraste un alumno con ese nombre"}}"""

        assertTrue(e.servicio.sincronizar())

        assertEquals(0, e.servicio.pendientes)
        assertNotNull(e.servicio.aviso)
        assertEquals(1, e.servicio.version)

        e.servicio.descartarAviso()
        assertNull(e.servicio.aviso)
    }

    @Test
    fun un_servidor_que_todavia_despierta_se_reintenta_despues() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        e.conRed()
        e.apiNotas.fallo = 503 to ""

        assertFalse(e.servicio.sincronizar())
        assertEquals(1, e.servicio.pendientes)
        assertNull(e.servicio.aviso)

        e.apiNotas.fallo = null
        assertTrue(e.servicio.sincronizar())
        assertEquals(1, e.apiNotas.alumnos.size)
    }

    @Test
    fun eliminar_algo_que_ya_no_existe_cuenta_como_enviado() = runTest {
        val (alumno, _) = e.apiNotas.sembrar()
        e.sinRed()
        assertNull(e.notas.eliminarAlumno(alumno.id))
        e.conRed()
        e.apiNotas.fallo = 404 to ""

        assertTrue(e.servicio.sincronizar())

        assertEquals(0, e.servicio.pendientes)
        assertNull(e.servicio.aviso)
    }

    @Test
    fun con_cambios_en_cola_los_nuevos_no_llaman_al_servidor() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        e.conRed()
        val llamadasAntes = e.apiNotas.llamadas

        assertTrue(e.notas.agregarAlumno(e.correo, "Luis Soto").exito)

        assertEquals(llamadasAntes, e.apiNotas.llamadas) // respeta el orden: van a la cola
        assertEquals(2, e.servicio.pendientes)

        e.servicio.sincronizar()
        assertEquals(2, e.apiNotas.alumnos.size)
    }

    @Test
    fun la_cola_y_la_copia_local_sobreviven_a_un_reinicio() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")

        // La app se reinicia: se crea un servicio nuevo sobre el mismo almacenamiento.
        val reiniciado = ServicioOffline(e.almacen, e.apiNotas, e.apiRubricas, reloj = { 1_700_000_000_000L })
        reiniciado.usarCuenta(e.correo)

        assertTrue(reiniciado.hayPendientes())
        assertEquals(1, reiniciado.alumnos(e.correo)?.size)
    }

    @Test
    fun los_ids_temporales_son_negativos_y_distintos() {
        val primero = e.servicio.nuevoIdTemporal()
        val segundo = e.servicio.nuevoIdTemporal()

        assertTrue(primero < 0)
        assertTrue(segundo < 0)
        assertTrue(primero != segundo)
    }
}
