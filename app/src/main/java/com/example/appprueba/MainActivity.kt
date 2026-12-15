package com.example.appprueba

import com.example.appprueba.data.ServicioLocal
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.appprueba.ui.screens.PantallaLogin
import com.example.appprueba.ui.theme.AppPruebaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Prepara el almacenamiento local: permite entrar y trabajar sin conexión.
        ServicioLocal.iniciar(applicationContext)

        setContent {
            AppPruebaTheme {
                PantallaLogin()
            }
        }
    }
}
