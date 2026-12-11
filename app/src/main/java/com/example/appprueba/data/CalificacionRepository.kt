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

/** Alumnos y notas del docente, o el mensaje de error si no se pudieron cargar. */
data class ResultadoCarga(
    val alumnos: List<AlumnoDto> = emptyList(),
    val notas: List<CalificacionDto> = emptyList(),
    val errorGeneral: String? = null
)

/**
 * Une las validaciones locales (CalificacionLogica) con las llamadas a calificaciones-service.
 * Recibe la API por constructor para poder probarla con una API falsa.
 */
class CalificacionRepository(private val api: CalificacionApi = RetrofitClient.calificacionApi) {

    suspend fun cargar(propietario: String): ResultadoCarga {
        val alumnos = ejecutarLlamada { api.listarAlumnos(propietario) }
        if (alumnos !is ResultadoLlamada.Exito) return ResultadoCarga(errorGeneral = mensajeDe(alumnos))

        val notas = ejecutarLlamada { api.listarNotas(propietario) }
        if (notas !is ResultadoLlamada.Exito) return ResultadoCarga(errorGeneral = mensajeDe(notas))

        return ResultadoCarga(alumnos = alumnos.dato.orEmpty(), notas = notas.dato.orEmpty())
    }

    suspend fun agregarAlumno(propietario: String, nombre: String): ResultadoAlumno {
        val errorNombre = CalificacionLogica.validarNombreAlumno(nombre)
        if (errorNombre != null) return ResultadoAlumno(errorNombre = errorNombre)

        val peticion = AlumnoRequest(nombre.trim(), propietario)
        return aResultadoAlumno(ejecutarLlamada { api.crearAlumno(peticion) })
    }

    /** Cambia el nombre de un alumno existente (PUT). El servidor rechaza nombres repetidos con 409. */
    suspend fun editarAlumno(id: Long, propietario: String, nombre: String): ResultadoAlumno {
        val errorNombre = CalificacionLogica.validarNombreAlumno(nombre)
        if (errorNombre != null) return ResultadoAlumno(errorNombre = errorNombre)

        val peticion = AlumnoRequest(nombre.trim(), propietario)
        return aResultadoAlumno(ejecutarLlamada { api.actualizarAlumno(id, peticion) })
    }

    private fun aResultadoAlumno(r: ResultadoLlamada<AlumnoDto>): ResultadoAlumno = when (r) {
        is ResultadoLlamada.Exito -> ResultadoAlumno(exito = true)
        is ResultadoLlamada.Fallo -> ResultadoAlumno(
            errorNombre = r.errores["nombre"],
            errorGeneral = if ("nombre" in r.errores) null else mensajeDe(r)
        )
        ResultadoLlamada.SinConexion -> ResultadoAlumno(errorGeneral = MENSAJE_SIN_CONEXION)
    }

    /** Devuelve null si se eliminó, o el mensaje de error. El servidor borra también sus notas. */
    suspend fun eliminarAlumno(id: Long): String? = errorONull(ejecutarLlamada { api.eliminarAlumno(id) })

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
        val respuesta = ejecutarLlamada {
            if (notaId == null) api.crearNota(peticion) else api.actualizarNota(notaId, peticion)
        }
        return aResultadoNota(respuesta)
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
        return aResultadoNota(ejecutarLlamada { api.crearNota(peticion) })
    }

    private fun aResultadoNota(respuesta: ResultadoLlamada<CalificacionDto>): ResultadoNota = when (respuesta) {
        is ResultadoLlamada.Exito -> ResultadoNota(exito = true)
        is ResultadoLlamada.Fallo -> ResultadoNota(
            errorEvaluacion = respuesta.errores["evaluacion"],
            errorNota = respuesta.errores["nota"],
            errorComentario = respuesta.errores["comentario"],
            errorGeneral = if (respuesta.errores.keys.any { it in CAMPOS_NOTA }) null else mensajeDe(respuesta)
        )
        ResultadoLlamada.SinConexion -> ResultadoNota(errorGeneral = MENSAJE_SIN_CONEXION)
    }

    suspend fun eliminarNota(id: Long): String? = errorONull(ejecutarLlamada { api.eliminarNota(id) })

    private fun errorONull(r: ResultadoLlamada<*>): String? =
        if (r is ResultadoLlamada.Exito) null else mensajeDe(r)

    private companion object {
        val CAMPOS_NOTA = setOf("evaluacion", "nota", "comentario")
    }
}
