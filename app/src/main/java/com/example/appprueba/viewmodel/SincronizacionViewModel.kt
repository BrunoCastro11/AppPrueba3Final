package com.example.appprueba.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.ServicioLocal
import com.example.appprueba.data.ServicioOffline
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Mientras la app está abierta, revisa cada pocos segundos si hay cambios hechos sin conexión
// y, si los hay, intenta enviarlos. También permite sincronizar a mano desde el aviso.
class SincronizacionViewModel : ViewModel() {

    private var iniciado = false

    val servicio: ServicioOffline?
        get() = ServicioLocal.actual

    fun iniciar() {
        if (iniciado) return
        iniciado = true
        val s = servicio ?: return
        viewModelScope.launch {
            s.actualizarContador()
            while (isActive) {
                if (s.hayPendientes()) s.sincronizar()
                delay(INTERVALO_MS)
            }
        }
    }

    fun sincronizarAhora() {
        val s = servicio ?: return
        viewModelScope.launch { s.sincronizar() }
    }

    fun descartarAviso() {
        servicio?.descartarAviso()
    }

    private companion object {
        const val INTERVALO_MS = 10_000L
    }
}
