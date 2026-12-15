package com.example.appprueba.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.BorradorCriterio
import com.example.appprueba.logic.ErroresCriterio
import com.example.appprueba.logic.RubricaLogica
import com.example.appprueba.network.RubricaDto
import com.example.appprueba.ui.components.CampoFormulario
import com.example.appprueba.ui.components.IndicadorCarga
import com.example.appprueba.ui.components.LocalAvisos
import com.example.appprueba.ui.components.TarjetaPendiente
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.RubricasViewModel

@Composable
fun PantallaRubricas(vm: RubricasViewModel) {
    val contexto = LocalContext.current
    val avisar = LocalAvisos.current

    vm.rubricaPorEliminar?.let { rubrica ->
        AlertDialog(
            onDismissRequest = { vm.cancelarEliminar() },
            title = { Text("Eliminar rúbrica") },
            text = {
                Text("¿Seguro que quieres eliminar \"${rubrica.nombre}\"? Las notas ya calificadas con ella conservan su detalle.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.confirmarEliminar {
                            avisar("Rúbrica eliminada")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RojoError)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelarEliminar() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (vm.formularioAbierto) {
        FormularioRubrica(
            vm = vm,
            onGuardada = { avisar("Rúbrica guardada") }
        )
    } else {
        ListaRubricas(vm)
    }
}

@Composable
private fun ListaRubricas(vm: RubricasViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Blanco)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rúbricas", color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Crea una rúbrica con criterios y niveles de logro. Luego úsala en la pestaña Calificar " +
                            "para evaluar a tus alumnos: la nota se calcula con el puntaje que marques.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = { vm.abrirNueva() },
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nueva rúbrica")
                    }
                }
            }
        }

        vm.errorGeneral?.let { error ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Blanco)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(error, color = RojoError, style = MaterialTheme.typography.bodyLarge)
                        Button(
                            onClick = { vm.reintentar() },
                            colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
                        ) {
                            Text("Reintentar")
                        }
                    }
                }
            }
        }

        if (vm.cargando) {
            item { IndicadorCarga("Cargando rúbricas...") }
        } else if (vm.rubricas.isEmpty() && vm.errorGeneral == null) {
            item { TarjetaPendiente("Todavía no tienes rúbricas. Crea la primera para comenzar a evaluar.") }
        } else {
            items(vm.rubricas, key = { it.id }) { rubrica ->
                TarjetaRubrica(
                    rubrica = rubrica,
                    expandida = vm.expandidoId == rubrica.id,
                    modifier = Modifier.animateItem(),
                    onAlternar = { vm.alternarExpandido(rubrica.id) },
                    onEditar = { vm.abrirEdicion(rubrica) },
                    onEliminar = { vm.pedirEliminar(rubrica) }
                )
            }
        }
    }
}

