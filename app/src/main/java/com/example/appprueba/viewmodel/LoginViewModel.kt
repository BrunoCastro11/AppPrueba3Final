package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.UsuarioRepository
import com.example.appprueba.network.UsuarioDto
import kotlinx.coroutines.launch

// Estado y acciones de la pantalla de login. No conoce ningún componente visual.
class LoginViewModel(
    private val repositorio: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    var correo by mutableStateOf("")
        private set
    var contrasena by mutableStateOf("")
        private set
    var errorCorreo by mutableStateOf<String?>(null)
        private set
    var errorContrasena by mutableStateOf<String?>(null)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set

    fun onCorreoCambio(valor: String) {
        correo = valor
        errorCorreo = null
        errorGeneral = null
    }

    fun onContrasenaCambio(valor: String) {
        contrasena = valor
        errorContrasena = null
        errorGeneral = null
    }

    // Valida y consulta usuarios-service. Si es correcto, avisa a la pantalla con el usuario.
    fun iniciarSesion(onExito: (UsuarioDto) -> Unit) {
        if (cargando) return
        viewModelScope.launch {
            cargando = true
            val resultado = repositorio.iniciarSesion(correo, contrasena)
            cargando = false
            errorCorreo = resultado.errorCorreo
            errorContrasena = resultado.errorContrasena
            errorGeneral = resultado.errorGeneral
            resultado.usuario?.let { usuario ->
                contrasena = "" // No se deja la contraseña en memoria.
                onExito(usuario)
            }
        }
    }
}
