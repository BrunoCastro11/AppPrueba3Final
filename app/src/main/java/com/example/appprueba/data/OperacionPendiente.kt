package com.example.appprueba.data

import com.example.appprueba.network.AlumnoRequest
import com.example.appprueba.network.CalificacionRequest
import com.example.appprueba.network.RubricaRequest

/** Cambios que se pueden hacer sin conexión y enviar después a los microservicios. */
enum class TipoOperacion {
    ALUMNO_CREAR, ALUMNO_EDITAR, ALUMNO_ELIMINAR,
    NOTA_CREAR, NOTA_EDITAR, NOTA_ELIMINAR,
    RUBRICA_CREAR, RUBRICA_EDITAR, RUBRICA_ELIMINAR
}

/**
 * Un cambio guardado en la cola. [id] es el elemento afectado: si se creó sin conexión es un número
 * negativo temporal, que al sincronizar se reemplaza por el id real que entrega el servidor.
 */
data class OperacionPendiente(
    val tipo: TipoOperacion,
    val id: Long = 0,
    val alumno: AlumnoRequest? = null,
    val nota: CalificacionRequest? = null,
    val rubrica: RubricaRequest? = null
)
