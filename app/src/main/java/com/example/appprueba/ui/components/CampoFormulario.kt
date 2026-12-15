package com.example.appprueba.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.appprueba.ui.theme.RojoError
import com.example.appprueba.ui.theme.VerdeInstitucional


@Composable
fun CampoFormulario(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    oculto: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text
) {
    val colorIcono by animateColorAsState(
        targetValue = if (error != null) RojoError else VerdeInstitucional,
        animationSpec = tween(durationMillis = 400),
        label = "Color ícono $etiqueta"
    )

    // Solo las contraseñas usan este estado: permite verlas u ocultarlas.
    var visible by remember { mutableStateOf(false) }

    TextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        visualTransformation = if (oculto && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        leadingIcon = { Icon(icono, contentDescription = null, tint = colorIcono) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (oculto) {
                    TextButton(onClick = { visible = !visible }) {
                        Text(if (visible) "Ocultar" else "Mostrar", color = VerdeInstitucional)
                    }
                }
                if (error != null) {
                    Icon(Icons.Filled.Warning, contentDescription = "Campo con error", tint = RojoError)
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Text(error ?: "", color = RojoError)
    }
}
