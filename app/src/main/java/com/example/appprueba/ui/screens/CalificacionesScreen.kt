package com.example.appprueba.ui.screens

import com.example.appprueba.viewmodel.FotoAlumnoViewModel
import com.example.appprueba.ui.components.AvatarAlumno
import androidx.compose.runtime.LaunchedEffect
import com.example.appprueba.ui.theme.VerdeClaro
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.CalificacionLogica
import com.example.appprueba.network.AlumnoDto
import com.example.appprueba.network.CalificacionDto
import com.example.appprueba.ui.components.CampoFormulario
import com.example.appprueba.ui.components.LocalAvisos
import com.example.appprueba.ui.components.IndicadorCarga
import com.example.appprueba.ui.components.TarjetaPendiente
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.Dorado
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.CalificacionesViewModel
import com.example.appprueba.viewmodel.EvaluarRubricaViewModel


@Composable
fun PantallaCalificar(
    vm: CalificacionesViewModel,
    evaluarVm: EvaluarRubricaViewModel,
    fotoVm: FotoAlumnoViewModel
) {
    val contexto = LocalContext.current
    val avisar = LocalAvisos.current

    // Las fotos guardadas se leen cada vez que cambia la lista de alumnos.
    LaunchedEffect(vm.alumnos) { fotoVm.cargar(vm.alumnos) }

    fotoVm.alumnoEnFoto?.let { alumno -> DialogoFotoAlumno(vm = fotoVm, alumno = alumno) }

    vm.alumnoParaNota?.let { alumno ->
        DialogoNota(
            vm = vm,
            alumno = alumno,
            onGuardada = { avisar("Nota guardada") }
        )
    }

    if (evaluarVm.alumno != null) {
        DialogoEvaluarRubrica(
            vm = evaluarVm,
            onGuardada = {
                vm.actualizar()
                avisar("Nota guardada con rúbrica")
            }
        )
    }

    vm.alumnoEnEdicion?.let { alumno ->
        DialogoEditarAlumno(
            vm = vm,
            alumno = alumno,
            onGuardado = { avisar("Alumno actualizado") }
        )
    }

    vm.alumnoPorEliminar?.let { alumno ->
        AlertDialog(
            onDismissRequest = { vm.cancelarEliminarAlumno() },
            title = { Text("Eliminar alumno") },
            text = { Text("¿Seguro que quieres eliminar a \"${alumno.nombre}\" y todas sus notas? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.confirmarEliminarAlumno {
                            avisar("Alumno eliminado")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RojoError)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelarEliminarAlumno() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Por alumno", true to "Por prueba").forEach { (porPrueba, texto) ->
                    FilterChip(
                        selected = vm.verPorPrueba == porPrueba,
                        onClick = { vm.cambiarVista(porPrueba) },
                        label = { Text(texto) }
                    )
                }
            }
        }

        if (vm.verPorPrueba) {
            seccionPruebas(vm, evaluarVm)
        } else {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Blanco),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Nuevo alumno", color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
                    CampoFormulario(
                        valor = vm.nombreNuevo,
                        onCambio = vm::onNombreCambio,
                        etiqueta = "Nombre del alumno",
                        icono = Icons.Filled.Person,
                        error = vm.errorNombre
                    )
                    Button(
                        onClick = {
                            vm.agregarAlumno {
                                avisar("Alumno agregado")
                            }
                        },
                        enabled = !vm.ocupado,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
                    ) {
                        Text("Agregar alumno")
                    }
                }
            }
        }

        vm.errorGeneral?.let { mensaje ->
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        mensaje,
                        color = RojoError,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { vm.reintentar() }) { Text("Reintentar") }
                }
            }
        }

        if (vm.cargando) {
            item { IndicadorCarga("Cargando alumnos...") }
        } else if (vm.alumnos.isEmpty() && vm.errorGeneral == null) {
            item { TarjetaPendiente("Todavía no hay alumnos. Agrega uno para comenzar a calificar.") }
        } else {
            items(vm.alumnos, key = { it.id }) { alumno ->
                TarjetaAlumno(
                    alumno = alumno,
                    notas = vm.notasDe(alumno.id),
                    expandido = vm.expandidoId == alumno.id,
                    rutaFoto = fotoVm.fotos[alumno.id],
                    modifier = Modifier.animateItem(),
                    onFoto = { fotoVm.abrir(alumno) },
                    onAlternar = { vm.alternarExpandido(alumno.id) },
                    onAgregarNota = { vm.abrirDialogoNota(alumno) },
                    onEvaluarConRubrica = { evaluarVm.abrir(alumno, vm.notas) },
                    onEditarAlumno = { vm.abrirDialogoEditarAlumno(alumno) },
                    onEliminarAlumno = { vm.pedirEliminarAlumno(alumno) },
                    onEditarNota = { nota -> vm.abrirDialogoEditarNota(nota) },
                    onEliminarNota = { nota -> vm.eliminarNota(nota) }
                )
            }
        }
        }
    }
}

