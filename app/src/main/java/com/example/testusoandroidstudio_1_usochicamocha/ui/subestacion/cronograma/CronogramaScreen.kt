package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.cronograma

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.capturaMovil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.testusoandroidstudio_1_usochicamocha.ui.shared.ConnectionStatusTopBar
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.CitaUi
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.EstadoCita
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.TituloSemana
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.resumenCuandoSePueda
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.textoEjecutada
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.tituloCuandoSePueda
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.MENSAJE_EN_COLA
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.MENSAJE_NO_ENVIADA
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.frecuenciaLabel
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.colorDeEstado
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.etiquetaDeEstado
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.semanaDeCita
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.mensajeCapturaEnDesarrollo
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreDisciplina
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreMes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.tonoDeEstado
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.AccentListCard
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.EstadoPill
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionTopBar
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.dashedBorder
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.remember

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CronogramaScreen(
    networkStatus: Boolean,
    viewModel: CronogramaViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToCaptura: (programacionId: Long, estacionId: Long, actividadId: Long, esInspeccion: Boolean, vencida: Boolean, mes: Int) -> Unit,
    onNavigateToDetalle: (ejecucionId: Long) -> Unit,
    onNavigateToCapturaLibre: () -> Unit = {},
    onNavigateToCola: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    // Disciplinas del backend: deciden el filtro y qué citas se registran (se redibuja si cambian).
    val disciplinas by com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes.flujo.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Recarga al volver a esta pantalla (ej. tras registrar una visita desde acá) —
    // si no, se queda con los datos de antes y parece que el registro no se guardó.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.cargar()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            Column {
                SubestacionTopBar(
                    title = "Cronograma",
                    subtitle = "Citas por estación · busca o cambia de mes",
                    onBack = onNavigateBack,
                    onSyncClick = onNavigateToCola,
                    networkStatus = networkStatus
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SubestacionColors.ScreenBackground
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().background(SubestacionColors.ScreenBackground)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Buscador compacto, del mismo alto que el selector de mes: el campo normal mide 56 dp y se veía enorme.
                val buscarInteraccion = remember { MutableInteractionSource() }
                val buscarColores = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SubestacionColors.Purple,
                    unfocusedBorderColor = SubestacionColors.PurpleBorder,
                    focusedContainerColor = SubestacionColors.CardBackground,
                    unfocusedContainerColor = SubestacionColors.CardBackground
                )
                BasicTextField(
                    value = uiState.query,
                    onValueChange = { viewModel.onQueryChange(it) },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = SubestacionColors.TextPrimary),
                    cursorBrush = SolidColor(SubestacionColors.Purple),
                    interactionSource = buscarInteraccion,
                    modifier = Modifier.weight(1f).heightIn(min = ALTO_FILTRO)
                ) { campo ->
                    OutlinedTextFieldDefaults.DecorationBox(
                        value = uiState.query,
                        innerTextField = campo,
                        enabled = true,
                        singleLine = true,
                        visualTransformation = VisualTransformation.None,
                        interactionSource = buscarInteraccion,
                        placeholder = { Text("Buscar…", fontSize = 14.sp, maxLines = 1) },
                        colors = buscarColores,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        container = {
                            OutlinedTextFieldDefaults.ContainerBox(
                                enabled = true, isError = false, interactionSource = buscarInteraccion,
                                colors = buscarColores, shape = SubestacionShapes.Input
                            )
                        }
                    )
                }
                MesSelector(
                    anio = uiState.anio,
                    mes = uiState.mes,
                    onSeleccionar = { a, m -> viewModel.irAMes(a, m) }
                )
            }
            // Filtro por disciplina: Todas y las que se registran desde el móvil, con cuántas citas tiene cada una este mes.
            // Si no caben en una fila bajan a la siguiente: con scroll horizontal el último quedaba cortado y parecía un error.
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf<Pair<String?, String>>(null to "Todas") + disciplinas.filter { it.capturaMovil }.map { it.codigo to it.nombre })
                    .forEach { (codigo, etiqueta) ->
                    val on = uiState.filtroDisciplina == codigo
                    Box(
                        Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (on) SubestacionColors.Purple else SubestacionColors.PurpleSurface)
                            .clickable { viewModel.onFiltroDisciplina(codigo) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$etiqueta · ${uiState.conteoDisciplina(codigo)}",
                            color = if (on) Color.White else SubestacionColors.TextSecondary,
                            fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, maxLines = 1
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SubestacionColors.Purple)
                }
                uiState.error != null -> EstadoVacio(
                    mensaje = uiState.error ?: "No se pudo cargar el cronograma.",
                    onReintentar = { viewModel.cargar() }
                )
                uiState.grupos.isEmpty() && uiState.sinMes.isEmpty() -> EstadoVacio(
                    mensaje = if (uiState.query.isBlank())
                        "No hay citas${uiState.filtroDisciplina?.let { " de " + nombreDisciplina(it) } ?: ""} programadas en ${nombreMes(uiState.mes)} ${uiState.anio}."
                    else "Nada coincide con \"${uiState.query}\"."
                )
                else -> LazyColumn(
                    // Recrea el LazyListState al cambiar de mes, para que la lista
                    // vuelva arriba — si no, se queda con el scroll del mes anterior
                    // y el contenido nuevo queda fuera de la vista.
                    state = remember(uiState.mes, uiState.anio) { androidx.compose.foundation.lazy.LazyListState() },
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Primero las del mes; debajo, las sin mes del año (V62), en su propia sección.
                    listOf("mes" to uiState.grupos, "sinmes" to uiState.sinMes).forEach { (seccion, gruposSeccion) ->
                    if (seccion == "sinmes" && gruposSeccion.isNotEmpty()) {
                        item(key = "titulo_sinmes") {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 18.dp).clip(SubestacionShapes.Card)
                                    .background(SubestacionColors.PurpleTint)
                                    .border(1.5.dp, SubestacionColors.PurpleBorder, SubestacionShapes.Card)
                                    .clickable { viewModel.onSinMesToggle() }.padding(14.dp, 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tituloCuandoSePueda(uiState.anio), color = SubestacionColors.TextPrimary,
                                        fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                                    )
                                    Text(
                                        "Sin mes fijo · hasta el 31/12 · " +
                                            resumenCuandoSePueda(gruposSeccion.flatMap { g -> g.citas.map { it.estado } }),
                                        color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp
                                    )
                                }
                                Icon(
                                    if (uiState.sinMesAbierto) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = if (uiState.sinMesAbierto) "Plegar" else "Desplegar",
                                    tint = SubestacionColors.Purple, modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    if (seccion == "mes" || uiState.sinMesAbierto) estacionesPorSemana(gruposSeccion).forEach { semana ->
                    semana.titulo?.let { titulo -> item(key = "semana_${semana.semana}") { TituloSemana(titulo) } }
                    semana.estaciones.forEach { grupo ->
                        item(key = "header_${seccion}_${semana.semana}_${grupo.estacionId}") {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(8.dp).clip(CircleShape)
                                        .background(
                                            // Mismo orden que estStatus() del mock: rojo si hay
                                            // alguna vencida, si no morado si hay alguna pendiente,
                                            // si no verde cuando todas están ejecutadas.
                                            when {
                                                grupo.citas.any { it.estado == EstadoCita.VENCIDA } -> SubestacionColors.Red
                                                grupo.citas.any { it.estado == EstadoCita.PENDIENTE } -> SubestacionColors.Purple
                                                grupo.citas.all { it.estado == EstadoCita.EJECUTADA } -> SubestacionColors.Green
                                                else -> SubestacionColors.Purple
                                            }
                                        )
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    grupo.estacionNombre,
                                    color = SubestacionColors.TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    buildString {
                                        append(if (grupo.estacionTipo == "BOMBEO") "Bombeo" else "Complementaria")
                                        val frec = grupo.estacionFrecuencia
                                        if (frec != null) {
                                            append(" · ")
                                            append(frecuenciaLabel(frec))
                                        }
                                    },
                                    color = SubestacionColors.TextMeta,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        items(grupo.citas, key = { "cita_${it.cita.programacionId}" }) { citaUi ->
                            val capturaHabilitada = disciplinas.capturaMovil(citaUi.cita.disciplina)
                            CitaRow(citaUi, capturaHabilitada) {
                                when (citaUi.estado) {
                                    EstadoCita.PENDIENTE, EstadoCita.VENCIDA, EstadoCita.PROGRAMADA, EstadoCita.CUANDO_SE_PUEDA -> if (!capturaHabilitada) {
                                        scope.launch { snackbarHostState.showSnackbar(mensajeCapturaEnDesarrollo(citaUi.cita.disciplina)) }
                                    } else onNavigateToCaptura(
                                        citaUi.cita.programacionId,
                                        citaUi.cita.estacionId,
                                        citaUi.cita.actividadId,
                                        citaUi.cita.actividadNombre.startsWith("Inspecci", ignoreCase = true),
                                        citaUi.estado == EstadoCita.VENCIDA,
                                        citaUi.cita.mes ?: -1
                                    )
                                    EstadoCita.EJECUTADA -> when {
                                        citaUi.cita.enCola ->
                                            scope.launch { snackbarHostState.showSnackbar(MENSAJE_EN_COLA) }
                                        citaUi.cita.ejecucionId != null -> onNavigateToDetalle(citaUi.cita.ejecucionId)
                                        else -> viewModel.resolverDetalle(
                                            citaUi.cita.programacionId,
                                            onResuelto = { id -> onNavigateToDetalle(id) },
                                            onError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                    }
                    item {
                        Text(
                            "+ Registrar algo que no está en el cronograma",
                            color = SubestacionColors.Purple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .clip(SubestacionShapes.CardLarge)
                                .background(SubestacionColors.PurpleTint)
                                .dashedBorder(SubestacionColors.PurpleBorder, cornerRadius = 16.dp)
                                .clickable { onNavigateToCapturaLibre() }
                                .padding(16.dp)
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CitaRow(citaUi: CitaUi, capturaHabilitada: Boolean, onClick: () -> Unit) {
    val tono = tonoDeEstado(citaUi.estado)
    AccentListCard(
        accentColor = tono.accent,
        borderColor = tono.border,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EstadoPill(etiquetaDeEstado(citaUi.estado), tono.pillBg, tono.pillFg)
                Spacer(Modifier.width(6.dp))
                com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.DisciplinaPill(citaUi.cita.disciplina)
            }
            // Debajo de las píldoras: al lado se partía letra por letra («Ejec / utad / a el») en 360 dp.
            SubestacionType.Hint(metaDeCita(citaUi), modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                citaUi.cita.actividadNombre,
                color = SubestacionColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubestacionType.CardMeta(
                    when {
                        citaUi.estado != EstadoCita.EJECUTADA && citaUi.cita.noEnviada -> MENSAJE_NO_ENVIADA
                        citaUi.estado != EstadoCita.EJECUTADA -> "Sin registrar"
                        citaUi.cita.enCola -> "Guardado · en cola de envío"
                        else -> "Registro completo con evidencia"
                    },
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                val soloConsulta = !capturaHabilitada && citaUi.estado != EstadoCita.EJECUTADA
                val cta = when {
                    citaUi.estado == EstadoCita.EJECUTADA -> "Ver detalle ›"
                    soloConsulta -> "Solo consulta"
                    citaUi.estado == EstadoCita.VENCIDA -> "Registrar ya ›"
                    else -> "Registrar ›"
                }
                Text(
                    cta,
                    color = if (soloConsulta) SubestacionColors.TextQuaternary else SubestacionColors.Purple,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    maxLines = 1, softWrap = false
                )
            }
        }
    }
}

/** Texto de contexto junto a la píldora de estado — equivalente a `c.meta` del mock
 *  ("Pendiente este mes"/"Ejecutada DD/MM"/"No se realizó en el mes"). El cumplimiento del backend no trae la
 *  fecha de la visita: se usa la que sepa el teléfono (ver textoEjecutada) y, si no, el mes de la cita. */
private fun metaDeCita(citaUi: CitaUi): String = when (citaUi.estado) {
    EstadoCita.PENDIENTE -> listOfNotNull("Pendiente este mes", semanaDeCita(citaUi.cita)).joinToString(" · ")
    EstadoCita.VENCIDA -> "No se realizó en el mes"
    EstadoCita.EJECUTADA -> textoEjecutada(citaUi.cita)
    EstadoCita.PROGRAMADA -> listOfNotNull("Aún no toca", semanaDeCita(citaUi.cita)).joinToString(" · ")
    EstadoCita.CUANDO_SE_PUEDA -> "Sin mes fijo · hasta el 31/12"
}

/** Alto del buscador y del selector de mes, iguales para que la fila se vea pareja. */
private val ALTO_FILTRO = 46.dp

/** Selector de mes compacto tipo píldora morada — equivalente al `<select>` del mock. */
@Composable
private fun MesSelector(anio: Int, mes: Int, onSeleccionar: (Int, Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .widthIn(min = 108.dp)
                .heightIn(min = ALTO_FILTRO)
                .clip(SubestacionShapes.Input)
                .background(SubestacionColors.PurpleSurface)
                .border(1.5.dp, SubestacionColors.PurpleBorder, SubestacionShapes.Input)
                .clickable { expanded = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${nombreMes(mes).take(3)} $anio",
                color = SubestacionColors.TextSecondary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp
            )
            Icon(
                Icons.Filled.ArrowDropDown, contentDescription = "Elegir mes",
                tint = SubestacionColors.TextSecondary, modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            // Los 12 meses del año que se está viendo (no una ventana móvil relativa a
            // hoy) — el cronograma es anual, así que enero y diciembre deben poder
            // elegirse igual que cualquier otro mes.
            (1..12).map { m -> YearMonth.of(anio, m) }.forEach { ym ->
                DropdownMenuItem(
                    text = { Text("${nombreMes(ym.monthValue)} ${ym.year}") },
                    onClick = {
                        onSeleccionar(ym.year, ym.monthValue)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun EstadoVacio(mensaje: String, onReintentar: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(mensaje, textAlign = TextAlign.Center, color = SubestacionColors.TextQuaternary)
        if (onReintentar != null) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onReintentar) { Text("Reintentar", color = SubestacionColors.Purple) }
        }
    }
}

