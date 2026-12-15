package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/**
 * «¿Cómo quedó cada elemento?» (paso Resultado, backend V61, D18): Bueno, Regular o Malo para todo lo marcado en
 * «¿Qué se intervino?», agrupado por equipo, y para el «Otro elemento». Solo en las disciplinas que lo usan (lo dice
 * el backend). Es obligatorio en todos: el servidor no acepta una visita a medias. Malo marca ese elemento en
 * «¿Dónde está el problema?».
 */
@Composable
internal fun EstadoElementos(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val partes = uiState.partesMarcadas
    val otros = uiState.otrosConTexto
    if (!uiState.conEstado || (partes.isEmpty() && otros.isEmpty())) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SubestacionType.SectionLabel("¿Cómo quedó cada elemento?")
        Text(
            "Bueno, Regular o Malo en todos · obligatorio",
            color = if (uiState.faltaEstado) SubestacionColors.Red else SubestacionColors.TextTertiary,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp
        )
        val grupos = partes.groupBy { it.grupo }
        grupos.forEach { (grupo, delGrupo) ->
            if (grupos.size > 1 || grupo.elegido) TituloConjunto(grupo.conjunto, grupo.titulo)
            delGrupo.forEach { parte ->
                FilaEstado(parte.elementoNombre, uiState.estados[parte.marca]) { viewModel.onEstado(parte.marca, it) }
            }
        }
        otros.forEach { c ->
            val conjunto = uiState.conjuntosMarcados.firstOrNull { it.id == c }
            val texto = uiState.otrosElementos[c].orEmpty().trim()
            FilaEstado(if (conjunto != null && uiState.conjuntosMarcados.size > 1) "$texto (${conjunto.nombre})" else texto, uiState.estadosOtro[c]) {
                viewModel.onEstadoOtro(c, it)
            }
        }
    }
}

@Composable
private fun FilaEstado(nombre: String, elegido: String?, onElegir: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            nombre, color = if (elegido == null) SubestacionColors.Red else SubestacionColors.TextPrimary,
            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ESTADOS_ELEMENTO.forEach { (valor, texto) ->
                BotonSiNo(texto, elegido == valor, Modifier.weight(1f)) { onElegir(valor) }
            }
        }
    }
}
