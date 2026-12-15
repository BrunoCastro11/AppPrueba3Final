package com.example.appprueba

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import com.example.appprueba.network.EstadoConexion
import com.example.appprueba.network.ModoSinConexion

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ModoSinConexion.iniciar(this)
        getSystemService(ConnectivityManager::class.java)
            .registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { EstadoConexion.version.intValue++ }
                override fun onLost(network: Network) { EstadoConexion.sinConexion.value = true }
            })
    }
}
