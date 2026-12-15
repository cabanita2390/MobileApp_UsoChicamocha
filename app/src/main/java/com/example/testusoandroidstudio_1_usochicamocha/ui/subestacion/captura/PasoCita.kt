package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.linea
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreDisciplina
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreMes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType

/**
 * Paso «Cita»: lo que viene fijo del cronograma o de la orden de trabajo, más la fecha y el periodo de la
 * ejecución y el motivo de retraso de una cita vencida. Salió de CapturaScreen.
 */
/** Un dato fijo de la cita, mostrado como chip de solo lectura dentro de la tarjeta
 * "Del cronograma" de PasoCita — chip de solo lectura, sin `clickable`. */
@Composable
internal fun LockedChip(etiqueta: String, valor: String, danger: Boolean = false, modifier: Modifier = Modifier) {
    val bg = if (danger) SubestacionColors.RedBg else SubestacionColors.PurpleSurface
    val bd = if (danger) SubestacionColors.RedBorder else Color.Transparent
    val fg = if (danger) SubestacionColors.Red else SubestacionColors.TextPrimary
    Column(
        modifier
            .clip(SubestacionShapes.Chip)
            .background(bg)
            .border(1.dp, bd, SubestacionShapes.Chip)
            .padding(12.dp, 10.dp)
    ) {
        Text(
            etiqueta, color = if (danger) SubestacionColors.Red else SubestacionColors.TextTertiary,
            fontWeight = FontWeight.SemiBold, fontSize = 9.sp, letterSpacing = 0.5.sp
        )
        Text(valor, color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Dato que no se puede cambiar en este flujo: etiqueta, valor y el porqué, con candado. */
@Composable
internal fun CampoFijo(etiqueta: String, valor: String, nota: String) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SubestacionType.SectionLabel(etiqueta)
        Row(
            Modifier.fillMaxWidth().clip(SubestacionShapes.Input).background(SubestacionColors.PurpleSurface)
                .border(1.5.dp, SubestacionColors.PurpleBorderLight, SubestacionShapes.Input).padding(16.dp, 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(valor, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text("🔒", fontSize = 14.sp, color = SubestacionColors.TextQuaternary)
        }
        SubestacionType.Hint(nota)
    }
}

/**
 * Paso 1 en modo cita: reemplaza a Contexto+Actividad cuando el registro viene de una
 * cita real del cronograma (`citaMode`). Estación, actividad, disciplina y tipo de
 * mantenimiento se muestran fijos — no hay selector para ninguno de los dos, porque
 * ya los definió el cronograma; tocarlos aquí fue justo lo que causó el bug de campo
 * que `onActividadSeleccionada`/`onToggleModoLibre` ya corrigen (una cita marcada
 * "cumplida" sin serlo). Lo único capturable en este paso es fecha/mes/semana de
 * ejecución (reutilizando `FechaEjecucionField`/`PeriodoEjecucionSection`, igual que
 * en modo libre) y el tipo de actividad realmente realizada (`TipoActividadSection`,
 * mismos chips que en modo libre).
 *
 * La tarjeta incluye un chip "MES" con el mes que el cronograma programó para esta
 * cita (`mesProgramado`, viajando desde Cronograma/Pendientes por la ruta de
 * navegación) — deliberadamente separado del mes de ejecución editable de abajo,
 * para que se note si el técnico está registrando algo fuera de tiempo.
 */
@Composable
internal fun PasoCita(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth().clip(SubestacionShapes.CardLarge).background(Color.White)
                    .border(1.5.dp, SubestacionColors.PurpleBorderLight, SubestacionShapes.CardLarge)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            if (uiState.ordenMode) "ORDEN DE TRABAJO · ${uiState.orden?.consecutivo ?: ""}" else "DEL CRONOGRAMA",
                            color = if (uiState.ordenMode) SubestacionColors.Red else SubestacionColors.Purple,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp, letterSpacing = 1.2.sp, modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            uiState.estacionNombre.ifBlank { "—" },
                            color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp
                        )
                        Text(
                            uiState.actividadNombre ?: "—",
                            color = SubestacionColors.TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LockedChip("DISCIPLINA", nombreDisciplina(uiState.disciplinaSeleccionada))
                        uiState.mesProgramado?.let { mes ->
                            LockedChip("MES", nombreMes(mes))
                        }
                        if (uiState.ordenMode) {
                            LockedChip("TIPO", "Correctivo")
                            uiState.orden?.let { o ->
                                LockedChip(if (o.vencida) "VENCIÓ" else "VENCE", fechaDiaMes(o.fechaLimite), danger = o.vencida)
                            }
                        }
                    }
                    uiState.orden?.let { o -> OrdenInstrucciones(o) }
                    Row(
                        Modifier.fillMaxWidth().clip(SubestacionShapes.Input).background(SubestacionColors.SectionHeaderBackground)
                            .padding(12.dp, 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier.size(30.dp).clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                initialesDe(responsableDelRegistro(uiState)),
                                color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("RESPONSABLE", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 8.5.sp, letterSpacing = 0.6.sp)
                            Text(
                                responsableDelRegistro(uiState),
                                color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp
                            )
                        }
                        Text("🔒", fontSize = 12.sp, color = SubestacionColors.TextQuaternary)
                    }
                }
            }
        }
        // Cita vencida: por qué no se hizo a tiempo (obligatorio para continuar).
        if (uiState.pideMotivoRetraso) item { BloqueRetraso(uiState, viewModel) }
        item { FechaEjecucionField(uiState.fecha, viewModel::onFechaChange) }
        item { PeriodoEjecucionSection(uiState, viewModel) }
        item { TipoActividadSection(uiState, viewModel, titulo = "Tipo de actividad realizada") }
        // En una orden de trabajo el tipo es siempre correctivo (va fijo arriba).
        if (!uiState.ordenMode) {
            item {
                TipoMantenimientoSection(
                    uiState, viewModel, OPCIONES_MANT,
                    ayuda = "Sugerido: correctivo si la cita está vencida, preventivo si no. Cámbialo si se hizo otro tipo."
                )
            }
        }
    }
}

