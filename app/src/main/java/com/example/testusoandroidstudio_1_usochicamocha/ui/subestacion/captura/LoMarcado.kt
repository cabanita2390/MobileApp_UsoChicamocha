package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors

/*
 * «Elegir entre lo marcado»: lo comparten «¿Dónde está el problema?», «¿Se intervino algún componente
 * crítico?» y «¿Cómo quedó cada elemento?», agrupado por equipo. Las dos primeras no preguntan cuando hay un
 * solo elemento: queda en ese. El crítico sale de lo marcado en «¿Qué se intervino?»; el problema, además de lo que
 * quedó en Malo; y el estado se pide para todos los elementos.
 */

/**
 * Lo elegido que cuenta: con un solo elemento marcado es ese (no se pregunta); con varios, lo que el operario
 * eligió y sigue marcado (si desmarcó un elemento en «¿Qué se intervino?», deja de contar aquí).
 */
internal fun elegidosEntreLoMarcado(validas: List<MarcaElemento>, elegidos: Collection<MarcaElemento>): Set<MarcaElemento> =
    if (validas.size == 1) validas.toSet() else elegidos.filter { it in validas }.toSet()

/** Marca o quita [marca] de lo elegido. */
internal fun Set<MarcaElemento>.alternar(marca: MarcaElemento): Set<MarcaElemento> =
    if (marca in this) this - marca else this + marca

/** Con un solo elemento marcado no se pregunta: se dice dónde quedó. */
@Composable
internal fun QuedaEnLoMarcado(parte: ParteMarcada, enMalo: Boolean = false) {
    Text(
        (if (enMalo) "Queda en lo que pusiste en Malo: " else "Queda en lo que marcaste: ") + "${parte.grupo.titulo} › ${parte.elementoNombre}",
        color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
    )
}

/** Lo marcado, agrupado por equipo: el título va si hay más de un grupo o si el equipo se eligió en «¿Cuál?». */
@Composable
internal fun PorEquipo(partes: List<ParteMarcada>, fila: @Composable (ParteMarcada) -> Unit) {
    val grupos = partes.groupBy { it.grupo }
    grupos.forEach { (grupo, delGrupo) ->
        if (grupos.size > 1 || grupo.elegido || grupo.soloUnaParte) TituloConjunto(grupo.conjunto, grupo.titulo)
        delGrupo.forEach { fila(it) }
    }
}
