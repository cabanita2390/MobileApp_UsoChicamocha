package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/**
 * «¿Se intervino algún componente crítico?» (pregunta 21, paso Resultado). Solo en las disciplinas que lo
 * usan (lo dice el backend) y con algo marcado en «¿Qué se intervino?». No depende del resultado: también
 * se pregunta en una visita Conforme. Viene en No; con Sí, se marcan como casillas los elementos ya
 * seleccionados, agrupados por equipo (como «¿Dónde está el problema?»). Con un solo elemento, es ese.
 */
@Composable
internal fun ComponenteCritico(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val partes = uiState.partesMarcadas
    if (!uiState.conCriticos) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SubestacionType.SectionLabel("¿Se intervino algún componente crítico?")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonSiNo("No", !uiState.componenteCritico, Modifier.weight(1f)) { viewModel.onComponenteCritico(false) }
            BotonSiNo("Sí", uiState.componenteCritico, Modifier.weight(1f)) { viewModel.onComponenteCritico(true) }
        }
        if (!uiState.componenteCritico) return@Column
        val elegidos = uiState.criticosEfectivos
        if (partes.isEmpty()) {
            Text(
                "Escribe cuál · obligatorio",
                color = if (uiState.faltaCritico) SubestacionColors.Red else SubestacionColors.TextTertiary,
                fontWeight = FontWeight.SemiBold, fontSize = 13.sp
            )
        } else if (partes.size == 1) {
            val p = partes.single()
            Text(
                "Queda en lo que marcaste: ${p.grupo.titulo} › ${p.elementoNombre}",
                color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
            )
        } else {
            Text(
                "Marca cuál o cuáles · obligatorio",
                color = if (uiState.faltaCritico) SubestacionColors.Red else SubestacionColors.TextTertiary,
                fontWeight = FontWeight.SemiBold, fontSize = 13.sp
            )
            val grupos = partes.groupBy { it.grupo }
            grupos.forEach { (grupo, delGrupo) ->
                if (grupos.size > 1 || grupo.elegido) TituloConjunto(grupo.conjunto, grupo.titulo)
                delGrupo.forEach { parte ->
                    OpcionProblema(parte.elementoNombre, parte.marca in elegidos, { viewModel.onCriticoToggle(parte.marca) })
                }
            }
        }
        // P2: por si el crítico no está entre lo marcado (opcional si ya marcó alguno).
        CampoOtro(
            if (partes.isEmpty()) "¿Cuál componente?" else "¿Otro componente? Escribe cuál · opcional",
            uiState.criticoOtro, "Ej. Válvula de pie", viewModel::onCriticoOtroChange
        )
        // Lo que más se ha escrito en la disciplina: tocar uno lo pone en el campo.
        val sugeridos = uiState.criticosSugeridos
        if (sugeridos.isNotEmpty()) {
            Text("ESCRITOS ANTES", color = SubestacionColors.TextQuaternary, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, letterSpacing = 0.5.sp)
            sugeridos.forEach { texto ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color.White)
                        .border(1.5.dp, SubestacionColors.PurpleBorderLight, RoundedCornerShape(13.dp))
                        .clickable { viewModel.onCriticoOtroChange(texto) }.padding(14.dp, 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("+", color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(texto, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                }
            }
        }
        // Intervenir un componente crítico no es un hallazgo: en Conforme solo se recuerda, no obliga.
        if (uiState.resultado == "CONFORME") {
            SubestacionType.Hint("Quedó Conforme: ¿quedó algo pendiente? Si es así, cambia el resultado.")
        }
    }
}

@Composable
internal fun BotonSiNo(texto: String, elegido: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(forma)
            .background(if (elegido) SubestacionColors.Purple else Color.White)
            .border(2.dp, if (elegido) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = if (elegido) Color.White else SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}
