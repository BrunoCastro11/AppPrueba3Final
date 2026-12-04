package com.example.appprueba.logic

import com.example.appprueba.network.UsuarioDto

import java.security.MessageDigest
import java.security.SecureRandom


data class ResultadoLogin(
    val usuario: UsuarioDto? = null,
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val errorGeneral: String? = null
)

data class ResultadoRegistro(
    val exito: Boolean = false,
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val errorConfirmacion: String? = null,
    val errorGeneral: String? = null
)

object LoginLogica {

    fun validarCorreo(correo: String): String? {
        val limpio = correo.trim()
        return when {
            limpio.isEmpty() -> "Ingresa tu correo"
            !limpio.contains("@") || !limpio.contains(".") -> "El formato del correo no es válido"
            !limpio.lowercase().endsWith("@gmail.com") -> "Debes usar un correo Gmail (@gmail.com)"
            limpio.length <= "@gmail.com".length -> "El formato del correo no es válido"
            else -> null
        }
    }

    fun validarContrasena(contrasena: String): String? {
        return when {
            contrasena.isEmpty() -> "Ingresa tu contraseña"
            contrasena.length < 6 -> "Debe tener al menos 6 caracteres"
            contrasena.contains(" ") -> "No puede contener espacios"
            else -> null
        }
    }

    fun hashear(contrasena: String): String {
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return "${aHex(sal)}:${aHex(sha256(sal, contrasena))}"
    }

    fun verificar(contrasena: String, guardada: String): Boolean {
        val partes = guardada.split(":")
        if (partes.size != 2) return guardada == contrasena
        val sal = partes[0].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return aHex(sha256(sal, contrasena)) == partes[1]
    }

    private fun sha256(sal: ByteArray, contrasena: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(sal + contrasena.toByteArray(Charsets.UTF_8))

    private fun aHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    fun validarNombre(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isEmpty() -> "Ingresa tu nombre"
            limpio.length < 3 -> "Debe tener al menos 3 letras"
            !limpio.all { it.isLetter() || it == ' ' } -> "Solo puede contener letras y espacios"
            else -> null
        }
    }

    fun validarConfirmacion(contrasena: String, confirmacion: String): String? {
        return when {
            confirmacion.isEmpty() -> "Repite tu contraseña"
            confirmacion != contrasena -> "Las contraseñas no coinciden"
            else -> null
        }
    }
}
