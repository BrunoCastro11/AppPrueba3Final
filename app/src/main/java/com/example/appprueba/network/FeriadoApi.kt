package com.example.appprueba.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Feriado tal como lo entrega la API externa Nager.Date (https://date.nager.at).
 * Gson ignora los demás campos de la respuesta (countryCode, fixed, global, counties...).
 */
data class FeriadoDto(
    /** Fecha ISO "yyyy-MM-dd". */
    val date: String,
    /** Nombre en el idioma del país (español para Chile). */
    val localName: String,
    /** Nombre en inglés. */
    val name: String,
    /** "Public", "Bank", "Optional", "Observance"... */
    val types: List<String>? = null
)

/** API externa de feriados. Es un servicio público de terceros: no usa nuestros microservicios. */
interface FeriadoApi {

    @GET("api/v3/PublicHolidays/{anio}/{pais}")
    suspend fun feriados(
        @Path("anio") anio: Int,
        @Path("pais") pais: String
    ): Response<List<FeriadoDto>>
}
