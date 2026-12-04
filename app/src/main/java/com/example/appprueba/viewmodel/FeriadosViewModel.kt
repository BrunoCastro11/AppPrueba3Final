package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.FeriadoRepository
import com.example.appprueba.network.FeriadoDto
import kotlinx.coroutines.launch

// Estado de la tarjeta "Próximos feriados" (API externa). Si falla, solo afecta a esa tarjeta.
class FeriadosViewModel(
    private val repositorio: FeriadoRepository = FeriadoRepository()
) : ViewModel() {

    private var iniciado = false

    var feriados by mutableStateOf<List<FeriadoDto>>(emptyList())
        private set
    var cargando by mutableStateOf(true)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set

    fun iniciar() {
        if (iniciado) return
        iniciado = true
        cargar()
    }

    fun reintentar() {
        if (cargando) return
        cargar()
    }

    private fun cargar() {
        viewModelScope.launch {
            cargando = true
            val r = repositorio.proximos()
            feriados = r.feriados
            errorGeneral = r.errorGeneral
            cargando = false
        }
    }
}
