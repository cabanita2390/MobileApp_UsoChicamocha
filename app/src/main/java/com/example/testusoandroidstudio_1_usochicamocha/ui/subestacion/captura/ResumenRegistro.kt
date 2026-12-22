package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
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
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.L_ACT
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.L_MANT
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.L_RES
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreDisciplina
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreMes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/*
 * «Resumen del registro» (último paso de la captura). Antes era una sola lista de 16-18 filas y lo
 * intervenido, los repuestos, las horas y el problema iban cada uno en una línea larga unida con «·»,
 * repitiendo el equipo en cada una. Ahora va en bloques (encabezado, cuándo y quién, qué se intervino
 * por equipo, observaciones) y cada equipo junta lo suyo: sus elementos, el problema y el repuesto.
 */

/** Un elemento marcado en el resumen, con el problema que tiene y los repuestos que se le cambiaron. */
data class ResumenLinea(
    val nombre: String,
    val problema: Boolean = false,
    /** Lo que el operario le encontró (opcional). */
    val queSeEncontro: String? = null,
    val repuestos: List<String> = emptyList(),
    /** Lo medido, legible: «Desalineación horizontal inicial 0.12 mm · Pata coja Sí»; null si nada. */
    val medidas: String? = null,
    /** Componente crítico (pregunta 21). */
    val critico: Boolean = false,
    /** Cómo quedó: «Bueno», «Regular» o «Malo» (backend V61); null si no se dijo. */
    val estado: String? = null
) {
    val enMalo: Boolean get() = estado == textoEstado(ESTADO_MALO)
}

/** Un equipo (o conjunto) con lo marcado en él y sus horas; [aviso] cuando falta algo por decir. */
data class ResumenEquipo(
    val titulo: String,
    val horas: String? = null,
    val lineas: List<ResumenLinea> = emptyList(),
    val aviso: String? = null,
    /** Lo que solo se calificó (V68): va aparte de lo intervenido. */
    val revisados: List<ResumenLinea> = emptyList()
) {
    val conProblema: Boolean get() = (lineas + revisados).any { it.problema }

    /** «Solo revisados: Acople: Bueno, Ejes: Regular», sin los que quedaron en Malo (van en su propia línea). */
    val textoRevisados: String?
        get() = revisados.filter { !it.enMalo }.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", prefix = "Solo revisados: ") { "${it.nombre}: ${it.estado ?: "—"}" }
}

/**
 * Un repuesto en una línea: «Terminal de ojo 4/0 · 2 unidades · próximo cambio 02/06/2027». El escrito a mano
 * («Otro (escribirlo)») termina en «· por revisar»: queda provisional hasta que lo revisen en la web.
 */
internal fun textoRepuesto(r: RepuestoCambiado, cantidad: String = cantidadTexto(r.cantidad, r.unidad)): String {
    // Con «Cambio total» el nombre es el del elemento mismo: repetirlo («Borneras: Borneras») no dice nada.
    val nombre = if (r.elementoCompleto) "Cambio total" else r.nombre
    val proximo = r.proximoCambioFecha?.let { " · próximo cambio ${fechaDiaMesAnio(it)}" }.orEmpty()
    val porRevisar = if (!r.elementoCompleto && r.repuestoId == null && !r.repuestoOtro.isNullOrBlank()) " · por revisar" else ""
    return "$nombre · $cantidad$proximo$porRevisar"
}

/**
 * Las líneas de los repuestos de un elemento en el resumen. Con [enLosDos] (algo compartido de una línea trabajada en
 * «Los dos»), el mismo repuesto en el motor y en la bomba es una sola línea con la cantidad de cada uno: «Rodamiento ·
 * 2 unidades en cada uno (4 en total)» o «… · 2 unidades en el motor y 1 en la bomba (3 en total)» (QA 2026-12-21, 4.ª
 * ronda); si está en uno solo, dice en cuál: «Rodamiento · 2 unidades · Bomba 1».
 */
