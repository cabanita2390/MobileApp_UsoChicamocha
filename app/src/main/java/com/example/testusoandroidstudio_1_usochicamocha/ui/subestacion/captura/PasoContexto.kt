package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.textoDisponibles
import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ActividadCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.etiquetaDeEstado
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreDisciplina
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreMes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType
import java.util.Calendar

/**
 * Pasos del registro libre (sin cita): «Contexto» (estación, disciplina, fecha y periodo) y «Actividad»
 * (tipo de actividad y de mantenimiento, actividad del catálogo o descrita). Salieron de CapturaScreen.
 */
@Composable
internal fun SubInput(
    value: String,
    onClick: (() -> Unit)? = null,
    onValueChange: ((String) -> Unit)? = null,
    placeholder: String = "",
    icono: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    if (onClick != null) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(SubestacionShapes.Input)
                .background(Color.White)
                .border(1.5.dp, SubestacionColors.PurpleBorder, SubestacionShapes.Input)
                .clickable(onClick = onClick)
                .padding(16.dp, 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                value.ifBlank { placeholder }, color = SubestacionColors.TextPrimary,
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f)
            )
            if (icono != null) {
                Icon(icono, contentDescription = null, tint = SubestacionColors.Purple, modifier = Modifier.size(20.dp))
            }
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange?.invoke(it) },
            placeholder = { Text(placeholder) },
            shape = SubestacionShapes.Input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SubestacionColors.Purple,
                unfocusedBorderColor = SubestacionColors.PurpleBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Selector tipo píldora para Mes/Semana de ejecución — equivalente al `<select>` del mock. */
@Composable
internal fun PeriodoDropdown(
    textoMostrado: String,
    bg: Color,
    bd: Color,
    opciones: List<Pair<Int, String>>,
    onSeleccionar: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(bg)
                .border(1.5.dp, bd, RoundedCornerShape(13.dp))
                .clickable { expanded = true }
                .padding(12.dp, 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(textoMostrado, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Elegir", tint = SubestacionColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            opciones.forEach { (valor, texto) ->
                DropdownMenuItem(text = { Text(texto) }, onClick = { onSeleccionar(valor); expanded = false })
            }
        }
    }
}

/** Campo tipo dropdown para Disciplina — mismo estilo (caja blanca, borde morado,
 * flecha a la derecha) que el resto de los campos del paso Contexto (Estación, Fecha),
 * en vez de la fila de chips que no coincidía con el mockup. */
@Composable
internal fun DisciplinaField(
    valorSeleccionado: String,
    /** Las del backend, en su orden; las que no tienen captura muestran el aviso al tocarlas. */
    disciplinas: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina>,
    onSeleccionar: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(SubestacionShapes.Input)
                .background(Color.White)
                .border(1.5.dp, SubestacionColors.PurpleBorder, SubestacionShapes.Input)
                .clickable { expanded = true }
                .padding(16.dp, 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Una no programada puede arrancar sin disciplina (QA 2026-12-21, 4.ª ronda).
            Text(
                if (valorSeleccionado.isBlank()) "Elige la disciplina" else nombreDisciplina(valorSeleccionado),
                color = if (valorSeleccionado.isBlank()) SubestacionColors.TextTertiary else SubestacionColors.TextPrimary,
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp
            )
            Icon(
                Icons.Filled.ArrowDropDown, contentDescription = "Elegir disciplina",
                tint = SubestacionColors.TextSecondary, modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            disciplinas.forEach { d ->
                DropdownMenuItem(text = { Text(d.nombre) }, onClick = { onSeleccionar(d.codigo); expanded = false })
            }
        }
    }
}

/** Campo de Fecha de ejecución (date picker) — usado por el paso Contexto en modo
 * libre y por PasoCita en modo cita (misma fecha editable en ambos modos). */
@Composable
internal fun FechaEjecucionField(fecha: String, onFechaChange: (String) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SubestacionType.SectionLabel("Fecha de ejecución")
        SubInput(
            value = fecha,
            icono = Icons.Filled.CalendarMonth,
            onClick = {
                val (y, m, d) = fecha.split("-").map { it.toInt() }
                DatePickerDialog(context, { _, year, month, day ->
                    onFechaChange("%04d-%02d-%02d".format(year, month + 1, day))
                }, y, m - 1, d).apply {
                    datePicker.maxDate = Calendar.getInstance().timeInMillis
                }.show()
            }
        )
    }
}

/** Mes/semana de ejecución (dropdowns) + hint de ajuste manual — mismo bloque
 * editable en modo libre (paso Contexto) y en modo cita (PasoCita). */
