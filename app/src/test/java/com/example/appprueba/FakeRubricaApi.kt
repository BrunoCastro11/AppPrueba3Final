package com.example.appprueba

import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.CriterioDto
import com.example.appprueba.network.NivelDto
import com.example.appprueba.network.RubricaApi
import com.example.appprueba.network.RubricaDto
import com.example.appprueba.network.RubricaRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/** Servicio de rúbricas falso: guarda todo en memoria (solo existe en test/). */
class FakeRubricaApi : RubricaApi {

    val rubricas = mutableListOf<RubricaDto>()

    /** Si no es null, toda llamada responde con este código y este cuerpo JSON. */
    var fallo: Pair<Int, String>? = null
    var excepcion: Throwable? = null

    var llamadas = 0
    var ultimaRubrica: RubricaRequest? = null

    private var siguienteId = 1L

    private val json = "application/json".toMediaType()

    private fun <T> responder(valor: T, efecto: () -> Unit = {}): Response<T> {
        llamadas++
        excepcion?.let { throw it }
        fallo?.let { (codigo, cuerpo) -> return Response.error(codigo, cuerpo.toResponseBody(json)) }
        efecto()
        return Response.success(valor)
    }

    private fun aDto(id: Long, r: RubricaRequest) =
        RubricaDto(id, r.nombre, r.descripcion, r.propietario, r.criterios, RubricaLogica.puntajeMaximo(r.criterios))

    override suspend fun listar(propietario: String): Response<List<RubricaDto>> =
        responder(rubricas.filter { it.propietario == propietario }.sortedBy { it.nombre })

    override suspend fun crear(request: RubricaRequest): Response<RubricaDto> {
        ultimaRubrica = request
        val nueva = aDto(siguienteId++, request)
        return responder(nueva) { rubricas.add(nueva) }
    }

    override suspend fun actualizar(id: Long, request: RubricaRequest): Response<RubricaDto> {
        ultimaRubrica = request
        val i = rubricas.indexOfFirst { it.id == id }
        if (i < 0) {
            llamadas++
            return Response.error(404, """{"errores":{"id":"Rúbrica no encontrada"}}""".toResponseBody(json))
        }
        val actualizada = aDto(id, request)
        return responder(actualizada) { rubricas[i] = actualizada }
    }

    override suspend fun eliminar(id: Long): Response<Unit> =
        responder(Unit) { rubricas.removeAll { it.id == id } }

    /** Deja una rúbrica ya guardada, como si viniera del servidor. */
    fun sembrar(propietario: String = CORREO, nombre: String = "Exposición oral"): RubricaDto {
        val rubrica = RubricaDto(siguienteId++, nombre, "Evaluación oral", propietario, CRITERIOS_EJEMPLO, 6)
        rubricas.add(rubrica)
        return rubrica
    }

    companion object {
        const val CORREO = "docente.demo@gmail.com"

        /** Dos criterios de 3 puntos cada uno (máximo 6). */
        val CRITERIOS_EJEMPLO = listOf(
            CriterioDto("Claridad", listOf(NivelDto("Logrado", 3), NivelDto("Parcial", 2), NivelDto("No logrado", 0))),
            CriterioDto("Contenido", listOf(NivelDto("Logrado", 3), NivelDto("No logrado", 0)))
        )
    }
}
