package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionSyncIconButton
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.dashedBorder
import java.io.File


/** Responsable del registro: al editar es quien lo registró (no cambia); al registrar, el usuario en sesión. */
internal fun responsableDelRegistro(uiState: CapturaUiState): String =
    if (uiState.esEdicion && uiState.responsableOriginal.isNotBlank()) uiState.responsableOriginal
    else uiState.responsableNombre.ifBlank { "Usuario en sesión" }

/** Iniciales para el avatar circular del responsable (ej. "Hilson Puerto" -> "HP"),
 * igual que el `respIni` del mockup. */
internal fun initialesDe(nombre: String): String =
    nombre.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        .take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapturaScreen(
    networkStatus: Boolean,
    programacionId: Long = -1L,
    estacionId: Long = -1L,
    actividadId: Long = -1L,
    esInspeccion: Boolean = false,
    vencida: Boolean = false,
    mes: Int = -1,
    editandoId: Long = -1L,
    motivoEdicionInicial: String = "",
    libre: Boolean = false,
    ordenId: Long = -1L,
    viewModel: CapturaViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToCola: () -> Unit = {},
    onNavigateToPendientes: () -> Unit = {},
    onNavigateToHome: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Atrás (flecha, botón o el del sistema) retrocede un paso; en el primero, si ya hay algo
    // capturado, pregunta antes de descartarlo. Antes el Atrás del sistema cerraba el
    // formulario entero desde cualquier paso y se perdía todo sin aviso.
    var confirmarSalida by remember { mutableStateOf(false) }
    val volverOSalir: () -> Unit = {
        if (!viewModel.onAnterior()) {
            if (uiState.tieneDatosCapturados) confirmarSalida = true
            else { viewModel.descartarBorrador(); onNavigateBack() }
        }
    }
    BackHandler(enabled = !uiState.saveCompleted) { volverOSalir() }
    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Salir sin guardar?") },
            text = { Text("Se perderá lo que llevas de este registro.") },
            confirmButton = {
                TextButton(onClick = { confirmarSalida = false; viewModel.descartarBorrador(); onNavigateBack() }) { Text("Salir sin guardar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text("Seguir aquí") }
            }
        )
    }

    // Quedó un registro sin terminar de esta misma cita, orden o captura libre (guardado en el teléfono).
    if (uiState.ofrecerBorrador && !uiState.saveCompleted) {
        AlertDialog(
            onDismissRequest = {}, // hay que elegir: no se descarta por tocar fuera
            title = { Text("Tienes un registro sin terminar") },
            text = { Text("¿Continuar?") },
            confirmButton = {
                TextButton(onClick = { viewModel.continuarBorrador() }) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.empezarDeNuevo() }) { Text("Empezar de nuevo") }
            }
        )
    }

    // Al pasar a segundo plano (otra app, bloquear pantalla) se guarda lo que lleva en el teléfono.
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) viewModel.persistirBorrador()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(programacionId) {
        if (programacionId > 0L) {
            viewModel.cargarDesdeCita(programacionId, estacionId, actividadId, esInspeccion, vencida, mes)
        }
    }
    LaunchedEffect(libre) {
        if (libre) viewModel.iniciarLibre()
    }
    LaunchedEffect(ordenId) {
        if (ordenId > 0L) viewModel.cargarDesdeOrden(ordenId)
    }
    LaunchedEffect(editandoId) {
        if (editandoId > 0L) {
            viewModel.cargarParaEditar(editandoId)
            // El motivo de la edición se pide en la pantalla de Detalle (mock: panel
            // inline con "Abrir formulario"), no dentro de este wizard — llega ya
            // escrito por navegación.
            if (motivoEdicionInicial.isNotBlank()) viewModel.onMotivoEdicionChange(motivoEdicionInicial)
        }
    }
    // Ya no navega solo al guardar — antes esto pasaba en silencio (volvía atrás sin
    // ningún aviso, parecía que no había pasado nada). Ahora, en vez de un efecto que
    // navega, `uiState.saveCompleted` hace que el contenido de más abajo muestre la
    // pantalla de confirmación del mock (check grande + botones), y es el usuario
    // quien decide a dónde ir desde ahí.

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? -> uri?.let { viewModel.onFotoSeleccionada(it) } }
    )
    // rememberSaveable: si el sistema mata el proceso mientras la cámara está abierta, al volver se
    // sabe dónde quedó la foto (Uri es Parcelable y se guarda sola en el Bundle).
    var tempImageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    // Cada toque en «Falta: estado de N elementos ↑» lo sube: el paso Resultado lleva al primero sin calificar.
    var irAlPendiente by remember { mutableIntStateOf(0) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success -> if (success) tempImageUri?.let { viewModel.onFotoSeleccionada(it) } }
    )
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                val file = File(context.cacheDir, "subestacion_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                tempImageUri = uri
                takePictureLauncher.launch(uri)
            }
        }
    )

    Scaffold(
        containerColor = SubestacionColors.ScreenBackground,
        topBar = {
            Column(Modifier.background(SubestacionColors.ScreenBackground).statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp, 18.dp, 20.dp, 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SubestacionColors.PurpleSurface)
                            .clickable { volverOSalir() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás",
                            tint = SubestacionColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        SubestacionType.ScreenTitle(
                            when {
                                uiState.saveCompleted -> if (uiState.esEdicion) "Cambios guardados" else "Registro guardado"
                                uiState.esEdicion -> "Editar registro"
                                else -> "Inspección y mantenimiento"
                            }
                        )
                    }
                    if (!uiState.saveCompleted && (uiState.esEdicion || uiState.programacionId != null)) {
                        Text(
                            if (uiState.esEdicion) "editando" else "Datos de la cita",
                            color = if (uiState.esEdicion) SubestacionColors.Red else SubestacionColors.Green,
                            fontWeight = FontWeight.Bold, fontSize = 11.sp,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }
                    SubestacionSyncIconButton(onClick = onNavigateToCola)
                }
                if (!uiState.saveCompleted) {
                    Column(Modifier.fillMaxWidth().padding(20.dp, 4.dp, 20.dp, 12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(uiState.nSteps) { i ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (i < uiState.currentStep) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight)
                                )
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                        Text(
                            "PASO ${uiState.currentStep} DE ${uiState.nSteps} · ${uiState.stepName}",
                            color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp, letterSpacing = 0.4.sp
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (uiState.saveCompleted) return@Scaffold
            Surface(color = SubestacionColors.ScreenBackground, shadowElevation = 8.dp) {
                Column(Modifier.padding(20.dp, 12.dp, 20.dp, 20.dp)) {
                    val puedeAvanzar = viewModel.esPasoValido(uiState.currentStep)
                    val bloqueadoPorRed = uiState.esEdicion && uiState.currentStep == uiState.nSteps && !networkStatus
                    if (bloqueadoPorRed) {
                        SubestacionType.Hint("Necesitas conexión para guardar los cambios.", color = SubestacionColors.Red, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    if (!uiState.errorEdicion.isNullOrBlank()) {
                        SubestacionType.Hint(uiState.errorEdicion!!, color = SubestacionColors.Red, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    val label = when {
                        uiState.pasoActual == uiState.pasoRetraso && uiState.faltaRetraso != null -> uiState.faltaRetraso!!
                        uiState.pasoActual == PASO_CONTEXTO && uiState.estacionId != null && uiState.disciplinaSeleccionada.isBlank() -> "Elige la disciplina"
                        uiState.pasoActual == PASO_INTERVENIDO -> when {
                            uiState.conjuntoObligatorio && !uiState.hayConjunto -> "Marca al menos un conjunto"
                            uiState.conjuntosSinElegir.isNotEmpty() -> uiState.conjuntosSinElegir.first().let { c ->
                                if (uiState.preguntaLinea(c)) "Elige la línea" else faltaCual(c, uiState.preguntaEquipoDe(c))
                            }
                            uiState.lineasSinParte.isNotEmpty() -> "Di en qué trabajaste"
                            uiState.otroSinDestino -> "Di de cuál es el otro elemento"
                            uiState.medidasConError.any { uiState.elementoDe(it.first)?.pasoPropio != true } -> "Corrige la medida en rojo"
                            uiState.totalIntervenido == 0 -> "Continuar sin marcar"
                            // Cuenta lo mismo que el encabezado «¿Qué elementos revisaste?»: solo elementos.
                            uiState.nElementosMarcados == 0 -> "Continuar"
                            else -> "Continuar · ${uiState.nElementosMarcados} ${if (uiState.nElementosMarcados == 1) "marcado" else "marcados"}"
                        }
                        uiState.pasoActual == PASO_REPUESTOS -> when {
                            uiState.cambioRepuestos == null -> "Responde Sí o No"
                            uiState.cambioRepuestos == true && uiState.repuestoOtroSinTexto -> "Escribe qué repuesto pusiste"
                            uiState.cambioRepuestos == true && uiState.repuestosAEnviar.isEmpty() -> "Toca la parte del repuesto"
                            uiState.horasPorConfirmar.isNotEmpty() -> "Revisa las horas"
                            else -> "Continuar"
                        }
                        uiState.pasoActual == PASO_RESULTADO -> when {
                            uiState.resultado.isBlank() -> "Elige el resultado"
                            uiState.faltaDondeProblema -> "Marca dónde está el problema"
                            uiState.faltaQueEncontro -> "Falta: qué le encontraste ↑"
                            uiState.faltaEstado -> uiState.estadosQueFaltan.let { n -> "Falta: estado de $n ${if (n == 1) "elemento" else "elementos"} ↑" }
                            uiState.faltaCritico -> "Di cuál es el componente crítico"
                            uiState.faltaObservaciones -> "Escribe las observaciones"
                            else -> "Continuar"
                        }
                        uiState.pasoActual == PASO_PROPIO -> when {
                            uiState.faltaPasoPropio -> "Responde Sí o No"
                            uiState.medidasConError.isNotEmpty() -> "Corrige la medida en rojo"
                            else -> "Continuar"
                        }
                        uiState.currentStep < uiState.nSteps -> "Continuar"
                        !puedeAvanzar && uiState.esEdicion -> "Falta el motivo de la edición"
                        !puedeAvanzar -> "Falta al menos una fotografía"
                        uiState.isSaving -> "Guardando…"
                        uiState.esEdicion -> "Guardar cambios"
                        networkStatus -> "Guardar y enviar"
                        else -> "Guardar en el equipo"
                    }
                    val habilitado = puedeAvanzar && !uiState.isSaving && !bloqueadoPorRed
                    // Detenido por el estado de algún elemento: tocarlo lleva al primero sin calificar.
                    val llevaAlEstado = !habilitado && uiState.pasoActual == PASO_RESULTADO && uiState.botonLlevaAlEstado
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier
                                .height(56.dp)
                                .clip(SubestacionShapes.Button)
                                .background(SubestacionColors.PurpleSurface)
                                .clickable { volverOSalir() }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Atrás", color = SubestacionColors.TextSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(SubestacionShapes.Button)
                                .background(if (habilitado) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight)
                                .clickable(enabled = habilitado || llevaAlEstado) {
                                    if (habilitado) viewModel.onSiguiente() else irAlPendiente++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, color = if (habilitado) Color.White else SubestacionColors.TextQuaternary,
                                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        // Con el teclado abierto el contenido se acorta hasta él (edge-to-edge no lo hace solo): lo que se escribe queda a la vista.
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize().background(SubestacionColors.ScreenBackground)) {
            if (uiState.saveCompleted) {
                PantallaGuardado(
                    esEdicion = uiState.esEdicion,
                    online = networkStatus,
                    estadoEnvio = uiState.estadoEnvio,
                    onSiguientePendiente = {
                        viewModel.onConfirmacionMostrada()
                        onNavigateToPendientes()
                    },
                    onVolverInicio = {
                        viewModel.onConfirmacionMostrada()
                        onNavigateToHome()
                    }
                )
            } else if (uiState.cargandoEdicion) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SubestacionColors.Purple)
                }
            } else when (uiState.pasoActual) {
                // Modo cita: la estación/actividad/disciplina/tipo de mantenimiento ya vienen fijos
                // de la cita — PasoCita reemplaza a Contexto+Actividad en uno solo.
                PASO_CITA -> PasoCita(uiState, viewModel)
                PASO_CONTEXTO -> PasoContexto(uiState, viewModel)
                PASO_ACTIVIDAD -> PasoActividad(uiState, viewModel)
                PASO_INTERVENIDO -> PasoIntervenido(uiState, viewModel)
                PASO_PROPIO -> PasoPropio(uiState, viewModel)
                PASO_REPUESTOS -> PasoRepuestos(uiState, viewModel)
                PASO_RESULTADO -> PasoResultado(uiState, viewModel, irAlPendiente) { irAlPendiente++ }
                else -> PasoEvidencia(
                    uiState = uiState,
                    onTakePhoto = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    onPickPhoto = { pickImageLauncher.launch("image/*") },
                    onRemovePhoto = { viewModel.onFotoRemovida(it) }
                )
            }
        }
    }
}

@Composable
private fun PasoEvidencia(
    uiState: CapturaUiState,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: (Uri) -> Unit
) {
    val fotoObligatoria = uiState.fotoObligatoria && uiState.fotos.isEmpty()
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SubestacionType.SectionLabel("Fotografías")
                if (!uiState.esEdicion) {
                    SubestacionType.Hint(
                        if (uiState.fotos.isNotEmpty()) "${uiState.fotos.size} en el equipo"
                        else if (fotoObligatoria) (if (uiState.ordenMode) "Obligatoria · cómo quedó" else "Obligatoria") else "Opcional",
                        color = if (fotoObligatoria) SubestacionColors.Red else SubestacionColors.TextQuaternary
                    )
                }
            }
        }
        // Editar (PUT /ejecuciones/{id}) no acepta fotos — el backend no las incluye en
        // EjecucionEditRequest. Se avisa en vez de mostrar cámara/galería, que aquí no
        // harían nada útil.
        if (uiState.esEdicion) {
            item {
                Box(
                    Modifier.fillMaxWidth().clip(SubestacionShapes.Card).background(SubestacionColors.PurpleSurface)
                        .padding(14.dp)
                ) {
                    Text(
                        "Las fotografías no se modifican al editar — se conservan las del registro original. Puedes verlas en el detalle.",
                        color = SubestacionColors.TextSecondary, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp
                    )
                }
            }
        }
        // Cuadrícula armada a mano (no LazyVerticalGrid) para que crezca con el
        // contenido dentro del LazyColumn de la pantalla — con la grilla perezosa
        // anidada, la altura se calculaba a mano con una fórmula que redondeaba
        // para abajo (con 2, 5, 8… fotos faltaba la última fila, quedaba cortada).
        // Acá cada fila es un `item` normal, así que toda la pantalla se desplaza
        // de forma natural y siempre se ve completa.
        val celdas: List<@Composable () -> Unit> = if (uiState.esEdicion) emptyList() else buildList {
            add {
                Column(
                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                        .background(SubestacionColors.DashedUploadBg)
                        .dashedBorder(SubestacionColors.DashedUploadBorder, cornerRadius = 14.dp)
                        .clickable(onClick = onTakePhoto),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = SubestacionColors.Purple)
                    Spacer(Modifier.height(4.dp))
                    Text("Cámara", color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }
            }
            add {
                Column(
                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(2.dp, SubestacionColors.PurpleBorderLight, RoundedCornerShape(14.dp))
                        .clickable(onClick = onPickPhoto),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = SubestacionColors.Purple)
                    Spacer(Modifier.height(4.dp))
                    Text("Galería", color = SubestacionColors.Purple, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }
            }
            uiState.fotos.forEach { uri ->
                add {
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(SubestacionColors.PhotoGradientStart, SubestacionColors.PhotoGradientEnd)))
                    ) {
                        AsyncImage(
                            model = uri, contentDescription = null,
                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)).clickable { onRemovePhoto(uri) },
                            contentAlignment = Alignment.Center
                        ) { Text("×", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                    }
                }
            }
        }
        celdas.chunked(3).forEach { fila ->
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    fila.forEach { celda ->
                        Box(Modifier.weight(1f)) { celda() }
                    }
                    repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (!uiState.esEdicion) {
            item { SubestacionType.Hint("Se guardan en el equipo y se suben solas cuando haya señal.") }
        }
        item { TarjetaResumen(uiState, responsableDelRegistro(uiState)) }
    }
}


/**
 * Pantalla de confirmación final del mock (`isDone`): check grande, mensaje según
 * edición/conexión, nota ámbar de idempotencia, y dos botones para decidir a dónde
 * ir — reemplaza el Toast anterior, que no dejaba ninguna huella visual de que el
 * registro se había guardado.
 */
@Composable
private fun PantallaGuardado(
    esEdicion: Boolean,
    online: Boolean,
    estadoEnvio: EstadoEnvio?,
    onSiguientePendiente: () -> Unit,
    onVolverInicio: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(28.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .size(82.dp)
                .clip(CircleShape)
                .background(SubestacionColors.GreenBg),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", color = SubestacionColors.Green, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (esEdicion) "Cambios guardados" else "Registro guardado",
            color = SubestacionColors.TextPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 23.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            textoConfirmacion(esEdicion, online, estadoEnvio),
            color = SubestacionColors.TextTertiary,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(SubestacionShapes.Card)
                .background(SubestacionColors.AmberBg)
                .border(1.dp, SubestacionColors.AmberBorder, SubestacionShapes.Card)
                .padding(14.dp)
        ) {
            Text(
                "Se envía solo cuando haya señal. Aunque se reintente varias veces, el registro queda una sola vez.",
                color = SubestacionColors.Amber,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(SubestacionShapes.Button)
                .background(SubestacionColors.Purple)
                .clickable(onClick = onSiguientePendiente),
            contentAlignment = Alignment.Center
        ) {
            Text("Siguiente pendiente", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(SubestacionShapes.Button)
                .background(SubestacionColors.PurpleSurface)
                .clickable(onClick = onVolverInicio),
            contentAlignment = Alignment.Center
        ) {
            Text("Volver al inicio", color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
    }
}

/**
 * Lo que de verdad pasó con el envío (estado del registro en el equipo), no solo si hay red:
 * con el backend caído y señal en el teléfono se decía "se envió correctamente" y el registro
 * seguía en cola.
 */
internal fun textoConfirmacion(esEdicion: Boolean, online: Boolean, estadoEnvio: EstadoEnvio?): String = when {
    esEdicion -> "La edición quedó registrada con su motivo en el historial del registro."
    estadoEnvio == EstadoEnvio.ENVIADO ->
        "El registro se envió y quedó sincronizado con el servidor. Si lleva fotos, terminan de subir solas (se ven en la Cola de sincronización)."
    estadoEnvio == EstadoEnvio.NO_ENVIADO ->
        "El registro quedó guardado en el dispositivo, pero todavía no se pudo enviar al servidor. Se reintentará automáticamente; puedes revisarlo en la Cola de sincronización."
    !online -> "El registro quedó guardado en el dispositivo. Se sincronizará automáticamente en cuanto haya conexión."
    else -> "El registro quedó guardado en el dispositivo y se está enviando al servidor…"
}
