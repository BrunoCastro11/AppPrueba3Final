package com.example.appprueba.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.FeriadoLogica
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.FeriadosViewModel

/** Muestra los próximos feriados de Chile, obtenidos de la API externa Nager.Date. */
@Composable
fun TarjetaFeriados(vm: FeriadosViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Próximos feriados en Chile", color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)

            when {
                vm.cargando -> Text("Cargando feriados...", style = MaterialTheme.typography.bodyLarge)

                vm.errorGeneral != null -> {
                    Text(vm.errorGeneral.orEmpty(), color = RojoError, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { vm.reintentar() }) { Text("Reintentar") }
                }

                vm.feriados.isEmpty() -> Text("No hay feriados próximos.", style = MaterialTheme.typography.bodyLarge)

                else -> vm.feriados.forEach { feriado ->
                    Column {
                        Text(feriado.localName, style = MaterialTheme.typography.titleSmall)
                        Text(FeriadoLogica.formatearFecha(feriado.date), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
