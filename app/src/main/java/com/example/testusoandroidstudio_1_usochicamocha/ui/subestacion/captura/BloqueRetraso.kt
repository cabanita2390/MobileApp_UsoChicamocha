package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/**
 * «¿Por qué no se hizo a tiempo?» (cita vencida): aviso de que la cita se pasó de tiempo, los motivos del
 * catálogo como filas de radio y al final «Otro motivo», que pide el texto. Va debajo de la tarjeta de la
 * cita (visita nueva) o arriba en Contexto (edición de un registro que ya traía motivo).
 */
@Composable
internal fun BloqueRetraso(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    if (!uiState.pideMotivoRetraso) return
    val eleccion = uiState.retraso
    Column(
        Modifier.fillMaxWidth().clip(SubestacionShapes.CardLarge).background(Color.White)
            .border(1.5.dp, SubestacionColors.RedBorder, SubestacionShapes.CardLarge)
    ) {
        Row(
            Modifier.fillMaxWidth().background(SubestacionColors.RedBg).padding(16.dp, 13.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = SubestacionColors.Red, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Esta cita se pasó de tiempo", color = SubestacionColors.Red, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(
                    avisoRetraso(uiState.mesProgramado.takeIf { !uiState.esEdicion }, uiState.mesEjecucion),
                    color = SubestacionColors.TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 17.sp
                )
            }
        }
        Column(Modifier.padding(16.dp, 14.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SubestacionType.SectionLabel("¿Por qué no se hizo a tiempo?", modifier = Modifier.padding(bottom = 2.dp))
            uiState.opcionesMotivoRetraso.forEach { m ->
                OpcionRetraso(m.nombre, !eleccion.otro && eleccion.motivoId == m.id) { viewModel.onMotivoRetrasoElegido(m.id) }
            }
            OpcionRetraso("Otro motivo", eleccion.otro) { viewModel.onMotivoRetrasoOtro() }
            if (eleccion.otro) {
                OutlinedTextField(
                    value = eleccion.texto,
                    onValueChange = { viewModel.onMotivoRetrasoTexto(it) },
                    placeholder = { Text("Cuéntanos el motivo") },
                    shape = SubestacionShapes.Input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SubestacionColors.Purple, unfocusedBorderColor = SubestacionColors.PurpleBorder
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)
                )
                Text(
                    "${eleccion.texto.length}/$LARGO_MAXIMO_RETRASO",
                    color = SubestacionColors.TextQuaternary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp,
                    textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()
                )
            }
            SubestacionType.Hint(
                "Obligatorio para continuar. Queda guardado con la visita y lo ve el supervisor en la web.",
                color = if (uiState.faltaRetraso != null) SubestacionColors.Red else SubestacionColors.TextQuaternary
            )
        }
    }
}

/** Una opción como fila de radio: seleccionada en morado claro con borde morado. */
@Composable
private fun OpcionRetraso(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(forma)
            .background(if (seleccionada) SubestacionColors.PurpleSurface else Color.White)
            .border(if (seleccionada) 2.dp else 1.5.dp, if (seleccionada) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(2.dp, if (seleccionada) SubestacionColors.Purple else SubestacionColors.PurpleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (seleccionada) Box(Modifier.size(11.dp).clip(CircleShape).background(SubestacionColors.Purple))
        }
        Spacer(Modifier.width(12.dp))
        Text(texto, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}
