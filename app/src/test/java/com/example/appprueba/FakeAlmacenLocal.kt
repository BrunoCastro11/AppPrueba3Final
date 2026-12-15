package com.example.appprueba

import com.example.appprueba.data.AlmacenLocal
import com.example.appprueba.data.Pendiente
import com.example.appprueba.data.SesionGuardada

/** Almacenamiento local en memoria: hace de Room en las pruebas (solo existe en test/). */
class FakeAlmacenLocal : AlmacenLocal {

    val cache = mutableMapOf<String, String>()
    val cola = mutableListOf<Pendiente>()
    val sesiones = mutableMapOf<String, SesionGuardada>()

    private var siguienteId = 1L

    override suspend fun leerCache(clave: String): String? = cache[clave]

    override suspend fun guardarCache(clave: String, json: String) {
        cache[clave] = json
    }

    override suspend fun encolar(json: String) {
        cola.add(Pendiente(siguienteId++, json))
    }

    override suspend fun pendientes(): List<Pendiente> = cola.toList()

    override suspend fun actualizarPendiente(id: Long, json: String) {
        val i = cola.indexOfFirst { it.id == id }
        if (i >= 0) cola[i] = Pendiente(id, json)
    }

    override suspend fun quitarPendiente(id: Long) {
        cola.removeAll { it.id == id }
    }

    override suspend fun buscarSesion(correo: String): SesionGuardada? = sesiones[correo]

    override suspend fun guardarSesion(sesion: SesionGuardada) {
        sesiones[sesion.correo] = sesion
    }
}
