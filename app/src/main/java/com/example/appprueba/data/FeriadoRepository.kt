package com.example.appprueba.data

import com.example.appprueba.logic.FeriadoLogica
import com.example.appprueba.network.FeriadoApi
import com.example.appprueba.network.FeriadoDto
import com.example.appprueba.network.RetrofitClient

/** Próximos feriados, o el mensaje de error si no se pudieron obtener. */
data class ResultadoFeriados(
    val feriados: List<FeriadoDto> = emptyList(),
    val errorGeneral: String? = null
)

/**
 * Consulta la API externa de feriados. Recibe la API y la fecha de hoy por constructor
 * para poder probarlo sin internet y con una fecha fija.
 */
class FeriadoRepository(
    private val api: FeriadoApi = RetrofitClient.feriadoApi,
    private val hoy: () -> String = { FeriadoLogica.hoy() }
) {

    suspend fun proximos(cantidad: Int = FeriadoLogica.CANTIDAD_A_MOSTRAR): ResultadoFeriados {
        val fechaHoy = hoy()
        val anio = fechaHoy.take(4).toIntOrNull()
            ?: return ResultadoFeriados(errorGeneral = "No se pudo leer la fecha del dispositivo")

        val actual = ejecutarLlamada { api.feriados(anio, FeriadoLogica.PAIS) }
        if (actual !is ResultadoLlamada.Exito) return ResultadoFeriados(errorGeneral = mensaje(actual))

        val delAnio = actual.dato.orEmpty()
        var lista = FeriadoLogica.proximos(delAnio, fechaHoy, cantidad)

        // A fin de año quedan pocos feriados: se completa con los del año siguiente.
        if (lista.size < cantidad) {
            val siguiente = ejecutarLlamada { api.feriados(anio + 1, FeriadoLogica.PAIS) }
            if (siguiente is ResultadoLlamada.Exito) {
                lista = FeriadoLogica.proximos(delAnio + siguiente.dato.orEmpty(), fechaHoy, cantidad)
            }
            // Si el año siguiente falla, se muestran los que ya se tienen.
        }
        return ResultadoFeriados(feriados = lista)
    }

    private fun mensaje(r: ResultadoLlamada<*>): String = when (r) {
        is ResultadoLlamada.SinConexion -> "No se pudieron cargar los feriados. Revisa tu conexión a internet"
        is ResultadoLlamada.Fallo -> "El servicio de feriados no respondió bien (${r.codigo})"
        is ResultadoLlamada.Exito -> "Respuesta inesperada del servicio de feriados"
    }
}
