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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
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
 * «¿Dónde está el problema?» (paso Resultado, con hallazgo): sobre lo que el operario marcó en
 * «¿Qué se intervino?» y lo que calificó en Malo aunque no lo marcara, agrupado por equipo. Con un solo elemento no pregunta (el problema queda ahí);
 * con varios, se marcan uno o más como casillas. Debajo de cada uno, «¿Qué le encontraste?» (obligatorio).
 */
@Composable
internal fun DondeProblema(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val partes = uiState.partesConPosibleProblema
    if (!uiState.conProblema || !uiState.conIntervenido || partes.isEmpty()) return
    val elegidos = uiState.problemasEfectivos
    val enMalo = { p: ParteMarcada -> uiState.conEstado && uiState.estados[p.marca] == ESTADO_MALO }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SubestacionType.SectionLabel("¿Dónde está el problema?")
        if (partes.size == 1) {
            val p = partes.single()
            QuedaEnLoMarcado(p, enMalo(p))
            CampoOtro("¿Qué le encontraste? · obligatorio", uiState.detallesProblema[p.marca].orEmpty(), "Ej. Borne recalentado",
                { viewModel.onProblemaDetalle(p.marca, it) }, unaLinea = false, falta = uiState.detallesProblema[p.marca].isNullOrBlank())
            return@Column
        }
        Text(
            "Marca dónde lo encontraste · obligatorio",
            color = if (uiState.faltaDondeProblema) SubestacionColors.Red else SubestacionColors.TextTertiary,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp
        )
        PorEquipo(partes) { parte ->
            OpcionProblema(parte.elementoNombre, parte.marca in elegidos, { viewModel.onProblemaToggle(parte.marca) }, nota = "en Malo".takeIf { enMalo(parte) }) {
                CampoOtro("¿Qué le encontraste? · obligatorio", uiState.detallesProblema[parte.marca].orEmpty(), "Ej. Borne recalentado",
                    { viewModel.onProblemaDetalle(parte.marca, it) }, unaLinea = false, falta = uiState.detallesProblema[parte.marca].isNullOrBlank())
            }
        }
    }
}

/** Un elemento como casilla; marcado, lleva debajo su campo de texto (si tiene). También la usa «componente crítico». */
@Composable
internal fun OpcionProblema(texto: String, marcada: Boolean, onClick: () -> Unit, nota: String? = null, debajo: (@Composable () -> Unit)? = null) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(if (marcada) SubestacionColors.PurpleTint else Color.White)
            .border(2.dp, if (marcada) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (marcada) SubestacionColors.Purple else Color.White)
                    .border(2.dp, if (marcada) SubestacionColors.Purple else SubestacionColors.PurpleBorder, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (marcada) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(texto, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            nota?.let { Text(it, color = SubestacionColors.Red, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
        }
        if (marcada && debajo != null) {
            Column(Modifier.fillMaxWidth().padding(12.dp, 0.dp, 12.dp, 12.dp)) { debajo() }
        }
    }
}
