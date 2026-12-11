package com.example.appprueba.logic

import com.example.appprueba.network.CriterioDto
import com.example.appprueba.network.NivelDto
import com.example.appprueba.network.RubricaDto

// ----- Borrador del formulario: todo es texto hasta que se valida -----

data class BorradorNivel(val nombre: String = "", val puntaje: String = "")

data class BorradorCriterio(val nombre: String = "", val niveles: List<BorradorNivel> = emptyList()) {
    companion object {
        /** Criterio nuevo con tres niveles de ejemplo para no escribir todo desde cero. */
        fun nuevo() = BorradorCriterio(
            nombre = "",
            niveles = listOf(
                BorradorNivel("Logrado", "3"),
                BorradorNivel("Parcial", "2"),
                BorradorNivel("No logrado", "0")
            )
        )
    }
}

// ----- Errores por campo -----

data class ErroresCriterio(val nombre: String? = null, val niveles: String? = null)

data class ErroresRubrica(
    val nombre: String? = null,
    val descripcion: String? = null,
    val criterios: String? = null,
    val porCriterio: List<ErroresCriterio> = emptyList()
) {
    val hayErrores: Boolean
        get() = nombre != null || descripcion != null || criterios != null ||
            porCriterio.any { it.nombre != null || it.niveles != null }
}

/** Resultado de guardar una rúbrica desde el formulario. */
data class ResultadoRubrica(
    val exito: Boolean = false,
    val errores: ErroresRubrica = ErroresRubrica(),
    val errorGeneral: String? = null
)

/** Validaciones de la rúbrica y cálculo de la nota (todo fuera de la interfaz, sin Compose). */
object RubricaLogica {

    const val MAX_CRITERIOS = 8
    const val MIN_NIVELES = 2
    const val MAX_NIVELES = 5
    const val PUNTAJE_MAXIMO_NIVEL = 100

    // ----- Validación del formulario -----

