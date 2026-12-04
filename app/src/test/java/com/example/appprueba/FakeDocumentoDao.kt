package com.example.appprueba

import com.example.appprueba.data.Documento
import com.example.appprueba.data.DocumentoDAO

/** DAO falso en memoria: solo existe en test/. Imita el orden y el filtro de las consultas de Room. */
class FakeDocumentoDao : DocumentoDAO {

    val almacen = mutableListOf<Documento>()
    private var siguienteId = 1

    override suspend fun insertar(documento: Documento) {
        almacen.add(documento.copy(id = siguienteId++))
    }

    override suspend fun listar(correo: String): List<Documento> =
        almacen.filter { it.propietario == correo }.sortedByDescending { it.id }

    override suspend fun eliminar(id: Int) {
        almacen.removeAll { it.id == id }
    }
}
