package com.example.appprueba

import com.example.appprueba.logic.FotoLogica
import org.junit.Assert.assertEquals
import org.junit.Test

class FotoLogicaTest {

    // ----- Reducción al leer la imagen -----

    @Test
    fun una_foto_grande_de_camara_se_reduce_por_una_potencia_de_2() {
        // El lado menor (3000) permite dividir por 4 (750) pero no por 8 (375 < 480).
        assertEquals(4, FotoLogica.factorMuestreo(4000, 3000, 480))
    }

    @Test
    fun una_imagen_chica_no_se_reduce() {
        assertEquals(1, FotoLogica.factorMuestreo(480, 480, 480))
        assertEquals(1, FotoLogica.factorMuestreo(1000, 800, 480))
    }

    @Test
    fun el_lado_menor_decide_la_reduccion_aunque_la_imagen_sea_alargada() {
        assertEquals(1, FotoLogica.factorMuestreo(8000, 700, 480))
        assertEquals(2, FotoLogica.factorMuestreo(8000, 1000, 480))
    }

    @Test
    fun medidas_invalidas_no_reducen() {
        assertEquals(1, FotoLogica.factorMuestreo(0, 100, 480))
        assertEquals(1, FotoLogica.factorMuestreo(100, -5, 480))
        assertEquals(1, FotoLogica.factorMuestreo(100, 100, 0))
    }

    // ----- Recorte cuadrado -----

    @Test
    fun el_recorte_de_una_imagen_horizontal_se_centra_a_lo_ancho() {
        assertEquals(Triple(200, 0, 600), FotoLogica.recorteCuadrado(1000, 600))
    }

    @Test
    fun el_recorte_de_una_imagen_vertical_se_centra_a_lo_alto() {
        assertEquals(Triple(0, 200, 600), FotoLogica.recorteCuadrado(600, 1000))
    }

    @Test
    fun una_imagen_cuadrada_no_se_recorta() {
        assertEquals(Triple(0, 0, 500), FotoLogica.recorteCuadrado(500, 500))
    }

    // ----- Orientación EXIF -----

    @Test
    fun la_orientacion_de_la_camara_se_convierte_en_grados_de_giro() {
        assertEquals(0, FotoLogica.gradosDesdeOrientacion(1))
        assertEquals(180, FotoLogica.gradosDesdeOrientacion(3))
        assertEquals(90, FotoLogica.gradosDesdeOrientacion(6))
        assertEquals(270, FotoLogica.gradosDesdeOrientacion(8))
    }

    @Test
    fun una_orientacion_desconocida_no_gira_la_imagen() {
        assertEquals(0, FotoLogica.gradosDesdeOrientacion(0))
        assertEquals(0, FotoLogica.gradosDesdeOrientacion(99))
    }

    // ----- Textos -----

    @Test
    fun el_nombre_del_archivo_lleva_la_marca_de_tiempo() {
        assertEquals("alumno_123.jpg", FotoLogica.nombreArchivo(123L))
    }

    @Test
    fun la_inicial_se_muestra_en_mayuscula() {
        assertEquals("A", FotoLogica.inicial("  ana perez"))
        assertEquals("?", FotoLogica.inicial("   "))
    }
}
