package com.example.appprueba.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.CalificacionLogica
import com.example.appprueba.ui.components.CampoFormulario
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.CalificacionesViewModel
import com.example.appprueba.viewmodel.EvaluarRubricaViewModel

/** Una tarjeta por prueba, con la nota (o los botones para ponerla) de cada alumno. */
fun LazyListScope.seccionPruebas(vm: CalificacionesViewModel, evaluarVm: EvaluarRubricaViewModel) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoFormulario(
                valor = vm.nombrePrueba,
                onCambio = vm::onNombrePruebaCambio,
                etiqueta = "Nombre de la prueba",
                icono = Icons.Filled.Edit,
                error = vm.errorPrueba
            )
            Button(
                onClick = { vm.crearPrueba() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
            ) { Text("Crear prueba") }
            vm.errorGeneral?.let { Text(it, color = RojoError) }
        }
    }

    items(vm.pruebas, key = { it.nombre }) { prueba ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Blanco)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(prueba.nombre, color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
                CalificacionLogica.promedio(prueba.notas)?.let {
                    Text("Promedio del curso: ${CalificacionLogica.formatearNota(it)}")
                }
                vm.alumnos.forEach { alumno ->
                    val notas = prueba.notas.filter { it.alumnoId == alumno.id }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(alumno.nombre, modifier = Modifier.weight(1f))
                        if (notas.isEmpty()) {
                            TextButton(onClick = { vm.abrirDialogoNota(alumno, prueba.nombre) }) { Text("Nota") }
                            TextButton(onClick = { evaluarVm.abrir(alumno, vm.notas, prueba.nombre) }) { Text("Rúbrica") }
                        } else {
                            notas.forEach { nota ->
                                Text(
                                    CalificacionLogica.formatearNota(nota.nota),
                                    color = if (CalificacionLogica.aprobado(nota.nota)) VerdeInstitucional else RojoError,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
