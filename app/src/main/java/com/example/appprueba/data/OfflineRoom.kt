package com.example.appprueba.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/** Última copia que se recibió del servidor (alumnos, notas, rúbricas), guardada como JSON. */
@Entity(tableName = "cache_entrada")
data class CacheEntrada(
    @PrimaryKey val clave: String,
    val json: String
)

/** Un cambio hecho sin conexión que todavía no se envió. El orden de id es el orden de envío. */
@Entity(tableName = "pendientes")
data class PendienteEntrada(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val json: String
)

/** Datos para volver a entrar sin conexión. La contraseña nunca se guarda: solo su hash con sal. */
@Entity(tableName = "sesiones")
data class SesionEntrada(
    @PrimaryKey val correo: String,
    val usuarioId: Long,
    val nombre: String,
    val rol: String,
    val credencial: String
)

@Dao
interface OfflineDAO {

    @Query("SELECT json FROM cache_entrada WHERE clave = :clave")
    suspend fun leerCache(clave: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarCache(entrada: CacheEntrada)

    @Insert
    suspend fun encolar(entrada: PendienteEntrada)

    @Query("SELECT * FROM pendientes ORDER BY id ASC")
    suspend fun pendientes(): List<PendienteEntrada>

    @Query("UPDATE pendientes SET json = :json WHERE id = :id")
    suspend fun actualizarPendiente(id: Long, json: String)

    @Query("DELETE FROM pendientes WHERE id = :id")
    suspend fun quitarPendiente(id: Long)

    @Query("SELECT * FROM sesiones WHERE correo = :correo")
    suspend fun buscarSesion(correo: String): SesionEntrada?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarSesion(sesion: SesionEntrada)
}
