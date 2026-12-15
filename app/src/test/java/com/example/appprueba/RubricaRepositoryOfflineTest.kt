package com.example.appprueba

import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.logic.RubricaLogica
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rúbricas en modo avión: se ven, se crean, se editan y se eliminan sin conexión. */
class RubricaRepositoryOfflineTest {

    private val e = EscenarioOffline()
    private val criterios = RubricaLogica.aBorradores(FakeRubricaApi.CRITERIOS_EJEMPLO)

    @Test
    fun cargar_sin_red_usa_la_copia_guardada() = runTest {
        e.apiRubricas.sembrar()
        e.rubricas.cargar(e.correo)
        e.sinRed()

        val r = e.rubricas.cargar(e.correo)

        assertNull(r.errorGeneral)
        assertEquals(1, r.rubricas.size)
    }

    @Test
    fun cargar_sin_red_y_sin_copia_informa_el_error() = runTest {
        e.sinRed()

        assertEquals(MENSAJE_SIN_CONEXION, e.rubricas.cargar(e.correo).errorGeneral)
    }

    @Test
    fun una_rubrica_creada_sin_red_aparece_y_se_envia_al_volver_la_conexion() = runTest {
        e.sinRed()

        val r = e.rubricas.guardar(null, e.correo, "Exposición oral", "Oral", criterios)

        assertTrue(r.exito)
        val local = e.rubricas.cargar(e.correo).rubricas.single()
        assertEquals("Exposición oral", local.nombre)
        assertEquals(6, local.puntajeMaximo)
        assertTrue(local.id < 0)

        e.conRed()
        assertTrue(e.servicio.sincronizar())
        assertEquals(1, e.apiRubricas.rubricas.size)
        assertEquals("Exposición oral", e.apiRubricas.rubricas[0].nombre)
    }

    @Test
    fun editar_una_rubrica_creada_sin_red_usa_el_id_real_al_sincronizar() = runTest {
        e.sinRed()
        e.rubricas.guardar(null, e.correo, "Exposición oral", "", criterios)
        val temporal = e.rubricas.cargar(e.correo).rubricas.single().id

        assertTrue(e.rubricas.guardar(temporal, e.correo, "Exposición final", "", criterios).exito)

        e.conRed()
        e.servicio.sincronizar()
        assertEquals(1, e.apiRubricas.rubricas.size)
        assertEquals("Exposición final", e.apiRubricas.rubricas[0].nombre)
    }

    @Test
    fun eliminar_una_rubrica_sin_red_la_quita_de_la_lista_y_del_servidor_despues() = runTest {
        val existente = e.apiRubricas.sembrar()
        e.rubricas.cargar(e.correo)
        e.sinRed()

        assertNull(e.rubricas.eliminar(existente.id))
        assertTrue(e.rubricas.cargar(e.correo).rubricas.isEmpty())

        e.conRed()
        e.servicio.sincronizar()
        assertTrue(e.apiRubricas.rubricas.isEmpty())
    }

    @Test
    fun un_nombre_repetido_se_detecta_con_la_copia_local() = runTest {
        e.apiRubricas.sembrar(e.correo, "Exposición oral")
        e.rubricas.cargar(e.correo)
        e.sinRed()

        val r = e.rubricas.guardar(null, e.correo, "exposición ORAL", "", criterios)

        assertNotNull(r.errores.nombre)
        assertFalse(r.exito)
        assertEquals(0, e.servicio.pendientes)
    }

    @Test
    fun editar_la_misma_rubrica_con_su_propio_nombre_no_es_un_duplicado() = runTest {
        val existente = e.apiRubricas.sembrar(e.correo, "Exposición oral")
        e.rubricas.cargar(e.correo)
        e.sinRed()

        val r = e.rubricas.guardar(existente.id, e.correo, "Exposición oral", "Nueva descripción", criterios)

        assertTrue(r.exito)
    }
}
