package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/**
 * Paso «Resultado»: resultado de la visita, «¿Dónde está el problema?», componentes críticos y
 * observaciones. Salió de CapturaScreen.
 */
@Composable
internal fun PasoResultado(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubestacionType.SectionLabel("Resultado")
                val opciones = listOf(
                    Triple("CONFORME", "Conforme", "Sin novedades, queda operativo"),
                    Triple("CON_HALLAZGOS", "Con hallazgos", "Funciona, pero hay algo que reportar"),
                    Triple("REQUIERE_INTERVENCION", "Requiere intervención", "")
                )
                opciones.forEach { (valor, label, hint) ->
                    val on = uiState.resultado == valor
                    val dot = when (valor) {
                        "CONFORME" -> SubestacionColors.Green
                        "CON_HALLAZGOS" -> SubestacionColors.Amber
                        else -> SubestacionColors.Red
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(SubestacionShapes.Chip)
                            .background(if (on) SubestacionColors.PurpleSurface else Color.White)
                            .border(2.dp, if (on) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, SubestacionShapes.Chip)
                            .clickable { viewModel.onResultadoChange(valor) }.padding(16.dp, 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(dot))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(label, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                            if (hint.isNotEmpty()) Text(hint, color = SubestacionColors.TextTertiary, fontWeight = FontWeight.Medium, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }
        // Con hallazgo: dónde está el problema, sobre lo que marcó en «¿Qué se intervino?».
        item { EstadoElementos(uiState, viewModel) }
        item { DondeProblema(uiState, viewModel) }
        // Pregunta 21 (las disciplinas que la usan): aparte del resultado, también en Conforme.
        item { ComponenteCritico(uiState, viewModel) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SubestacionType.SectionLabel("Observaciones")
                    Text("${uiState.observaciones.length}/500", color = SubestacionColors.TextQuaternary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
                if (uiState.observacionesRapidas.isNotEmpty()) Text(
                    uiState.observacionesRapidasTitulo,
                    color = SubestacionColors.TextQuaternary, fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp, letterSpacing = 0.5.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    uiState.observacionesRapidas.forEach { frase ->
                        val aplicada = uiState.observaciones.contains(frase)
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                .background(if (aplicada) SubestacionColors.PurpleSurface else Color.White)
                                .border(1.5.dp, if (aplicada) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, RoundedCornerShape(13.dp))
                                .clickable { viewModel.onObservacionRapidaClick(frase) }.padding(14.dp, 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (aplicada) "✓" else "+",
                                color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(frase, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = uiState.observaciones,
                    onValueChange = { viewModel.onObservacionesChange(it) },
                    placeholder = { Text("Agrega detalle o escribe algo distinto…") },
                    shape = SubestacionShapes.Input,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SubestacionColors.Purple, unfocusedBorderColor = SubestacionColors.PurpleBorder),
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            }
        }
    }
}