@Composable
internal fun PeriodoEjecucionSection(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val ajustado = uiState.periodoAjustadoManualmente
    val bg = if (ajustado) SubestacionColors.AmberBg else SubestacionColors.PurpleSurface
    val bd = if (ajustado) SubestacionColors.AmberBorder else SubestacionColors.PurpleBorder
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("MES DE EJECUCIÓN", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.7.sp)
                PeriodoDropdown(
                    textoMostrado = nombreMes(uiState.mesEjecucion),
                    bg = bg, bd = bd,
                    opciones = (1..12).map { it to nombreMes(it) },
                    onSeleccionar = { viewModel.onMesManualChange(it) }
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("SEMANA DE EJECUCIÓN", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.7.sp)
                PeriodoDropdown(
                    textoMostrado = "Semana ${uiState.semanaEjecucion}",
                    bg = bg, bd = bd,
                    opciones = (1..4).map { it to "Semana $it" },
                    onSeleccionar = { viewModel.onSemanaManualChange(it) }
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            SubestacionType.Hint(
                if (ajustado) "Ajustados a mano — no coinciden con la fecha." else "Se llenan solos con la fecha; cámbialos si el período de reporte es otro.",
                color = if (ajustado) SubestacionColors.Amber else SubestacionColors.TextQuaternary
            )
            if (ajustado) {
                Text(
                    "Volver al cálculo", color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                    modifier = Modifier.clickable { viewModel.onRestablecerPeriodoAuto() }
                )
            }
        }
    }
}

@Composable
internal fun PasoContexto(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Al editar un registro que ya traía motivo de retraso: precargado y editable, antes de la fecha.
        if (uiState.esEdicion && uiState.pideMotivoRetraso) item { BloqueRetraso(uiState, viewModel) }
        item { FechaEjecucionField(uiState.fecha, viewModel::onFechaChange) }
        item { PeriodoEjecucionSection(uiState, viewModel) }
        if (uiState.esEdicion) {
            // La edición no cambia estación ni disciplina (el backend no las recibe):
            // se muestran fijas en vez de un selector que no tendría efecto.
            item {
                CampoFijo(
                    etiqueta = "Estación y disciplina",
                    valor = "${uiState.estacionNombre.ifBlank { "—" }} · ${nombreDisciplina(uiState.disciplinaSeleccionada)}",
                    nota = "No se cambian al editar un registro."
                )
            }
        } else item {
            SubestacionType.SectionLabel("Estación", modifier = Modifier.padding(bottom = 7.dp))
            // Mismo selector de lista que al crear un registro nuevo — ya llega con la
            // estación correcta preseleccionada (resaltada), no hay que escribir nada.
            EstacionPickerField(
                estaciones = uiState.estaciones,
                estacionSeleccionadaId = uiState.estacionId,
                onEstacionSeleccionada = { viewModel.onEstacionSeleccionada(it) }
            )
        }
        if (!uiState.esEdicion) item {
            SubestacionType.SectionLabel("Disciplina", modifier = Modifier.padding(bottom = 7.dp))
            DisciplinaField(
                valorSeleccionado = uiState.disciplinaSeleccionada,
                disciplinas = uiState.disciplinas,
                onSeleccionar = { viewModel.onDisciplinaSeleccionada(it) }
            )
            SubestacionType.Hint(
                if (uiState.disciplinaSeleccionada.isBlank()) "Elige la disciplina para ver su catálogo de actividades."
                else "El catálogo de abajo es el de ${nombreDisciplina(uiState.disciplinaSeleccionada)}.",
                modifier = Modifier.padding(top = 7.dp)
            )
            if (uiState.mostrarAlertaDisciplinaEnDesarrollo) {
                AlertDialog(
                    onDismissRequest = { viewModel.onAlertaDisciplinaEnDesarrolloCerrada() },
                    title = { Text("Disciplina en desarrollo") },
                    text = {
                        Text(
                            "Aún estamos desarrollando la captura para " +
                                "${nombreDisciplina(uiState.disciplinaSeleccionadaPendiente ?: "")}. " +
                                uiState.disciplinas.textoDisponibles()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.onAlertaDisciplinaEnDesarrolloCerrada() }) {
                            Text("Entendido")
                        }
                    }
                )
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clip(SubestacionShapes.Input).background(SubestacionColors.SectionHeaderBackground)
                    .border(1.5.dp, SubestacionColors.PurpleBorderLight, SubestacionShapes.Input).padding(16.dp, 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(SubestacionColors.Purple),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        initialesDe(uiState.responsableNombre.ifBlank { "Usuario en sesión" }),
                        color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (uiState.esEdicion) "EDITA · USUARIO EN SESIÓN" else "RESPONSABLE · USUARIO EN SESIÓN",
                        color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.7.sp
                    )
                    Text(
                        uiState.responsableNombre.ifBlank { "Usuario en sesión" },
                        color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (uiState.esEdicion && uiState.responsableOriginal.isNotBlank()) {
                        SubestacionType.Hint(
                            "Registró: ${uiState.responsableOriginal} · el responsable no cambia",
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Text("🔒", fontSize = 14.sp, color = SubestacionColors.TextQuaternary)
            }
        }
    }
}

/** Tarjetas de tipo de actividad (Inspección/Mantenimiento) — usado por
 * el paso Actividad en modo libre ("Tipo de actividad") y por PasoCita en modo cita
 * ("Tipo de actividad realizada"), donde es lo único de esta sección que se captura. */
@Composable
internal fun TipoActividadSection(
    uiState: CapturaUiState,
    viewModel: CapturaViewModel,
    titulo: String = "Tipo de actividad"
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SubestacionType.SectionLabel(titulo)
        // Sin "No programado": si el trabajo estaba o no en el cronograma lo decide el sistema
        // (registro desde una cita = cronograma; sin cita = imprevisto), no el técnico.
        val opciones = listOf(
            Triple("INSPECCION", "Inspección", "Se revisa y se reporta"),
            Triple("MANTENIMIENTO", "Mantenimiento", "Se interviene el activo")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { (valor, label, sub) ->
                TipoActividadCard(
                    label = label,
                    sub = sub,
                    icono = if (valor == "INSPECCION") Icons.Filled.Visibility else Icons.Filled.Build,
                    seleccionado = uiState.tipoActividad == valor,
                    modifier = Modifier.weight(1f)
                ) { viewModel.onTipoActividadChange(valor) }
            }
        }
    }
}

