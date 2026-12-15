package com.example.appprueba

import com.example.appprueba.logic.FeriadoLogica
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeriadoEtiquetasTest {

    @Test
    fun dias_hasta_cuenta_los_dias_entre_dos_fechas() {
        assertEquals(0, FeriadoLogica.diasHasta("2026-12-08", hoy = "2026-12-08"))
        assertEquals(12, FeriadoLogica.diasHasta("2026-12-20", hoy = "2026-12-08"))
    }

    @Test
    fun dias_hasta_con_fecha_ilegible_devuelve_null() {
        assertNull(FeriadoLogica.diasHasta("no es fecha", hoy = "2026-12-08"))
    }

    @Test
    fun etiqueta_usa_hoy_manana_o_en_n_dias() {
        assertEquals("Hoy", FeriadoLogica.etiquetaDias(0))
        assertEquals("Mañana", FeriadoLogica.etiquetaDias(1))
        assertEquals("En 5 días", FeriadoLogica.etiquetaDias(5))
        assertEquals("", FeriadoLogica.etiquetaDias(null))
    }

    @Test
    fun dia_quita_el_cero_inicial() {
        assertEquals("8", FeriadoLogica.dia("2026-12-08"))
        assertEquals("25", FeriadoLogica.dia("2026-12-25"))
    }
}