    fun validarNombre(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isEmpty() -> "Ingresa el nombre de la rúbrica"
            limpio.length < 3 -> "Debe tener al menos 3 caracteres"
            limpio.length > 80 -> "Máximo 80 caracteres"
            else -> null
        }
    }

    fun validarDescripcion(descripcion: String): String? =
        if (descripcion.trim().length > 200) "Máximo 200 caracteres" else null

    fun validarNombreCriterio(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isEmpty() -> "Ingresa el nombre del criterio"
            limpio.length > 60 -> "Máximo 60 caracteres"
            else -> null
        }
    }

    fun convertirPuntaje(texto: String): Int? = texto.trim().toIntOrNull()

    fun validarPuntaje(texto: String): String? {
        if (texto.isBlank()) return "Ingresa el puntaje"
        val puntaje = convertirPuntaje(texto) ?: return "Debe ser un número entero"
        return if (puntaje < 0 || puntaje > PUNTAJE_MAXIMO_NIVEL) "Debe estar entre 0 y 100" else null
    }

    /** Un solo mensaje por criterio: el primer problema que tengan sus niveles. */
    fun validarNiveles(niveles: List<BorradorNivel>): String? {
        if (niveles.size < MIN_NIVELES) return "Agrega al menos 2 niveles"
        if (niveles.size > MAX_NIVELES) return "Máximo 5 niveles"
        niveles.forEach { nivel ->
            val nombre = nivel.nombre.trim()
            if (nombre.isEmpty()) return "Cada nivel necesita un nombre"
            if (nombre.length > 40) return "El nombre de un nivel admite hasta 40 caracteres"
            validarPuntaje(nivel.puntaje)?.let { return "Puntaje de \"$nombre\": $it" }
        }
        val nombres = niveles.map { it.nombre.trim().lowercase() }
        if (nombres.toSet().size != nombres.size) return "Hay niveles con el mismo nombre"
        return null
    }

    fun validarFormulario(nombre: String, descripcion: String, criterios: List<BorradorCriterio>): ErroresRubrica {
        val porCriterio = criterios.map {
            ErroresCriterio(nombre = validarNombreCriterio(it.nombre), niveles = validarNiveles(it.niveles))
        }
        val sinErroresEnCriterios = porCriterio.none { it.nombre != null || it.niveles != null }
        val nombresCriterios = criterios.map { it.nombre.trim().lowercase() }.filter { it.isNotEmpty() }

        val errorCriterios = when {
            criterios.isEmpty() -> "Agrega al menos un criterio"
            criterios.size > MAX_CRITERIOS -> "Máximo 8 criterios"
            nombresCriterios.toSet().size != nombresCriterios.size -> "Hay criterios con el mismo nombre"
            sinErroresEnCriterios && puntajeMaximoBorrador(criterios) <= 0 ->
                "La rúbrica debe tener un puntaje máximo mayor a 0"
            else -> null
        }
        return ErroresRubrica(
            nombre = validarNombre(nombre),
            descripcion = validarDescripcion(descripcion),
            criterios = errorCriterios,
            porCriterio = porCriterio
        )
    }

    // ----- Conversión entre borrador y datos del servidor -----

    fun aCriterios(borradores: List<BorradorCriterio>): List<CriterioDto> =
        borradores.map { c ->
            CriterioDto(c.nombre.trim(), c.niveles.map { NivelDto(it.nombre.trim(), convertirPuntaje(it.puntaje) ?: 0) })
        }

    fun aBorradores(criterios: List<CriterioDto>): List<BorradorCriterio> =
        criterios.map { c -> BorradorCriterio(c.nombre, c.niveles.map { BorradorNivel(it.nombre, it.puntaje.toString()) }) }

    // ----- Puntajes y nota -----

    /** Suma del mayor puntaje de cada criterio. */
    fun puntajeMaximo(criterios: List<CriterioDto>): Int =
        criterios.sumOf { c -> c.niveles.maxOfOrNull { it.puntaje } ?: 0 }

    fun puntajeMaximoBorrador(criterios: List<BorradorCriterio>): Int =
        criterios.sumOf { c -> c.niveles.maxOfOrNull { convertirPuntaje(it.puntaje) ?: 0 } ?: 0 }

    /** [seleccion] guarda, por posición de criterio, la posición del nivel elegido. */
    fun puntajeObtenido(rubrica: RubricaDto, seleccion: Map<Int, Int>): Int =
        rubrica.criterios.withIndex().sumOf { (i, criterio) ->
            seleccion[i]?.let { criterio.niveles.getOrNull(it)?.puntaje } ?: 0
        }

    fun evaluacionCompleta(rubrica: RubricaDto, seleccion: Map<Int, Int>): Boolean =
        rubrica.criterios.indices.all { seleccion[it] != null }

    /**
     * Nota chilena con 60 % de exigencia: con el 60 % del puntaje se obtiene un 4,0 y con el máximo un 7,0.
     * Se compara con enteros (p * 5 >= max * 3) para evitar errores de redondeo con decimales.
     */
    fun calcularNota(obtenido: Int, maximo: Int): Double {
        if (maximo <= 0) return CalificacionLogica.NOTA_MINIMA
        val p = obtenido.coerceIn(0, maximo)
        val nota = if (p * 5 >= maximo * 3) {
            4.0 + 3.0 * (p * 5 - maximo * 3) / (maximo * 2)
        } else {
            1.0 + 5.0 * p / maximo
        }
        return Math.round(nota * 10) / 10.0
    }

    /** Texto que queda guardado con la nota, p. ej. "Claridad: Logrado (3/3); Contenido: Parcial (2/3)". */
    fun detalle(rubrica: RubricaDto, seleccion: Map<Int, Int>): String =
        rubrica.criterios.withIndex().joinToString("; ") { (i, criterio) ->
            val nivel = seleccion[i]?.let { criterio.niveles.getOrNull(it) }
            val maximo = criterio.niveles.maxOfOrNull { it.puntaje } ?: 0
            "${criterio.nombre}: ${nivel?.nombre ?: "-"} (${nivel?.puntaje ?: 0}/$maximo)"
        }.take(1000)
}
