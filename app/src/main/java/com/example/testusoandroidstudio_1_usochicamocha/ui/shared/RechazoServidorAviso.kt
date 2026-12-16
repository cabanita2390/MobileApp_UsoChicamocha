package com.example.testusoandroidstudio_1_usochicamocha.ui.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Registro pendiente que el servidor rechazó (4xx permanente): ya no se reenvía solo. El usuario
 * lo reintenta (p. ej. cuando el administrador corrigió lo que faltaba) o lo elimina.
 *
 * [que] describe el registro en el diálogo de confirmación, p. ej. "la inspección de ABC123".
 * Sin [onEliminar] solo se ofrece «Reintentar».
 */
@Composable
fun RechazoServidorAviso(
    motivo: String?,
    que: String,
    onReintentar: () -> Unit,
    onEliminar: (() -> Unit)? = null
) {
    var confirmar by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            "El servidor no lo aceptó: ${motivo?.takeIf { it.isNotBlank() } ?: "sin detalle"}",
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
            if (onEliminar != null) {
                OutlinedButton(onClick = { confirmar = true }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmar && onEliminar != null) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Eliminar registro") },
            text = { Text("Se eliminará $que del teléfono. Nunca llegó al servidor, así que se pierde.") },
            confirmButton = {
                TextButton(onClick = { confirmar = false; onEliminar() }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } }
        )
    }
}
