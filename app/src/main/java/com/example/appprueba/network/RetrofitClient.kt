package com.example.appprueba.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Crea una sola vez el cliente HTTP y las interfaces Retrofit. */
object RetrofitClient {

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Un servidor gratuito (p. ej. Render) puede tardar cerca de un minuto en despertar.
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            // BASIC: solo URL y código de respuesta (no se registran contraseñas).
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()
    }

    private fun <T> crear(urlBase: String, api: Class<T>): T =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(api)

    val usuarioApi: UsuarioApi by lazy { crear(ApiConfig.USUARIOS_URL, UsuarioApi::class.java) }

    val calificacionApi: CalificacionApi by lazy { crear(ApiConfig.CALIFICACIONES_URL, CalificacionApi::class.java) }

    // Las rúbricas viven en el mismo servicio que alumnos y notas (puerto 8082).
    val rubricaApi: RubricaApi by lazy { crear(ApiConfig.CALIFICACIONES_URL, RubricaApi::class.java) }

    // API externa: otra URL base y otra interfaz, separada de los microservicios propios.
    val feriadoApi: FeriadoApi by lazy { crear(ApiConfig.FERIADOS_URL, FeriadoApi::class.java) }
}
