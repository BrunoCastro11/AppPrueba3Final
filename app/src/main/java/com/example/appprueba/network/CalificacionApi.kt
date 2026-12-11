package com.example.appprueba.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ----- Datos que viajan hacia / desde calificaciones-service -----

data class AlumnoDto(
    val id: Long,
    val nombre: String,
    val propietario: String
)

data class CalificacionDto(
    val id: Long = 0,
    val alumnoId: Long,
    val evaluacion: String,
    val nota: Double,
    val comentario: String,
    val fecha: String,
    // Solo si la nota se calculó con una rúbrica (copia del resultado, no cambia si luego se edita la rúbrica).
    val rubricaNombre: String? = null,
    val puntajeObtenido: Int? = null,
    val puntajeMaximo: Int? = null,
    val detalle: String? = null
)

/** El propietario (correo del docente) solo se usa al crear; al actualizar el servidor lo ignora. */
data class AlumnoRequest(
    val nombre: String,
    val propietario: String
)

/** El alumnoId solo se usa al crear; al actualizar el servidor lo ignora. */
data class CalificacionRequest(
    val alumnoId: Long,
    val evaluacion: String,
    val nota: Double,
    val comentario: String,
    val rubricaNombre: String? = null,
    val puntajeObtenido: Int? = null,
    val puntajeMaximo: Int? = null,
    val detalle: String? = null
)

/** Endpoints de calificaciones-service (puerto 8082). */
interface CalificacionApi {

    @GET("api/alumnos")
    suspend fun listarAlumnos(@Query("propietario") propietario: String): Response<List<AlumnoDto>>

    @POST("api/alumnos")
    suspend fun crearAlumno(@Body request: AlumnoRequest): Response<AlumnoDto>

    @PUT("api/alumnos/{id}")
    suspend fun actualizarAlumno(@Path("id") id: Long, @Body request: AlumnoRequest): Response<AlumnoDto>

    @DELETE("api/alumnos/{id}")
    suspend fun eliminarAlumno(@Path("id") id: Long): Response<Unit>

    @GET("api/calificaciones")
    suspend fun listarNotas(@Query("propietario") propietario: String): Response<List<CalificacionDto>>

    @POST("api/calificaciones")
    suspend fun crearNota(@Body request: CalificacionRequest): Response<CalificacionDto>

    @PUT("api/calificaciones/{id}")
    suspend fun actualizarNota(@Path("id") id: Long, @Body request: CalificacionRequest): Response<CalificacionDto>

    @DELETE("api/calificaciones/{id}")
    suspend fun eliminarNota(@Path("id") id: Long): Response<Unit>
}
