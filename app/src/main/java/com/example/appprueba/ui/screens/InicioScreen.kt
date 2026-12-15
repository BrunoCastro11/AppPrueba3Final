package com.example.appprueba.ui.screens

import com.example.appprueba.viewmodel.FotoAlumnoViewModel
import com.example.appprueba.viewmodel.SincronizacionViewModel
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeOscuro
import com.example.appprueba.ui.components.TarjetaDato
import com.example.appprueba.ui.components.BannerSincronizacion
import com.example.appprueba.logic.CalificacionLogica
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import android.Manifest
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.appprueba.ui.components.LocalAvisos
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.appprueba.ui.theme.DoradoClaro
import com.example.appprueba.ui.theme.VerdeClaro
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.appprueba.BienvenidaActivity
import com.example.appprueba.EditarActivity
import com.example.appprueba.ui.components.TarjetaFeriados
import com.example.appprueba.viewmodel.CalificacionesViewModel
import com.example.appprueba.viewmodel.DocumentosViewModel
import com.example.appprueba.viewmodel.EvaluarRubricaViewModel
import com.example.appprueba.viewmodel.FeriadosViewModel
import com.example.appprueba.viewmodel.InicioViewModel
import com.example.appprueba.viewmodel.RubricasViewModel
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.Dorado
import com.example.appprueba.ui.theme.VerdeInstitucional

const val NUMERO_SOPORTE = "+5691234556"

@Composable
fun PantallaInicio(
    vm: InicioViewModel,
    documentosVm: DocumentosViewModel,
    calificacionesVm: CalificacionesViewModel,
    rubricasVm: RubricasViewModel,
    evaluarVm: EvaluarRubricaViewModel,
    feriadosVm: FeriadosViewModel,
    sincronizacionVm: SincronizacionViewModel,
    fotoVm: FotoAlumnoViewModel
) {
    val contexto = LocalContext.current
    val servicio = sincronizacionVm.servicio

    // Cuando una sincronización cambia datos, las listas se vuelven a pedir.
    if (servicio != null) {
        LaunchedEffect(servicio.version) {
            if (servicio.version > 0) {
                calificacionesVm.actualizar()
                rubricasVm.actualizar()
            }
        }
    }

    val lanzadorEditar = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) {
            resultado.data?.getStringExtra("nombre")?.let { vm.actualizarNombre(it) }
        }
    }

    val titulo = when (vm.seccion) {
        "documentos" -> "Documentos"
        "calificar" -> "Calificar alumnos"
        "rubricas" -> "Rúbricas"
        else -> "Inicio"
    }

    // Avisos breves (Snackbar) que las pantallas de cada sección pueden pedir con LocalAvisos.
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val mostrarAviso: (String) -> Unit = { texto ->
        alcance.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(texto)
        }
    }

    CompositionLocalProvider(LocalAvisos provides mostrarAviso) {
    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbar) { datos ->
                Snackbar(
                    snackbarData = datos,
                    containerColor = VerdeInstitucional,
                    contentColor = Blanco,
                    actionColor = Dorado
                )
            }
        },
        topBar = {
            Column {
            BarraSuperior(
                titulo = titulo,
                onInicio = { vm.irA("inicio") },
                onEditar = {
                    val intent = Intent(contexto, EditarActivity::class.java)
                    intent.putExtra("id", vm.id)
                    intent.putExtra("correo", vm.correo)
                    intent.putExtra("nombre", vm.nombre)
                    lanzadorEditar.launch(intent)
                },
                onCerrarSesion = {
                    // Vuelve a la bienvenida y borra las pantallas anteriores.
                    val intent = Intent(contexto, BienvenidaActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    contexto.startActivity(intent)
                }
            )
            if (servicio != null) {
                BannerSincronizacion(
                    servicio = servicio,
                    onSincronizar = { sincronizacionVm.sincronizarAhora() },
                    onDescartar = { sincronizacionVm.descartarAviso() }
                )
            }
            }
        },
        bottomBar = {
            BarraInferior(seccion = vm.seccion, onSeleccion = { vm.irA(it) })
        }
    ) { relleno ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(16.dp)
        ) {
            Crossfade(
                targetState = vm.seccion,
                animationSpec = tween(durationMillis = 300),
                label = "Cambio de sección"
            ) { seccionActual ->
                when (seccionActual) {
                    "documentos" -> PantallaDocumentos(documentosVm)
                    "calificar" -> PantallaCalificar(calificacionesVm, evaluarVm, fotoVm)
                    "rubricas" -> PantallaRubricas(rubricasVm)
                    else -> VistaBienvenida(
                        nombre = vm.nombre,
                        rol = vm.rol,
                        alumnos = calificacionesVm.alumnos.size,
                        notas = calificacionesVm.notas.size,
                        rubricas = rubricasVm.rubricas.size,
                        promedio = CalificacionLogica.promedio(calificacionesVm.notas),
                        feriadosVm = feriadosVm,
                        onIr = { vm.irA(it) }
                    )
                }
            }
        }
    }
    }
}

