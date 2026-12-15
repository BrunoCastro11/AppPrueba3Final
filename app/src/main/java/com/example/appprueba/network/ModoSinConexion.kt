package com.example.appprueba.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Estado que la interfaz observa para mostrar el aviso y recargar. */
object EstadoConexion {
    val sinConexion = mutableStateOf(false)
    val pendientes = mutableIntStateOf(0)
    val rechazados = mutableIntStateOf(0)
    val version = mutableIntStateOf(0)
}

/**
 * Modo avión: guarda las respuestas GET, encola los cambios hechos sin red
 * (con id temporal negativo) y los envía en orden cuando vuelve la conexión.
 */
object ModoSinConexion : Interceptor {
    private var prefs: SharedPreferences? = null
    private val JSON = "application/json".toMediaType()

    fun iniciar(context: Context) {
        prefs = context.getSharedPreferences("sin_conexion", Context.MODE_PRIVATE)
        EstadoConexion.pendientes.intValue = cola().size()
    }

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val p = prefs ?: return chain.proceed(req)
        val ruta = req.url.encodedPath
        if (ruta.startsWith("/api/usuarios")) return usuarios(chain, p)
        val esLectura = req.method == "GET"
        val propia = ruta.startsWith("/api/alumnos") || ruta.startsWith("/api/calificaciones") ||
            ruta.startsWith("/api/rubricas")
        if (propia) sincronizar(chain, p)
        val hayCola = propia && cola().size() > 0

        if (!hayCola) try {
            val r = chain.proceed(req)
            EstadoConexion.sinConexion.value = false
            if (esLectura && r.isSuccessful) {
                p.edit().putString("get:${req.url}", r.peekBody(Long.MAX_VALUE).string()).apply()
            }
            if (!(esLectura && r.code >= 500)) return r
            r.close()
        } catch (e: IOException) {
            EstadoConexion.sinConexion.value = true
            if (!propia && !esLectura) throw e
        }

