package com.example.appprueba.data

import com.example.appprueba.logic.CalificacionLogica
import com.example.appprueba.logic.ResultadoAlumno
import com.example.appprueba.logic.ResultadoNota
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.network.AlumnoRequest
import com.example.appprueba.network.CalificacionApi
import com.example.appprueba.network.CalificacionDto
import com.example.appprueba.network.CalificacionRequest
import com.example.appprueba.network.RetrofitClient
import com.example.appprueba.network.RubricaDto
import retrofit2.Response

/** Alumnos y notas del docente, o el mensaje de error si no se pudieron cargar. */
data class ResultadoCarga(
    val alumnos: List<AlumnoDto> = emptyList(),
    val notas: List<CalificacionDto> = emptyList(),
    val errorGeneral: String? = null
)

/**
 * Une las validaciones locales (CalificacionLogica) con las llamadas a calificaciones-service.
 * Recibe la API por constructor para poder probarla con una API falsa.
 *
 * Si hay un [offline], también funciona sin conexión: al cargar usa la copia local cuando no hay red,
 * y los cambios que no se pueden enviar quedan en una cola que se envía cuando vuelve la conexión.
 */
class CalificacionRepository(
    private val api: CalificacionApi = RetrofitClient.calificacionApi,
    private val offline: ServicioOffline? = ServicioLocal.actual
) {

    // ----- Carga -----

    suspend fun cargar(propietario: String): ResultadoCarga {
        offline?.usarCuenta(propietario)

        // Si quedaron cambios hechos sin conexión, primero se intentan enviar; si siguen pendientes,
        // la copia local es la que tiene los datos más recientes.
        if (offline != null && offline.hayPendientes()) {
            if (!offline.sinConexion) offline.sincronizar()
            if (offline.hayPendientes()) return copiaLocal(propietario)
        }

        val alumnos = llamar { api.listarAlumnos(propietario) }
        if (alumnos !is ResultadoLlamada.Exito) return falloDeCarga(propietario, alumnos)

        val notas = llamar { api.listarNotas(propietario) }
        if (notas !is ResultadoLlamada.Exito) return falloDeCarga(propietario, notas)

        val listaAlumnos = alumnos.dato.orEmpty()
        val listaNotas = notas.dato.orEmpty()
        offline?.guardarAlumnos(propietario, listaAlumnos)
        offline?.guardarNotas(propietario, listaNotas)
        return ResultadoCarga(alumnos = listaAlumnos, notas = listaNotas)
    }

    private suspend fun falloDeCarga(propietario: String, r: ResultadoLlamada<*>): ResultadoCarga =
        if (offline != null && r.requiereReintento()) copiaLocal(propietario)
        else ResultadoCarga(errorGeneral = mensajeDe(r))

    private suspend fun copiaLocal(propietario: String): ResultadoCarga {
        val alumnos = offline?.alumnos(propietario)
        val notas = offline?.notas(propietario)
        if (alumnos == null && notas == null) return ResultadoCarga(errorGeneral = MENSAJE_SIN_CONEXION)
        return ResultadoCarga(alumnos = alumnos.orEmpty(), notas = notas.orEmpty())
    }

    // ----- Alumnos -----

    suspend fun agregarAlumno(propietario: String, nombre: String): ResultadoAlumno {
        val errorNombre = CalificacionLogica.validarNombreAlumno(nombre)
        if (errorNombre != null) return ResultadoAlumno(errorNombre = errorNombre)
        val limpio = nombre.trim()
        nombreRepetido(propietario, limpio, ignorarId = null)?.let { return ResultadoAlumno(errorNombre = it) }

        val op = OperacionPendiente(TipoOperacion.ALUMNO_CREAR, id = idNuevo(), alumno = AlumnoRequest(limpio, propietario))
        return aResultadoAlumno(enviar(op) { o -> api.crearAlumno(o.alumno!!) })
    }

    /** Cambia el nombre de un alumno existente (PUT). El servidor rechaza nombres repetidos con 409. */
    suspend fun editarAlumno(id: Long, propietario: String, nombre: String): ResultadoAlumno {
        val errorNombre = CalificacionLogica.validarNombreAlumno(nombre)
        if (errorNombre != null) return ResultadoAlumno(errorNombre = errorNombre)
        val limpio = nombre.trim()
        nombreRepetido(propietario, limpio, ignorarId = id)?.let { return ResultadoAlumno(errorNombre = it) }

        val op = OperacionPendiente(TipoOperacion.ALUMNO_EDITAR, id = id, alumno = AlumnoRequest(limpio, propietario))
        return aResultadoAlumno(enviar(op) { o -> api.actualizarAlumno(o.id, o.alumno!!) })
    }

    /** Devuelve null si se eliminó, o el mensaje de error. El servidor borra también sus notas. */
    suspend fun eliminarAlumno(id: Long): String? {
        val op = OperacionPendiente(TipoOperacion.ALUMNO_ELIMINAR, id = id)
        return errorONull(enviar(op) { o -> api.eliminarAlumno(o.id) })
    }

    /** Con copia local se avisa de inmediato si el nombre ya existe (el servidor lo vuelve a comprobar). */
    private suspend fun nombreRepetido(propietario: String, nombre: String, ignorarId: Long?): String? {
        val copia = offline?.alumnos(propietario) ?: return null
        val repetido = copia.any { it.id != ignorarId && it.nombre.equals(nombre, ignoreCase = true) }
        return if (repetido) "Ya registraste un alumno con ese nombre" else null
    }

    private fun aResultadoAlumno(r: ResultadoLlamada<AlumnoDto>?): ResultadoAlumno = when (r) {
        null -> ResultadoAlumno(exito = true) // quedó en la cola: se enviará cuando haya conexión
        is ResultadoLlamada.Exito -> ResultadoAlumno(exito = true)
        is ResultadoLlamada.Fallo -> ResultadoAlumno(
            errorNombre = r.errores["nombre"],
            errorGeneral = if ("nombre" in r.errores) null else mensajeDe(r)
        )
        ResultadoLlamada.SinConexion -> ResultadoAlumno(errorGeneral = MENSAJE_SIN_CONEXION)
    }

    // ----- Notas -----

    /** Crea la nota si notaId es null; si no, actualiza la nota existente. */
    suspend fun guardarNota(
        alumnoId: Long,
        notaId: Long?,
        evaluacion: String,
        notaTexto: String,
        comentario: String
    ): ResultadoNota {
        val errorEvaluacion = CalificacionLogica.validarEvaluacion(evaluacion)
        val errorNota = CalificacionLogica.validarNota(notaTexto)
        val errorComentario = CalificacionLogica.validarComentario(comentario)
        val nota = CalificacionLogica.convertirNota(notaTexto)
        if (errorEvaluacion != null || errorNota != null || errorComentario != null || nota == null) {
            return ResultadoNota(
                errorEvaluacion = errorEvaluacion,
                errorNota = errorNota,
                errorComentario = errorComentario
            )
        }

        val peticion = CalificacionRequest(alumnoId, evaluacion.trim(), nota, comentario.trim())
        val op = if (notaId == null) {
            OperacionPendiente(TipoOperacion.NOTA_CREAR, id = idNuevo(), nota = peticion)
        } else {
            OperacionPendiente(TipoOperacion.NOTA_EDITAR, id = notaId, nota = peticion)
        }
        return aResultadoNota(enviar(op) { o ->
            if (o.tipo == TipoOperacion.NOTA_CREAR) api.crearNota(o.nota!!) else api.actualizarNota(o.id, o.nota!!)
        })
    }

    /**
     * Crea una nota calculada con una rúbrica: guarda la nota, el puntaje y el detalle por criterio.
     * [seleccion] indica, por posición de criterio, la posición del nivel elegido.
     */
    suspend fun guardarNotaConRubrica(
        alumnoId: Long,
        evaluacion: String,
        rubrica: RubricaDto,
        seleccion: Map<Int, Int>,
        comentario: String
    ): ResultadoNota {
        val errorEvaluacion = CalificacionLogica.validarEvaluacion(evaluacion)
        val errorComentario = CalificacionLogica.validarComentario(comentario)
        if (errorEvaluacion != null || errorComentario != null) {
            return ResultadoNota(errorEvaluacion = errorEvaluacion, errorComentario = errorComentario)
        }
        if (!RubricaLogica.evaluacionCompleta(rubrica, seleccion)) {
            return ResultadoNota(errorGeneral = "Elige un nivel para cada criterio")
        }

        val obtenido = RubricaLogica.puntajeObtenido(rubrica, seleccion)
        val maximo = RubricaLogica.puntajeMaximo(rubrica.criterios)
        val peticion = CalificacionRequest(
            alumnoId = alumnoId,
            evaluacion = evaluacion.trim(),
            nota = RubricaLogica.calcularNota(obtenido, maximo),
            comentario = comentario.trim(),
            rubricaNombre = rubrica.nombre,
            puntajeObtenido = obtenido,
            puntajeMaximo = maximo,
            detalle = RubricaLogica.detalle(rubrica, seleccion)
        )
        val op = OperacionPendiente(TipoOperacion.NOTA_CREAR, id = idNuevo(), nota = peticion)
        return aResultadoNota(enviar(op) { o -> api.crearNota(o.nota!!) })
    }

    suspend fun eliminarNota(id: Long): String? {
        val op = OperacionPendiente(TipoOperacion.NOTA_ELIMINAR, id = id)
        return errorONull(enviar(op) { o -> api.eliminarNota(o.id) })
    }

    private fun aResultadoNota(respuesta: ResultadoLlamada<CalificacionDto>?): ResultadoNota = when (respuesta) {
        null -> ResultadoNota(exito = true) // quedó en la cola: se enviará cuando haya conexión
        is ResultadoLlamada.Exito -> ResultadoNota(exito = true)
        is ResultadoLlamada.Fallo -> ResultadoNota(
            errorEvaluacion = respuesta.errores["evaluacion"],
            errorNota = respuesta.errores["nota"],
            errorComentario = respuesta.errores["comentario"],
            errorGeneral = if (respuesta.errores.keys.any { it in CAMPOS_NOTA }) null else mensajeDe(respuesta)
        )
        ResultadoLlamada.SinConexion -> ResultadoNota(errorGeneral = MENSAJE_SIN_CONEXION)
    }

    // ----- Utilidades -----

    /** Id temporal (negativo) para lo que se crea sin conexión; sin servicio offline no se usa. */
    private fun idNuevo(): Long = offline?.nuevoIdTemporal() ?: 0L

    /** Llama a la API y anota si hubo o no conexión. */
    private suspend fun <T> llamar(bloque: suspend () -> Response<T>): ResultadoLlamada<T> =
        ejecutarLlamada(bloque).also { offline?.registrar(it) }

    /**
     * Envía el cambio al servidor; si no hay conexión (o ya hay cambios esperando) lo deja en la cola.
     * Devuelve null cuando quedó en la cola.
     */
    private suspend fun <T> enviar(
        op: OperacionPendiente,
        bloque: suspend (OperacionPendiente) -> Response<T>
    ): ResultadoLlamada<T>? {
        val llamada: suspend (OperacionPendiente) -> ResultadoLlamada<T> = { o -> ejecutarLlamada { bloque(o) } }
        return if (offline == null) llamada(op) else offline.intentar(op, llamada)
    }

    private fun errorONull(r: ResultadoLlamada<*>?): String? =
        if (r == null || r is ResultadoLlamada.Exito) null else mensajeDe(r)

    private companion object {
        val CAMPOS_NOTA = setOf("evaluacion", "nota", "comentario")
    }
}
