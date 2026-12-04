package com.example.appprueba.network

/**
 * Dirección de los microservicios.
 *
 * CELULAR FÍSICO POR USB (modo de defensa): se deja "localhost" y, con el celular conectado,
 * se ejecuta una vez en el PC:
 *     adb reverse tcp:8081 tcp:8081
 *     adb reverse tcp:8082 tcp:8082
 * Así el celular usa el cable para llegar a los microservicios que corren en el PC,
 * sin depender del WiFi ni de la IP del PC.
 *
 * Otras opciones (hay que volver a compilar el APK al cambiar el valor):
 *  - EMULADOR: "10.0.2.2" (es el PC visto desde el emulador).
 *  - CELULAR POR WIFI: la IP del PC (en Windows: `ipconfig` > "Dirección IPv4").
 *    El celular y el PC deben estar en la misma red y el Firewall debe permitir los puertos 8081 y 8082.
 */
object ApiConfig {
    const val IP_SERVIDOR = "localhost"

    const val USUARIOS_URL = "https://usuarios-service-pb3t.onrender.com/"
    const val CALIFICACIONES_URL = "https://calificaciones-service.onrender.com/"

    // API externa pública de feriados (HTTPS, sin clave). No depende de IP_SERVIDOR.
    const val FERIADOS_URL = "https://date.nager.at/"
}
