package com.example.appprueba.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appprueba.data.UsuarioRepository
import kotlinx.coroutines.launch

// Estado y acciones de la pantalla para editar los datos del usuario.
class EditarViewModel(
    private val repositorio: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    private var iniciado = false

    // El id identifica la cuenta en el servidor; el correo no se puede cambiar.
    var id: Long = 0L
        private set
    var correo: String = ""
        private set

    var nombre by mutableStateOf("")
        private set
    var contrasena by mutableStateOf("")
        private set
    var confirmacion by mutableStateOf("")
        private set

    var errorNombre by mutableStateOf<String?>(null)
        private set
    var errorContrasena by mutableStateOf<String?>(null)
        private set
    var errorConfirmacion by mutableStateOf<String?>(null)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set

    // Se llama una sola vez con los datos recibidos; al girar el teléfono no se pierde lo escrito.
    fun iniciar(id: Long, correo: String, nombreInicial: String) {
        if (iniciado) return
        iniciado = true
        this.id = id
        this.correo = correo
        nombre = nombreInicial
    }

    fun onNombreCambio(valor: String) { nombre = valor; errorNombre = null; errorGeneral = null }
    fun onContrasenaCambio(valor: String) { contrasena = valor; errorContrasena = null; errorGeneral = null }
    fun onConfirmacionCambio(valor: String) { confirmacion = valor; errorConfirmacion = null }

    // Si todo es válido, guarda los cambios en el servidor y entrega el nombre nuevo.
    fun guardar(onExito: (String) -> Unit) {
        if (cargando) return
        viewModelScope.launch {
            cargando = true
            val resultado = repositorio.editarDatos(id, nombre, contrasena, confirmacion)
            cargando = false
            errorNombre = resultado.errorNombre
            errorContrasena = resultado.errorContrasena
            errorConfirmacion = resultado.errorConfirmacion
            errorGeneral = resultado.errorGeneral
            if (resultado.exito) onExito(nombre.trim())
        }
    }
}