internal fun lineasRepuestos(
    filas: List<RepuestoCambiado>,
    equipos: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo>,
    enLosDos: Boolean
): List<String> = filas.groupBy { it.copy(equipoId = null, cantidad = 0) }.flatMap { (_, delRepuesto) ->
    if (!enLosDos) return@flatMap delRepuesto.map { textoRepuesto(it) }
    val rol = { r: RepuestoCambiado -> equipos.firstOrNull { it.id == r.equipoId }?.rolPar }
    val motor = delRepuesto.singleOrNull { rol(it) == com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo.ROL_MOTOR }
    val bomba = delRepuesto.singleOrNull { rol(it) == com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo.ROL_BOMBA }
    if (motor != null && bomba != null && delRepuesto.size == 2) {
        listOf(textoRepuesto(motor, textoCantidadEnLosDos(motor.cantidad, bomba.cantidad, motor.unidad)))
    } else delRepuesto.map { r ->
        listOfNotNull(textoRepuesto(r), r.equipoId?.let { id -> equipos.firstOrNull { it.id == id }?.nombre }).joinToString(" · ")
    }
}

/**
 * Lo intervenido agrupado como en «¿Qué elementos revisaste?»: un bloque por equipo elegido (Motor 3) o
 * por conjunto, con sus elementos en orden, el «Otro» del conjunto, el problema, los repuestos y las horas.
 * Al final, lo que no tiene equipo: conjuntos sin decir cuál, «Otro» conjunto y elementos sin conjunto.
 */
internal fun resumenPorEquipo(s: CapturaUiState): List<ResumenEquipo> {
    val marcados = s.elementosAEnviar
    val otros = s.otrosAEnviar.distinctBy { it.conjuntoId }.associate { o ->
        val texto = if (nombreConDestino(o.texto, o.destino) == o.texto) o.texto else "${o.texto} (${textoDestino(o.destino)})"
        o.conjuntoId to (textoEstado(o.estado)?.let { "$texto · $it" } ?: texto)
    }
    val (repuestosOtro, repuestosCatalogo) = s.repuestosAEnviar.partition { it.elementoId == null }
    val repuestos = repuestosCatalogo.groupBy { MarcaElemento(it.conjuntoId, it.elementoId ?: ELEMENTO_OTRO, it.equipoId, it.subsistemaId).deLaLinea }
    // Los de un «Otro elemento» van en su línea, con el nombre escrito (y el equipo, en un par).
    val repuestosDelOtro = repuestosOtro.groupBy { it.conjuntoId }.mapValues { (_, l) ->
        l.map { r ->
            val equipo = r.equipoId?.takeIf { r.subsistemaId != null }?.let { id -> s.equiposTodos.firstOrNull { it.id == id }?.nombre }
            listOfNotNull(textoRepuesto(r), equipo).joinToString(" · ")
        }
    }
    val horas = s.horasPorEquipo
    val grupos = s.gruposElementos
    val porEquipo = grupos.mapIndexed { i, g ->
        val c = g.conjunto
        val ultimoDelConjunto = grupos.drop(i + 1).none { it.conjunto.id == c.id }
        val (calificados, trabajados) = marcados.filter { it.marca().llaveGrupo == g.llave }.map { m ->
            val elemento = c.elementos.firstOrNull { it.id == m.elementoId }
            // En un par, el destino dice si fue del motor o de la bomba (lo reparte el servidor igual).
            val base = elemento?.nombre ?: s.nombresVisita[m.elementoId] ?: "Elemento ${m.elementoId}"
            val nombre = if (g.esDeLinea && elemento?.destino != g.parte) nombreConDestino(base, elemento?.destino) else base
            m.soloCalificado to ResumenLinea(
                nombre = if (m.detalle != null) "$nombre (${m.detalle})" else nombre,
                problema = m.conHallazgo,
                queSeEncontro = m.hallazgoDetalle,
                // Con «Los dos», en cuál fue el repuesto de algo compartido («¿En cuál?»); en los dos equipos, una sola
                // línea con la cantidad de cada uno. Una pieza única (el acoplamiento) no dice equipo: es de los dos.
                repuestos = lineasRepuestos(
                    repuestos[m.marca()].orEmpty(), s.equiposTodos,
                    enLosDos = g.parte == ElementoDeConjunto.AMBOS && textoDestino(elemento?.destino) == null && elemento?.piezaUnica != true
                ),
                medidas = textoMedidas(s, m.marca(), m.medidas),
                critico = m.critico,
                estado = textoEstado(m.estado)
            )
        }.partition { it.first }
        val lineas = trabajados.map { it.second } +
            listOfNotNull(otros[c.id]?.takeIf { ultimoDelConjunto }?.let { ResumenLinea(it, repuestos = repuestosDelOtro[c.id].orEmpty()) })
        ResumenEquipo(g.titulo, s.equipoHorasDe(g)?.let { horas[it.id] }?.let { "${miles(it)} h" }, lineas, revisados = calificados.map { it.second })
    }
    val sinElegir = s.conjuntosSinElegir.map { ResumenEquipo(it.nombre, aviso = "Falta decir cuál") } +
        s.lineasSinParte.map { (c, l) -> ResumenEquipo("${c.nombre} · ${l.nombre}", aviso = "Falta decir en qué trabajaste") }
    val otroConjunto = s.conjuntoOtro.trim().takeIf { s.conjuntoOtroActivo && it.isNotEmpty() }
        ?.let { ResumenEquipo("Otro", lineas = listOf(ResumenLinea(it))) }
    val sinConjunto = s.elementosSinConjunto.takeIf { it.isNotEmpty() }
        ?.let { l -> ResumenEquipo("Sin conjunto", lineas = l.map { ResumenLinea(it.nombre) }) }
    // El crítico escrito (P2) aparte: no es de ningún equipo marcado.
    val criticoEscrito = s.criticoOtroAEnviar?.let { ResumenEquipo("Otro componente", lineas = listOf(ResumenLinea(it, critico = true))) }
    return porEquipo + sinElegir + listOfNotNull(otroConjunto, sinConjunto, criticoEscrito)
}