@Composable
fun TarjetaAlumno(
    alumno: AlumnoDto,
    notas: List<CalificacionDto>,
    expandido: Boolean,
    rutaFoto: String?,
    modifier: Modifier = Modifier,
    onFoto: () -> Unit,
    onAlternar: () -> Unit,
    onAgregarNota: () -> Unit,
    onEvaluarConRubrica: () -> Unit,
    onEditarAlumno: () -> Unit,
    onEliminarAlumno: () -> Unit,
    onEditarNota: (CalificacionDto) -> Unit,
    onEliminarNota: (CalificacionDto) -> Unit
) {
    val promedio = CalificacionLogica.promedio(notas)

    val colorPromedio by animateColorAsState(
        targetValue = when {
            promedio == null -> Color.Gray
            CalificacionLogica.aprobado(promedio) -> VerdeInstitucional
            else -> RojoError
        },
        animationSpec = tween(durationMillis = 400),
        label = "Color promedio ${alumno.nombre}"
    )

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
                // Foto del alumno (o su inicial). Al tocarla se abre la ventana para cambiarla.
                AvatarAlumno(
                    nombre = alumno.nombre,
                    ruta = rutaFoto,
                    tamano = 48.dp,
                    modifier = Modifier.clickable(onClickLabel = "Cambiar foto de ${alumno.nombre}", onClick = onFoto),
                    mostrarAgregar = true
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(alumno.nombre, color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (alumno.id < 0) "${notas.size} evaluación(es) · sin sincronizar" else "${notas.size} evaluación(es)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                // El promedio va en una etiqueta del color de aprobación.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorPromedio.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (promedio == null) "Sin notas" else CalificacionLogica.formatearNota(promedio),
                        color = colorPromedio,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            AnimatedVisibility(
                visible = expandido,
                enter = fadeIn(animationSpec = tween(400)),
                exit = fadeOut(animationSpec = tween(200))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.height(8.dp))

                    if (notas.isEmpty()) {
                        Text("Todavía no hay notas para este alumno.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        notas.forEach { nota ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${nota.evaluacion}: ${CalificacionLogica.formatearNota(nota.nota)}",
                                        color = if (CalificacionLogica.aprobado(nota.nota)) VerdeInstitucional else RojoError,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (nota.comentario.isNotBlank()) {
                                        Text(nota.comentario, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (nota.rubricaNombre != null) {
                                        Text(
                                            "Rúbrica: ${nota.rubricaNombre} · ${nota.puntajeObtenido ?: 0}/${nota.puntajeMaximo ?: 0} pts",
                                            color = VerdeInstitucional,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if ((nota.puntajeMaximo ?: 0) > 0) {
                                            LinearProgressIndicator(
                                                progress = { (nota.puntajeObtenido ?: 0).toFloat() / (nota.puntajeMaximo ?: 1) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = VerdeInstitucional,
                                                trackColor = VerdeClaro
                                            )
                                        }
                                        if (!nota.detalle.isNullOrBlank()) {
                                            Text(nota.detalle, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Text(
                                        if (nota.id < 0) "${nota.fecha} · sin sincronizar" else nota.fecha,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                // Una nota calculada con rúbrica no se edita a mano: se elimina y se vuelve a evaluar.
                                if (nota.rubricaNombre == null) {
                                    IconButton(onClick = { onEditarNota(nota) }) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Editar nota ${nota.evaluacion}",
                                            tint = VerdeInstitucional
                                        )
                                    }
                                }
                                IconButton(onClick = { onEliminarNota(nota) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Eliminar nota ${nota.evaluacion}",
                                        tint = RojoError
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onEvaluarConRubrica,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Dorado, contentColor = VerdeInstitucional)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Evaluar con rúbrica")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onAgregarNota,
                            colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Agregar nota")
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onEditarAlumno) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Editar alumno ${alumno.nombre}",
                                tint = VerdeInstitucional
                            )
                        }
                        TextButton(onClick = onEliminarAlumno) {
                            Text("Eliminar alumno", color = RojoError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DialogoNota(
    vm: CalificacionesViewModel,
    alumno: AlumnoDto,
    onGuardada: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { vm.cerrarDialogoNota() },
        title = { Text(if (vm.notaEnEdicion == null) "Nota para ${alumno.nombre}" else "Editar nota de ${alumno.nombre}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CampoFormulario(
                    valor = vm.evaluacion,
                    onCambio = vm::onEvaluacionCambio,
                    etiqueta = "Evaluación (ej: Prueba 1)",
                    icono = Icons.Filled.Edit,
                    error = vm.errorEvaluacion
                )
                CampoFormulario(
                    valor = vm.notaTexto,
                    onCambio = vm::onNotaCambio,
                    etiqueta = "Nota (1,0 a 7,0)",
                    icono = Icons.Filled.Star,
                    error = vm.errorNota,
                    teclado = KeyboardType.Decimal
                )
                CampoFormulario(
                    valor = vm.comentario,
                    onCambio = vm::onComentarioCambio,
                    etiqueta = "Comentario (opcional)",
                    icono = Icons.Filled.Create,
                    error = vm.errorComentario
                )
                vm.errorGeneral?.let { Text(it, color = RojoError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.guardarNota(onGuardada) },
                enabled = !vm.ocupado,
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.cerrarDialogoNota() }) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun DialogoEditarAlumno(
    vm: CalificacionesViewModel,
    alumno: AlumnoDto,
    onGuardado: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { vm.cerrarDialogoEditarAlumno() },
        title = { Text("Editar a ${alumno.nombre}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CampoFormulario(
                    valor = vm.nombreEdicion,
                    onCambio = vm::onNombreEdicionCambio,
                    etiqueta = "Nombre del alumno",
                    icono = Icons.Filled.Person,
                    error = vm.errorNombreEdicion
                )
                vm.errorGeneral?.let { Text(it, color = RojoError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.guardarAlumno(onGuardado) },
                enabled = !vm.ocupado,
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.cerrarDialogoEditarAlumno() }) {
                Text("Cancelar")
            }
        }
    )
}
