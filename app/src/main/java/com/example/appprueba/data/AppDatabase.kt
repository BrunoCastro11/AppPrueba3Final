package com.example.appprueba.data

import androidx.room.Database
import androidx.room.RoomDatabase

// Usuarios, alumnos y notas ya no se guardan aquí: viven en los microservicios (versión 6).
// Room solo conserva los documentos cargados desde el teléfono.
@Database(
    entities = [Documento::class],
    version = 6
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun documentoDao(): DocumentoDAO
}
