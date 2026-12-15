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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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

/** Una opción marcada, en una línea («Terminal de ojo 4/0 · 2 unidades»). */
internal fun resumenEleccion(parte: ParteMarcada, eleccion: EleccionRepuesto?): String? {
    if (eleccion == null || !eleccion.elegido) return null
    val nombre = when {
        eleccion.completo -> "Se cambió completo"
        eleccion.esOtro -> eleccion.otro?.trim()?.ifEmpty { "Otro: falta escribirlo" } ?: "Otro"
        else -> parte.repuestos.firstOrNull { it.id == eleccion.repuestoId }?.nombre ?: eleccion.nombreConocido ?: "Repuesto"
    }
    return "$nombre · ${cantidadTexto(eleccion.cantidad, unidadDe(parte, eleccion))}"
}

/** Lo marcado en una parte, en una línea («Se cambió completo · 3 unidades · Fusible NH · 1 unidad»); null si nada. */
internal fun resumenParte(parte: ParteMarcada, opciones: List<EleccionRepuesto>): String? =
    opciones.mapNotNull { resumenEleccion(parte, it) }.takeIf { it.isNotEmpty() }?.joinToString(" · ")

private fun unidadDe(parte: ParteMarcada, eleccion: EleccionRepuesto) =
    parte.repuestos.firstOrNull { it.id == eleccion.repuestoId }?.unidad
        ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO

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
    val opciones = uiState.repuestosElegidos[marca].orEmpty()
    val abierta = uiState.parteAbierta == marca
    val tiene = opciones.any { it.elegido }
    val forma = RoundedCornerShape(16.dp)
    fun marcada(clave: String) = opciones.firstOrNull { it.clave == clave }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Color.White)
            .border(2.dp, if (abierta || tiene) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
    ) {
        // Sin casilla aquí: la parte solo se abre o se cierra; lo que se marca son sus repuestos.
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable { viewModel.onParteToggle(marca) }.padding(14.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(parte.elementoNombre, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                val resumen = resumenParte(parte, opciones)
                Text(
                    resumen ?: "Toca si cambiaste algo aquí",
                    color = if (resumen != null) SubestacionColors.Purple else SubestacionColors.TextTertiary,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                if (abierta) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (abierta) "Cerrar" else "Abrir",
                tint = SubestacionColors.Purple, modifier = Modifier.size(28.dp)
            )
        }
        if (abierta) {
            Column(Modifier.fillMaxWidth().padding(14.dp, 0.dp, 14.dp, 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("¿Qué repuesto pusiste?", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Puedes marcar varios; cada uno lleva su cantidad.", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                // Las referencias vienen de una lista compartida: así se entiende por qué otro elemento tiene los mismos.
                parte.listaNombre?.takeIf { parte.repuestos.isNotEmpty() }?.let {
                    Text("Referencias de la lista «$it»", color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                // Primero «Se cambió completo», después los del catálogo y al final «Otro».
                OpcionMarcable("Se cambió completo (${parte.elementoNombre})", marcada(CLAVE_COMPLETO), punteada = false, parte, uiState, viewModel) {
                    viewModel.onElementoCompleto(marca)
                }
                parte.repuestos.forEach { r ->
                    OpcionMarcable(textoRepuestoCatalogo(r), marcada("r${r.id}"), punteada = false, parte, uiState, viewModel) {
                        viewModel.onRepuestoElegido(marca, r.id)
                    }
                }
                // Un «Por revisar» de la visita que ya no está entre los botones (al editar) también se ve y se puede quitar.
                opciones.filter { o -> o.repuestoId != null && parte.repuestos.none { it.id == o.repuestoId } }.forEach { o ->
                    OpcionMarcable(o.nombreConocido ?: "Repuesto", o, punteada = false, parte, uiState, viewModel) {
                        viewModel.onRepuestoElegido(marca, o.repuestoId!!)
                    }
                }
                OpcionMarcable("Otro (escribirlo)", marcada(CLAVE_OTRO), punteada = true, parte, uiState, viewModel) { viewModel.onRepuestoOtro(marca) }
            }
        }
    }
}

/** El nombre de un repuesto en su botón; uno que aún no revisa el administrador lo dice (D19). */
internal fun textoRepuestoCatalogo(r: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo): String =
    if (r.provisional) "${r.nombre} · Por revisar" else r.nombre

/**
 * Una opción del paso «Repuestos» como casilla: se pueden marcar varias. Marcada, debajo lleva lo suyo:
 * el campo de «Otro», «¿Cuántos?» con − y + y cuándo toca otra vez.
 */
@Composable
private fun OpcionMarcable(
    texto: String, eleccion: EleccionRepuesto?, punteada: Boolean, parte: ParteMarcada,
    uiState: CapturaUiState, viewModel: CapturaViewModel, onClick: () -> Unit
) {
    val marcada = eleccion != null
    val forma = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(if (marcada) SubestacionColors.PurpleTint else Color.White)
            .border(
                2.dp,
                when {
                    marcada -> SubestacionColors.Purple
                    punteada -> SubestacionColors.DashedUploadBorder
                    else -> SubestacionColors.PurpleBorderLight
                },
                forma
            )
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
        }
        if (eleccion != null) {
            val marca = parte.marca
            val repuesto = parte.repuestoDe(eleccion)
            Column(Modifier.fillMaxWidth().padding(12.dp, 0.dp, 12.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (eleccion.esOtro) {
                    CampoOtro("¿Qué repuesto?", eleccion.otro.orEmpty(), "Ej. Terminal de ojo 2/0", { viewModel.onRepuestoOtroTexto(marca, it) })
                    // Lo escrito aquí en visitas que aún no se envían: el servidor todavía no lo tiene como «Por revisar».
                    val enCola = sugerenciasRepuestoOtro(uiState.repuestosOtroEnCola, parte, eleccion.otro.orEmpty())
                    if (enCola.isNotEmpty()) {
                        Text("ESCRITO EN ESTE TELÉFONO, SIN ENVIAR", color = SubestacionColors.TextQuaternary, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, letterSpacing = 0.5.sp)
                        enCola.forEach { texto ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White)
                                    .border(1.5.dp, SubestacionColors.PurpleBorderLight, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.onRepuestoOtroTexto(marca, texto) }.padding(12.dp, 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("+", color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                Spacer(Modifier.width(10.dp))
                                Text(texto, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
                Text("¿Cuántos?", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotonCantidad("−", habilitado = eleccion.cantidad > 1) { viewModel.onCantidadRepuesto(marca, eleccion.clave, -1) }
                    Text(
                        cantidadTexto(eleccion.cantidad, repuesto?.unidad ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO),
                        color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.width(120.dp)
                    )
                    BotonCantidad("+", habilitado = eleccion.cantidad < CANTIDAD_MAXIMA) { viewModel.onCantidadRepuesto(marca, eleccion.clave, 1) }
                }
                val horas = uiState.horasDe(marca)
                Text(
                    textoProximoCambio(eleccion, repuesto, uiState.fecha, horas),
                    color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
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
    val noSeAcepta = equipo in uiState.horasMenoresQueAntes
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Horas de ${equipo.nombre}", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        // D25: la bomba de la línea usa las horas de su motor; se pregunta una vez.
        uiState.compartenHoras(equipo).takeIf { it.isNotEmpty() }?.let { otros ->
            Text(
                "También son las de ${otros.joinToString(" y ") { it.nombre }}",
                color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
            )
        }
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
        if (aviso != null && noSeAcepta) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SubestacionColors.RedBg)
                    .border(1.5.dp, SubestacionColors.RedBorder, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(aviso, color = SubestacionColors.Red, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Revisa el número. Si no lo puedes leer, déjalo vacío.", color = SubestacionColors.Red, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        } else if (aviso != null && !confirmado) {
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
