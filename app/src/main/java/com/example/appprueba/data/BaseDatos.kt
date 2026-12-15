package com.example.appprueba.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object BaseDatos {

    private val MIGRACION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `documentos` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`titulo` TEXT NOT NULL, " +
                    "`nombreArchivo` TEXT NOT NULL, " +
                    "`uri` TEXT NOT NULL, " +
                    "`fecha` TEXT NOT NULL, " +
                    "`propietario` TEXT NOT NULL)"
            )
        }
    }

    private val MIGRACION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DELETE FROM usuarios WHERE id NOT IN (SELECT MIN(id) FROM usuarios GROUP BY correo)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_usuarios_correo` ON `usuarios` (`correo`)")
        }
    }

    private val MIGRACION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `alumnos` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`nombre` TEXT NOT NULL, " +
                    "`propietario` TEXT NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `calificaciones` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`alumnoId` INTEGER NOT NULL, " +
                    "`evaluacion` TEXT NOT NULL, " +
                    "`nota` REAL NOT NULL, " +
                    "`comentario` TEXT NOT NULL, " +
                    "`fecha` TEXT NOT NULL, " +
                    "FOREIGN KEY(`alumnoId`) REFERENCES `alumnos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_calificaciones_alumnoId` ON `calificaciones` (`alumnoId`)")
        }
    }

    // Alumnos y notas pasan a calificaciones-service: se eliminan las tablas locales.
    private val MIGRACION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `calificaciones`")
            db.execSQL("DROP TABLE IF EXISTS `alumnos`")
        }
    }

    // Los usuarios pasan a usuarios-service: se elimina la tabla local.
    private val MIGRACION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `usuarios`")
        }
    }

    // Modo sin conexión: copia local de los datos, cola de cambios pendientes y sesión guardada.
    private val MIGRACION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `cache_entrada` (" +
                    "`clave` TEXT NOT NULL, " +
                    "`json` TEXT NOT NULL, " +
                    "PRIMARY KEY(`clave`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `pendientes` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`json` TEXT NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `sesiones` (" +
                    "`correo` TEXT NOT NULL, " +
                    "`usuarioId` INTEGER NOT NULL, " +
                    "`nombre` TEXT NOT NULL, " +
                    "`rol` TEXT NOT NULL, " +
                    "`credencial` TEXT NOT NULL, " +
                    "PRIMARY KEY(`correo`))"
            )
        }
    }

    @Volatile
    private var instancia: AppDatabase? = null

    fun obtener(context: Context): AppDatabase {
        return instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "rubricas.db"
            ).addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6, MIGRACION_6_7).build().also { instancia = it }
        }
    }
}
