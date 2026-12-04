package com.example.appprueba

import com.example.appprueba.data.FeriadoRepository
import com.example.appprueba.viewmodel.FeriadosViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class FeriadosViewModelTest {

    private val api = FakeFeriadoApi.conDatosDeChile()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = FeriadosViewModel(FeriadoRepository(api) { "2026-12-01" })

    @Test
    fun iniciar_carga_los_proximos_feriados() {
        val vm = crearVm()

        vm.iniciar()

        assertEquals(3, vm.feriados.size)
        assertEquals("Inmaculada Concepción", vm.feriados[0].localName)
        assertFalse(vm.cargando)
        assertNull(vm.errorGeneral)
    }

    @Test
    fun iniciar_dos_veces_consulta_una_sola_vez() {
        val vm = crearVm()

        vm.iniciar()
        val consultas = api.aniosConsultados.size
        vm.iniciar()

        assertEquals(consultas, api.aniosConsultados.size)
    }

    @Test
    fun sin_internet_muestra_error_y_reintentar_recupera_los_feriados() {
        api.excepcion = IOException("sin red")
        val vm = crearVm()

        vm.iniciar()

        assertNotNull(vm.errorGeneral)
        assertEquals(0, vm.feriados.size)
        assertFalse(vm.cargando)

        api.excepcion = null
        vm.reintentar()

        assertNull(vm.errorGeneral)
        assertEquals(3, vm.feriados.size)
    }
}
