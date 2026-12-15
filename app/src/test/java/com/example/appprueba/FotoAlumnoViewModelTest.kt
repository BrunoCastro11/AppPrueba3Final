package com.example.appprueba

import com.example.appprueba.logic.FotoLogica
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.viewmodel.FotoAlumnoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Foto de cada alumno: estado de la ventana, archivos reemplazados y foto de alumnos creados sin conexión. */
@OptIn(ExperimentalCoroutinesApi::class)
class FotoAlumnoViewModelTest {

    private val e = EscenarioOffline()
    private val ana = AlumnoDto(5L, "Ana Perez", e.correo)
    private val luis = AlumnoDto(6L, "Luis Soto", e.correo)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = FotoAlumnoViewModel(e.servicio)

    // ----- Guardar y leer -----

    @Test
    fun una_foto_guardada_queda_disponible_y_persistida() = runTest {
        val vm = crearVm()

        vm.fotoGuardada(ana.id, "/fotos/ana.jpg") { }

        assertEquals("/fotos/ana.jpg", vm.fotos[ana.id])
        assertEquals("/fotos/ana.jpg", e.servicio.rutaFoto(ana.id))
        assertFalse(vm.procesando)
    }

    @Test
    fun cargar_trae_solo_las_fotos_de_los_alumnos_mostrados() = runTest {
        e.servicio.guardarRutaFoto(ana.id, "/fotos/ana.jpg")
        e.servicio.guardarRutaFoto(99L, "/fotos/otro.jpg")
        val vm = crearVm()

        vm.cargar(listOf(ana, luis))

        assertEquals(mapOf(ana.id to "/fotos/ana.jpg"), vm.fotos)
    }

    @Test
    fun la_foto_sobrevive_a_un_reinicio_de_la_app() = runTest {
        crearVm().fotoGuardada(ana.id, "/fotos/ana.jpg") { }

        val reiniciado = crearVm()
        reiniciado.cargar(listOf(ana))

        assertEquals("/fotos/ana.jpg", reiniciado.fotos[ana.id])
    }

    // ----- Reemplazar y quitar -----

    @Test
    fun cambiar_la_foto_elimina_el_archivo_anterior() {
        val vm = crearVm()
        val eliminadas = mutableListOf<String>()
        vm.fotoGuardada(ana.id, "/fotos/a.jpg") { eliminadas.add(it) }

        vm.fotoGuardada(ana.id, "/fotos/b.jpg") { eliminadas.add(it) }

        assertEquals(listOf("/fotos/a.jpg"), eliminadas)
        assertEquals("/fotos/b.jpg", vm.fotos[ana.id])
    }

    @Test
    fun quitar_la_foto_borra_el_registro_y_el_archivo() = runTest {
        val vm = crearVm()
        vm.fotoGuardada(ana.id, "/fotos/ana.jpg") { }
        val eliminadas = mutableListOf<String>()

        vm.quitar(ana.id) { eliminadas.add(it) }

        assertNull(vm.fotos[ana.id])
        assertNull(e.servicio.rutaFoto(ana.id))
        assertEquals(listOf("/fotos/ana.jpg"), eliminadas)
    }

    @Test
    fun quitar_una_foto_que_no_existe_no_hace_nada() {
        val vm = crearVm()
        var eliminada = false

        vm.quitar(ana.id) { eliminada = true }

        assertFalse(eliminada)
    }

    // ----- Ventana, errores y permisos -----

    @Test
    fun abrir_y_cerrar_la_ventana_de_foto() {
        val vm = crearVm()

        vm.abrir(ana)
        assertEquals(ana, vm.alumnoEnFoto)

        vm.cerrar()
        assertNull(vm.alumnoEnFoto)
    }

    @Test
    fun abrir_la_ventana_limpia_errores_anteriores() {
        val vm = crearVm()
        vm.errorAlGuardar()
        vm.permisoCamaraDenegado()

        vm.abrir(ana)

        assertNull(vm.error)
        assertFalse(vm.permisoDenegado)
        assertFalse(vm.procesando)
    }

    @Test
    fun un_error_al_guardar_muestra_el_mensaje_y_deja_de_procesar() {
        val vm = crearVm()
        vm.empezarProcesamiento()
        assertTrue(vm.procesando)

        vm.errorAlGuardar()

        assertFalse(vm.procesando)
        assertEquals(FotoLogica.MENSAJE_ERROR, vm.error)
    }

    @Test
    fun un_error_se_limpia_cuando_la_foto_se_guarda_bien() {
        val vm = crearVm()
        vm.errorAlGuardar(FotoLogica.MENSAJE_SIN_CAMARA)
        assertNotNull(vm.error)

        vm.fotoGuardada(ana.id, "/fotos/ana.jpg") { }

        assertNull(vm.error)
    }

    @Test
    fun el_permiso_de_camara_denegado_se_marca_y_se_limpia_al_reintentar() {
        val vm = crearVm()

        vm.permisoCamaraDenegado()
        assertTrue(vm.permisoDenegado)

        vm.empezarProcesamiento()
        assertFalse(vm.permisoDenegado)
    }

    // ----- Sin servicio offline (pruebas o primer arranque) -----

    @Test
    fun sin_servicio_local_la_foto_se_guarda_solo_en_memoria() {
        val vm = FotoAlumnoViewModel(null)

        vm.fotoGuardada(ana.id, "/fotos/ana.jpg") { }

        assertEquals("/fotos/ana.jpg", vm.fotos[ana.id])
    }

    // ----- Alumno creado sin conexión -----

    @Test
    fun la_foto_de_un_alumno_creado_sin_red_pasa_a_su_id_real_al_sincronizar() = runTest {
        e.sinRed()
        e.notas.agregarAlumno(e.correo, "Ana Perez")
        val temporal = e.notas.cargar(e.correo).alumnos.single().id
        assertTrue(temporal < 0)
        crearVm().fotoGuardada(temporal, "/fotos/ana.jpg") { }

        e.conRed()
        e.servicio.sincronizar()

        val real = e.apiNotas.alumnos.single().id
        assertEquals("/fotos/ana.jpg", e.servicio.rutaFoto(real))
        assertNull(e.servicio.rutaFoto(temporal))
    }
}