/** Tarjeta grande con ícono (ojo / llave) para Inspección y Mantenimiento. */
@Composable
internal fun TipoActividadCard(
    label: String,
    sub: String,
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    seleccionado: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (seleccionado) SubestacionColors.Purple else Color.White)
            .border(2.dp, if (seleccionado) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icono, contentDescription = null, tint = if (seleccionado) Color.White else SubestacionColors.Purple, modifier = Modifier.size(24.dp))
        Text(label, color = if (seleccionado) Color.White else SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text(
            sub, color = if (seleccionado) Color.White.copy(alpha = 0.85f) else SubestacionColors.TextTertiary,
            fontWeight = FontWeight.SemiBold, fontSize = 11.sp
        )
    }
}

/** Qué significa cada tipo de mantenimiento, debajo del selector. */
internal val AYUDA_MANT = mapOf(
    "PREVENTIVO" to "Planeado para que no falle.",
    "CORRECTIVO" to "Se arregló algo que ya estaba fallando.",
    "PREDICTIVO" to "Por medición o tendencia: termografía, vibración, aislamiento."
)

/**
 * Las mismas en registro libre y en cita. "No programado" ya no se ofrece: un registro sin cita
 * es imprevisto por sí solo (lo calcula el sistema); los registros viejos con ese valor se siguen
 * mostrando con su etiqueta (L_MANT).
 */
internal val OPCIONES_MANT = listOf("PREVENTIVO" to "Preventivo", "CORRECTIVO" to "Correctivo", "PREDICTIVO" to "Predictivo")

/** Chips de tipo de mantenimiento — paso Actividad (registro libre) y PasoCita (modo cita). */
@Composable
internal fun TipoMantenimientoSection(
    uiState: CapturaUiState,
    viewModel: CapturaViewModel,
    opciones: List<Pair<String, String>>,
    ayuda: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SubestacionType.SectionLabel("Tipo de mantenimiento")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(SubestacionColors.PurpleSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            opciones.forEach { (valor, label) ->
                val on = uiState.tipoMantenimiento == valor
                val color = if (valor == "CORRECTIVO") SubestacionColors.Red else SubestacionColors.Purple
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (on) Color.White else Color.Transparent)
                        .clickable { viewModel.onTipoMantenimientoChange(valor) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label, color = if (on) color else SubestacionColors.TextSecondary,
                        fontWeight = FontWeight.ExtraBold, fontSize = 13.sp
                    )
                }
            }
        }
        val explicacion = AYUDA_MANT[uiState.tipoMantenimiento]
        val texto = listOfNotNull(ayuda, explicacion).joinToString(" ")
        if (texto.isNotBlank()) {
            SubestacionType.Hint(
                texto,
                color = if (uiState.tipoMantenimiento == "CORRECTIVO") SubestacionColors.Red else SubestacionColors.TextTertiary
            )
        }
    }
}

