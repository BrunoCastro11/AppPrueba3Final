package com.example.appprueba

import com.example.appprueba.data.FeriadoRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FeriadoRepositoryTest {

    private val api = FakeFeriadoApi.conDatosDeChile()

    private fun repo(hoy: String) = FeriadoRepository(api) { hoy }

    @Test
    fun a_fin_de_anio_completa_con_los_feriados_del_anio_siguiente() = runTest {
        val r = repo("2026-12-01").proximos()

        assertEquals(listOf("2026-12-08", "2026-12-25", "2027-01-01"), r.feriados.map { it.date })
        assertNull(r.errorGeneral)
        assertEquals(listOf(2026, 2027), api.aniosConsultados)
    }

    @Test
    fun si_alcanza_con_el_anio_actual_no_consulta_el_siguiente() = runTest {
        val r = repo("2026-01-02").proximos()

        assertEquals(listOf("2026-09-18", "2026-12-08", "2026-12-25"), r.feriados.map { it.date })
        assertEquals(listOf(2026), api.aniosConsultados)
    }

    @Test
    fun consulta_los_feriados_de_chile() = runTest {
        repo("2026-12-01").proximos()
        assertEquals("CL", api.ultimoPais)
    }

    @Test
    fun no_incluye_feriados_que_ya_pasaron() = runTest {
        val r = repo("2026-12-09").proximos()
        assertEquals(listOf("2026-12-25", "2027-01-01"), r.feriados.map { it.date })
    }

    @Test
    fun si_falla_el_anio_siguiente_muestra_los_que_ya_tiene() = runTest {
        api.anioConFallo = 2027

        val r = repo("2026-12-01").proximos()

        assertEquals(listOf("2026-12-08", "2026-12-25"), r.feriados.map { it.date })
        assertNull(r.errorGeneral)
    }

    @Test
    fun sin_conexion_informa_el_error_y_no_devuelve_feriados() = runTest {
        api.excepcion = IOException("sin red")

        val r = repo("2026-12-01").proximos()

        assertTrue(r.feriados.isEmpty())
        assertTrue(r.errorGeneral!!.contains("internet"))
    }

    @Test
    fun error_del_servicio_informa_el_codigo() = runTest {
        api.fallo = 500 to ""

        val r = repo("2026-12-01").proximos()

        assertNotNull(r.errorGeneral)
        assertTrue(r.errorGeneral!!.contains("500"))
    }

    @Test
    fun fecha_del_dispositivo_ilegible_informa_el_error_sin_llamar_a_la_api() = runTest {
        val r = repo("???").proximos()

        assertNotNull(r.errorGeneral)
        assertTrue(api.aniosConsultados.isEmpty())
    }
}
