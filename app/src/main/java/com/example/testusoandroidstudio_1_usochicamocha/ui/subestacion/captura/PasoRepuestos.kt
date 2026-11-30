package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/** Lo elegido en una parte, en una línea («Terminal de ojo 4/0 · 2 unidades»). */
internal fun resumenEleccion(parte: ParteMarcada, eleccion: EleccionRepuesto?): String? {
    if (eleccion == null || !eleccion.elegido) return null
    val nombre = when {
        eleccion.completo -> "Se cambió completo"
        eleccion.esOtro -> eleccion.otro?.trim()?.ifEmpty { "Otro: falta escribirlo" } ?: "Otro"
        else -> parte.repuestos.firstOrNull { it.id == eleccion.repuestoId }?.nombre ?: eleccion.nombreConocido ?: "Repuesto"
    }
    val unidad = parte.repuestos.firstOrNull { it.id == eleccion.repuestoId }?.unidad
        ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO
    return "$nombre · ${cantidadTexto(eleccion.cantidad, unidad)}"
}

/** Para el resumen del registro: «Motor eléctrico 3 › Borneras de potencia: Terminal de ojo 4/0 · 1 unidad». */
internal fun resumenRepuestos(s: CapturaUiState): String {
    if (s.cambioRepuestos != true) return "No se cambiaron"
    val partes = s.partesMarcadas.associateBy { it.marca }
    val textos = s.repuestosAEnviar.mapNotNull { r ->
        val p = partes[MarcaElemento(r.conjuntoId, r.elementoId, r.equipoId)] ?: return@mapNotNull null
        val proximo = r.proximoCambioFecha?.let { " · próximo cambio ${fechaDiaMesAnio(it)}" }.orEmpty()
        "${p.grupo.titulo} › ${p.elementoNombre}: ${r.nombre} · ${cantidadTexto(r.cantidad, r.unidad)}$proximo"
    }
    return if (textos.isEmpty()) "No se cambiaron" else textos.joinToString(" · ")
}

/** Para el resumen del registro: «Motor eléctrico 3: 1.240 h»; null si no escribió ninguna. */
internal fun resumenHoras(s: CapturaUiState): String? {
    val nombres = s.equiposTodos.associate { it.id to it.nombre }
    return s.lecturasAEnviar.takeIf { it.isNotEmpty() }
        ?.joinToString(" · ") { "${nombres[it.equipoId] ?: "Equipo"}: ${miles(it.horas)} h" }
}

/**
 * Paso «Repuestos» (hoja de vida): «¿Cambiaste algún repuesto?» Sí / No; con Sí, las partes que marcó
 * en el paso anterior agrupadas por equipo: toca la parte → el repuesto → cuántos. Sin escribir, salvo
 * «Otro». Después, las horas del horómetro de los equipos que lo tienen (opcionales).
 */
@Composable
internal fun PasoRepuestos(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val partes = uiState.partesMarcadas
    val equiposHoras = uiState.equiposConHoras
    val nRepuestos = uiState.repuestosAEnviar.size

    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            EncabezadoPregunta(
                1, "¿Cambiaste algún repuesto?", "Un toque si no cambiaste nada",
                if (uiState.cambioRepuestos != null) 1 else 0, obligatorio = true
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OpcionGrande("Sí", uiState.cambioRepuestos == true, Modifier.weight(1f)) { viewModel.onCambioRepuestos(true) }
                OpcionGrande("No", uiState.cambioRepuestos == false, Modifier.weight(1f)) { viewModel.onCambioRepuestos(false) }
            }
        }

        if (uiState.cambioRepuestos == true) {
            item {
                Column(Modifier.padding(top = 6.dp)) {
                    Text("Toca la parte donde lo cambiaste", color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text(
                        if (nRepuestos == 0) "Son las que marcaste en el paso anterior"
                        else "Son las que marcaste en el paso anterior · $nRepuestos ${if (nRepuestos == 1) "repuesto" else "repuestos"}",
                        color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                    )
                }
            }
            if (partes.isEmpty()) {
                item {
                    SubestacionType.Hint(
                        "No marcaste ninguna parte en el paso anterior. Vuelve con «Atrás» y marca dónde lo cambiaste.",
                        color = SubestacionColors.Red
                    )
                }
            }
            val grupos = partes.groupBy { it.grupo }
            grupos.forEach { (grupo, delGrupo) ->
                // Con un solo grupo no hace falta título (ya se sabe de qué equipo es).
                if (grupos.size > 1 || grupo.elegido) {
                    item(key = "rep_titulo_${grupo.conjunto.id}_${grupo.equipoId ?: 0}") { TituloConjunto(grupo.conjunto, grupo.titulo) }
                }
                delGrupo.forEach { parte ->
                    item(key = "rep_${parte.marca.conjuntoId}_${parte.marca.equipoId ?: 0}_${parte.marca.elementoId}") {
                        TarjetaParte(uiState, viewModel, parte)
                    }
                }
            }
        }

        if (equiposHoras.isNotEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(1.dp).background(SubestacionColors.PurpleBorderLight)) }
            item {
                EncabezadoPregunta(
                    2, "Horas de funcionamiento", "El número del horómetro · si no lo ves, déjalo vacío",
                    uiState.lecturasAEnviar.size, obligatorio = false
                )
            }
            equiposHoras.forEach { equipo ->
                item(key = "horas_${equipo.id}") { CampoHoras(uiState, viewModel, equipo) }
            }
        }
    }
}

