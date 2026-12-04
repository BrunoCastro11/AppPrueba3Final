package com.example.appprueba

import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.logic.CalificacionLogica
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CalificacionRepositoryTest {

    private val api = FakeCalificacionApi()
    private val repo = CalificacionRepository(api)
    private val correo = FakeCalificacionApi.CORREO

    // ----- Cargar -----

    @Test
    fun cargar_devuelve_alumnos_y_notas_del_docente() = runTest {
        val (alumno, nota) = api.sembrar()
        api.sembrar("otro.docente@gmail.com")

        val r = repo.cargar(correo)

        assertEquals(listOf(alumno), r.alumnos)
        assertEquals(listOf(nota), r.notas)
        assertNull(r.errorGeneral)
    }

    @Test
    fun cargar_sin_conexion_informa_error_general() = runTest {
        api.excepcion = IOException("sin red")
        val r = repo.cargar(correo)
        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
        assertTrue(r.alumnos.isEmpty())
    }

    @Test
    fun cargar_con_error_500_informa_el_codigo() = runTest {
        api.fallo = 500 to ""
        val r = repo.cargar(correo)
        assertEquals("Error del servidor (500)", r.errorGeneral)
    }

    // ----- Alumnos -----

    @Test
    fun agregar_alumno_envia_nombre_limpio_y_propietario() = runTest {
        val r = repo.agregarAlumno(correo, "  Pedro Gomez  ")

        assertTrue(r.exito)
        assertEquals("Pedro Gomez", api.ultimoAlumno?.nombre)
        assertEquals(correo, api.ultimoAlumno?.propietario)
        assertEquals(1, api.alumnos.size)
    }

    @Test
    fun agregar_alumno_con_nombre_corto_no_llama_a_la_api() = runTest {
        val r = repo.agregarAlumno(correo, "ab")

        assertFalse(r.exito)
        assertNotNull(r.errorNombre)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun agregar_alumno_repetido_muestra_error_en_el_nombre() = runTest {
        api.fallo = 409 to """{"errores":{"nombre":"Ya registraste un alumno con ese nombre"}}"""

        val r = repo.agregarAlumno(correo, "Pedro Gomez")

        assertFalse(r.exito)
        assertEquals("Ya registraste un alumno con ese nombre", r.errorNombre)
        assertNull(r.errorGeneral)
    }

    @Test
    fun agregar_alumno_sin_conexion_informa_error_general() = runTest {
        api.excepcion = IOException("sin red")
        val r = repo.agregarAlumno(correo, "Pedro Gomez")
        assertFalse(r.exito)
        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
    }

    @Test
    fun eliminar_alumno_borra_tambien_sus_notas() = runTest {
        val (alumno, _) = api.sembrar()

        val error = repo.eliminarAlumno(alumno.id)

        assertNull(error)
        assertTrue(api.alumnos.isEmpty())
        assertTrue(api.notas.isEmpty())
    }

    @Test
    fun eliminar_alumno_con_error_del_servidor_devuelve_el_mensaje() = runTest {
        api.fallo = 404 to """{"errores":{"id":"Alumno no encontrado"}}"""
        assertEquals("Alumno no encontrado", repo.eliminarAlumno(99))
    }

    // ----- Notas -----

    @Test
    fun guardar_nota_nueva_la_crea_con_la_nota_convertida() = runTest {
        val (alumno, _) = api.sembrar()

        val r = repo.guardarNota(alumno.id, null, " Prueba 2 ", "6,5", " Muy bien ")

        assertTrue(r.exito)
        assertEquals("Prueba 2", api.ultimaNota?.evaluacion)
        assertEquals(6.5, api.ultimaNota!!.nota, 0.0001)
        assertEquals("Muy bien", api.ultimaNota?.comentario)
        assertEquals(2, api.notas.size)
    }

    @Test
    fun guardar_nota_existente_la_actualiza_sin_crear_otra() = runTest {
        val (alumno, nota) = api.sembrar()

        val r = repo.guardarNota(alumno.id, nota.id, "Prueba 1", "6.8", "Mejoró")

        assertTrue(r.exito)
        assertEquals(1, api.notas.size)
        assertEquals(6.8, api.notas[0].nota, 0.0001)
        assertEquals("Mejoró", api.notas[0].comentario)
    }

    @Test
    fun guardar_nota_invalida_no_llama_a_la_api() = runTest {
        val r = repo.guardarNota(1, null, "", "8", "")

        assertFalse(r.exito)
        assertNotNull(r.errorEvaluacion)
        assertNotNull(r.errorNota)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun guardar_nota_con_error_de_campo_del_servidor_lo_muestra_en_el_campo() = runTest {
        api.fallo = 400 to """{"errores":{"nota":"La nota debe estar entre 1,0 y 7,0"}}"""

        val r = repo.guardarNota(1, null, "Prueba", "5", "")

        assertEquals("La nota debe estar entre 1,0 y 7,0", r.errorNota)
        assertNull(r.errorGeneral)
    }

    @Test
    fun guardar_nota_de_alumno_inexistente_informa_error_general() = runTest {
        api.fallo = 404 to """{"errores":{"alumnoId":"Alumno no encontrado"}}"""

        val r = repo.guardarNota(99, null, "Prueba", "5", "")

        assertFalse(r.exito)
        assertEquals("Alumno no encontrado", r.errorGeneral)
    }

    @Test
    fun guardar_nota_sin_conexion_informa_error_general() = runTest {
        api.excepcion = IOException("sin red")
        val r = repo.guardarNota(1, null, "Prueba", "5", "")
        assertEquals(MENSAJE_SIN_CONEXION, r.errorGeneral)
    }

    @Test
    fun eliminar_nota_la_borra_del_servidor() = runTest {
        val (_, nota) = api.sembrar()
        assertNull(repo.eliminarNota(nota.id))
        assertTrue(api.notas.isEmpty())
    }

    @Test
    fun eliminar_nota_sin_conexion_devuelve_el_mensaje() = runTest {
        api.excepcion = IOException("sin red")
        assertEquals(MENSAJE_SIN_CONEXION, repo.eliminarNota(1))
    }

    @Test
    fun promedio_usa_las_notas_que_entrega_el_servidor() = runTest {
        val (alumno, _) = api.sembrar()
        repo.guardarNota(alumno.id, null, "Prueba 2", "6,5", "")

        val r = repo.cargar(correo)

        // 5,5 y 6,5 -> 6,0
        assertEquals(6.0, CalificacionLogica.promedio(r.notas)!!, 0.0001)
    }
}
