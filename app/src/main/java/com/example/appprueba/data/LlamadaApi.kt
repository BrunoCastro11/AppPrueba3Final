package com.example.appprueba.data

import com.example.appprueba.network.CuerpoError
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/** Resultado de una llamada HTTP, ya clasificado: éxito, error del servidor o sin red. */
internal sealed interface ResultadoLlamada<out T> {
    data class Exito<T>(val dato: T?) : ResultadoLlamada<T>
    data class Fallo(val errores: Map<String, String>, val codigo: Int) : ResultadoLlamada<Nothing>
    data object SinConexion : ResultadoLlamada<Nothing>
}

private val gson = Gson()

/** Ejecuta la llamada Retrofit y traduce respuesta, error {"errores": {...}} o caída de red. */
internal suspend fun <T> ejecutarLlamada(bloque: suspend () -> Response<T>): ResultadoLlamada<T> =
    try {
        val r = bloque()
        if (r.isSuccessful) ResultadoLlamada.Exito(r.body())
        else ResultadoLlamada.Fallo(leerErrores(r), r.code())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoLlamada.SinConexion
    } catch (e: Exception) {
        ResultadoLlamada.Fallo(mapOf("general" to "Ocurrió un error inesperado"), 0)
    }

private fun <T> leerErrores(r: Response<T>): Map<String, String> =
    try {
        val texto = r.errorBody()?.string()
        if (texto.isNullOrBlank()) emptyMap()
        else gson.fromJson(texto, CuerpoError::class.java)?.errores ?: emptyMap()
    } catch (e: Exception) {
        emptyMap()
    }

/** Mensaje legible para mostrar cuando la llamada no fue exitosa. */
internal fun mensajeDe(r: ResultadoLlamada<*>): String = when (r) {
    is ResultadoLlamada.SinConexion -> MENSAJE_SIN_CONEXION
    is ResultadoLlamada.Fallo -> r.errores.values.firstOrNull() ?: "Error del servidor (${r.codigo})"
    is ResultadoLlamada.Exito -> "Respuesta inesperada del servidor"
}