@Composable
private fun TarjetaParte(uiState: CapturaUiState, viewModel: CapturaViewModel, parte: ParteMarcada) {
    val marca = parte.marca
    val eleccion = uiState.repuestosElegidos[marca]
    val abierta = uiState.parteAbierta == marca
    val tiene = eleccion?.elegido == true
    val forma = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Color.White)
            .border(2.dp, if (abierta || tiene) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable { viewModel.onParteToggle(marca) }.padding(14.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (tiene) SubestacionColors.Purple else Color.White)
                    .border(2.dp, if (tiene) SubestacionColors.Purple else SubestacionColors.PurpleBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (tiene) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(parte.elementoNombre, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                val resumen = resumenEleccion(parte, eleccion)
                Text(
                    resumen ?: "Toca si cambiaste algo aquí",
                    color = if (resumen != null) SubestacionColors.Purple else SubestacionColors.TextTertiary,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            }
        }
        if (abierta) {
            Column(Modifier.fillMaxWidth().padding(14.dp, 0.dp, 14.dp, 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("¿Qué repuesto pusiste?", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                // Primero «Se cambió completo», después los del catálogo y al final «Otro».
                OpcionRepuesto("Se cambió completo (${parte.elementoNombre})", eleccion?.completo == true, punteada = false) {
                    viewModel.onElementoCompleto(marca)
                }
                parte.repuestos.forEach { r ->
                    OpcionRepuesto(r.nombre, eleccion?.repuestoId == r.id, punteada = false) { viewModel.onRepuestoElegido(marca, r.id) }
                }
                OpcionRepuesto("Otro (escribirlo)", eleccion?.esOtro == true, punteada = true) { viewModel.onRepuestoOtro(marca) }
                if (eleccion?.esOtro == true) {
                    CampoOtro(
                        "¿Qué repuesto?", eleccion?.otro.orEmpty(), "Ej. Terminal de ojo 2/0",
                        { viewModel.onRepuestoOtroTexto(marca, it) }
                    )
                }
                if (tiene) {
                    val repuesto = parte.repuestos.firstOrNull { it.id == eleccion?.repuestoId }
                    Text("¿Cuántos?", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotonCantidad("−", habilitado = (eleccion?.cantidad ?: 1) > 1) { viewModel.onCantidadRepuesto(marca, -1) }
                        Text(
                            cantidadTexto(eleccion?.cantidad ?: 1, repuesto?.unidad ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO),
                            color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.width(120.dp)
                        )
                        BotonCantidad("+", habilitado = (eleccion?.cantidad ?: 1) < CANTIDAD_MAXIMA) { viewModel.onCantidadRepuesto(marca, 1) }
                    }
                    val horas = marca.equipoId?.let { uiState.horasEscritas[it]?.toIntOrNull() }
                    Text(
                        textoProximoCambio(eleccion, repuesto, uiState.fecha, horas),
                        color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CampoHoras(uiState: CapturaUiState, viewModel: CapturaViewModel, equipo: EquipoCatalogo) {
    val texto = uiState.horasEscritas[equipo.id].orEmpty()
    val horas = texto.toIntOrNull()
    val aviso = horas?.let { avisoHoras(it, equipo, uiState.fecha) }
    val confirmado = equipo.id in uiState.horasConfirmadas
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Horas de ${equipo.nombre}", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        OutlinedTextField(
            value = texto,
            onValueChange = { viewModel.onHorasChange(equipo.id, it) },
            placeholder = { Text("Ej. ${miles(equipo.ultimaLecturaHoras ?: 1240)}") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = SubestacionShapes.Input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SubestacionColors.Purple,
                unfocusedBorderColor = SubestacionColors.PurpleBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )
        equipo.ultimaLecturaHoras?.let { ultima ->
            Text(
                "La vez pasada marcaba ${miles(ultima)}${equipo.ultimaLecturaFecha?.let { " (${fechaDiaMesAnio(it)})" }.orEmpty()}",
                color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
            )
        }
        if (aviso != null && !confirmado) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SubestacionColors.AmberBg)
                    .border(1.5.dp, SubestacionColors.AmberBorder, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(aviso, color = SubestacionColors.Amber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Si está mal, corrígelo arriba.", color = SubestacionColors.Amber, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Box(
                    Modifier.heightIn(min = 44.dp).clip(SubestacionShapes.Button).background(SubestacionColors.Amber)
                        .clickable { viewModel.onHorasConfirmadas(equipo.id) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sí, está bien", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}

/** Sí / No grandes (un toque). */
@Composable
private fun OpcionGrande(texto: String, seleccionada: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = 64.dp)
            .clip(forma)
            .background(if (seleccionada) SubestacionColors.Purple else Color.White)
            .border(2.dp, if (seleccionada) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = if (seleccionada) Color.White else SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
    }
}

/** Un repuesto para elegir (el de «Otro» con borde punteado). */
@Composable
private fun OpcionRepuesto(texto: String, seleccionada: Boolean, punteada: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(forma)
            .background(if (seleccionada) SubestacionColors.Purple else Color.White)
            .border(
                2.dp,
                when {
                    seleccionada -> SubestacionColors.Purple
                    punteada -> SubestacionColors.DashedUploadBorder
                    else -> SubestacionColors.PurpleBorderLight
                },
                forma
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(texto, color = if (seleccionada) Color.White else SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

@Composable
private fun BotonCantidad(texto: String, habilitado: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (habilitado) SubestacionColors.PurpleTint else SubestacionColors.ChipBg)
            .border(2.dp, if (habilitado) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, RoundedCornerShape(12.dp))
            .clickable(enabled = habilitado, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = if (habilitado) SubestacionColors.Purple else SubestacionColors.TextQuaternary, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
    }
}