@Composable
fun BarraSuperior(
    titulo: String,
    onInicio: () -> Unit,
    onEditar: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(VerdeOscuro, VerdeInstitucional)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = titulo,
            color = Blanco,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onInicio) {
            Icon(Icons.Filled.Home, contentDescription = "Ir al inicio", tint = Blanco)
        }
        IconButton(onClick = onEditar) {
            Icon(Icons.Filled.Edit, contentDescription = "Editar datos de usuario", tint = Blanco)
        }
        IconButton(onClick = onCerrarSesion) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión", tint = Dorado)
        }
    }
}

@Composable
fun BarraInferior(seccion: String, onSeleccion: (String) -> Unit) {
    val colores = NavigationBarItemDefaults.colors(
        selectedIconColor = VerdeInstitucional,
        selectedTextColor = Dorado,
        indicatorColor = Dorado,
        unselectedIconColor = Blanco,
        unselectedTextColor = Blanco
    )

    NavigationBar(containerColor = VerdeInstitucional) {
        NavigationBarItem(
            selected = seccion == "inicio",
            onClick = { onSeleccion("inicio") },
            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
            label = { Text("Inicio") },
            colors = colores
        )
        NavigationBarItem(
            selected = seccion == "documentos",
            onClick = { onSeleccion("documentos") },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text("Documentos") },
            colors = colores
        )
        NavigationBarItem(
            selected = seccion == "calificar",
            onClick = { onSeleccion("calificar") },
            icon = { Icon(Icons.Filled.Star, contentDescription = null) },
            label = { Text("Calificar") },
            colors = colores
        )
        NavigationBarItem(
            selected = seccion == "rubricas",
            onClick = { onSeleccion("rubricas") },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
            label = { Text("Rúbricas") },
            colors = colores
        )
    }
}

@Composable
fun VistaBienvenida(
    nombre: String,
    rol: String,
    alumnos: Int,
    notas: Int,
    rubricas: Int,
    promedio: Double?,
    feriadosVm: FeriadosViewModel,
    onIr: (String) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Encabezado con degradado institucional, inicial del nombre y rol.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.horizontalGradient(listOf(VerdeInstitucional, VerdeOscuro)))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Dorado),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        nombre.trim().take(1).uppercase().ifEmpty { "R" },
                        color = VerdeOscuro,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Hola,", color = Dorado, style = MaterialTheme.typography.titleMedium)
                    Text(
                        nombre.trim().substringBefore(" ").ifEmpty { "bienvenido/a" },
                        color = Blanco,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        if (rol == "INSTRUCTOR") "Instructor" else "Docente",
                        color = Blanco,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Blanco.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Resumen de lo que hay guardado.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaDato(alumnos.toString(), "Alumnos", Icons.Filled.Person, Modifier.weight(1f))
            TarjetaDato(notas.toString(), "Notas", Icons.Filled.Star, Modifier.weight(1f))
            TarjetaDato(rubricas.toString(), "Rúbricas", Icons.Filled.CheckCircle, Modifier.weight(1f))
        }

        if (promedio != null) {
            val color = if (CalificacionLogica.aprobado(promedio)) VerdeInstitucional else RojoError
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Blanco),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Promedio general", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(CalificacionLogica.formatearNota(promedio), color = color, style = MaterialTheme.typography.headlineSmall)
                    }
                    LinearProgressIndicator(
                        progress = { ((promedio - 1.0) / 6.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = color,
                        trackColor = VerdeClaro
                    )
                }
            }
        }

        // Accesos rápidos.
        Text("Accesos rápidos", color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccesoRapido("Calificar", Icons.Filled.Star, Modifier.weight(1f)) { onIr("calificar") }
            AccesoRapido("Rúbricas", Icons.Filled.CheckCircle, Modifier.weight(1f)) { onIr("rubricas") }
            AccesoRapido("Documentos", Icons.Filled.Add, Modifier.weight(1f)) { onIr("documentos") }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DoradoClaro)
        ) {
            Text(
                "Todo funciona también sin conexión: los cambios se envían cuando vuelve la red.",
                modifier = Modifier.padding(16.dp),
                color = VerdeOscuro,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        TarjetaFeriados(feriadosVm)

        TarjetaSoporte()
    }
}

@Composable
private fun AccesoRapido(texto: String, icono: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = VerdeClaro)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icono, contentDescription = null, tint = VerdeInstitucional)
            Text(texto, color = VerdeOscuro, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun TarjetaSoporte() {
    val context = LocalContext.current
    val avisar = LocalAvisos.current

    fun llamar() {
        // Comprobar el permiso antes de iniciar la llamada.
        if (
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(Intent.ACTION_CALL, Uri.fromParts("tel", NUMERO_SOPORTE, null))

        try {
            context.startActivity(intent)
        } catch (e: SecurityException) {
            avisar("Falta autorización")
        } catch (e: ActivityNotFoundException) {
            avisar("No hay una app para realizar llamadas")
        }
    }

    val solicitarPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            llamar()
        } else {
            avisar("Permiso de llamadas denegado")
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Blanco)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Soporte", color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)
            Text(
                "Si tienes un problema con la aplicación, llama al equipo de soporte.",
                style = MaterialTheme.typography.bodyLarge
            )
            Button(
                onClick = {
                    val permisoConcedido = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CALL_PHONE
                    ) == PackageManager.PERMISSION_GRANTED

                    if (permisoConcedido) {
                        llamar()
                    } else {
                        solicitarPermiso.launch(Manifest.permission.CALL_PHONE)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
            ) {
                Text("Llamar a soporte")
            }
        }
    }
}
