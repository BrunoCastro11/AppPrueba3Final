package com.example.appprueba.data

import android.content.Context
import com.example.appprueba.network.RetrofitClient

/**
 * Punto único de acceso al ServicioOffline de la app. Se inicia al abrir la primera pantalla.
 * En las pruebas unitarias nunca se inicia (actual = null) y los repositorios se comportan como antes.
 */
object ServicioLocal {

    @Volatile
    var actual: ServicioOffline? = null
        private set

    fun iniciar(contexto: Context) {
        if (actual != null) return
        synchronized(this) {
            if (actual == null) {
                val dao = BaseDatos.obtener(contexto).offlineDao()
                actual = ServicioOffline(AlmacenRoom(dao), RetrofitClient.calificacionApi, RetrofitClient.rubricaApi)
            }
        }
    }
}
