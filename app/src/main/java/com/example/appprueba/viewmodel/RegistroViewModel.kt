package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.UsuarioRepository
import kotlinx.coroutines.launch

// Estado y acciones de la pantalla de registro.
class RegistroViewModel(
    private val repositorio: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    var nombre by mutableStateOf("")
        private set
    var correo by mutableStateOf("")
        private set
    var contrasena by mutableStateOf("")
        private set
    var confirmacion by mutableStateOf("")
        private set
    var rol by mutableStateOf("DOCENTE")
        private set

    var errorNombre by mutableStateOf<String?>(null)
        private set
    var errorCorreo by mutableStateOf<String?>(null)
        private set
    var errorContrasena by mutableStateOf<String?>(null)
        private set
    var errorConfirmacion by mutableStateOf<String?>(null)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set

    fun onNombreCambio(valor: String) { nombre = valor; errorNombre = null; errorGeneral = null }
    fun onCorreoCambio(valor: String) { correo = valor; errorCorreo = null; errorGeneral = null }
    fun onContrasenaCambio(valor: String) { contrasena = valor; errorContrasena = null; errorGeneral = null }
    fun onConfirmacionCambio(valor: String) { confirmacion = valor; errorConfirmacion = null }
    fun onRolCambio(valor: String) { rol = valor }

    // Valida todos los campos y, si están bien, crea la cuenta en usuarios-service.
    fun registrar(onExito: () -> Unit) {
        if (cargando) return
        viewModelScope.launch {
            cargando = true
            val resultado = repositorio.registrar(nombre, correo, contrasena, confirmacion, rol)
            cargando = false
            errorNombre = resultado.errorNombre
            errorCorreo = resultado.errorCorreo
            errorContrasena = resultado.errorContrasena
            errorConfirmacion = resultado.errorConfirmacion
            errorGeneral = resultado.errorGeneral
            if (resultado.exito) onExito()
        }
    }
}