/** «Bueno», «Regular» o «Malo»; null si no se dijo. */
internal fun textoEstado(estado: String?): String? = ESTADOS_ELEMENTO.firstOrNull { it.first == estado }?.second

/** Las medidas de un elemento en una línea, con el nombre y la unidad del catálogo (o de la visita que se edita). */
private fun textoMedidas(
    s: CapturaUiState,
    marca: MarcaElemento,
    medidas: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor>
): String? {
    if (medidas.isEmpty()) return null
    val catalogo = s.medidasDe(marca).associateBy { it.id }
    // Por grupo, como la web: «Antes de alinear: Horizontal 0.42 mm; Vertical 0.1 mm · Pata coja Sí».
    val porGrupo = medidas.groupBy { catalogo[it.medidaId]?.grupo }
    return porGrupo.entries.joinToString(" · ") { (grupo, delGrupo) ->
        val textos = delGrupo.joinToString(if (grupo != null) "; " else " · ") { v ->
            val c = catalogo[v.medidaId]
            val visita = s.medidasVisita[v.medidaId]
            // Fuera del rango se guarda igual (solo avisa): el resumen lo recuerda.
            val fuera = if (c != null && fueraDeRango(c, v.valor)) " (fuera de rango)" else ""
            textoMedida(c?.nombre ?: visita?.nombre ?: "Medida", c?.unidad ?: visita?.unidad, v.valor) + fuera
        }
        if (grupo != null) "$grupo: $textos" else textos
    }
}