@Composable
fun TarjetaRubrica(
    rubrica: RubricaDto,
    expandida: Boolean,
    modifier: Modifier = Modifier,
    onAlternar: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 400)),
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAlternar),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VerdeInstitucional)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(rubrica.nombre, color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${rubrica.criterios.size} criterio(s) · ${rubrica.puntajeMaximo} puntos" +
                            if (rubrica.id < 0) " · sin sincronizar" else "",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                IconButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar rúbrica ${rubrica.nombre}", tint = VerdeInstitucional)
                }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar rúbrica ${rubrica.nombre}", tint = RojoError)
                }
            }

            AnimatedVisibility(
                visible = expandida,
                enter = fadeIn(animationSpec = tween(400)),
                exit = fadeOut(animationSpec = tween(200))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!rubrica.descripcion.isNullOrBlank()) {
                        Text(rubrica.descripcion, style = MaterialTheme.typography.bodyMedium)
                    }
                    rubrica.criterios.forEach { criterio ->
                        Column {
                            Text(criterio.nombre, color = VerdeInstitucional, style = MaterialTheme.typography.titleSmall)
                            Text(
                                criterio.niveles.joinToString(" · ") { "${it.nombre} (${it.puntaje} pts)" },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioRubrica(vm: RubricasViewModel, onGuardada: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Blanco)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (vm.rubricaEnEdicion == null) "Nueva rúbrica" else "Editar rúbrica",
                    color = VerdeInstitucional,
                    style = MaterialTheme.typography.titleMedium
                )
                CampoFormulario(
                    valor = vm.nombre,
                    onCambio = vm::onNombreCambio,
                    etiqueta = "Nombre de la rúbrica",
                    icono = Icons.Filled.CheckCircle,
                    error = vm.errores.nombre
                )
                CampoFormulario(
                    valor = vm.descripcion,
                    onCambio = vm::onDescripcionCambio,
                    etiqueta = "Descripción (opcional)",
                    icono = Icons.Filled.Create,
                    error = vm.errores.descripcion
                )
            }
        }

        vm.criterios.forEachIndexed { indice, criterio ->
            EditorCriterio(
                indice = indice,
                criterio = criterio,
                errores = vm.errores.porCriterio.getOrNull(indice),
                puedeQuitar = vm.criterios.size > 1,
                vm = vm
            )
        }

        vm.errores.criterios?.let { Text(it, color = RojoError, style = MaterialTheme.typography.bodyMedium) }

        if (vm.criterios.size < RubricaLogica.MAX_CRITERIOS) {
            TextButton(onClick = { vm.agregarCriterio() }) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = VerdeInstitucional)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Agregar criterio", color = VerdeInstitucional)
            }
        }

        Text(
            "Puntaje máximo: ${RubricaLogica.puntajeMaximoBorrador(vm.criterios)} puntos",
            style = MaterialTheme.typography.titleSmall
        )

        vm.errorGeneral?.let { Text(it, color = RojoError, style = MaterialTheme.typography.bodyMedium) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.guardar(onGuardada) },
                enabled = !vm.ocupado,
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
            ) {
                Text(if (vm.ocupado) "Guardando..." else "Guardar rúbrica")
            }
            TextButton(onClick = { vm.cerrarFormulario() }) {
                Text("Cancelar")
            }
        }
    }
}

@Composable
private fun EditorCriterio(
    indice: Int,
    criterio: BorradorCriterio,
    errores: ErroresCriterio?,
    puedeQuitar: Boolean,
    vm: RubricasViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Blanco)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Criterio ${indice + 1}",
                    color = VerdeInstitucional,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                if (puedeQuitar) {
                    TextButton(onClick = { vm.quitarCriterio(indice) }) {
                        Text("Quitar criterio", color = RojoError)
                    }
                }
            }

            CampoFormulario(
                valor = criterio.nombre,
                onCambio = { vm.onNombreCriterioCambio(indice, it) },
                etiqueta = "Nombre del criterio",
                icono = Icons.Filled.Star,
                error = errores?.nombre
            )

            criterio.niveles.forEachIndexed { j, nivel ->
                val nivelConError = errores?.niveles != null &&
                    (nivel.nombre.isBlank() || RubricaLogica.validarPuntaje(nivel.puntaje) != null)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nivel.nombre,
                        onValueChange = { vm.onNombreNivelCambio(indice, j, it) },
                        label = { Text("Nivel ${j + 1}") },
                        singleLine = true,
                        isError = nivelConError,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = nivel.puntaje,
                        onValueChange = { vm.onPuntajeNivelCambio(indice, j, it) },
                        label = { Text("Puntos") },
                        singleLine = true,
                        isError = nivelConError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    if (criterio.niveles.size > RubricaLogica.MIN_NIVELES) {
                        IconButton(onClick = { vm.quitarNivel(indice, j) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Quitar nivel ${j + 1} del criterio ${indice + 1}",
                                tint = RojoError
                            )
                        }
                    }
                }
            }

            errores?.niveles?.let { Text(it, color = RojoError, style = MaterialTheme.typography.bodySmall) }

            if (criterio.niveles.size < RubricaLogica.MAX_NIVELES) {
                TextButton(onClick = { vm.agregarNivel(indice) }) {
                    Text("Agregar nivel", color = VerdeInstitucional)
                }
            }
        }
    }
}
