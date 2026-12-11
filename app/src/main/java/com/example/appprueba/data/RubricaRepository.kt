package com.example.appprueba.data

import com.example.appprueba.logic.BorradorCriterio
import com.example.appprueba.logic.ErroresRubrica
import com.example.appprueba.logic.ResultadoRubrica
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.RetrofitClient
import com.example.appprueba.network.RubricaApi
import com.example.appprueba.network.RubricaDto
import com.example.appprueba.network.RubricaRequest

/** Rúbricas del docente, o el mensaje de error si no se pudieron cargar. */
data class ResultadoRubricas(
    val rubricas: List<RubricaDto> = emptyList(),
    val errorGeneral: String? = null
)

/**
 * Une las validaciones locales (RubricaLogica) con las llamadas a calificaciones-service.
 * Recibe la API por constructor para poder probarla con una API falsa.
 */
class RubricaRepository(private val api: RubricaApi = RetrofitClient.rubricaApi) {

    suspend fun cargar(propietario: String): ResultadoRubricas =
        when (val r = ejecutarLlamada { api.listar(propietario) }) {
            is ResultadoLlamada.Exito -> ResultadoRubricas(rubricas = r.dato.orEmpty())
            else -> ResultadoRubricas(errorGeneral = mensajeDe(r))
        }

    /** Crea la rúbrica si id es null; si no, reemplaza la existente (PUT). */
    suspend fun guardar(
        id: Long?,
        propietario: String,
        nombre: String,
        descripcion: String,
        criterios: List<BorradorCriterio>
    ): ResultadoRubrica {
        val errores = RubricaLogica.validarFormulario(nombre, descripcion, criterios)
        if (errores.hayErrores) return ResultadoRubrica(errores = errores)

        val peticion = RubricaRequest(nombre.trim(), descripcion.trim(), propietario, RubricaLogica.aCriterios(criterios))
        return when (val r = ejecutarLlamada { if (id == null) api.crear(peticion) else api.actualizar(id, peticion) }) {
            is ResultadoLlamada.Exito -> ResultadoRubrica(exito = true)
            is ResultadoLlamada.Fallo -> ResultadoRubrica(
                errores = ErroresRubrica(nombre = r.errores["nombre"]),
                errorGeneral = if ("nombre" in r.errores) null else mensajeDe(r)
            )
            ResultadoLlamada.SinConexion -> ResultadoRubrica(errorGeneral = MENSAJE_SIN_CONEXION)
        }
    }

    /** Devuelve null si se eliminó, o el mensaje de error. Las notas ya guardadas conservan su detalle. */
    suspend fun eliminar(id: Long): String? {
        val r = ejecutarLlamada { api.eliminar(id) }
        return if (r is ResultadoLlamada.Exito) null else mensajeDe(r)
    }
}
