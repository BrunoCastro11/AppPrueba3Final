package com.example.appprueba.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appprueba.InicioActivity
import com.example.appprueba.RegistroActivity
import com.example.appprueba.ui.components.CabeceraAcceso
import com.example.appprueba.ui.components.CampoFormulario
import com.example.appprueba.ui.components.FondoAcceso
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.Dorado
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.LoginViewModel

@Composable
fun PantallaLogin(vm: LoginViewModel = viewModel()) {
    val contexto = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoAcceso)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        CabeceraAcceso("Bienvenido de nuevo", "Ingresa para continuar con tus evaluaciones")

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Blanco),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Iniciar sesión", color = VerdeInstitucional, style = MaterialTheme.typography.headlineSmall)

                CampoFormulario(
                    valor = vm.correo,
                    onCambio = vm::onCorreoCambio,
                    etiqueta = "Correo",
                    icono = Icons.Filled.Email,
                    error = vm.errorCorreo
                )

                CampoFormulario(
                    valor = vm.contrasena,
                    onCambio = vm::onContrasenaCambio,
                    etiqueta = "Contraseña",
                    icono = Icons.Filled.Lock,
                    error = vm.errorContrasena,
                    oculto = true
                )

                vm.errorGeneral?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Button(
                    onClick = {
                        vm.iniciarSesion { usuario ->
                            val intent = Intent(contexto, InicioActivity::class.java)
                            intent.putExtra("id", usuario.id)
                            intent.putExtra("nombre", usuario.nombre)
                            intent.putExtra("correo", usuario.correo)
                            intent.putExtra("rol", usuario.rol)
                            contexto.startActivity(intent)
                        }
                    },
                    enabled = !vm.cargando,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeInstitucional)
                ) {
                    if (vm.cargando) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Blanco)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Conectando...")
                    } else {
                        Text("Ingresar", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("¿No tienes cuenta?", color = Blanco)
            TextButton(onClick = { contexto.startActivity(Intent(contexto, RegistroActivity::class.java)) }) {
                Text("Crear cuenta", color = Dorado)
            }
        }
    }
}
