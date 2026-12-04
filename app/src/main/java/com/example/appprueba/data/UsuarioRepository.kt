package com.example.appprueba.data

import com.example.appprueba.logic.LoginLogica
import com.example.appprueba.logic.ResultadoLogin
import com.example.appprueba.logic.ResultadoRegistro
import com.example.appprueba.network.ActualizarRequest
import com.example.appprueba.network.CuerpoError
import com.example.appprueba.network.LoginRequest
import com.example.appprueba.network.RegistroRequest
import com.example.appprueba.network.RetrofitClient
import com.example.appprueba.network.UsuarioApi
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

const val MENSAJE_SIN_CONEXION = "No se pudo conectar con el servidor. Revisa la red y la IP configurada"

/**
 * Une las validaciones locales (LoginLogica) con las llamadas a usuarios-service.
 * Recibe la API por constructor para poder probarla con una API falsa.
 */
class UsuarioRepository(private val api: UsuarioApi = RetrofitClient.usuarioApi) {

    private val gson = Gson()

    private sealed interface Llamada<out T> {
        data class Exito<T>(val dato: T?) : Llamada<T>
        data class Fallo(val errores: Map<String, String>, val codigo: Int) : Llamada<Nothing>
        data object SinConexion : Llamada<Nothing>
    }

    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin {
        val errorCorreo = LoginLogica.validarCorreo(correo)
        val errorContrasena = LoginLogica.validarContrasena(contrasena)
        if (errorCorreo != null || errorContrasena != null) {
            return ResultadoLogin(errorCorreo = errorCorreo, errorContrasena = errorContrasena)
        }

        return when (val r = llamar { api.login(LoginRequest(correo.trim().lowercase(), contrasena)) }) {
            is Llamada.Exito -> r.dato?.let { ResultadoLogin(usuario = it) }
                ?: ResultadoLogin(errorGeneral = "Respuesta vacía del servidor")
            is Llamada.Fallo -> ResultadoLogin(
                errorCorreo = r.errores["correo"],
                errorContrasena = r.errores["contrasena"],
                errorGeneral = errorGeneral(r, "correo", "contrasena")
            )
            Llamada.SinConexion -> ResultadoLogin(errorGeneral = MENSAJE_SIN_CONEXION)
        }
    }

    suspend fun registrar(
        nombre: String,
        correo: String,
        contrasena: String,
        confirmacion: String,
        rol: String
    ): ResultadoRegistro {
        val errorNombre = LoginLogica.validarNombre(nombre)
        val errorCorreo = LoginLogica.validarCorreo(correo)
        val errorContrasena = LoginLogica.validarContrasena(contrasena)
        val errorConfirmacion = LoginLogica.validarConfirmacion(contrasena, confirmacion)
        if (errorNombre != null || errorCorreo != null || errorContrasena != null || errorConfirmacion != null) {
            return ResultadoRegistro(
                errorNombre = errorNombre,
                errorCorreo = errorCorreo,
                errorContrasena = errorContrasena,
                errorConfirmacion = errorConfirmacion
            )
        }

        val peticion = RegistroRequest(nombre.trim(), correo.trim().lowercase(), contrasena, rol)
        return when (val r = llamar { api.registrar(peticion) }) {
            is Llamada.Exito -> ResultadoRegistro(exito = true)
            is Llamada.Fallo -> ResultadoRegistro(
                errorNombre = r.errores["nombre"],
                errorCorreo = r.errores["correo"],
                errorContrasena = r.errores["contrasena"],
                errorGeneral = errorGeneral(r, "nombre", "correo", "contrasena")
            )
            Llamada.SinConexion -> ResultadoRegistro(errorGeneral = MENSAJE_SIN_CONEXION)
        }
    }

    suspend fun editarDatos(
        id: Long,
        nombre: String,
        contrasenaNueva: String,
        confirmacion: String
    ): ResultadoRegistro {
        val errorNombre = LoginLogica.validarNombre(nombre)

        var errorContrasena: String? = null
        var errorConfirmacion: String? = null
        if (contrasenaNueva.isNotEmpty() || confirmacion.isNotEmpty()) {
            errorContrasena = LoginLogica.validarContrasena(contrasenaNueva)
            errorConfirmacion = LoginLogica.validarConfirmacion(contrasenaNueva, confirmacion)
        }
        if (errorNombre != null || errorContrasena != null || errorConfirmacion != null) {
            return ResultadoRegistro(
                errorNombre = errorNombre,
                errorContrasena = errorContrasena,
                errorConfirmacion = errorConfirmacion
            )
        }

        val peticion = ActualizarRequest(nombre.trim(), contrasenaNueva.ifEmpty { null })
        return when (val r = llamar { api.actualizar(id, peticion) }) {
            is Llamada.Exito -> ResultadoRegistro(exito = true)
            is Llamada.Fallo -> ResultadoRegistro(
                errorNombre = r.errores["nombre"],
                errorContrasena = r.errores["contrasena"],
                errorGeneral = errorGeneral(r, "nombre", "contrasena")
            )
            Llamada.SinConexion -> ResultadoRegistro(errorGeneral = MENSAJE_SIN_CONEXION)
        }
    }

    // ----- utilidades -----

    private suspend fun <T> llamar(bloque: suspend () -> Response<T>): Llamada<T> =
        try {
            val r = bloque()
            if (r.isSuccessful) Llamada.Exito(r.body()) else Llamada.Fallo(leerErrores(r), r.code())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Llamada.SinConexion
        } catch (e: Exception) {
            Llamada.Fallo(mapOf("general" to "Ocurrió un error inesperado"), 0)
        }

    private fun <T> leerErrores(r: Response<T>): Map<String, String> =
        try {
            val texto = r.errorBody()?.string()
            if (texto.isNullOrBlank()) emptyMap()
            else gson.fromJson(texto, CuerpoError::class.java)?.errores ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }

    /** Mensaje general solo si el error no corresponde a ninguno de los campos del formulario. */
    private fun errorGeneral(r: Llamada.Fallo, vararg campos: String): String? =
        if (campos.any { it in r.errores }) null
        else r.errores.values.firstOrNull() ?: "Error del servidor (${r.codigo})"
}
