package com.example.appprueba.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// ----- Datos que viajan hacia / desde usuarios-service -----

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String
)

data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String,
    val rol: String
)

data class LoginRequest(
    val correo: String,
    val contrasena: String
)

/** La contraseña es opcional: si es null no se envía y el servidor no la cambia. */
data class ActualizarRequest(
    val nombre: String,
    val contrasena: String?
)

/** Forma del error que devuelve el servidor: {"errores": {"campo": "mensaje"}} */
data class CuerpoError(val errores: Map<String, String>? = null)

/** Endpoints de usuarios-service (puerto 8081). */
interface UsuarioApi {

    @POST("api/usuarios")
    suspend fun registrar(@Body request: RegistroRequest): Response<UsuarioDto>

    @POST("api/usuarios/login")
    suspend fun login(@Body request: LoginRequest): Response<UsuarioDto>

    @GET("api/usuarios")
    suspend fun listar(): Response<List<UsuarioDto>>

    @GET("api/usuarios/{id}")
    suspend fun obtener(@Path("id") id: Long): Response<UsuarioDto>

    @PUT("api/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body request: ActualizarRequest): Response<UsuarioDto>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
