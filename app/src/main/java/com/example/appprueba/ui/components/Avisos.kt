package com.example.appprueba.ui.components

import androidx.compose.runtime.compositionLocalOf

/**
 * Función para mostrar un aviso breve (Snackbar). La pantalla principal la provee y las demás
 * pantallas la usan con LocalAvisos.current, sin conocer el Scaffold. Fuera de él no hace nada.
 */
val LocalAvisos = compositionLocalOf<(String) -> Unit> { {} }