        if (esLectura) {
            val guardado = p.getString("get:${req.url}", null)
                ?: throw IOException("Sin datos guardados")
            return responder(req, 200, guardado)
        }
        return encolar(req, p)
    }

    /** Sin red solo se permite iniciar sesión con una cuenta que ya entró en este teléfono. */
    private fun usuarios(chain: Interceptor.Chain, p: SharedPreferences): Response {
        val req = chain.request()
        if (!req.url.encodedPath.endsWith("/login")) {
            val r = chain.proceed(req)
            if (req.method == "PUT" && r.isSuccessful) {
                val e = p.edit()
                p.all.keys.filter { it.startsWith("login:") }.forEach { e.remove(it) }
                e.apply()
            }
            return r
        }
        val datos = JsonParser.parseString(texto(req)).asJsonObject
        val correo = datos["correo"].asString
        val clave = PBEKeySpec(datos["contrasena"].asString.toCharArray(), correo.toByteArray(), 20000, 256)
        val hash = Base64.encodeToString(
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(clave).encoded, Base64.NO_WRAP
        )
        return try {
            chain.proceed(req).also {
                if (it.isSuccessful) p.edit()
                    .putString("login:$correo", "$hash\n${it.peekBody(Long.MAX_VALUE).string()}").apply()
            }
        } catch (e: IOException) {
            val partes = p.getString("login:$correo", null)?.split("\n", limit = 2)
            if (partes == null || partes[0] != hash) throw e
            EstadoConexion.sinConexion.value = true
            responder(req, 200, partes[1])
        }
    }

    private fun cola(): JsonArray =
        JsonParser.parseString(prefs?.getString("cola", "[]") ?: "[]").asJsonArray

    private fun guardarCola(c: JsonArray) {
        prefs?.edit()?.putString("cola", c.toString())?.commit()
        EstadoConexion.pendientes.intValue = c.size()
    }

    private fun texto(req: Request): String =
        Buffer().also { req.body?.writeTo(it) }.readUtf8()

    private fun responder(req: Request, codigo: Int, cuerpo: String) = Response.Builder()
        .request(req).protocol(Protocol.HTTP_1_1).code(codigo).message("OK")
        .body(cuerpo.toResponseBody(JSON)).build()

    private fun sincronizar(chain: Interceptor.Chain, p: SharedPreferences) {
        val c = cola()
        var enviados = 0
        while (c.size() > 0) {
            val op = c[0].asJsonObject
            var url = op["url"].asString
            val cuerpo = JsonParser.parseString(op["body"].asString.ifEmpty { "{}" }).asJsonObject
            // Cambia los ids temporales por los que entregó el servidor.
            Regex("/(-\\d+)$").find(url)?.let { m ->
                val real = p.getLong("id:${m.groupValues[1]}", 0)
                if (real > 0) url = url.removeSuffix(m.groupValues[1]) + real
            }
            cuerpo["alumnoId"]?.asLong?.let { id ->
                if (id < 0) cuerpo.addProperty("alumnoId", p.getLong("id:$id", id))
            }
            val metodo = op["method"].asString
            val body = if (metodo == "DELETE") null else cuerpo.toString().toRequestBody(JSON)
            try {
                chain.proceed(Request.Builder().url(url).method(metodo, body).build()).use { r ->
                    if (r.code >= 500) return
                    if (!r.isSuccessful) EstadoConexion.rechazados.intValue++
                    else if (metodo == "POST") {
                        val real = JsonParser.parseString(r.body!!.string()).asJsonObject["id"].asLong
                        p.edit().putLong("id:${op["temp"].asLong}", real).commit()
                    }
                }
            } catch (e: IOException) {
                return
            }
            c.remove(0)
            guardarCola(c)
            enviados++
        }
        if (enviados > 0) EstadoConexion.version.intValue++
    }

    /** Guarda el cambio en la cola y lo refleja en las listas guardadas. */
    private fun encolar(req: Request, p: SharedPreferences): Response {
        val body = texto(req)
        val partes = req.url.pathSegments
        val col = partes[1]
        val temp = -System.currentTimeMillis()
        val dato = JsonParser.parseString(body.ifEmpty { "{}" }).asJsonObject
        if (col == "rubricas" && dato.has("criterios")) {
            dato.addProperty("puntajeMaximo", dato["criterios"].asJsonArray.sumOf { c ->
                c.asJsonObject["niveles"].asJsonArray.maxOf { it.asJsonObject["puntaje"].asInt }
            })
        }
        val listas = p.all.keys.filter { it.startsWith("get:") && it.contains("/api/$col?") }
        fun leer(k: String) = JsonParser.parseString(p.getString(k, "[]")).asJsonArray
        fun guardar(k: String, a: JsonArray) = p.edit().putString(k, a.toString()).commit()
        var respuesta = dato

        if (req.method == "POST") {
            dato.addProperty("id", temp)
            var dueno = dato["propietario"]?.asString
            if (col == "calificaciones") {
                dato.addProperty("fecha", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
                val alumno = dato["alumnoId"].asLong
                dueno = p.all.keys.filter { it.startsWith("get:") && it.contains("/api/alumnos?") }
                    .firstOrNull { k -> leer(k).any { it.asJsonObject["id"].asLong == alumno } }
                    ?.let { HttpUrlTexto(it).queryParameter }
            }
            val url = req.url.newBuilder().addQueryParameter("propietario", dueno ?: "").build()
            val k = "get:$url"
            guardar(k, leer(k).apply { add(dato) })
        } else {
            val id = partes.last().toLong()
            listas.forEach { k ->
                val a = leer(k)
                for (i in a.size() - 1 downTo 0) {
                    val o = a[i].asJsonObject
                    if (o["id"].asLong != id) continue
                    if (req.method == "DELETE") a.remove(i)
                    else {
                        dato.entrySet().filter { it.key != "propietario" && it.key != "alumnoId" }
                            .forEach { o.add(it.key, it.value) }
                        respuesta = o
                    }
                }
                guardar(k, a)
            }
            if (req.method == "DELETE" && col == "alumnos") {
                p.all.keys.filter { it.contains("/api/calificaciones?") }.forEach { k ->
                    val a = leer(k)
                    for (i in a.size() - 1 downTo 0) if (a[i].asJsonObject["alumnoId"].asLong == id) a.remove(i)
                    guardar(k, a)
                }
            }
        }
        guardarCola(cola().apply {
            add(JsonObject().apply {
                addProperty("method", req.method)
                addProperty("url", req.url.toString())
                addProperty("body", body)
                addProperty("temp", temp)
            })
        })
        return if (req.method == "DELETE") responder(req, 204, "")
        else responder(req, 200, respuesta.toString())
    }

    private class HttpUrlTexto(clave: String) {
        val queryParameter = android.net.Uri.parse(clave.removePrefix("get:")).getQueryParameter("propietario")
    }
}
