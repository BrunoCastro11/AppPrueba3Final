package com.example.appprueba

import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.network.AlumnoRequest
import com.example.appprueba.network.CalificacionApi
import com.example.appprueba.network.CalificacionDto
import com.example.appprueba.network.CalificacionRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/**
 * calificaciones-service falso: guarda alumnos y notas en memoria (solo existe en test/).
 * Permite simular errores del servidor (`fallo`) y caídas de red (`excepcion`).
 */
class FakeCalificacionApi : CalificacionApi {

    val alumnos = mutableListOf<AlumnoDto>()
    val notas = mutableListOf<CalificacionDto>()

    /** Si no es null, toda llamada responde con este código y este cuerpo JSON. */
    var fallo: Pair<Int, String>? = null
    var excepcion: Throwable? = null

    var llamadas = 0
    var ultimoAlumno: AlumnoRequest? = null
    var ultimaNota: CalificacionRequest? = null

    private var siguienteId = 1L

    private val json = "application/json".toMediaType()

    private fun <T> responder(valor: T, efecto: () -> Unit = {}): Response<T> {
        llamadas++
        excepcion?.let { throw it }
        fallo?.let { (codigo, cuerpo) -> return Response.error(codigo, cuerpo.toResponseBody(json)) }
        efecto()
        return Response.success(valor)
    }

    private fun <T> noEncontrado(mensaje: String): Response<T> {
        llamadas++
        return Response.error(404, """{"errores":{"id":"$mensaje"}}""".toResponseBody(json))
    }

    override suspend fun listarAlumnos(propietario: String): Response<List<AlumnoDto>> =
        responder(alumnos.filter { it.propietario == propietario }.sortedBy { it.nombre })

    override suspend fun crearAlumno(request: AlumnoRequest): Response<AlumnoDto> {
        ultimoAlumno = request
        val nuevo = AlumnoDto(siguienteId++, request.nombre, request.propietario)
        return responder(nuevo) { alumnos.add(nuevo) }
    }

    override suspend fun actualizarAlumno(id: Long, request: AlumnoRequest): Response<AlumnoDto> {
        ultimoAlumno = request
        val i = alumnos.indexOfFirst { it.id == id }
        if (i < 0) return noEncontrado("Alumno no encontrado")
        val actualizado = alumnos[i].copy(nombre = request.nombre)
        return responder(actualizado) { alumnos[i] = actualizado }
    }

    override suspend fun eliminarAlumno(id: Long): Response<Unit> =
        responder(Unit) {
            alumnos.removeAll { it.id == id }
            notas.removeAll { it.alumnoId == id }
        }

    override suspend fun listarNotas(propietario: String): Response<List<CalificacionDto>> {
        val ids = alumnos.filter { it.propietario == propietario }.map { it.id }
        return responder(notas.filter { it.alumnoId in ids })
    }

    override suspend fun crearNota(request: CalificacionRequest): Response<CalificacionDto> {
        ultimaNota = request
        val nueva = CalificacionDto(
            siguienteId++, request.alumnoId, request.evaluacion, request.nota, request.comentario, "01/12/2026 10:00",
            rubricaNombre = request.rubricaNombre,
            puntajeObtenido = request.puntajeObtenido,
            puntajeMaximo = request.puntajeMaximo,
            detalle = request.detalle
        )
        return responder(nueva) { notas.add(0, nueva) }
    }

    override suspend fun actualizarNota(id: Long, request: CalificacionRequest): Response<CalificacionDto> {
        ultimaNota = request
        val i = notas.indexOfFirst { it.id == id }
        if (i < 0) return noEncontrado("Calificación no encontrada")
        val actualizada = notas[i].copy(
            evaluacion = request.evaluacion, nota = request.nota, comentario = request.comentario
        )
        return responder(actualizada) { notas[i] = actualizada }
    }

    override suspend fun eliminarNota(id: Long): Response<Unit> =
        responder(Unit) { notas.removeAll { it.id == id } }

    /** Deja un alumno y una nota ya guardados, como si vinieran del servidor. */
    fun sembrar(propietario: String = CORREO): Pair<AlumnoDto, CalificacionDto> {
        val alumno = AlumnoDto(siguienteId++, "Pedro Gomez", propietario)
        val nota = CalificacionDto(siguienteId++, alumno.id, "Prueba 1", 5.5, "Bien", "01/12/2026 09:00")
        alumnos.add(alumno)
        notas.add(nota)
        return alumno to nota
    }

    companion object {
        const val CORREO = "docente.demo@gmail.com"
    }
}
