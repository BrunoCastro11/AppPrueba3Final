package com.example.appprueba.data

import androidx.room.Database
import androidx.room.RoomDatabase

// Los datos viven en los microservicios. Room guarda los documentos del teléfono y, para el modo sin
// conexión, la copia local, la cola de cambios pendientes y la sesión (versión 7).
@Database(
    entities = [Documento::class, CacheEntrada::class, PendienteEntrada::class, SesionEntrada::class],
    version = 7
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun documentoDao(): DocumentoDAO

    abstract fun offlineDao(): OfflineDAO
}
