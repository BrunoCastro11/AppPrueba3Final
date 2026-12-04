package com.example.appprueba

import com.example.appprueba.network.FeriadoApi
import com.example.appprueba.network.FeriadoDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/** API externa de feriados falsa (solo existe en test/): sin internet y con datos fijos por año. */
class FakeFeriadoApi : FeriadoApi {

    val porAnio = mutableMapOf<Int, List<FeriadoDto>>()

    /** Si no es null, toda llamada responde con este código y cuerpo. */
    var fallo: Pair<Int, String>? = null

    /** Si no es null, solo las consultas de ese año responden 500. */
    var anioConFallo: Int? = null

    var excepcion: Throwable? = null

    val aniosConsultados = mutableListOf<Int>()
    var ultimoPais: String? = null

    override suspend fun feriados(anio: Int, pais: String): Response<List<FeriadoDto>> {
        aniosConsultados.add(anio)
        ultimoPais = pais
        excepcion?.let { throw it }
        if (fallo != null || anioConFallo == anio) {
            val (codigo, cuerpo) = fallo ?: (500 to "")
            return Response.error(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
        }
        return Response.success(porAnio[anio].orEmpty())
    }

    companion object {
        fun feriado(fecha: String, nombre: String, tipos: List<String>? = listOf("Public")) =
            FeriadoDto(date = fecha, localName = nombre, name = nombre, types = tipos)

        /** Datos de ejemplo parecidos a los reales de Chile. */
        fun conDatosDeChile(): FakeFeriadoApi = FakeFeriadoApi().apply {
            porAnio[2026] = listOf(
                feriado("2026-01-01", "Año Nuevo"),
                feriado("2026-09-18", "Independencia Nacional"),
                feriado("2026-12-08", "Inmaculada Concepción"),
                feriado("2026-12-25", "Navidad")
            )
            porAnio[2027] = listOf(
                feriado("2027-01-01", "Año Nuevo")
            )
        }
    }
}
