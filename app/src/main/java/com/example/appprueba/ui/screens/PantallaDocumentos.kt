package com.example.appprueba.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appprueba.ui.theme.Blanco
import com.example.appprueba.ui.theme.Dorado
import com.example.appprueba.ui.theme.VerdeInstitucional
import com.example.appprueba.viewmodel.DocumentosViewModel

/** Reúne Ver, Cargar y Eliminar documentos en una sola sección, con pestañas arriba. */
@Composable
fun PantallaDocumentos(vm: DocumentosViewModel) {
    // 0 = Ver, 1 = Cargar, 2 = Eliminar (se conserva al girar la pantalla).
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = pestana,
            containerColor = VerdeInstitucional,
            contentColor = Blanco
        ) {
            listOf(
                "Ver" to Icons.AutoMirrored.Filled.List,
                "Cargar" to Icons.Filled.Add,
                "Eliminar" to Icons.Filled.Delete
            ).forEachIndexed { i, (texto, icono) ->
                Tab(
                    selected = pestana == i,
                    onClick = { pestana = i },
                    text = { Text(texto) },
                    icon = { Icon(icono, contentDescription = null) },
                    selectedContentColor = Dorado,
                    unselectedContentColor = Blanco
                )
            }
        }

        Box(modifier = Modifier.weight(1f).padding(top = 12.dp)) {
            when (pestana) {
                0 -> PantallaVer(vm)
                1 -> PantallaCargar(vm, onGuardado = { pestana = 0 })
                else -> PantallaEliminar(vm)
            }
        }
    }
}
