package com.example.appprueba

import com.example.appprueba.data.UsuarioRepository
import com.example.appprueba.viewmodel.EditarViewModel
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

/** Casos de EditarViewModel que faltaban: validación local y limpieza de errores al escribir. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditarViewModelExtraTest {

    private val api = FakeUsuarioApi()
    private val repo = UsuarioRepository(api)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun nombre_vacio_muestra_error_y_no_llama_al_servidor() {
        val vm = EditarViewModel(repo)
        var guardado = false
        vm.iniciar(5L, "ana@gmail.com", "Ana Perez")
        vm.onNombreCambio("")

        vm.guardar { guardado = true }

        assertNotNull(vm.errorNombre)
        assertFalse(guardado)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun contrasena_nueva_invalida_muestra_error_y_no_llama_al_servidor() {
        val vm = EditarViewModel(repo)
        vm.iniciar(5L, "ana@gmail.com", "Ana Perez")
        vm.onContrasenaCambio("x")
        vm.onConfirmacionCambio("y")

        vm.guardar { }

        assertNotNull(vm.errorContrasena ?: vm.errorConfirmacion)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun escribir_en_los_campos_limpia_sus_errores() {
        val vm = EditarViewModel(repo)
        vm.iniciar(5L, "ana@gmail.com", "Ana Perez")
        vm.onNombreCambio("")
        vm.onContrasenaCambio("x")
        vm.onConfirmacionCambio("y")
        vm.guardar { }

        vm.onNombreCambio("Ana Soto")
        vm.onContrasenaCambio("otra")
        vm.onConfirmacionCambio("otra")

        assertNull(vm.errorNombre)
        assertNull(vm.errorContrasena)
        assertNull(vm.errorConfirmacion)
        assertNull(vm.errorGeneral)
    }
}
