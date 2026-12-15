package com.example.appprueba.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.network.CalificacionApi
import com.example.appprueba.network.CalificacionDto
import com.example.appprueba.network.RubricaApi
import com.example.appprueba.network.RubricaDto
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.sync.Mutex
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Códigos con los que el servidor "no está listo" (p. ej. Render despertando): el cambio se reintenta más tarde.
private val CODIGOS_TRANSITORIOS = setOf(408, 429, 502, 503, 504)

/** Sin red, o servidor que todavía no responde: conviene guardar el cambio y reintentar después. */
internal fun ResultadoLlamada<*>.requiereReintento(): Boolean =
    this is ResultadoLlamada.SinConexion || (this is ResultadoLlamada.Fallo && codigo in CODIGOS_TRANSITORIOS)

/**
 * Hace que la app funcione sin conexión:
 *  - guarda una copia local de alumnos, notas y rúbricas para poder verlos en modo avión;
 *  - si un cambio no se puede enviar, lo deja en una cola y lo aplica a la copia local;
 *  - cuando vuelve la conexión, envía la cola en orden y reemplaza los ids temporales por los reales.
 * El estado (pendientes, sinConexion...) lo lee la interfaz para mostrar el aviso de sincronización.
 */
class ServicioOffline(
    private val almacen: AlmacenLocal,
    private val calificacionApi: CalificacionApi,
    private val rubricaApi: RubricaApi,
    private val reloj: () -> Long = { System.currentTimeMillis() }
) {

    private val gson = Gson()
    private val candado = Mutex()
    private var contadorTemporal = 0L
    private var mapaIds: MutableMap<Long, Long>? = null

    /** Correo del docente que usa la app: las copias locales se guardan por cuenta. */
    var cuenta = ""
        private set

    var pendientes by mutableStateOf(0)
        private set
    var sinConexion by mutableStateOf(false)
        private set
    var sincronizando by mutableStateOf(false)
        private set

    /** Sube cada vez que una sincronización cambió datos: las pantallas se recargan al verlo. */
    var version by mutableStateOf(0)
        private set

    /** Mensaje si el servidor rechazó algún cambio (p. ej. un nombre repetido). */
    var aviso by mutableStateOf<String?>(null)
        private set

    fun usarCuenta(correo: String) { cuenta = correo }

    fun descartarAviso() { aviso = null }

    // ----- Cola de cambios -----

    suspend fun actualizarContador() { pendientes = almacen.pendientes().size }

    suspend fun hayPendientes(): Boolean {
        actualizarContador()
        return pendientes > 0
    }

    /** Anota si la última llamada pudo o no llegar al servidor. */
    internal fun registrar(resultado: ResultadoLlamada<*>) { sinConexion = resultado.requiereReintento() }

    /** Id negativo único para algo creado sin conexión. */
    fun nuevoIdTemporal(): Long = -(reloj() * 100 + (contadorTemporal++ % 100))

    /**
     * Ejecuta [llamada] si hay conexión y no hay cambios esperando. Si no se puede, deja el cambio en la cola,
     * lo aplica a la copia local y devuelve null (para quien llama, el cambio "se guardó").
     */
    internal suspend fun <T> intentar(
        op: OperacionPendiente,
        llamada: suspend (OperacionPendiente) -> ResultadoLlamada<T>
    ): ResultadoLlamada<T>? {
        val resuelta = resolver(op)
        if (sinConexion || hayPendientes()) {
            dejarEnCola(resuelta)
            return null
        }
        val resultado = llamada(resuelta)
        registrar(resultado)
        if (resultado.requiereReintento()) {
            dejarEnCola(resuelta)
            return null
        }
        return resultado
    }

    private suspend fun dejarEnCola(op: OperacionPendiente) {
        almacen.encolar(gson.toJson(op))
        aplicarLocal(op)
        actualizarContador()
    }

    // ----- Copia local -----

    private fun claveAlumnos(correo: String) = "alumnos:$correo"
    private fun claveNotas(correo: String) = "notas:$correo"
    private fun claveRubricas(correo: String) = "rubricas:$correo"

    suspend fun alumnos(correo: String): List<AlumnoDto>? =
        leerLista(claveAlumnos(correo), Array<AlumnoDto>::class.java)

    suspend fun notas(correo: String): List<CalificacionDto>? =
        leerLista(claveNotas(correo), Array<CalificacionDto>::class.java)

    suspend fun rubricas(correo: String): List<RubricaDto>? =
        leerLista(claveRubricas(correo), Array<RubricaDto>::class.java)

    suspend fun guardarAlumnos(correo: String, lista: List<AlumnoDto>) =
        almacen.guardarCache(claveAlumnos(correo), gson.toJson(lista))

    suspend fun guardarNotas(correo: String, lista: List<CalificacionDto>) =
        almacen.guardarCache(claveNotas(correo), gson.toJson(lista))

    suspend fun guardarRubricas(correo: String, lista: List<RubricaDto>) =
        almacen.guardarCache(claveRubricas(correo), gson.toJson(lista))

    private suspend fun <T> leerLista(clave: String, tipo: Class<Array<T>>): List<T>? =
        try {
            almacen.leerCache(clave)?.let { gson.fromJson(it, tipo)?.toList() }
        } catch (e: JsonParseException) {
            null
        }

    /** Refleja un cambio pendiente en la copia local, para que la pantalla lo muestre de inmediato. */
    private suspend fun aplicarLocal(op: OperacionPendiente) {
        val correo = cuenta
        when (op.tipo) {
            TipoOperacion.ALUMNO_CREAR -> {
                val a = op.alumno ?: return
                val lista = (alumnos(correo) ?: emptyList()) + AlumnoDto(op.id, a.nombre, a.propietario)
                guardarAlumnos(correo, lista.sortedBy { it.nombre.lowercase() })
            }
            TipoOperacion.ALUMNO_EDITAR -> {
                val a = op.alumno ?: return
                val lista = (alumnos(correo) ?: emptyList()).map { if (it.id == op.id) it.copy(nombre = a.nombre) else it }
                guardarAlumnos(correo, lista.sortedBy { it.nombre.lowercase() })
            }
            TipoOperacion.ALUMNO_ELIMINAR -> {
                guardarAlumnos(correo, (alumnos(correo) ?: emptyList()).filter { it.id != op.id })
                guardarNotas(correo, (notas(correo) ?: emptyList()).filter { it.alumnoId != op.id })
            }
            TipoOperacion.NOTA_CREAR -> {
                val n = op.nota ?: return
                val nueva = CalificacionDto(
                    op.id, n.alumnoId, n.evaluacion, n.nota, n.comentario, fechaLocal(),
                    n.rubricaNombre, n.puntajeObtenido, n.puntajeMaximo, n.detalle
                )
                guardarNotas(correo, listOf(nueva) + (notas(correo) ?: emptyList()))
            }
            TipoOperacion.NOTA_EDITAR -> {
                val n = op.nota ?: return
                val lista = (notas(correo) ?: emptyList()).map {
                    if (it.id == op.id) it.copy(evaluacion = n.evaluacion, nota = n.nota, comentario = n.comentario) else it
                }
                guardarNotas(correo, lista)
            }
            TipoOperacion.NOTA_ELIMINAR ->
                guardarNotas(correo, (notas(correo) ?: emptyList()).filter { it.id != op.id })
            TipoOperacion.RUBRICA_CREAR -> {
                val r = op.rubrica ?: return
                val nueva = RubricaDto(op.id, r.nombre, r.descripcion, r.propietario, r.criterios, RubricaLogica.puntajeMaximo(r.criterios))
                guardarRubricas(correo, ((rubricas(correo) ?: emptyList()) + nueva).sortedBy { it.nombre.lowercase() })
            }
            TipoOperacion.RUBRICA_EDITAR -> {
                val r = op.rubrica ?: return
                val lista = (rubricas(correo) ?: emptyList()).map {
                    if (it.id == op.id) it.copy(
                        nombre = r.nombre,
                        descripcion = r.descripcion,
                        criterios = r.criterios,
                        puntajeMaximo = RubricaLogica.puntajeMaximo(r.criterios)
                    ) else it
                }
                guardarRubricas(correo, lista.sortedBy { it.nombre.lowercase() })
            }
            TipoOperacion.RUBRICA_ELIMINAR ->
                guardarRubricas(correo, (rubricas(correo) ?: emptyList()).filter { it.id != op.id })
        }
    }

    private fun fechaLocal(): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(reloj()))

    // ----- Foto del alumno -----

    private fun claveFoto(alumnoId: Long) = "foto:$alumnoId"

    /** Ruta de la foto guardada en el teléfono para un alumno, o null si no tiene. */
    suspend fun rutaFoto(alumnoId: Long): String? =
        almacen.leerCache(claveFoto(alumnoId))?.takeIf { it.isNotBlank() }

    /** Guarda (o, con null, quita) la ruta de la foto de un alumno. */
    suspend fun guardarRutaFoto(alumnoId: Long, ruta: String?) =
        almacen.guardarCache(claveFoto(alumnoId), ruta.orEmpty())

    // ----- Ids temporales -----

    private val tipoMapa = object : TypeToken<MutableMap<Long, Long>>() {}.type

    /** Memoria de "id temporal -> id real" para cambios que se hicieron sobre algo creado sin conexión. */
    private suspend fun mapa(): MutableMap<Long, Long> {
        mapaIds?.let { return it }
        val leido: MutableMap<Long, Long> = try {
            almacen.leerCache(CLAVE_MAPA)?.let { gson.fromJson<MutableMap<Long, Long>>(it, tipoMapa) } ?: mutableMapOf()
        } catch (e: JsonParseException) {
            mutableMapOf()
        }
        mapaIds = leido
        return leido
    }

    private suspend fun guardarMapa() {
        val m = mapa()
        while (m.size > MAX_ID_MAPA) m.remove(m.keys.first())
        almacen.guardarCache(CLAVE_MAPA, gson.toJson(m))
    }

    /** Si el elemento ya se creó en el servidor, cambia su id temporal por el real. */
    private suspend fun resolver(op: OperacionPendiente): OperacionPendiente {
        val m = mapa()
        if (m.isEmpty()) return op
        var r = op
        m[r.id]?.let { r = r.copy(id = it) }
        r.nota?.let { n -> m[n.alumnoId]?.let { r = r.copy(nota = n.copy(alumnoId = it)) } }
        return r
    }

    private fun remapear(op: OperacionPendiente, temporal: Long, real: Long): OperacionPendiente {
        var r = op
        if (r.id == temporal) r = r.copy(id = real)
        r.nota?.let { n -> if (n.alumnoId == temporal) r = r.copy(nota = n.copy(alumnoId = real)) }
        return r
    }

    private suspend fun reasignarId(temporal: Long, real: Long, lista: MutableList<Pendiente>, desde: Int) {
        mapa()[temporal] = real
        guardarMapa()
        // La foto de un alumno creado sin conexión pasa a su id real.
        rutaFoto(temporal)?.let {
            guardarRutaFoto(real, it)
            guardarRutaFoto(temporal, null)
        }
        for (j in desde until lista.size) {
            val op = leerOperacion(lista[j].json) ?: continue
            val nueva = remapear(op, temporal, real)
            if (nueva != op) {
                val json = gson.toJson(nueva)
                almacen.actualizarPendiente(lista[j].id, json)
                lista[j] = Pendiente(lista[j].id, json)
            }
        }
    }

    // ----- Sincronización -----

    private sealed interface Envio {
        data class Enviado(val idNuevo: Long? = null) : Envio
        data object Reintentar : Envio
        data object Rechazado : Envio
    }

    private fun leerOperacion(json: String): OperacionPendiente? =
        try {
            gson.fromJson(json, OperacionPendiente::class.java)
        } catch (e: JsonParseException) {
            null
        }

    /**
     * Envía la cola en orden. Si falta conexión se detiene y deja lo que falta para el próximo intento.
     * Si el servidor rechaza un cambio (p. ej. 409 por un nombre repetido) se descarta y se avisa.
     * Devuelve true si la cola quedó vacía.
     */
    suspend fun sincronizar(): Boolean {
        if (!candado.tryLock()) return false
        sincronizando = true
        try {
            val lista = almacen.pendientes().toMutableList()
            var enviadas = 0
            var rechazadas = 0
            var i = 0
            while (i < lista.size) {
                val pendiente = lista[i]
                val op = leerOperacion(pendiente.json)
                val envio = if (op == null) Envio.Rechazado else ejecutar(op)
                when (envio) {
                    is Envio.Enviado -> {
                        almacen.quitarPendiente(pendiente.id)
                        enviadas++
                        sinConexion = false
                        if (op != null && envio.idNuevo != null && envio.idNuevo != op.id) {
                            reasignarId(op.id, envio.idNuevo, lista, i + 1)
                        }
                    }
                    Envio.Reintentar -> {
                        sinConexion = true
                        break
                    }
                    Envio.Rechazado -> {
                        almacen.quitarPendiente(pendiente.id)
                        rechazadas++
                        sinConexion = false
                    }
                }
                i++
            }
            actualizarContador()
            aviso = if (rechazadas > 0) "$rechazadas cambio(s) no se pudieron aplicar en el servidor" else null
            if (enviadas > 0 || rechazadas > 0) version++
            return pendientes == 0
        } finally {
            sincronizando = false
            candado.unlock()
        }
    }

    private suspend fun ejecutar(op: OperacionPendiente): Envio = when (op.tipo) {
        TipoOperacion.ALUMNO_CREAR -> op.alumno?.let { a ->
            clasificar(ejecutarLlamada { calificacionApi.crearAlumno(a) }) { it.id }
        } ?: Envio.Rechazado
        TipoOperacion.ALUMNO_EDITAR -> op.alumno?.let { a ->
            clasificar(ejecutarLlamada { calificacionApi.actualizarAlumno(op.id, a) })
        } ?: Envio.Rechazado
        TipoOperacion.ALUMNO_ELIMINAR ->
            clasificar(ejecutarLlamada { calificacionApi.eliminarAlumno(op.id) }, borrado = true)
        TipoOperacion.NOTA_CREAR -> op.nota?.let { n ->
            clasificar(ejecutarLlamada { calificacionApi.crearNota(n) }) { it.id }
        } ?: Envio.Rechazado
        TipoOperacion.NOTA_EDITAR -> op.nota?.let { n ->
            clasificar(ejecutarLlamada { calificacionApi.actualizarNota(op.id, n) })
        } ?: Envio.Rechazado
        TipoOperacion.NOTA_ELIMINAR ->
            clasificar(ejecutarLlamada { calificacionApi.eliminarNota(op.id) }, borrado = true)
        TipoOperacion.RUBRICA_CREAR -> op.rubrica?.let { r ->
            clasificar(ejecutarLlamada { rubricaApi.crear(r) }) { it.id }
        } ?: Envio.Rechazado
        TipoOperacion.RUBRICA_EDITAR -> op.rubrica?.let { r ->
            clasificar(ejecutarLlamada { rubricaApi.actualizar(op.id, r) })
        } ?: Envio.Rechazado
        TipoOperacion.RUBRICA_ELIMINAR ->
            clasificar(ejecutarLlamada { rubricaApi.eliminar(op.id) }, borrado = true)
    }

    private fun <T> clasificar(
        resultado: ResultadoLlamada<T>,
        borrado: Boolean = false,
        idNuevo: (T) -> Long? = { null }
    ): Envio = when (resultado) {
        is ResultadoLlamada.Exito -> Envio.Enviado(resultado.dato?.let(idNuevo))
        ResultadoLlamada.SinConexion -> Envio.Reintentar
        is ResultadoLlamada.Fallo -> when {
            resultado.codigo in CODIGOS_TRANSITORIOS -> Envio.Reintentar
            borrado && resultado.codigo == 404 -> Envio.Enviado() // ya no existe: el resultado es el mismo
            else -> Envio.Rechazado
        }
    }

    // ----- Sesión local (entrar sin conexión) -----

    suspend fun guardarSesion(sesion: SesionGuardada) = almacen.guardarSesion(sesion)

    suspend fun buscarSesion(correo: String): SesionGuardada? = almacen.buscarSesion(correo)

    companion object {
        private const val CLAVE_MAPA = "mapa_ids"
        private const val MAX_ID_MAPA = 200
    }
}
