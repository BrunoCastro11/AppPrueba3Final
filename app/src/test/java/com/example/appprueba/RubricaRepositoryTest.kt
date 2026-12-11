package com.example.appprueba

import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.data.RubricaRepository
import com.example.appprueba.logic.BorradorCriterio
import com.example.appprueba.logic.BorradorNivel
import com.example.appprueba.logic.RubricaLogica
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** Repositorio de rúbricas y notas calculadas con una rúbrica, con APIs falsas. */
class RubricaRepositoryTest {

    private val api = FakeRubricaApi()
    private val repo = RubricaRepository(api)
    private val correo = FakeRubricaApi.CORREO

    private val criterios = RubricaLogica.aBorradores(FakeRubricaApi.CRITERIOS_EJEMPLO)

    // ----- Cargar -----

    @Test
    fun cargar_devuelve_solo_las_rubricas_del_docente() = runTest {
        api.sembrar(correo, "Exposición oral")
        api.sembrar("otro@gmail.com", "Ajena")

        val r = repo.cargar(correo)

        assertEquals(1, r.rubricas.size)
        assertNull(r.errorGeneral)
    }

    @Test
    fun cargar_sin_conexion_informa_el_error() = runTest {
        api.excepcion = IOException("sin red")

        val r = repo.cargar(correo)

        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
        assertTrue(r.rubricas.isEmpty())
    }

    // ----- Guardar -----

    @Test
    fun guardar_crea_la_rubrica_con_el_texto_limpio() = runTest {
        val r = repo.guardar(null, correo, "  Exposición oral  ", "  Oral ", criterios)

        assertTrue(r.exito)
        assertEquals("Exposición oral", api.ultimaRubrica?.nombre)
        assertEquals("Oral", api.ultimaRubrica?.descripcion)
        assertEquals(correo, api.ultimaRubrica?.propietario)
        assertEquals(1, api.rubricas.size)
    }

    @Test
    fun guardar_con_id_actualiza_la_rubrica_existente() = runTest {
        val existente = api.sembrar(correo)

        val r = repo.guardar(existente.id, correo, "Exposición final", "", criterios)

        assertTrue(r.exito)
        assertEquals(1, api.rubricas.size)
        assertEquals("Exposición final", api.rubricas[0].nombre)
    }

    @Test
    fun guardar_con_datos_invalidos_no_llama_al_servidor() = runTest {
        val r = repo.guardar(null, correo, "", "", emptyList())

        assertFalse(r.exito)
        assertNotNull(r.errores.nombre)
        assertNotNull(r.errores.criterios)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun guardar_con_nombre_repetido_muestra_el_error_en_el_campo() = runTest {
        api.fallo = 409 to """{"errores":{"nombre":"Ya tienes una rúbrica con ese nombre"}}"""

        val r = repo.guardar(null, correo, "Exposición oral", "", criterios)

        assertEquals("Ya tienes una rúbrica con ese nombre", r.errores.nombre)
        assertNull(r.errorGeneral)
        assertFalse(r.exito)
    }

    @Test
    fun guardar_con_error_de_otro_campo_informa_error_general() = runTest {
        api.fallo = 400 to """{"errores":{"criterios":"Hay criterios con el mismo nombre"}}"""

        val r = repo.guardar(null, correo, "Exposición oral", "", criterios)

        assertEquals("Hay criterios con el mismo nombre", r.errorGeneral)
        assertNull(r.errores.nombre)
    }

    @Test
    fun guardar_sin_conexion_informa_error_general() = runTest {
        api.excepcion = IOException("sin red")

        val r = repo.guardar(null, correo, "Exposición oral", "", criterios)

        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
        assertFalse(r.exito)
    }

    // ----- Eliminar -----

    @Test
    fun eliminar_quita_la_rubrica() = runTest {
        val existente = api.sembrar(correo)

        assertNull(repo.eliminar(existente.id))

        assertTrue(api.rubricas.isEmpty())
    }

    @Test
    fun eliminar_sin_conexion_devuelve_el_mensaje() = runTest {
        val existente = api.sembrar(correo)
        api.excepcion = IOException("sin red")

        assertEquals(MENSAJE_SIN_CONEXION, repo.eliminar(existente.id))
    }

    // ----- Notas calculadas con una rúbrica (CalificacionRepository) -----

    private val apiNotas = FakeCalificacionApi()
    private val notas = CalificacionRepository(apiNotas)
    private val rubrica = RubricaRepositoryTestDatos.rubrica()

    @Test
    fun nota_con_rubrica_guarda_nota_puntaje_y_detalle() = runTest {
        val (alumno, _) = apiNotas.sembrar()

        val r = notas.guardarNotaConRubrica(alumno.id, " Exposición ", rubrica, mapOf(0 to 0, 1 to 0), "Muy bien")

        assertTrue(r.exito)
        val enviada = apiNotas.ultimaNota!!
        assertEquals("Exposición", enviada.evaluacion)
        assertEquals(7.0, enviada.nota, 0.0)
        assertEquals("Exposición oral", enviada.rubricaNombre)
        assertEquals(6, enviada.puntajeObtenido)
        assertEquals(6, enviada.puntajeMaximo)
        assertEquals("Claridad: Logrado (3/3); Contenido: Logrado (3/3)", enviada.detalle)
    }

    @Test
    fun nota_con_rubrica_calcula_la_nota_con_la_exigencia_del_60() = runTest {
        val (alumno, _) = apiNotas.sembrar()

        // Claridad: Parcial (2) + Contenido: Logrado (3) = 5 de 6
        notas.guardarNotaConRubrica(alumno.id, "Exposición", rubrica, mapOf(0 to 1, 1 to 0), "")

        assertEquals(5.8, apiNotas.ultimaNota!!.nota, 0.0)
    }

    @Test
    fun nota_con_rubrica_incompleta_no_llama_al_servidor() = runTest {
        val (alumno, _) = apiNotas.sembrar()

        val r = notas.guardarNotaConRubrica(alumno.id, "Exposición", rubrica, mapOf(0 to 0), "")

        assertFalse(r.exito)
        assertNotNull(r.errorGeneral)
        assertEquals(0, apiNotas.llamadas)
    }

    @Test
    fun nota_con_rubrica_sin_nombre_de_evaluacion_muestra_el_error() = runTest {
        val (alumno, _) = apiNotas.sembrar()

        val r = notas.guardarNotaConRubrica(alumno.id, "  ", rubrica, mapOf(0 to 0, 1 to 0), "")

        assertNotNull(r.errorEvaluacion)
        assertEquals(0, apiNotas.llamadas)
    }

    @Test
    fun nota_con_rubrica_sin_conexion_informa_error_general() = runTest {
        val (alumno, _) = apiNotas.sembrar()
        apiNotas.excepcion = IOException("sin red")

        val r = notas.guardarNotaConRubrica(alumno.id, "Exposición", rubrica, mapOf(0 to 0, 1 to 0), "")

        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
    }
}

/** Datos compartidos por las pruebas de rúbricas. */
object RubricaRepositoryTestDatos {
    fun rubrica() = com.example.appprueba.network.RubricaDto(
        1L, "Exposición oral", "", FakeRubricaApi.CORREO, FakeRubricaApi.CRITERIOS_EJEMPLO, 6
    )
}