/** Lo que pidió el supervisor, lo que se encontró y, si la devolvió, por qué. */
@Composable
internal fun OrdenInstrucciones(orden: com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        orden.motivoDevolucion?.let {
            Column(
                Modifier.fillMaxWidth().clip(SubestacionShapes.Input).background(SubestacionColors.RedBg)
                    .border(1.dp, SubestacionColors.RedBorder, SubestacionShapes.Input).padding(12.dp, 10.dp)
            ) {
                Text("DEVUELTA POR EL SUPERVISOR", color = SubestacionColors.Red, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, letterSpacing = 0.6.sp)
                Text(it, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(SubestacionShapes.Input).background(SubestacionColors.SectionHeaderBackground).padding(12.dp, 10.dp)
        ) {
            Text("QUÉ HAY QUE HACER", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 8.5.sp, letterSpacing = 0.6.sp)
            Text(orden.instrucciones, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, modifier = Modifier.padding(top = 3.dp))
            Text("HALLAZGO DEL ${fechaDiaMes(orden.hallazgoFecha)}", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 8.5.sp, letterSpacing = 0.6.sp, modifier = Modifier.padding(top = 8.dp))
            Text(orden.hallazgoObservaciones, color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Medium, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            if (orden.dondeProblema.isNotEmpty()) {
                Text("DÓNDE ESTÁ EL PROBLEMA", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 8.5.sp, letterSpacing = 0.6.sp, modifier = Modifier.padding(top = 8.dp))
                orden.dondeProblema.forEach { p ->
                    Text(
                        p.linea(), color = SubestacionColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }
    }
}

/** "2026-10-25" → "25/10". */
internal fun fechaDiaMes(iso: String): String =
    iso.split("-").takeIf { it.size == 3 }?.let { "${it[2]}/${it[1]}" } ?: iso
