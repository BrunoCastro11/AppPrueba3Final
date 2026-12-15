package com.example.appprueba

import com.example.appprueba.data.MENSAJE_SIN_CONEXION
import com.example.appprueba.data.ResultadoLlamada
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Alumnos y notas en modo avión: ver la copia local y guardar cambios para enviarlos después. */
class CalificacionRepositoryOfflineTest {

    private val e = EscenarioOffline()

    @Test
    fun cargar_con_red_guarda_la_copia_y_sin_red_la_devuelve() = runTest {
        e.apiNotas.sembrar()
        assertEquals(1, e.notas.cargar(e.correo).alumnos.size)

        e.sinRed()
        val sinRed = e.notas.cargar(e.correo)

        assertNull(sinRed.errorGeneral)
        assertEquals(1, sinRed.alumnos.size)
        assertEquals(1, sinRed.notas.size)
    }

    @Test
    fun cargar_sin_red_y_sin_copia_informa_el_error() = runTest {
        e.sinRed()

        assertEquals(MENSAJE_SIN_CONEXION, e.notas.cargar(e.correo).errorGeneral)
    }

    @Test
    fun un_alumno_nuevo_sin_red_aparece_de_inmediato_con_id_temporal() = runTest {
        e.sinRed()

        assertTrue(e.notas.agregarAlumno(e.correo, "Ana Perez").exito)

        val alumno = e.notas.cargar(e.correo).alumnos.single()
        assertEquals("Ana Perez", alumno.nombre)
        assertTrue(alumno.id < 0)
    }

    @Test
    fun un_nombre_repetido_se_detecta_con_la_copia_local() = runTest {
        e.apiNotas.sembrar()
        e.notas.cargar(e.correo)
        e.sinRed()

        val r = e.notas.agregarAlumno(e.correo, "pedro gomez")

        assertNotNull(r.errorNombre)
        assertFalse(r.exito)
        assertEquals(0, e.servicio.pendientes)
    }

    @Test
    fun eliminar_un_alumno_sin_red_quita_tambien_sus_notas_de_la_copia() = runTest {
        val (alumno, _) = e.apiNotas.sembrar()
        e.notas.cargar(e.correo)
        e.sinRed()

        assertNull(e.notas.eliminarAlumno(alumno.id))

        val copia = e.notas.cargar(e.correo)
        assertTrue(copia.alumnos.isEmpty())
        assertTrue(copia.notas.isEmpty())
        assertEquals(1, e.servicio.pendientes)
    }

    @Test
    fun editar_y_eliminar_notas_sin_red_se_aplican_al_volver_la_conexion() = runTest {
        val (alumno, nota) = e.apiNotas.sembrar()
        e.notas.cargar(e.correo)
        e.sinRed()

        assertTrue(e.notas.guardarNota(alumno.id, nota.id, "Prueba 1 recuperativa", "6", "Mejoró").exito)
        assertEquals("Prueba 1 recuperativa", e.notas.cargar(e.correo).notas.single().evaluacion)

        assertNull(e.notas.eliminarNota(nota.id))
        assertTrue(e.notas.cargar(e.correo).notas.isEmpty())

        e.conRed()
        assertTrue(e.servicio.sincronizar())
        assertTrue(e.apiNotas.notas.isEmpty())
        assertEquals(0, e.servicio.pendientes)
    }

    @Test
    fun una_nota_con_rubrica_sin_red_se_envia_con_su_detalle() = runTest {
        val (alumno, _) = e.apiNotas.sembrar()
        e.notas.cargar(e.correo)
        e.sinRed()
        val rubrica = RubricaRepositoryTestDatos.rubrica()

        val r = e.notas.guardarNotaConRubrica(alumno.id, "Exposición", rubrica, mapOf(0 to 0, 1 to 0), "Muy bien")

        assertTrue(r.exito)
        val local = e.notas.cargar(e.correo).notas.first()
        assertEquals("Exposición oral", local.rubricaNombre)
        assertEquals(7.0, local.nota, 0.0)

        e.conRed()
        e.servicio.sincronizar()
        assertEquals(6, e.apiNotas.ultimaNota?.puntajeObtenido)
        assertNotNull(e.apiNotas.ultimaNota?.detalle)
    }

    @Test
    fun al_volver_la_red_cargar_envia_lo_pendiente_y_trae_los_datos_del_servidor() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        e.conRed()
        // El sincronizador periódico detecta que hay red; aquí se simula ese aviso.
        e.servicio.registrar(ResultadoLlamada.Exito(Unit))

        val r = e.notas.cargar(e.correo)

        assertEquals(0, e.servicio.pendientes)
        assertEquals(1, e.apiNotas.alumnos.size)
        assertTrue(r.alumnos.single().id > 0) // ya viene con el id real del servidor
    }
}
