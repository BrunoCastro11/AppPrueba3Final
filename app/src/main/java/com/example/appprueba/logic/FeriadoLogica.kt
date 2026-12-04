package com.example.appprueba.logic

import com.example.appprueba.network.FeriadoDto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Reglas para mostrar feriados. Las fechas viajan como texto ISO "yyyy-MM-dd":
// en ese formato ordenar y comparar textos equivale a ordenar y comparar fechas.
object FeriadoLogica {

    const val PAIS = "CL"
    const val CANTIDAD_A_MOSTRAR = 3

    /** Fecha de hoy del dispositivo, en formato ISO. */
    fun hoy(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** Si la API no informa tipos, se asume que es feriado público. */
    fun esPublico(feriado: FeriadoDto): Boolean =
        feriado.types.isNullOrEmpty() || "Public" in feriado.types

    /** Los próximos feriados públicos desde hoy (inclusive), ordenados y sin repetir fecha. */
    fun proximos(feriados: List<FeriadoDto>, hoy: String, cantidad: Int): List<FeriadoDto> =
        feriados
            .filter { esPublico(it) && it.date >= hoy }
            .sortedBy { it.date }
            .distinctBy { it.date }
            .take(cantidad)

    /** "2026-12-08" -> "Martes 8 de diciembre 2026". Si no se puede leer, devuelve el texto original. */
    fun formatearFecha(fechaIso: String): String =
        try {
            val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fechaIso)
            if (fecha == null) fechaIso
            else SimpleDateFormat("EEEE d 'de' MMMM yyyy", Locale.forLanguageTag("es-CL"))
                .format(fecha)
                .replaceFirstChar { it.uppercase() }
        } catch (e: Exception) {
            fechaIso
        }
}
