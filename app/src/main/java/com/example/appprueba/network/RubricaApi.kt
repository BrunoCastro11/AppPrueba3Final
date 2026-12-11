package com.example.appprueba.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ----- Rúbricas: criterios y niveles que viajan hacia / desde calificaciones-service -----

data class NivelDto(
    val nombre: String,
    val puntaje: Int
)

data class CriterioDto(
    val nombre: String,
    val niveles: List<NivelDto>
)

data class RubricaDto(
    val id: Long,
    val nombre: String,
    val descripcion: String?,
    val propietario: String,
    val criterios: List<CriterioDto>,
    val puntajeMaximo: Int
)

/** El propietario solo se usa al crear; al actualizar el servidor lo ignora. */
data class RubricaRequest(
    val nombre: String,
    val descripcion: String,
    val propietario: String,
    val criterios: List<CriterioDto>
)

/** Endpoints de rúbricas en calificaciones-service (puerto 8082). */
interface RubricaApi {

    @GET("api/rubricas")
    suspend fun listar(@Query("propietario") propietario: String): Response<List<RubricaDto>>

    @POST("api/rubricas")
    suspend fun crear(@Body request: RubricaRequest): Response<RubricaDto>

    @PUT("api/rubricas/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body request: RubricaRequest): Response<RubricaDto>

    @DELETE("api/rubricas/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
