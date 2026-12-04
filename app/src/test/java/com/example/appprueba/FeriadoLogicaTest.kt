package com.example.appprueba

import com.example.appprueba.logic.FeriadoLogica
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeriadoLogicaTest {

    private fun f(fecha: String, tipos: List<String>? = listOf("Public")) =
        FakeFeriadoApi.feriado(fecha, "Feriado $fecha", tipos)

    @Test
    fun proximos_ordena_por_fecha_y_limita_la_cantidad() {
        val lista = listOf(f("2026-12-25"), f("2026-12-08"), f("2027-01-01"), f("2026-12-31"))

        val r = FeriadoLogica.proximos(lista, "2026-12-01", 3)

        assertEquals(listOf("2026-12-08", "2026-12-25", "2026-12-31"), r.map { it.date })
    }

    @Test
    fun proximos_descarta_los_feriados_pasados() {
        val lista = listOf(f("2026-09-18"), f("2026-12-08"))
        val r = FeriadoLogica.proximos(lista, "2026-12-01", 3)
        assertEquals(listOf("2026-12-08"), r.map { it.date })
    }

    @Test
    fun proximos_incluye_el_feriado_de_hoy() {
        val r = FeriadoLogica.proximos(listOf(f("2026-12-08")), "2026-12-08", 3)
        assertEquals(1, r.size)
    }

    @Test
    fun proximos_no_repite_fechas() {
        val r = FeriadoLogica.proximos(listOf(f("2026-12-08"), f("2026-12-08")), "2026-12-01", 3)
        assertEquals(1, r.size)
    }

    @Test
    fun proximos_ignora_los_que_no_son_publicos() {
        val lista = listOf(f("2026-12-08", listOf("Optional")), f("2026-12-25", listOf("Public", "Bank")))
        val r = FeriadoLogica.proximos(lista, "2026-12-01", 3)
        assertEquals(listOf("2026-12-25"), r.map { it.date })
    }

    @Test
    fun sin_tipos_se_asume_publico() {
        assertTrue(FeriadoLogica.esPublico(f("2026-12-08", null)))
        assertTrue(FeriadoLogica.esPublico(f("2026-12-08", emptyList())))
        assertFalse(FeriadoLogica.esPublico(f("2026-12-08", listOf("Observance"))))
    }

    @Test
    fun formatear_fecha_valida_agrega_dia_y_mes_en_texto() {
        val texto = FeriadoLogica.formatearFecha("2026-12-08")
        assertNotEquals("2026-12-08", texto)
        assertTrue(texto.contains("2026"))
    }

    @Test
    fun formatear_fecha_invalida_devuelve_el_texto_original() {
        assertEquals("no es fecha", FeriadoLogica.formatearFecha("no es fecha"))
    }

    @Test
    fun hoy_tiene_formato_iso() {
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(FeriadoLogica.hoy()))
    }
}
