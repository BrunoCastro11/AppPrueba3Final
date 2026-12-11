package com.example.appprueba

import com.example.appprueba.logic.BorradorCriterio
import com.example.appprueba.logic.BorradorNivel
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.CriterioDto
import com.example.appprueba.network.NivelDto
import com.example.appprueba.network.RubricaDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RubricaLogicaTest {

    private val rubrica = RubricaDto(
        1L, "Exposición oral", "", "docente@gmail.com", FakeRubricaApi.CRITERIOS_EJEMPLO, 6
    )

    private fun criterioValido(nombre: String = "Claridad") = BorradorCriterio(
        nombre, listOf(BorradorNivel("Logrado", "3"), BorradorNivel("No logrado", "0"))
    )

    // ----- Campos sueltos -----

    @Test
    fun nombre_de_rubrica_se_valida() {
        assertNotNull(RubricaLogica.validarNombre("   "))
        assertNotNull(RubricaLogica.validarNombre("ab"))
        assertNotNull(RubricaLogica.validarNombre("a".repeat(81)))
        assertNull(RubricaLogica.validarNombre("Exposición oral"))
    }

    @Test
    fun descripcion_tiene_un_maximo() {
        assertNull(RubricaLogica.validarDescripcion(""))
        assertNotNull(RubricaLogica.validarDescripcion("a".repeat(201)))
    }

    @Test
    fun nombre_de_criterio_se_valida() {
        assertNotNull(RubricaLogica.validarNombreCriterio(""))
        assertNotNull(RubricaLogica.validarNombreCriterio("a".repeat(61)))
        assertNull(RubricaLogica.validarNombreCriterio("Claridad"))
    }

    @Test
    fun puntaje_debe_ser_entero_entre_0_y_100() {
        assertNotNull(RubricaLogica.validarPuntaje(""))
        assertNotNull(RubricaLogica.validarPuntaje("abc"))
        assertNotNull(RubricaLogica.validarPuntaje("2,5"))
        assertNotNull(RubricaLogica.validarPuntaje("-1"))
        assertNotNull(RubricaLogica.validarPuntaje("101"))
        assertNull(RubricaLogica.validarPuntaje("0"))
        assertNull(RubricaLogica.validarPuntaje(" 100 "))
    }

    // ----- Niveles -----

    @Test
    fun niveles_necesitan_entre_2_y_5() {
        assertNotNull(RubricaLogica.validarNiveles(listOf(BorradorNivel("Logrado", "3"))))
        val seis = (1..6).map { BorradorNivel("Nivel $it", "$it") }
        assertNotNull(RubricaLogica.validarNiveles(seis))
        assertNull(RubricaLogica.validarNiveles(criterioValido().niveles))
    }

    @Test
    fun nivel_sin_nombre_o_con_puntaje_invalido_es_rechazado() {
        assertNotNull(RubricaLogica.validarNiveles(listOf(BorradorNivel("", "3"), BorradorNivel("No logrado", "0"))))
        assertNotNull(RubricaLogica.validarNiveles(listOf(BorradorNivel("Logrado", "x"), BorradorNivel("No logrado", "0"))))
        assertNotNull(RubricaLogica.validarNiveles(listOf(BorradorNivel("a".repeat(41), "3"), BorradorNivel("No logrado", "0"))))
    }

    @Test
    fun niveles_con_el_mismo_nombre_son_rechazados() {
        val niveles = listOf(BorradorNivel("Logrado", "3"), BorradorNivel("logrado", "1"))
        assertNotNull(RubricaLogica.validarNiveles(niveles))
    }

    // ----- Formulario completo -----

    @Test
    fun formulario_valido_no_tiene_errores() {
        val errores = RubricaLogica.validarFormulario("Exposición oral", "", listOf(criterioValido()))
        assertFalse(errores.hayErrores)
    }

    @Test
    fun formulario_sin_criterios_muestra_error() {
        val errores = RubricaLogica.validarFormulario("Exposición oral", "", emptyList())
        assertNotNull(errores.criterios)
        assertTrue(errores.hayErrores)
    }

    @Test
    fun formulario_con_mas_de_8_criterios_muestra_error() {
        val criterios = (1..9).map { criterioValido("Criterio $it") }
        assertNotNull(RubricaLogica.validarFormulario("Exposición oral", "", criterios).criterios)
    }

    @Test
    fun formulario_con_criterios_repetidos_muestra_error() {
        val criterios = listOf(criterioValido("Claridad"), criterioValido("claridad"))
        assertNotNull(RubricaLogica.validarFormulario("Exposición oral", "", criterios).criterios)
    }

    @Test
    fun formulario_con_puntaje_maximo_cero_muestra_error() {
        val criterio = BorradorCriterio("Claridad", listOf(BorradorNivel("Logrado", "0"), BorradorNivel("No logrado", "0")))
        assertNotNull(RubricaLogica.validarFormulario("Exposición oral", "", listOf(criterio)).criterios)
    }

    @Test
    fun errores_se_reportan_por_criterio() {
        val malo = BorradorCriterio("", listOf(BorradorNivel("Logrado", "3")))
        val errores = RubricaLogica.validarFormulario("", "", listOf(criterioValido(), malo))

        assertNotNull(errores.nombre)
        assertNull(errores.porCriterio[0].nombre)
        assertNotNull(errores.porCriterio[1].nombre)
        assertNotNull(errores.porCriterio[1].niveles)
    }

    // ----- Conversiones -----

    @Test
    fun borradores_y_criterios_se_convierten_ida_y_vuelta() {
        val borradores = RubricaLogica.aBorradores(FakeRubricaApi.CRITERIOS_EJEMPLO)
        assertEquals("3", borradores[0].niveles[0].puntaje)

        val criterios = RubricaLogica.aCriterios(borradores)
        assertEquals(FakeRubricaApi.CRITERIOS_EJEMPLO, criterios)
    }

    @Test
    fun aCriterios_quita_espacios_sobrantes() {
        val criterio = BorradorCriterio("  Claridad ", listOf(BorradorNivel(" Logrado ", " 3 "), BorradorNivel("No logrado", "0")))
        val resultado = RubricaLogica.aCriterios(listOf(criterio))
        assertEquals("Claridad", resultado[0].nombre)
        assertEquals(NivelDto("Logrado", 3), resultado[0].niveles[0])
    }

    @Test
    fun criterio_nuevo_trae_tres_niveles_de_ejemplo() {
        assertEquals(3, BorradorCriterio.nuevo().niveles.size)
    }

    // ----- Puntajes y nota -----

    @Test
    fun puntaje_maximo_suma_el_mejor_nivel_de_cada_criterio() {
        assertEquals(6, RubricaLogica.puntajeMaximo(FakeRubricaApi.CRITERIOS_EJEMPLO))
        assertEquals(6, RubricaLogica.puntajeMaximoBorrador(RubricaLogica.aBorradores(FakeRubricaApi.CRITERIOS_EJEMPLO)))
        assertEquals(0, RubricaLogica.puntajeMaximo(emptyList()))
    }

    @Test
    fun puntaje_obtenido_suma_los_niveles_elegidos() {
        // Claridad: Parcial (2) + Contenido: Logrado (3)
        assertEquals(5, RubricaLogica.puntajeObtenido(rubrica, mapOf(0 to 1, 1 to 0)))
        assertEquals(0, RubricaLogica.puntajeObtenido(rubrica, emptyMap()))
    }

    @Test
    fun evaluacion_completa_exige_un_nivel_por_criterio() {
        assertFalse(RubricaLogica.evaluacionCompleta(rubrica, mapOf(0 to 0)))
        assertTrue(RubricaLogica.evaluacionCompleta(rubrica, mapOf(0 to 0, 1 to 1)))
    }

    @Test
    fun nota_con_60_por_ciento_de_exigencia() {
        assertEquals(1.0, RubricaLogica.calcularNota(0, 10), 0.0)
        assertEquals(4.0, RubricaLogica.calcularNota(6, 10), 0.0)
        assertEquals(5.5, RubricaLogica.calcularNota(8, 10), 0.0)
        assertEquals(7.0, RubricaLogica.calcularNota(10, 10), 0.0)
        assertEquals(1.5, RubricaLogica.calcularNota(1, 10), 0.0)
    }

    @Test
    fun nota_se_redondea_a_un_decimal() {
        assertEquals(5.8, RubricaLogica.calcularNota(5, 6), 0.0)
        assertEquals(2.7, RubricaLogica.calcularNota(2, 6), 0.0)
    }

    @Test
    fun nota_exacta_en_el_limite_de_aprobacion() {
        // 3 de 5 es justo el 60 %: debe dar 4,0 sin errores de redondeo.
        assertEquals(4.0, RubricaLogica.calcularNota(3, 5), 0.0)
    }

    @Test
    fun nota_nunca_sale_del_rango_1_a_7() {
        assertEquals(7.0, RubricaLogica.calcularNota(99, 10), 0.0)
        assertEquals(1.0, RubricaLogica.calcularNota(-4, 10), 0.0)
        assertEquals(1.0, RubricaLogica.calcularNota(5, 0), 0.0)
    }

    @Test
    fun detalle_describe_el_nivel_de_cada_criterio() {
        val texto = RubricaLogica.detalle(rubrica, mapOf(0 to 0, 1 to 1))
        assertEquals("Claridad: Logrado (3/3); Contenido: No logrado (0/3)", texto)
    }

    @Test
    fun detalle_marca_con_guion_un_criterio_sin_nivel() {
        val texto = RubricaLogica.detalle(rubrica, mapOf(0 to 0))
        assertTrue(texto.contains("Contenido: - (0/3)"))
    }

    @Test
    fun detalle_no_supera_los_1000_caracteres() {
        val largo = RubricaDto(
            2L, "Larga", "", "d@gmail.com",
            (1..8).map { CriterioDto("Criterio ${"x".repeat(55)}$it", listOf(NivelDto("Nivel ${"y".repeat(30)}", 5), NivelDto("Otro", 0))) },
            40
        )
        val seleccion = (0..7).associateWith { 0 }
        assertTrue(RubricaLogica.detalle(largo, seleccion).length <= 1000)
    }
}
