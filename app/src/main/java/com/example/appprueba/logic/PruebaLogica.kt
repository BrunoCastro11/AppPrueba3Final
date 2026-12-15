package com.example.appprueba.logic

import com.example.appprueba.network.CalificacionDto

/** Una prueba y las notas de todos los alumnos que la rindieron. */
data class Prueba(val nombre: String, val notas: List<CalificacionDto>)

object PruebaLogica {
    // "Prueba 1", "prueba 1" y "Prueba1" son la misma prueba.
    fun clave(nombre: String): String = nombre.lowercase().filterNot { it.isWhitespace() }

    /** Junta las notas por nombre de prueba; las [nuevas] aparecen aunque todavía no tengan notas. */
    fun agrupar(notas: List<CalificacionDto>, nuevas: List<String> = emptyList()): List<Prueba> {
        val grupos = notas.groupBy { clave(it.evaluacion) }
        val conNotas = grupos.values.map { Prueba(it.first().evaluacion, it) }
        val vacias = nuevas.filter { clave(it) !in grupos }.map { Prueba(it, emptyList()) }
        return vacias + conNotas
    }

    fun yaTieneNota(
        notas: List<CalificacionDto>, alumnoId: Long, prueba: String, ignorarId: Long? = null
    ): Boolean = notas.any {
        it.alumnoId == alumnoId && it.id != ignorarId && clave(it.evaluacion) == clave(prueba)
    }
}
