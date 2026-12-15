package com.example.appprueba.data

import com.example.appprueba.logic.BorradorCriterio
import com.example.appprueba.logic.ErroresRubrica
import com.example.appprueba.logic.ResultadoRubrica
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.RetrofitClient
import com.example.appprueba.network.RubricaApi
import com.example.appprueba.network.RubricaDto
import com.example.appprueba.network.RubricaRequest
import retrofit2.Response

/** Rúbricas del docente, o el mensaje de error si no se pudieron cargar. */
data class ResultadoRubricas(
    val rubricas: List<RubricaDto> = emptyList(),
    val errorGeneral: String? = null
)

/**
 * Une las validaciones locales (RubricaLogica) con las llamadas a calificaciones-service.
 * Recibe la API por constructor para poder probarla con una API falsa.
 *
 * Con un [offline], las rúbricas también se ven y se crean sin conexión: quedan en la copia local
 * y en la cola de cambios, y se envían cuando vuelve la conexión.
 */
class RubricaRepository(
    private val api: RubricaApi = RetrofitClient.rubricaApi,
    private val offline: ServicioOffline? = ServicioLocal.actual
) {

    suspend fun cargar(propietario: String): ResultadoRubricas {
        offline?.usarCuenta(propietario)

        // Si quedaron cambios hechos sin conexión, primero se intentan enviar.
        if (offline != null && offline.hayPendientes()) {
            if (!offline.sinConexion) offline.sincronizar()
            if (offline.hayPendientes()) return copiaLocal(propietario)
        }

        val r = ejecutarLlamada { api.listar(propietario) }.also { offline?.registrar(it) }
        return when {
            r is ResultadoLlamada.Exito -> {
                val lista = r.dato.orEmpty()
                offline?.guardarRubricas(propietario, lista)
                ResultadoRubricas(rubricas = lista)
            }
            offline != null && r.requiereReintento() -> copiaLocal(propietario)
            else -> ResultadoRubricas(errorGeneral = mensajeDe(r))
        }
    }

    private suspend fun copiaLocal(propietario: String): ResultadoRubricas {
        val copia = offline?.rubricas(propietario) ?: return ResultadoRubricas(errorGeneral = MENSAJE_SIN_CONEXION)
        return ResultadoRubricas(rubricas = copia)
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

        // Con copia local se avisa de inmediato si el nombre ya existe (el servidor lo vuelve a comprobar).
        val copia = offline?.rubricas(propietario)
        if (copia != null && copia.any { it.id != id && it.nombre.equals(nombre.trim(), ignoreCase = true) }) {
            return ResultadoRubrica(errores = ErroresRubrica(nombre = "Ya tienes una rúbrica con ese nombre"))
        }

        val peticion = RubricaRequest(nombre.trim(), descripcion.trim(), propietario, RubricaLogica.aCriterios(criterios))
        val op = if (id == null) {
            OperacionPendiente(TipoOperacion.RUBRICA_CREAR, id = offline?.nuevoIdTemporal() ?: 0L, rubrica = peticion)
        } else {
            OperacionPendiente(TipoOperacion.RUBRICA_EDITAR, id = id, rubrica = peticion)
        }
        val r = enviar(op) { o ->
            if (o.tipo == TipoOperacion.RUBRICA_CREAR) api.crear(o.rubrica!!) else api.actualizar(o.id, o.rubrica!!)
        }
        return when (r) {
            null -> ResultadoRubrica(exito = true) // quedó en la cola: se enviará cuando haya conexión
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
        val op = OperacionPendiente(TipoOperacion.RUBRICA_ELIMINAR, id = id)
        val r = enviar(op) { o -> api.eliminar(o.id) }
        return if (r == null || r is ResultadoLlamada.Exito) null else mensajeDe(r)
    }

    /** Envía el cambio; si no hay conexión (o ya hay cambios esperando) lo deja en la cola y devuelve null. */
    private suspend fun <T> enviar(
        op: OperacionPendiente,
        bloque: suspend (OperacionPendiente) -> Response<T>
    ): ResultadoLlamada<T>? {
        val llamada: suspend (OperacionPendiente) -> ResultadoLlamada<T> = { o -> ejecutarLlamada { bloque(o) } }
        return if (offline == null) llamada(op) else offline.intentar(op, llamada)
    }
}
