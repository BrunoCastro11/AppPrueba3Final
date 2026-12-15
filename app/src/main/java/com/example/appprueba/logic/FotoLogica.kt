package com.example.appprueba.logic

/** Reglas de la foto del alumno que no dependen de Android: se pueden probar sin emulador. */
object FotoLogica {

    /** Lado en píxeles de la foto guardada: cuadrada y liviana. */
    const val LADO_FINAL = 480
    const val CALIDAD_JPEG = 85

    const val MENSAJE_ERROR = "No se pudo guardar la foto. Intenta con otra imagen."
    const val MENSAJE_SIN_CAMARA = "No hay una app de cámara disponible en este teléfono."
    const val MENSAJE_SIN_PERMISO =
        "Sin permiso de cámara. Puedes elegir una foto de la galería o activar el permiso en Ajustes."

    // Valores de orientación que guarda la cámara en los datos EXIF de la foto.
    private const val EXIF_GIRADA_180 = 3
    private const val EXIF_GIRADA_90 = 6
    private const val EXIF_GIRADA_270 = 8

    /**
     * Cuánto reducir la imagen al leerla (potencia de 2) sin que el lado menor baje de [ladoMinimo].
     * Así no se carga en memoria una foto de 12 megapíxeles para mostrar un círculo pequeño.
     */
    fun factorMuestreo(ancho: Int, alto: Int, ladoMinimo: Int): Int {
        if (ancho <= 0 || alto <= 0 || ladoMinimo <= 0) return 1
        val menor = minOf(ancho, alto)
        var factor = 1
        while (menor / (factor * 2) >= ladoMinimo) factor *= 2
        return factor
    }

    /** Cuadrado centrado dentro de la imagen: devuelve (x, y, lado). */
    fun recorteCuadrado(ancho: Int, alto: Int): Triple<Int, Int, Int> {
        val lado = minOf(ancho, alto)
        return Triple((ancho - lado) / 2, (alto - lado) / 2, lado)
    }

    /** Grados que hay que girar la imagen para que se vea derecha, según su orientación EXIF. */
    fun gradosDesdeOrientacion(orientacion: Int): Int = when (orientacion) {
        EXIF_GIRADA_180 -> 180
        EXIF_GIRADA_90 -> 90
        EXIF_GIRADA_270 -> 270
        else -> 0
    }

    fun nombreArchivo(marcaTiempo: Long): String = "alumno_$marcaTiempo.jpg"

    /** Letra que se muestra mientras el alumno no tiene foto. */
    fun inicial(nombre: String): String = nombre.trim().take(1).uppercase().ifEmpty { "?" }
}
