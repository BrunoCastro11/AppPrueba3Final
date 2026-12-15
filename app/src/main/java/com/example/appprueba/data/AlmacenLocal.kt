package com.example.appprueba.data

/** Una fila de la cola de cambios pendientes. */
data class Pendiente(val id: Long, val json: String)

/** Sesión que permite volver a entrar sin conexión. [credencial] es "sal:hash", nunca la contraseña. */
data class SesionGuardada(
    val correo: String,
    val id: Long,
    val nombre: String,
    val rol: String,
    val credencial: String
)

/**
 * Lugar donde se guardan la copia local, la cola de cambios y la sesión.
 * En la app lo implementa Room (AlmacenRoom); en las pruebas, una versión en memoria.
 */
interface AlmacenLocal {
    suspend fun leerCache(clave: String): String?
    suspend fun guardarCache(clave: String, json: String)
    suspend fun encolar(json: String)
    suspend fun pendientes(): List<Pendiente>
    suspend fun actualizarPendiente(id: Long, json: String)
    suspend fun quitarPendiente(id: Long)
    suspend fun buscarSesion(correo: String): SesionGuardada?
    suspend fun guardarSesion(sesion: SesionGuardada)
}

class AlmacenRoom(private val dao: OfflineDAO) : AlmacenLocal {

    override suspend fun leerCache(clave: String): String? = dao.leerCache(clave)

    override suspend fun guardarCache(clave: String, json: String) = dao.guardarCache(CacheEntrada(clave, json))

    override suspend fun encolar(json: String) = dao.encolar(PendienteEntrada(json = json))

    override suspend fun pendientes(): List<Pendiente> = dao.pendientes().map { Pendiente(it.id, it.json) }

    override suspend fun actualizarPendiente(id: Long, json: String) = dao.actualizarPendiente(id, json)

    override suspend fun quitarPendiente(id: Long) = dao.quitarPendiente(id)

    override suspend fun buscarSesion(correo: String): SesionGuardada? =
        dao.buscarSesion(correo)?.let { SesionGuardada(it.correo, it.usuarioId, it.nombre, it.rol, it.credencial) }

    override suspend fun guardarSesion(sesion: SesionGuardada) =
        dao.guardarSesion(SesionEntrada(sesion.correo, sesion.id, sesion.nombre, sesion.rol, sesion.credencial))
}
