package com.example.appprueba

import com.example.appprueba.data.Documento
import com.example.appprueba.viewmodel.DocumentosViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Pruebas de DocumentosViewModel con un DAO falso. Unconfined: viewModelScope corre de inmediato. */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentosViewModelTest {

    private val dao = FakeDocumentoDao()
    private val correo = "docente.demo@gmail.com"

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun documento(titulo: String, propietario: String) = Documento(
        titulo = titulo,
        nombreArchivo = "$titulo.pdf",
        uri = "content://doc/$titulo",
        fecha = "01/12/2026 10:00",
        propietario = propietario
    )

    private fun vmIniciado() = DocumentosViewModel(dao).also { it.iniciar(correo) }

    // ----- Cargar la lista -----

    @Test
    fun iniciar_carga_solo_los_documentos_del_usuario() = kotlinx.coroutines.test.runTest {
        dao.insertar(documento("Informe", correo))
        dao.insertar(documento("Ajeno", "otro@gmail.com"))

        val vm = vmIniciado()

        assertEquals(1, vm.documentos.size)
        assertEquals("Informe", vm.documentos[0].titulo)
        assertFalse(vm.cargando)
    }

    @Test
    fun iniciar_solo_actua_la_primera_vez() {
        val vm = DocumentosViewModel(dao)
        vm.iniciar(correo)
        vm.iniciar("otro@gmail.com") // p. ej. al girar la pantalla

        // Sigue siendo el primer usuario: un documento de "otro" no aparece al recargar.
        kotlinx.coroutines.test.runTest { dao.insertar(documento("Ajeno", "otro@gmail.com")) }
        vm.cargarLista()

        assertTrue(vm.documentos.isEmpty())
    }

    // ----- Formulario -----

    @Test
    fun cambiar_el_titulo_limpia_su_error() {
        val vm = vmIniciado()
        vm.guardar { }
        assertNotNull(vm.errorTitulo)

        vm.onTituloCambio("Informe final")

        assertNull(vm.errorTitulo)
        assertEquals("Informe final", vm.titulo)
    }

    @Test
    fun elegir_un_archivo_guarda_su_uri_y_limpia_el_error() {
        val vm = vmIniciado()
        vm.guardar { }
        assertNotNull(vm.errorArchivo)

        vm.onArchivoSeleccionado("content://doc/1", "informe.pdf")

        assertEquals("content://doc/1", vm.uriArchivo)
        assertEquals("informe.pdf", vm.nombreArchivo)
        assertNull(vm.errorArchivo)
    }

    // ----- Guardar -----

    @Test
    fun guardar_sin_datos_muestra_los_errores_y_no_guarda() {
        val vm = vmIniciado()
        var exito = false

        vm.guardar { exito = true }

        assertNotNull(vm.errorTitulo)
        assertNotNull(vm.errorArchivo)
        assertFalse(exito)
        assertTrue(dao.almacen.isEmpty())
    }

    @Test
    fun guardar_valido_inserta_actualiza_la_lista_y_limpia_el_formulario() {
        val vm = vmIniciado()
        var exito = false
        vm.onTituloCambio("Informe final")
        vm.onArchivoSeleccionado("content://doc/1", "informe.pdf")

        vm.guardar { exito = true }

        assertTrue(exito)
        assertEquals(1, vm.documentos.size)
        assertEquals("Informe final", vm.documentos[0].titulo)
        assertEquals(correo, vm.documentos[0].propietario)
        assertEquals("", vm.titulo)
        assertNull(vm.uriArchivo)
        assertNull(vm.nombreArchivo)
    }

    // ----- Eliminar -----

    @Test
    fun pedir_y_cancelar_eliminar_cambia_el_documento_pendiente() = kotlinx.coroutines.test.runTest {
        dao.insertar(documento("Informe", correo))
        val vm = vmIniciado()

        vm.pedirEliminar(vm.documentos[0])
        assertNotNull(vm.documentoPorEliminar)

        vm.cancelarEliminar()
        assertNull(vm.documentoPorEliminar)
        assertEquals(1, dao.almacen.size)
    }

    @Test
    fun confirmar_eliminar_borra_el_documento_y_avisa() = kotlinx.coroutines.test.runTest {
        dao.insertar(documento("Informe", correo))
        val vm = vmIniciado()
        var avisado = false
        vm.pedirEliminar(vm.documentos[0])

        vm.confirmarEliminar { avisado = true }

        assertTrue(avisado)
        assertTrue(vm.documentos.isEmpty())
        assertTrue(dao.almacen.isEmpty())
        assertNull(vm.documentoPorEliminar)
    }

    @Test
    fun confirmar_eliminar_sin_pedirlo_antes_no_hace_nada() = kotlinx.coroutines.test.runTest {
        dao.insertar(documento("Informe", correo))
        val vm = vmIniciado()
        var avisado = false

        vm.confirmarEliminar { avisado = true }

        assertFalse(avisado)
        assertEquals(1, dao.almacen.size)
    }
}
