package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
 * «¿Cómo quedó cada elemento?» (paso Resultado, backend V61 y V68): Bueno, Regular o Malo para todos los elementos de
 * cada conjunto, equipo o línea elegidos —se hayan marcado o no en «¿Qué se intervino?»; con «Motor» o «Bomba», sin los
 * propios del otro equipo—, agrupados por equipo, y para
 * el «Otro elemento». Solo en las disciplinas que lo usan (lo dice el backend). Es obligatorio en todos, salvo lo que
 * una visita vieja no traía calificado (ver [CapturaUiState.marcasSinEstado]). Malo marca ese elemento en «¿Dónde está
 * el problema?».
 */
/** La ayuda del bloque de estado: qué se califica (QA 2026-12-21). */
internal const val TEXTO_AYUDA_ESTADO = "Califica cada elemento como queda al terminar la visita."

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EstadoElementos(
    uiState: CapturaUiState,
    viewModel: CapturaViewModel,
    primeraPendiente: BringIntoViewRequester? = null,
    onIrAlPendiente: () -> Unit = {}
) {
    val partes = uiState.partesPorCalificar
    val otros = uiState.otrosConTexto
    if (!uiState.conEstado || (partes.isEmpty() && otros.isEmpty())) return
    val sinEstado = uiState.marcasSinEstado.toSet()
    val faltan = uiState.estadosQueFaltan
    // La primera fila sin calificar, en el orden en que se ve (por equipo y luego los «Otro»): ahí lleva el aviso.
    val primeraParte = partes.groupBy { it.grupo }.values.flatten().firstOrNull { it.marca in sinEstado }?.marca
    val primerOtro = if (primeraParte == null) otros.firstOrNull { it !in uiState.estadosOtro } else null
    val alPendiente = { es: Boolean -> if (es && primeraPendiente != null) Modifier.bringIntoViewRequester(primeraPendiente) else Modifier }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SubestacionType.SectionLabel("¿Cómo quedó?")
        // La misma pregunta para lo trabajado y lo que solo se revisó: el estado al terminar, no el de antes.
        Text(
            TEXTO_AYUDA_ESTADO,
            color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, lineHeight = 18.sp
        )
        Text(
            if (faltan > 0) "Obligatorio · faltan $faltan (toca para ir al primero)" else "Listo",
            color = if (uiState.faltaEstado) SubestacionColors.Red else SubestacionColors.TextTertiary,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
            modifier = if (faltan > 0) Modifier.clickable(onClick = onIrAlPendiente) else Modifier
        )
        Text(
            "Salen los elementos del conjunto, también los que no marcaste (si trabajaste solo en el motor o solo en la bomba, " +
                "no salen los del otro). Lo que pongas en Malo queda marcado en «¿Dónde está el problema?».",
            color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp
        )
        // Pone Bueno solo en lo que falta: lo ya calificado (un Regular, un Malo) se queda como está.
        if (uiState.haySinCalificar) {
            val forma = RoundedCornerShape(12.dp)
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(forma).background(SubestacionColors.GreenBg)
                    .border(2.dp, SubestacionColors.Green, forma)
                    .clickable { viewModel.onMarcarTodoBueno() }.padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Marcar todo Bueno (los que faltan)",
                    color = SubestacionColors.Green, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
                )
            }
        }
        PorEquipo(partes) { parte ->
            FilaEstado(
                parte.elementoNombre, uiState.estados[parte.marca], falta = parte.marca in sinEstado,
                modifier = alPendiente(parte.marca == primeraParte)
            ) { viewModel.onEstado(parte.marca, it) }
        }
        otros.forEach { c ->
            val conjunto = uiState.conjuntosMarcados.firstOrNull { it.id == c }
            val texto = uiState.otrosElementos[c].orEmpty().trim()
            FilaEstado(
                if (conjunto != null && uiState.conjuntosMarcados.size > 1) "$texto (${conjunto.nombre})" else texto,
                uiState.estadosOtro[c], falta = c !in uiState.estadosOtro, modifier = alPendiente(c == primerOtro)
            ) {
                viewModel.onEstadoOtro(c, it)
            }
        }
        uiState.avisoConformeConMalo?.let { aviso ->
            val forma = RoundedCornerShape(12.dp)
            Text(
                aviso, color = SubestacionColors.Amber, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp,
                modifier = Modifier.fillMaxWidth().clip(forma).background(SubestacionColors.AmberBg)
                    .border(1.5.dp, SubestacionColors.AmberBorder, forma).padding(12.dp)
            )
        }
    }
}

/** Una fila de estado. Tocar la opción ya elegida la deja como está (no la quita): solo se cambia eligiendo otra. */
@Composable
private fun FilaEstado(nombre: String, elegido: String?, falta: Boolean, modifier: Modifier = Modifier, onElegir: (String) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            nombre, color = if (falta) SubestacionColors.Red else SubestacionColors.TextPrimary,
            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ESTADOS_ELEMENTO.forEach { (valor, texto) ->
                BotonEstado(valor, texto, elegido == valor, Modifier.weight(1f)) { if (elegido != valor) onElegir(valor) }
            }
        }
    }
}

/** Bueno en verde, Regular en ámbar y Malo en rojo al elegirlo: se ve de un vistazo cuál quedó mal. */
@Composable
private fun BotonEstado(valor: String, texto: String, elegido: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val (fondo, color) = when (valor) {
        ESTADO_BUENO -> SubestacionColors.GreenBg to SubestacionColors.Green
        ESTADO_REGULAR -> SubestacionColors.AmberBg to SubestacionColors.Amber
        else -> SubestacionColors.RedBg to SubestacionColors.Red
    }
    val forma = RoundedCornerShape(12.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(forma).background(if (elegido) fondo else Color.White)
            .border(2.dp, if (elegido) color else SubestacionColors.PurpleBorderLight, forma)
            .clickable(onClick = onClick).padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = if (elegido) color else SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}
