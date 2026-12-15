package com.example.appprueba.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.appprueba.logic.FotoLogica
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Convierte la imagen que entrega la cámara o la galería en una foto cuadrada, derecha y liviana,
 * y la guarda en el almacenamiento interno de la app (carpeta privada, otras apps no pueden verla).
 */
object ProcesadorFoto {

    /** Archivo donde la cámara deja la foto antes de procesarla (carpeta temporal del caché). */
    fun archivoTemporal(contexto: Context): File {
        val carpeta = File(contexto.cacheDir, "camara").apply { mkdirs() }
        return File(carpeta, "foto_temp.jpg")
    }

    fun eliminarTemporal(contexto: Context) {
        runCatching { archivoTemporal(contexto).delete() }
    }

    fun eliminar(ruta: String) {
        runCatching { File(ruta).delete() }
    }

    /** Devuelve la ruta de la foto guardada, o null si no se pudo procesar (el error se muestra al usuario). */
    suspend fun guardar(contexto: Context, origen: Uri): String? = withContext(Dispatchers.IO) {
        try {
            procesar(contexto, origen)
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    private fun procesar(contexto: Context, origen: Uri): String? {
        val resolver = contexto.contentResolver

        // 1) Medir la imagen sin cargarla en memoria.
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, medidas) }
        if (medidas.outWidth <= 0 || medidas.outHeight <= 0) return null

        // 2) Leerla ya reducida.
        val lectura = BitmapFactory.Options().apply {
            inSampleSize = FotoLogica.factorMuestreo(medidas.outWidth, medidas.outHeight, FotoLogica.LADO_FINAL)
        }
        val original = resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, lectura) }
            ?: return null

        // 3) Enderezarla según los datos EXIF (las fotos de cámara suelen venir giradas).
        val orientacion = resolver.openInputStream(origen)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val grados = FotoLogica.gradosDesdeOrientacion(orientacion)
        val derecha = if (grados == 0) original else {
            val giro = Matrix().apply { postRotate(grados.toFloat()) }
            Bitmap.createBitmap(original, 0, 0, original.width, original.height, giro, true)
        }

        // 4) Recortar un cuadrado centrado y dejarlo en el tamaño final.
        val (x, y, lado) = FotoLogica.recorteCuadrado(derecha.width, derecha.height)
        val cuadrada = Bitmap.createBitmap(derecha, x, y, lado, lado)
        val final = if (lado > FotoLogica.LADO_FINAL) {
            Bitmap.createScaledBitmap(cuadrada, FotoLogica.LADO_FINAL, FotoLogica.LADO_FINAL, true)
        } else cuadrada

        // 5) Guardar como JPEG en el almacenamiento interno.
        val carpeta = File(contexto.filesDir, "fotos").apply { mkdirs() }
        val archivo = File(carpeta, FotoLogica.nombreArchivo(System.currentTimeMillis()))
        val guardada = FileOutputStream(archivo).use { salida ->
            final.compress(Bitmap.CompressFormat.JPEG, FotoLogica.CALIDAD_JPEG, salida)
        }
        return if (guardada) archivo.absolutePath else null
    }
}
