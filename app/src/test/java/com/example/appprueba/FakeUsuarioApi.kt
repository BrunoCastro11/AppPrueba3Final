package com.example.appprueba

import com.example.appprueba.network.ActualizarRequest
import com.example.appprueba.network.LoginRequest
import com.example.appprueba.network.RegistroRequest
import com.example.appprueba.network.UsuarioApi
import com.example.appprueba.network.UsuarioDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/** API falsa: solo existe en test/. Permite simular respuestas, errores y caídas de red. */
class FakeUsuarioApi : UsuarioApi {

    val usuarioDemo = UsuarioDto(1, "Docente Demo", "docente.demo@gmail.com", "DOCENTE")

    var respuesta: Response<UsuarioDto> = Response.success(usuarioDemo)
    var excepcion: Throwable? = null

    var llamadas = 0
    var ultimoLogin: LoginRequest? = null
    var ultimoRegistro: RegistroRequest? = null
    var ultimaActualizacionId: Long? = null
    var ultimaActualizacion: ActualizarRequest? = null

    private fun <T> resolver(valor: Response<T>): Response<T> {
        llamadas++
        excepcion?.let { throw it }
        return valor
    }

    override suspend fun registrar(request: RegistroRequest): Response<UsuarioDto> {
        ultimoRegistro = request
        return resolver(respuesta)
    }

    override suspend fun login(request: LoginRequest): Response<UsuarioDto> {
        ultimoLogin = request
        return resolver(respuesta)
    }

    override suspend fun actualizar(id: Long, request: ActualizarRequest): Response<UsuarioDto> {
        ultimaActualizacionId = id
        ultimaActualizacion = request
        return resolver(respuesta)
    }

    override suspend fun listar(): Response<List<UsuarioDto>> = resolver(Response.success(listOf(usuarioDemo)))

    override suspend fun obtener(id: Long): Response<UsuarioDto> = resolver(respuesta)

    override suspend fun eliminar(id: Long): Response<Unit> = resolver(Response.success(Unit))

    companion object {
        /** Respuesta de error con el mismo formato del servidor: {"errores": {...}}. */
        fun error(codigo: Int, json: String = ""): Response<UsuarioDto> =
            Response.error(codigo, json.toResponseBody("application/json".toMediaType()))
    }
}
