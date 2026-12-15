package com.example.appprueba.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.appprueba.logic.FeriadoLogica
import com.example.appprueba.network.FeriadoDto
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.DoradoClaro
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeClaro
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.ui.theme.VerdeOscuro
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Próximos feriados en Chile", color = VerdeInstitucional, style = MaterialTheme.typography.titleMedium)

            when {
                vm.cargando -> IndicadorCarga("Cargando feriados...")

                vm.errorGeneral != null -> {
                    Text(vm.errorGeneral.orEmpty(), color = RojoError, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { vm.reintentar() }) { Text("Reintentar") }
                }

                vm.feriados.isEmpty() -> Text("No hay feriados próximos.", style = MaterialTheme.typography.bodyLarge)

                else -> vm.feriados.forEach { FilaFeriado(it) }
            }
        }
    }
}

/** Fecha destacada en un recuadro, nombre del feriado y cuántos días faltan. */
@Composable
private fun FilaFeriado(feriado: FeriadoDto) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(VerdeClaro),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(FeriadoLogica.dia(feriado.date), color = VerdeInstitucional, style = MaterialTheme.typography.titleLarge)
            Text(FeriadoLogica.mesCorto(feriado.date), color = VerdeOscuro, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(feriado.localName, style = MaterialTheme.typography.titleSmall)
            Text(FeriadoLogica.formatearFecha(feriado.date), style = MaterialTheme.typography.bodySmall)
        }
        val etiqueta = FeriadoLogica.etiquetaDias(FeriadoLogica.diasHasta(feriado.date))
        if (etiqueta.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DoradoClaro)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(etiqueta, color = VerdeOscuro, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
