package com.example.appprueba.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.CalificacionLogica
import com.example.appprueba.ui.components.CampoFormulario
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.EvaluarRubricaViewModel

/** Ventana para calificar a un alumno con una rúbrica: marca un nivel por criterio y la nota se calcula sola. */
@Composable
fun DialogoEvaluarRubrica(vm: EvaluarRubricaViewModel, onGuardada: () -> Unit) {
    val alumno = vm.alumno ?: return
    val colorRadio = RadioButtonDefaults.colors(selectedColor = VerdeInstitucional)

    AlertDialog(
        onDismissRequest = { vm.cerrar() },
        title = { Text("Evaluar a ${alumno.nombre}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    vm.cargando -> Text("Cargando rúbricas...", style = MaterialTheme.typography.bodyLarge)
                    vm.rubricas.isEmpty() -> {
                        if (vm.errorGeneral == null) {
                            Text(
                                "Todavía no tienes rúbricas. Crea una en la pestaña Rúbricas.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    else -> {
                        Text("Elige la rúbrica", color = VerdeInstitucional, style = MaterialTheme.typography.titleSmall)
                        vm.rubricas.forEach { rubrica ->
                            val elegida = vm.rubricaElegida?.id == rubrica.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(selected = elegida, onClick = { vm.elegirRubrica(rubrica) }, role = Role.RadioButton)
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = elegida, onClick = null, colors = colorRadio)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(rubrica.nombre, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${rubrica.criterios.size} criterio(s) · ${rubrica.puntajeMaximo} puntos",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        val elegida = vm.rubricaElegida
                        if (elegida != null) {
                            CampoFormulario(
                                valor = vm.evaluacion,
                                onCambio = vm::onEvaluacionCambio,
                                etiqueta = "Nombre de la evaluación",
                                icono = Icons.Filled.Edit,
                                error = vm.errorEvaluacion
                            )

                            elegida.criterios.forEachIndexed { i, criterio ->
                                Text(criterio.nombre, color = VerdeInstitucional, style = MaterialTheme.typography.titleSmall)
                                criterio.niveles.forEachIndexed { j, nivel ->
                                    val marcado = vm.seleccion[i] == j
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .selectable(selected = marcado, onClick = { vm.elegirNivel(i, j) }, role = Role.RadioButton),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = marcado, onClick = null, colors = colorRadio)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("${nivel.nombre} (${nivel.puntaje} pts)", style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }

                            CampoFormulario(
                                valor = vm.comentario,
                                onCambio = vm::onComentarioCambio,
                                etiqueta = "Comentario (opcional)",
                                icono = Icons.Filled.Create,
                                error = vm.errorComentario
                            )

                            if (vm.completa) {
                                Text(
                                    "Puntaje: ${vm.puntajeObtenido} de ${vm.puntajeMaximo}",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "Nota: ${CalificacionLogica.formatearNota(vm.nota)}",
                                    color = if (CalificacionLogica.aprobado(vm.nota)) VerdeInstitucional else RojoError,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            } else {
                                Text(
                                    "Marca un nivel en cada criterio para ver la nota.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                vm.errorGeneral?.let { Text(it, color = RojoError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.guardar(onGuardada) },
                enabled = !vm.ocupado && vm.completa,
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
            ) {
                Text(if (vm.ocupado) "Guardando..." else "Guardar nota")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.cerrar() }) {
                Text("Cancelar")
            }
        }
    )
}
