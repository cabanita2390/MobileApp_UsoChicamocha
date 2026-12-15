package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors

/*
 * «Elegir entre lo marcado»: lo comparten «¿Dónde está el problema?», «¿Se intervino algún componente
 * crítico?» y «¿Cómo quedó cada elemento?». Las tres preguntan sobre lo marcado en «¿Qué se intervino?»,
 * agrupado por equipo, y las dos primeras no preguntan cuando hay un solo elemento: queda en ese.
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
internal fun QuedaEnLoMarcado(parte: ParteMarcada) {
    Text(
        "Queda en lo que marcaste: ${parte.grupo.titulo} › ${parte.elementoNombre}",
        color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
    )
}

/** Lo marcado, agrupado por equipo: el título va si hay más de un grupo o si el equipo se eligió en «¿Cuál?». */
@Composable
internal fun PorEquipo(partes: List<ParteMarcada>, fila: @Composable (ParteMarcada) -> Unit) {
    val grupos = partes.groupBy { it.grupo }
    grupos.forEach { (grupo, delGrupo) ->
        if (grupos.size > 1 || grupo.elegido) TituloConjunto(grupo.conjunto, grupo.titulo)
        delGrupo.forEach { fila(it) }
    }
}
