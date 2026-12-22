package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors

/**
 * Paso de los elementos que se preguntan aparte (backend V61, P1), como en el Forms: empieza con «¿Se hizo
 * alineación láser?» (el nombre del elemento) y, con Sí, pide sus medidas por grupo (antes / después de alinear,
 * pata coja, resultado), todas opcionales. Uno por cada grupo de lo intervenido que tiene el elemento (en un par,
 * por línea). Responder Sí o No es obligatorio.
 */
@Composable
internal fun PasoPropio(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val pendientes = uiState.elementosPasoPropio
    val variosGrupos = pendientes.map { it.first.llave }.distinct().size > 1
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        pendientes.forEach { (g, e) ->
            val marca = g.marca(e.id)
            val si = marca in uiState.elementosMarcados
            val no = marca in uiState.pasoPropioNo
            item(key = "propio_${marca.conjuntoId}_${marca.elementoId}_${marca.equipoId ?: 0}_${marca.subsistemaId ?: 0}") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (variosGrupos || g.elegido || g.soloUnaParte) TituloConjunto(g.conjunto, g.titulo)
                    Text(
                        "¿Se hizo ${e.nombre.replaceFirstChar { it.lowercase() }}?",
                        color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp
                    )
                    if (!si && !no) {
                        Text("Obligatorio", color = SubestacionColors.Red, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotonSiNo("No", no, Modifier.weight(1f)) { viewModel.onPasoPropio(marca, false) }
                        BotonSiNo("Sí", si, Modifier.weight(1f)) { viewModel.onPasoPropio(marca, true) }
                    }
                    if (si && e.medidas.isNotEmpty()) {
                        CamposMedidas(if (variosGrupos) "${e.nombre} de ${g.titulo}" else e.nombre, marca, e.medidas, uiState, viewModel)
                    }
                }
            }
        }
    }
}