/** De dónde sale el registro, con el mismo vocabulario que la web (lo decide la cita o la orden). */
internal fun origenDelRegistro(s: CapturaUiState): String = when {
    s.esEdicion -> "Corrección de un registro ya sincronizado"
    // La visita de una orden no es un imprevisto.
    s.ordenMode -> "Orden de trabajo${s.orden?.consecutivo?.let { " $it" } ?: ""} · corrige un hallazgo, no suma al avance"
    s.programacionId != null -> "Cronograma · suma al avance"
    else -> "Imprevisto · sin cita del cronograma, no suma al avance"
}

@Composable
internal fun TarjetaResumen(uiState: CapturaUiState, responsable: String) {
    Column(
        Modifier.fillMaxWidth().clip(SubestacionShapes.CardLarge).background(Color.White)
            .border(1.5.dp, SubestacionColors.PurpleBorderLight, SubestacionShapes.CardLarge)
    ) {
        Box(Modifier.fillMaxWidth().background(SubestacionColors.SectionHeaderBackground).padding(16.dp, 13.dp)) {
            SubestacionType.SectionLabel("Resumen del registro")
        }
        Encabezado(uiState)

        // Sin el ID crudo de la cita/registro: no le dice nada al técnico.
        Seccion("Cuándo y quién")
        Fila(
            "Fecha",
            "${uiState.fecha} · ${nombreMes(uiState.mesEjecucion)}, semana ${uiState.semanaEjecucion}" +
                if (uiState.periodoAjustadoManualmente) " (ajustado a mano)" else ""
        )
        Fila("Responsable", responsable.ifBlank { "—" })
        if (uiState.esEdicion) Fila("Editado por", uiState.responsableNombre.ifBlank { "—" })
        Fila("Tipo", "${L_ACT[uiState.tipoActividad] ?: uiState.tipoActividad} · ${L_MANT[uiState.tipoMantenimiento] ?: uiState.tipoMantenimiento}")
        if (uiState.pideMotivoRetraso) {
            textoRetraso(uiState.retraso, uiState.opcionesMotivoRetraso)?.let { motivo ->
                val mes = uiState.mesProgramado?.takeIf { !uiState.esEdicion && it in 1..12 }
                Fila("Retraso", motivo, color = SubestacionColors.Red, debajo = mes?.let { "Era para ${nombreMes(it).lowercase()}" })
            }
        }
        Spacer(Modifier.height(6.dp))

        if (uiState.conIntervenido) {
            Seccion("Qué se intervino")
            val equipos = resumenPorEquipo(uiState)
            if (equipos.isEmpty()) {
                Texto("No aplica")
            } else {
                Column(Modifier.padding(16.dp, 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    equipos.forEach { BloqueEquipo(it) }
                }
            }
            if (uiState.conRepuestos && uiState.repuestosAEnviar.isEmpty()) Texto("No se cambiaron repuestos")
            Spacer(Modifier.height(6.dp))
        }

        Seccion(if (uiState.esEdicion) "Observaciones y motivo" else "Observaciones y fotos")
        Texto(uiState.observaciones.ifBlank { "Sin observaciones" }, color = SubestacionColors.TextSecondary)
        if (!uiState.esEdicion) Fila("Fotografías", "${uiState.fotos.size} adjunta(s)")
        if (uiState.esEdicion) Fila("Motivo edición", uiState.motivoEdicion)
        Spacer(Modifier.height(8.dp))
    }
}

/** Estación · disciplina, la actividad, el resultado como etiqueta de color y el origen. */
@Composable
private fun Encabezado(s: CapturaUiState) {
    Column(Modifier.fillMaxWidth().padding(16.dp, 14.dp, 16.dp, 12.dp)) {
        Text(
            "${s.estacionNombre} · ${nombreDisciplina(s.disciplinaSeleccionada)}",
            color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
        )
        Text(
            s.actividadNombre ?: s.descripcionLibre.ifBlank { "—" },
            color = SubestacionColors.TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
        if (s.resultado.isNotBlank()) {
            val (texto, fondo, borde) = when (s.resultado) {
                "CONFORME" -> Triple(SubestacionColors.Green, SubestacionColors.GreenBg, SubestacionColors.GreenBorder)
                "CON_HALLAZGOS" -> Triple(SubestacionColors.Amber, SubestacionColors.AmberBg, SubestacionColors.AmberBorder)
                else -> Triple(SubestacionColors.Red, SubestacionColors.RedBg, SubestacionColors.RedBorder)
            }
            Text(
                L_RES[s.resultado] ?: s.resultado,
                color = texto, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 9.dp).clip(RoundedCornerShape(8.dp)).background(fondo)
                    .border(1.dp, borde, RoundedCornerShape(8.dp)).padding(9.dp, 3.dp)
            )
        }
        Text(
            origenDelRegistro(s),
            color = SubestacionColors.TextMeta, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp,
            lineHeight = 15.sp, modifier = Modifier.padding(top = 7.dp)
        )
    }
}

/** Un equipo en su recuadro: nombre y horas; debajo cada elemento con su problema y sus repuestos. */
@Composable
private fun BloqueEquipo(e: ResumenEquipo) {
    val borde = if (e.conProblema) SubestacionColors.RedBorder else SubestacionColors.PurpleBorderLight
    Column(
        Modifier.fillMaxWidth().clip(SubestacionShapes.Card).border(1.dp, borde, SubestacionShapes.Card).padding(12.dp, 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(e.titulo, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.weight(1f, fill = false))
            e.horas?.let { Text("  ·  $it", color = SubestacionColors.TextMeta, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
        }
        e.aviso?.let { Text(it, color = SubestacionColors.Red, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        e.lineas.forEach { l ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    if (l.problema) Icons.Filled.Warning else Icons.Filled.Check, contentDescription = null,
                    tint = if (l.problema) SubestacionColors.Red else SubestacionColors.Purple,
                    modifier = Modifier.padding(top = 1.dp).size(15.dp)
                )
                Spacer(Modifier.width(7.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        l.nombre + (l.estado?.let { " · $it" } ?: "") + if (l.critico) " · crítico" else "",
                        color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 16.sp
                    )
                    l.medidas?.let {
                        Text(it, color = SubestacionColors.TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    if (l.problema) {
                        Text(
                            "Problema" + (l.queSeEncontro?.let { ": $it" } ?: " aquí"),
                            color = SubestacionColors.Red, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp
                        )
                    }
                    l.repuestos.forEach {
                        Text(it, color = SubestacionColors.Purple, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
        // Lo que solo se calificó, aparte: en gris, y en rojo lo que quedó en Malo.
        e.textoRevisados?.let {
            Text(it, color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
        }
        e.revisados.filter { it.enMalo }.forEach { l ->
            Text(
                "Solo revisado: ${l.nombre}: ${l.estado}" + if (l.problema) l.queSeEncontro?.let { " · $it" }.orEmpty() else "",
                color = SubestacionColors.Red, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun Seccion(titulo: String) {
    HorizontalDivider(color = SubestacionColors.PurpleBorderLight, thickness = 1.dp)
    Text(
        titulo, color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp,
        modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp)
    )
}

@Composable
private fun Fila(etiqueta: String, valor: String, color: Color = SubestacionColors.TextPrimary, debajo: String? = null) {
    Row(Modifier.fillMaxWidth().padding(16.dp, 5.dp)) {
        Text(etiqueta, color = SubestacionColors.TextMeta, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, modifier = Modifier.width(96.dp))
        Column(Modifier.weight(1f)) {
            Text(valor, color = color, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 16.sp)
            debajo?.let {
                Text(it, color = SubestacionColors.TextMeta, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun Texto(texto: String, color: Color = SubestacionColors.TextTertiary) {
    Text(texto, color = color, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(16.dp, 5.dp))
}
