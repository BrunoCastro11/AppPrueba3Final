package com.example.appprueba

import com.example.appprueba.data.CalificacionRepository
import com.example.appprueba.data.RubricaRepository
import com.example.appprueba.data.ServicioOffline
import java.io.IOException

/** Todo lo necesario para probar el modo sin conexión: servidores falsos, almacenamiento en memoria y repositorios. */
class EscenarioOffline {

    val correo = FakeCalificacionApi.CORREO

    val almacen = FakeAlmacenLocal()
    val apiNotas = FakeCalificacionApi()
    val apiRubricas = FakeRubricaApi()
    val servicio = ServicioOffline(almacen, apiNotas, apiRubricas, reloj = { 1_700_000_000_000L })

    val notas = CalificacionRepository(apiNotas, servicio)
    val rubricas = RubricaRepository(apiRubricas, servicio)

    init {
        servicio.usarCuenta(correo)
    }

    /** Modo avión: toda llamada falla por falta de red. */
    fun sinRed() {
        apiNotas.excepcion = IOException("sin red")
        apiRubricas.excepcion = IOException("sin red")
    }

    /** Vuelve la red (el aviso de "sin conexión" se limpia solo al sincronizar). */
    fun conRed() {
        apiNotas.excepcion = null
        apiRubricas.excepcion = null
    }
}