@Composable
internal fun PasoActividad(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { TipoActividadSection(uiState, viewModel) }
        item { TipoMantenimientoSection(uiState, viewModel, OPCIONES_MANT) }
        if (uiState.actividadBloqueada) {
            item {
                CampoFijo(
                    etiqueta = "Actividad ${nombreDisciplina(uiState.disciplinaSeleccionada).lowercase()}",
                    valor = uiState.actividadNombre ?: "—",
                    nota = "Registro del cronograma: la actividad no se puede cambiar."
                )
            }
        } else item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SubestacionType.SectionLabel("Actividad ${nombreDisciplina(uiState.disciplinaSeleccionada).lowercase()}")
                Text(
                    if (uiState.modoLibre) "Usar catálogo" else "No está en el catálogo",
                    color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 11.5.sp,
                    modifier = Modifier.clickable { viewModel.onToggleModoLibre() }
                )
            }
        }
        if (uiState.actividadBloqueada) {
            // Nada más: la actividad ya se mostró fija arriba.
        } else if (uiState.modoLibre) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SubestacionType.Hint("Se registra como actividad no programada. Describe qué se hizo:")
                    OutlinedTextField(
                        value = uiState.descripcionLibre,
                        onValueChange = { viewModel.onDescripcionLibreChange(it) },
                        placeholder = { Text("Describa la actividad ${nombreDisciplina(uiState.disciplinaSeleccionada).lowercase()} no programada…") },
                        shape = SubestacionShapes.Input,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SubestacionColors.Purple, unfocusedBorderColor = SubestacionColors.PurpleBorder),
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )
                }
            }
        } else {
            items(uiState.actividadesDisciplina) { actividad: ActividadCatalogo ->
                val seleccionada = uiState.actividadId == actividad.id
                Row(
                    Modifier.fillMaxWidth().clip(SubestacionShapes.Chip)
                        .background(if (seleccionada) SubestacionColors.PurpleSurface else Color.White)
                        .border(2.dp, if (seleccionada) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, SubestacionShapes.Chip)
                        .clickable { viewModel.onActividadSeleccionada(actividad) }.padding(15.dp, 14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        Modifier.size(20.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (seleccionada) SubestacionColors.Purple else Color.Transparent)
                            .border(2.dp, if (seleccionada) SubestacionColors.Purple else SubestacionColors.PurpleBorder, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (seleccionada) Text("✓", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(11.dp))
                    Text(actividad.nombre, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                }
            }
            if (uiState.actividadesDisciplina.isEmpty()) {
                item { SubestacionType.Hint(uiState.avisoSinActividades, color = SubestacionColors.Red) }
            }
        }
        // Coincidencia exacta estación+actividad contra el cronograma — solo aparece
        // cuando la actividad puntual que se acaba de elegir del catálogo ya tenía una
        // cita sin resolver en esta estación. No es una lista para adivinar entre las
        // 10-20 actividades de la estación, es un hecho concreto ya verificado.
        if (uiState.citaSugerida != null) {
            item {
                val cita = uiState.citaSugerida!!
                val estadoLabel = uiState.citaSugeridaEstado?.let { etiquetaDeEstado(it).lowercase() } ?: ""
                Column(
                    Modifier.fillMaxWidth().clip(SubestacionShapes.Card).background(SubestacionColors.AmberBg)
                        .border(1.5.dp, SubestacionColors.AmberBorder, SubestacionShapes.Card).padding(14.dp)
                ) {
                    Text(
                        "Esta actividad coincide con una cita $estadoLabel del cronograma (${cita.mes?.let { nombreMes(it) } ?: "sin mes"} ${cita.anio}). ¿Vinculamos este registro a esa cita?",
                        color = SubestacionColors.Amber, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 17.sp
                    )
                    Row(Modifier.padding(top = 11.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(
                            Modifier
                                .height(42.dp)
                                .clip(SubestacionShapes.Button)
                                .background(Color.White)
                                .clickable { viewModel.descartarCitaSugerida() }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No, es aparte", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(SubestacionShapes.Button)
                                .background(SubestacionColors.Amber)
                                .clickable { viewModel.vincularCitaSugerida() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Vincular esta cita", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
}
