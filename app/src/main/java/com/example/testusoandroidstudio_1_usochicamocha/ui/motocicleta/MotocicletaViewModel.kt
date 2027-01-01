package com.example.testusoandroidstudio_1_usochicamocha.ui.motocicleta

import com.example.testusoandroidstudio_1_usochicamocha.ui.shared.mensajeParaUsuario
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.InspeccionMotoRepository
import android.annotation.SuppressLint
import android.util.Log
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testusoandroidstudio_1_usochicamocha.data.local.TokenManager
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Moto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ubicacion
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoMotoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DocumentoMotoDao
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.InspeccionMotoPendiente
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.moto.GetLocalMotosUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.moto.GetLocalUbicacionesUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.inspeccionmoto.SaveInspeccionMotoLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.inspeccionmoto.SyncInspeccionMotoUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.LocalSyncCoordinator
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.MotoOilChangeRepository
import com.example.testusoandroidstudio_1_usochicamocha.data.local.PresionLlantasJson
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.LlantasRepository
import com.example.testusoandroidstudio_1_usochicamocha.ui.shared.llantas.PresionLlantasState
import com.example.testusoandroidstudio_1_usochicamocha.ui.shared.inspection.incrementoKm
// import com.example.testusoandroidstudio_1_usochicamocha.util.Constants // Removido por solicitud del usuario
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

// ─── CONSTANTES DE UMBRAL DE KILOMETRAJE ────────────────────────────────────
/** Diferencia límite para el rango VERDE (hasta 200km es normal) */
private const val KM_YELLOW_THRESHOLD = 200
/** Diferencia mínima para mostrar alerta ROJA por exceso (incremento extremo, en km) */
private const val KM_RED_THRESHOLD = 1000
/** Días antes del vencimiento para marcar "Próximo a Vencer" — alineado con el umbral
 * AMARILLO del backend (DocumentAlertCalculator.java) para no desincronizar la app. */
private const val UMBRAL_DIAS_POR_VENCER = 45

/** Estado de un documento individual (SOAT, Tecno, Licencia) */
data class DocumentoState(
    val estadoDoc: String = "",         // Vigente / Próximo a Vencer / Vencido
    val diasRestantes: Long = 0L,       // Días de diferencia (negativo = vencido)
    val imagenUrl: String? = null,      // URL de la imagen guardada en servidor
    val imagenUri: Uri? = null,         // URI local de imagen nueva (cámara/galería)
    val yaRegistrado: Boolean = false,  // true si ya existe en el sistema
    val vigenciaMaster: String = ""    // Fecha de referencia inalterable (Base de Datos Maestra)
)

data class MotocicletaUiState(
    val motocicletas: List<Moto> = emptyList(),
    val ubicaciones: List<Ubicacion> = emptyList(),
    val isLoadingData: Boolean = false,

    val selectedMoto: Moto? = null,
    val selectedUbicacion: Ubicacion? = null,
    val kilometraje: String = "",
    val kilometrajeMinimo: Int = 0,
    val kilometrajeError: String? = null,
    val kmEsInvalido: Boolean = false,
    val kmAlertMessage: String = "",
    val showKmAlert: Boolean = false,       // Rojo: menor al registrado OR exceso >=800
    val showKmYellowAlert: Boolean = false, // Amarillo: incremento 300-800 o igual
    val kmYellowConfirmed: Boolean = false,
    val kmColorEstado: Int? = null,

    // Documentos agrupados en DocumentoState
    val soat: DocumentoState = DocumentoState(),
    val revisionTecno: DocumentoState = DocumentoState(),
    val licencia: DocumentoState = DocumentoState(),
    val licenciaCategoria: String = "",

    val checkExtintor: String = "No Aplica",
    val isLoadingDocumentos: Boolean = false,
    // Bloqueo de inspección por documentos vencidos / próximos a vencer
    val documentosVencidos: List<String> = emptyList(),
    val documentosPorVencer: List<String> = emptyList(),
    val showDocumentoVencidoDialog: Boolean = false,
    val showDocumentoPorVencerDialog: Boolean = false,
    val estadoVehiculo: String = "",
    val conscienteResponsabilidad: String = "Si",
    val aprobadoRuta: String = "Si",
    val observaciones: String = "",
    val responsable: String = "",

    // Inspección Mecánica Moto (Bueno / Regular / Malo)
    val checkNivelAceite: String = "",
    val checkEstadoLlantas: String = "",
    val checkEstadoLuces: String = "",

    // Presión de llantas según el perfil de la moto (no bloquea si está fuera de rango)
    val presionLlantas: PresionLlantasState = PresionLlantasState(),

    val isSaveButtonEnabled: Boolean = false,
    val isSaving: Boolean = false,
    val saveCompleted: Boolean = false,
    val errorMessage: String? = null,

    // Hub features
    val pendingInspecciones: List<InspeccionMotoPendiente> = emptyList(),
    val pendingOilChanges: List<com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotoOilChangeEntity> = emptyList(),
    val isSyncingMotos: Boolean = false,
    val isSyncingUbicaciones: Boolean = false,
    val isSyncingDocumentos: Boolean = false,
    val isSyncingPending: Boolean = false,
    val isSyncingOilChanges: Boolean = false,
    val syncMessage: String? = null,
    val userRole: String = "OPERARIO"
)

@HiltViewModel
class MotocicletaViewModel @Inject constructor(
    private val tokenManager: TokenManager,
    private val apiService: ApiService,
    private val getLocalMotosUseCase: GetLocalMotosUseCase,
    private val getLocalUbicacionesUseCase: GetLocalUbicacionesUseCase,
    private val saveInspeccionMotoLocalUseCase: SaveInspeccionMotoLocalUseCase,
    private val syncInspeccionMotoUseCase: SyncInspeccionMotoUseCase,
    private val getPendingInspeccionesMotoUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.inspeccionmoto.GetPendingInspeccionesMotoUseCase,
    private val documentoMotoDao: DocumentoMotoDao,
    private val localSyncCoordinator: LocalSyncCoordinator,
    private val motoOilChangeRepository: MotoOilChangeRepository,
    private val llantasRepository: LlantasRepository,
    private val inspeccionMotoRepository: InspeccionMotoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MotocicletaUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadMotos()
        loadUbicaciones()
        loadUsername()
        observeUserRole()
        observePending()
        observePendingOilChanges()
        observeSyncStatuses()
    }

    private fun loadUsername() {
        viewModelScope.launch {
            val username = tokenManager.getUsername().first() ?: ""
            _uiState.update { it.copy(responsable = username) }
        }
    }

    private fun observeUserRole() {
        tokenManager.getRole().onEach { role ->
            _uiState.update { it.copy(userRole = role ?: "OPERARIO") }
        }.launchIn(viewModelScope)
    }

    private fun observePending() {
        getPendingInspeccionesMotoUseCase().onEach { list ->
            _uiState.update { it.copy(pendingInspecciones = list) }
        }.launchIn(viewModelScope)
    }

    private fun observePendingOilChanges() {
        motoOilChangeRepository.getAllFlow().onEach { list ->
            val pending = list.filter { !it.isSynced }
            _uiState.update { it.copy(pendingOilChanges = pending) }
        }.launchIn(viewModelScope)
    }

    private fun observeSyncStatuses() {
        // Observamos estados del coordinador
        localSyncCoordinator.observeSyncTrigger(
            LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.MOTOS_ONLY)
        ).onEach { isRunning ->
            _uiState.update { it.copy(isSyncingMotos = isRunning) }
        }.launchIn(viewModelScope)

        localSyncCoordinator.observeSyncTrigger(
            LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.UBICACIONES_ONLY)
        ).onEach { isRunning ->
            _uiState.update { it.copy(isSyncingUbicaciones = isRunning) }
        }.launchIn(viewModelScope)

        localSyncCoordinator.observeSyncTrigger(
            LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.DOCUMENTS_ONLY)
        ).onEach { isRunning ->
            _uiState.update { it.copy(isSyncingDocumentos = isRunning) }
        }.launchIn(viewModelScope)

        localSyncCoordinator.observeSyncTrigger(
            LocalSyncCoordinator.SyncTrigger.FormSaved("Motocicleta")
        ).onEach { isRunning ->
            _uiState.update { it.copy(isSyncingPending = isRunning) }
        }.launchIn(viewModelScope)
    }

    fun onSyncAllClicked() {
        viewModelScope.launch {
            _uiState.update { it.copy(syncMessage = "Sincronizando datos...") }
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.MOTOS_ONLY))
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.UBICACIONES_ONLY))
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.DOCUMENTS_ONLY))
        }
    }

    fun onSyncPlacasYUnidadesClicked() {
        viewModelScope.launch {
            _uiState.update { it.copy(syncMessage = "Sincronizando placas y unidades...") }
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.MOTOS_ONLY))
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.UBICACIONES_ONLY))
        }
    }

    // Mantenidos por compatibilidad interna
    fun onSyncMotosClicked() {
        viewModelScope.launch {
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.MOTOS_ONLY))
            _uiState.update { it.copy(syncMessage = "Sincronizando placas...") }
        }
    }

    fun onSyncUbicacionesClicked() {
        viewModelScope.launch {
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.UBICACIONES_ONLY))
            _uiState.update { it.copy(syncMessage = "Sincronizando unidades...") }
        }
    }

    fun onSyncDocumentosClicked() {
        viewModelScope.launch {
            localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.DOCUMENTS_ONLY))
            _uiState.update { it.copy(syncMessage = "Sincronizando documentos...") }
        }
    }

    fun onSyncPendingClicked() {
        syncPendingInspections()
    }

    fun onSyncOilChangesClicked() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingOilChanges = true, syncMessage = "Sincronizando cambios de aceite...") }
            try {
                val result = motoOilChangeRepository.syncPending()
                if (result.isSuccess) {
                    Log.d("MotocicletaVM", "✅ Cambios de aceite sincronizados correctamente")
                    val sinCantidad = _uiState.value.pendingOilChanges.count { it.quantity == null }
                    val mensaje = if (sinCantidad > 0)
                        "⚠️ $sinCantidad cambio(s) de aceite sin cantidad no se pueden enviar: elimínelos y regístrelos de nuevo."
                    else "✅ Sincronización completada"
                    _uiState.update { it.copy(isSyncingOilChanges = false, syncMessage = mensaje) }
                } else {
                    val error = result.exceptionOrNull()
                    Log.e("MotocicletaVM", "❌ Error sincronizando cambios de aceite: ${error?.message}")
                    val mensaje = mensajeParaUsuario(error, "No se pudieron enviar los cambios de aceite. Intenta de nuevo.")
                    _uiState.update { it.copy(isSyncingOilChanges = false, syncMessage = "❌ $mensaje") }
                }
            } catch (e: Exception) {
                Log.e("MotocicletaVM", "❌ Excepción sincronizando cambios de aceite", e)
                val mensaje = mensajeParaUsuario(e, "No se pudieron enviar los cambios de aceite. Intenta de nuevo.")
                _uiState.update { it.copy(isSyncingOilChanges = false, syncMessage = "❌ $mensaje") }
            }
        }
    }

    fun onDeletePendingOilChange(localId: Int) {
        viewModelScope.launch { motoOilChangeRepository.deletePending(localId) }
    }

    /** Cambio de aceite rechazado por el servidor: vuelve a la cola y se envía de nuevo. */
    fun onReintentarOilChange(localId: Int) {
        viewModelScope.launch {
            motoOilChangeRepository.reintentar(localId)
            onSyncOilChangesClicked()
        }
    }

    /** Inspección rechazada por el servidor: vuelve a la cola y se envía de nuevo. */
    fun onReintentarInspeccion(uuid: String) {
        viewModelScope.launch {
            inspeccionMotoRepository.reintentar(uuid)
            syncPendingInspections()
        }
    }

    fun onEliminarInspeccionRechazada(uuid: String) {
        viewModelScope.launch { inspeccionMotoRepository.eliminarPendiente(uuid) }
    }

    fun clearSyncMessage() {
        _uiState.update { it.copy(syncMessage = null) }
    }

    private fun loadMotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true) }
            getLocalMotosUseCase().collect { motos ->
                _uiState.update { it.copy(motocicletas = motos, isLoadingData = false) }

                if (motos.isEmpty()) {
                    Log.d("MotocicletaVM", "⚠️ Lista de motos vacía, disparando MASTER_DATA sync")
                    localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.MASTER_DATA))
                } else {
                    Log.d("MotocicletaVM", "✅ Motos sincronizadas: ${motos.size}")
                    motos.forEach { moto ->
                        Log.d("MotocicletaVM", "   - ID=${moto.id}, Placa=${moto.placa}, Marca=${moto.marca}")
                        if (moto.id == 0) {
                            Log.w("MotocicletaVM", "⚠️ ⚠️ ALERTA: Moto con ID=0 no podrá sincronizar inspecciones: ${moto.placa}")
                        }
                    }
                }
            }
        }
    }

    private fun loadUbicaciones() {
        viewModelScope.launch {
            getLocalUbicacionesUseCase().collect { ubicaciones ->
                _uiState.update { it.copy(ubicaciones = ubicaciones) }
                if (ubicaciones.isEmpty()) {
                    android.util.Log.d("MotocicletaVM", "Empty locations list, triggering sync")
                    localSyncCoordinator.coordinateSync(LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.MASTER_DATA))
                }
            }
        }
    }

    fun onMotoSelected(moto: Moto) {
        Log.d("MotocicletaVM", "📌 Moto seleccionada: ${moto.placa}")
        Log.d("MotocicletaVM", "   - ID: ${moto.id}")
        Log.d("MotocicletaVM", "   - Marca: ${moto.marca}")
        Log.d("MotocicletaVM", "   - idUbicacionBase: ${moto.idUbicacionBase}")

        val autoUbicacion = if (moto.idUbicacionBase > 0)
            _uiState.value.ubicaciones.firstOrNull { it.id == moto.idUbicacionBase }
        else null

        if (autoUbicacion != null) {
            Log.d("MotocicletaVM", "   - Ubicación base auto-seleccionada: ${autoUbicacion.id}")
        } else {
            Log.w("MotocicletaVM", "   - ⚠️ Sin ubicación base (idUbicacionBase=${moto.idUbicacionBase})")
        }

        _uiState.update { it.copy(
            selectedMoto = moto,
            selectedUbicacion = autoUbicacion ?: it.selectedUbicacion,
            presionLlantas = it.presionLlantas.paraActivo(null)
        ) }
        loadDocumentosForMoto(moto.placa)
        validate()
        viewModelScope.launch {
            val config = llantasRepository.configVehiculo(moto.id)
            // Si mientras tanto eligió otra moto, este resultado ya no aplica.
            if (_uiState.value.selectedMoto?.id == moto.id) {
                _uiState.update { it.copy(presionLlantas = it.presionLlantas.paraActivo(config)) }
                validate()
            }
        }
    }

    fun onPresionLlantaChange(codigo: String, texto: String) {
        _uiState.update { it.copy(presionLlantas = it.presionLlantas.conValor(codigo, texto)) }
        validate()
    }

    /** Aviso de llantas fuera de rango: el operario decide guardar igual y calibrar después. */
    fun onPresionLlantasGuardarIgual() {
        _uiState.update { it.copy(presionLlantas = it.presionLlantas.copy(mostrarAvisoCalibrar = false, avisoConfirmado = true)) }
        onSaveClick()
    }

    fun onPresionLlantasRevisar() {
        _uiState.update { it.copy(presionLlantas = it.presionLlantas.copy(mostrarAvisoCalibrar = false)) }
    }

    fun onUbicacionSelected(ubicacion: Ubicacion) {
        _uiState.update { it.copy(selectedUbicacion = ubicacion) }
        validate()
    }

    fun onKilometrajeChange(value: String) {
        // Limpiar TODOS los estados de alerta anteriores al escribir nuevo valor
        _uiState.update { it.copy(
            kilometraje = value,
            kmYellowConfirmed = false,
            showKmAlert = false,
            showKmYellowAlert = false
        ) }

        val km = value.toIntOrNull() ?: 0
        val kmMin = _uiState.value.kilometrajeMinimo
        val diff = if (km > 0 && kmMin > 0) km - kmMin else Int.MIN_VALUE

        val nuevoColorEstado: Int? = when {
            km <= 0   -> null
            kmMin == 0 -> null
            diff < 0  -> 2
            diff in 0..KM_YELLOW_THRESHOLD -> 0
            diff in (KM_YELLOW_THRESHOLD + 1) until KM_RED_THRESHOLD -> 1
            else -> 2
        }

        // Validación Roja (Bloqueante) silenciosa para el botón
        val isLowerThanMin = km > 0 && kmMin > 0 && km < kmMin
        _uiState.update { it.copy(
            kmEsInvalido = isLowerThanMin,
            kilometrajeError = null,
            kmColorEstado = nuevoColorEstado
        ) }
        validate()
    }

    /**
     * Se activa cuando el campo de kilometraje pierde el foco (onBlur).
     * - diff < 0           → Alerta ROJA  (menor al registrado)
     * - diff == 0          → Alerta AMARILLA (igual al registrado)
     * - 300 <= diff < 800  → Alerta AMARILLA (incremento inusual)
     * - diff >= 800        → Alerta ROJA  (incremento excesivo)
     * - 0 < diff < 300     → Sin alerta (rango normal, campo verde)
     */
    fun onKilometrajeBlur() {
        val km = _uiState.value.kilometraje.toIntOrNull() ?: return
        val kmMin = _uiState.value.kilometrajeMinimo
        val diff = incrementoKm(km, kmMin)
        if (km <= 0) return

        when {
            // ROJO: menor al último registrado
            diff < 0 -> _uiState.update { it.copy(
                showKmAlert = true,
                kmAlertMessage = "El kilometraje ingresado es incorrecto. Verifique el valor."
            )}
            // ROJO: exceso extremo >=800 km
            diff >= KM_RED_THRESHOLD -> _uiState.update { it.copy(
                showKmAlert = true,
                kmAlertMessage = "El valor del kilometraje no es válido. Verifique el valor."
            )}
            // AMARILLO: incremento superior a 200km y menor a 1000km
            diff > KM_YELLOW_THRESHOLD -> {
                _uiState.update { it.copy(
                    showKmYellowAlert = true,
                    kmYellowConfirmed = false,
                    kmAlertMessage = "El kilómetraje parece inusual. ¿Está seguro de que es correcto?"
                )}
            }
            // VERDE: 0 <= diff <= 200 → sin alerta, rango normal
        }
    }

    fun onKmAlertDismiss() {
        _uiState.update { it.copy(
            showKmAlert = false,
            kmEsInvalido = false
        ) }
    }

    fun onCancelRedKmHighlight() {
        _uiState.update { it.copy(showKmAlert = false) }
    }

    fun onConfirmKmException() {
        _uiState.update { it.copy(showKmYellowAlert = false, kmYellowConfirmed = true) }
        validate()
    }

    fun onCancelKmHighlight() {
        _uiState.update { it.copy(showKmYellowAlert = false, kmYellowConfirmed = false) }
    }

    fun onKmYellowAlertDismiss() {
        _uiState.update { it.copy(showKmYellowAlert = false) }
    }

    fun onEstadoVehiculoChange(value: String) {
        _uiState.update { it.copy(estadoVehiculo = value) }
        validate()
    }

    fun onObservacionesChange(value: String) {
        _uiState.update { it.copy(observaciones = value) }
        validate()
    }

    fun onCheckNivelAceiteChange(value: String) {
        _uiState.update { it.copy(checkNivelAceite = value) }
        validate()
    }

    fun onCheckEstadoLlantasChange(value: String) {
        _uiState.update { it.copy(checkEstadoLlantas = value) }
        validate()
    }

    fun onCheckEstadoLucesChange(value: String) {
        _uiState.update { it.copy(checkEstadoLuces = value) }
        validate()
    }

    // ── Documentación — confirmación manual del inspector ────────────────────
    fun onDocEstadoChange(doc: String, estado: String) {
        _uiState.update { s ->
            when (doc) {
                "Soat"     -> s.copy(soat = s.soat.copy(estadoDoc = estado))
                "Tecno"    -> s.copy(revisionTecno = s.revisionTecno.copy(estadoDoc = estado))
                "Licencia" -> s.copy(licencia = s.licencia.copy(estadoDoc = estado))
                else       -> s
            }
        }
    }

    // ─── CARGA DE DOCUMENTOS ────────────────────────────────────────────────
    private fun loadDocumentosForMoto(placa: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(
                isLoadingDocumentos = true,
                soat          = DocumentoState(),
                revisionTecno = DocumentoState(),
                licencia      = DocumentoState()
            ) }
            
            // 1. CARGA INMEDIATA DESDE CACHE LOCAL
            try {
                val cached = documentoMotoDao.getByPlaca(placa)
                if (cached.isNotEmpty()) {
                    android.util.Log.d("DocsMoto", "💾 [Cache] Cargando ${cached.size} registros inmediatamente")
                    aplicarDocumentosDesdeCache(cached)
                }
            } catch (e: Exception) {
                android.util.Log.e("DocsMoto", "⚠️ Error cargando cache inicial: ${e.message}")
            }

            // 2. CARGA DESDE EL SERVIDOR (Sincronización)
            try {
                android.util.Log.d("DocsMoto", "📡 [API] Solicitando datos para placa: $placa")
                val resp = apiService.getDocumentosByPlaca(placa)
                val apiDocs = if (resp.isSuccessful) resp.body() ?: emptyList() else emptyList()
                
                if (resp.isSuccessful) {
                    android.util.Log.d("DocsMoto", "✅ [API] Recibidos ${apiDocs.size} documentos")

                    // Actualizar el cache local con lo del servidor (Limpiar primero para evitar duplicados)
                    val entities = apiDocs.mapNotNull { apiDoc ->
                        val fechaApi = apiDoc.fechaVencimiento ?: apiDoc.mesyear ?: ""
                        if (fechaApi.isNotBlank()) {
                            com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoMotoEntity(
                                tipoDocumento = apiDoc.tipoDocumento,
                                placa = placa,
                                vigencia = fechaApi,
                                kilometrajeActual = apiDoc.vehiculoKilometrajeActual ?: 0,
                                imagenUrl = apiDoc.imagenUrl
                            )
                        } else null
                    }
                    if (entities.isNotEmpty()) {
                        documentoMotoDao.refreshForPlaca(placa, entities)
                    }

                    val kmMinimo = apiDocs.mapNotNull { it.vehiculoKilometrajeActual }.firstOrNull() ?: 0

                    _uiState.update { s ->
                        val soatApi  = apiDocs.find { it.tipoDocumento == "SOAT" }
                        val tecnoApi = apiDocs.find { it.tipoDocumento == "REVISION_TECNO" }

                        val soatFecha  = soatApi?.fechaVencimiento?.takeIf { it.isNotBlank() } ?: soatApi?.mesyear ?: ""
                        val tecnoFecha = tecnoApi?.fechaVencimiento?.takeIf { it.isNotBlank() } ?: tecnoApi?.mesyear ?: ""

                        // Licencia del conductor — viene del perfil del usuario, no del vehículo
                        var licFecha = ""
                        var licImagenUrl: String? = null
                        var licCategoria = ""
                        try {
                            val userResp = apiService.getUsuarioActual()
                            if (userResp.isSuccessful) {
                                val user = userResp.body()
                                licFecha     = user?.licenseExpiry      ?: ""
                                licImagenUrl = user?.licenseDocumentUrl
                                licCategoria = user?.licenseCategory    ?: ""
                            }
                        } catch (e: Exception) {
                            android.util.Log.w("DocsMoto", "No se pudo cargar licencia del usuario: ${e.message}")
                        }

                        val (soatEst, soatDias)   = calcularEstadoPorDias(soatFecha)
                        val (tecnoEst, tecnoDias) = calcularEstadoPorDias(tecnoFecha)
                        val (licEst, licDias)     = calcularEstadoPorDias(licFecha)

                        android.util.Log.d("DocsMoto", "🔄 [API] SOAT: $soatEst($soatDias d) TECNO: $tecnoEst($tecnoDias d) LIC: $licEst($licDias d)")

                        // Actualizar cache con licencia del usuario
                        val licEntity = com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoMotoEntity(
                            tipoDocumento = "LICENCIA", placa = placa,
                            vigencia = licFecha, kilometrajeActual = kmMinimo, imagenUrl = licImagenUrl
                        )
                        if (licFecha.isNotBlank()) {
                            try { documentoMotoDao.refreshForPlaca(placa, entities + licEntity) } catch (_: Exception) {}
                        }

                        s.copy(
                            soat              = s.soat.copy(vigenciaMaster = soatFecha, estadoDoc = soatEst, diasRestantes = soatDias, yaRegistrado = true, imagenUrl = soatApi?.imagenUrl),
                            revisionTecno     = s.revisionTecno.copy(vigenciaMaster = tecnoFecha, estadoDoc = tecnoEst, diasRestantes = tecnoDias, yaRegistrado = true, imagenUrl = tecnoApi?.imagenUrl),
                            licencia          = s.licencia.copy(vigenciaMaster = licFecha, estadoDoc = licEst, diasRestantes = licDias, yaRegistrado = licFecha.isNotBlank(), imagenUrl = licImagenUrl),
                            licenciaCategoria = licCategoria,
                            kilometrajeMinimo = kmMinimo,
                            isLoadingDocumentos = false
                        )
                    }
                    _uiState.update { evaluarBloqueoDocumentos(it) }
                } else {
                    _uiState.update { it.copy(isLoadingDocumentos = false) }
                    _uiState.update { evaluarBloqueoDocumentos(it) }
                }

            } catch (e: Exception) {
                android.util.Log.e("DocsMoto", "💥 Error API: ${e.message}", e)
                _uiState.update { it.copy(isLoadingDocumentos = false) }
                _uiState.update { evaluarBloqueoDocumentos(it) }
            }
            validate()
        }
    }

    fun clearLocalCache() {
        val placa = _uiState.value.selectedMoto?.placa ?: return
        viewModelScope.launch {
            try {
                documentoMotoDao.deleteByPlaca(placa)
                _uiState.update { it.copy(
                    soat = DocumentoState(),
                    revisionTecno = DocumentoState(),
                    licencia = DocumentoState(),
                    errorMessage = "Caché de $placa limpiado. Recargando..."
                )}
                android.util.Log.d("DocsMoto", "🗑️ Caché limpiado para placa $placa")
                loadDocumentosForMoto(placa)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Error limpiando caché: ${e.message}") }
            }
        }
    }

    private fun aplicarDocumentosDesdeCache(cached: List<com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoMotoEntity>) {
        val soat  = cached.find { it.tipoDocumento == "SOAT" }
        val tecno = cached.find { it.tipoDocumento == "REVISION_TECNO" }
        val lic   = cached.find { it.tipoDocumento == "LICENCIA" }

        val (soatEst, soatDias)   = calcularEstadoPorDias(soat?.vigencia ?: "")
        val (tecnoEst, tecnoDias) = calcularEstadoPorDias(tecno?.vigencia ?: "")
        val (licEst, licDias)     = calcularEstadoPorDias(lic?.vigencia ?: "")

        _uiState.update { s ->
            s.copy(
                soat          = if (soat != null) s.soat.copy(vigenciaMaster = soat.vigencia, estadoDoc = soatEst, diasRestantes = soatDias, yaRegistrado = true, imagenUrl = soat.imagenUrl) else s.soat,
                revisionTecno = if (tecno != null) s.revisionTecno.copy(vigenciaMaster = tecno.vigencia, estadoDoc = tecnoEst, diasRestantes = tecnoDias, yaRegistrado = true, imagenUrl = tecno.imagenUrl) else s.revisionTecno,
                licencia      = if (lic != null) s.licencia.copy(vigenciaMaster = lic.vigencia, estadoDoc = licEst, diasRestantes = licDias, yaRegistrado = true, imagenUrl = lic.imagenUrl) else s.licencia,
                kilometrajeMinimo = cached.maxOfOrNull { it.kilometrajeActual } ?: 0
            )
        }
        // Nota: el modal de bloqueo/advertencia NO se dispara aquí — solo prepara los
        // campos para que se vean de inmediato. Se evalúa una sola vez, con el dato más
        // confiable disponible, al terminar el intento de refresco desde el API (ver
        // loadDocumentosForMoto). Si esto también evaluara, la caché podría abrir un modal
        // (ej. ámbar) que el API sustituye un instante después por otro (ej. rojo), y el
        // usuario ve "dos modales" parpadeando en sucesión.
        validate()
    }

    /** Evalúa los estados de SOAT/Tecno/Licencia ya calculados y decide si la
     * inspección debe bloquearse (documento vencido) o solo advertirse (próximo a vencer). */
    private fun evaluarBloqueoDocumentos(s: MotocicletaUiState): MotocicletaUiState {
        // La licencia es del conductor logueado (perfil de usuario), no un documento
        // de la moto — se rotula distinto para no inducir a confusión en el modal.
        val vencidos = buildList {
            if (s.soat.estadoDoc == "Vencido") add("SOAT de la moto")
            if (s.revisionTecno.estadoDoc == "Vencido") add("Tecnomecánica de la moto")
            if (s.licencia.estadoDoc == "Vencido") add("Licencia de Conducción del conductor")
        }
        val porVencer = buildList {
            if (s.soat.estadoDoc == "Próximo a Vencer") add("SOAT de la moto")
            if (s.revisionTecno.estadoDoc == "Próximo a Vencer") add("Tecnomecánica de la moto")
            if (s.licencia.estadoDoc == "Próximo a Vencer") add("Licencia de Conducción del conductor")
        }
        return s.copy(
            documentosVencidos = vencidos,
            documentosPorVencer = porVencer,
            showDocumentoVencidoDialog = vencidos.isNotEmpty(),
            showDocumentoPorVencerDialog = vencidos.isEmpty() && porVencer.isNotEmpty()
        )
    }

    fun onDocumentoVencidoDialogDismiss() {
        _uiState.update { it.copy(showDocumentoVencidoDialog = false) }
    }

    fun onDocumentoPorVencerDialogDismiss() {
        _uiState.update { it.copy(showDocumentoPorVencerDialog = false) }
    }

    private suspend fun cargarDesdeCache(placa: String) {
        val cached = documentoMotoDao.getByPlaca(placa)
        if (cached.isNotEmpty()) {
            val cachedItems = cached.map { Pair(it.vigencia, Triple(it.tipoDocumento, it.imagenUrl, it.kilometrajeActual)) }
            aplicarDocumentos(cachedItems)
        } else {
            _uiState.update { it.copy(isLoadingDocumentos = false) }
        }
    }

    private fun aplicarDocumentos(items: List<Pair<String, Triple<String, String?, Int>>>) {
        var soatFecha = ""; var tecnoFecha = ""; var licenciaFecha = ""
        var soatUrl: String? = null; var tecnoUrl: String? = null; var licenciaUrl: String? = null
        var kmMinimo = 0

        items.forEach { (vigencia, info) ->
            val (tipo, imgUrl, km) = info
            when (tipo) {
                "SOAT"           -> { soatFecha = vigencia; soatUrl = imgUrl }
                "REVISION_TECNO" -> { tecnoFecha = vigencia; tecnoUrl = imgUrl }
                "LICENCIA"       -> { licenciaFecha = vigencia; licenciaUrl = imgUrl }
            }
            if (km > 0) kmMinimo = km
        }

        val (soatEst, soatDias)     = calcularEstadoPorDias(soatFecha)
        val (tecnoEst, tecnoDias)   = calcularEstadoPorDias(tecnoFecha)
        val (licEst, licDias)       = calcularEstadoPorDias(licenciaFecha)

        _uiState.update {
            it.copy(
                soat          = it.soat.copy(vigenciaMaster = soatFecha, estadoDoc = soatEst, diasRestantes = soatDias, imagenUrl = soatUrl, yaRegistrado = soatFecha.isNotBlank()),
                revisionTecno = it.revisionTecno.copy(vigenciaMaster = tecnoFecha, estadoDoc = tecnoEst, diasRestantes = tecnoDias, imagenUrl = tecnoUrl, yaRegistrado = tecnoFecha.isNotBlank()),
                licencia      = it.licencia.copy(vigenciaMaster = licenciaFecha, estadoDoc = licEst, diasRestantes = licDias, imagenUrl = licenciaUrl, yaRegistrado = licenciaFecha.isNotBlank()),
                kilometrajeMinimo = kmMinimo,
                isLoadingDocumentos = false
            )
        }
    }

    /**
     * Calcula el estado de vigencia basado en la fecha del backend.
     * @SuppressLint("NewApi") se usa por Desugaring de Java 8+.
     */
    @SuppressLint("NewApi")
    private fun calcularEstadoPorDias(fechaDB: String): Pair<String, Long> {
        if (fechaDB.isBlank()) return Pair("", 0L)
        return try {
            val hoy = LocalDate.now()
            val normalizada = when {
                fechaDB.length == 10 && fechaDB.contains("-") && fechaDB.indexOf("-") == 4 -> fechaDB
                fechaDB.length == 7 && fechaDB.contains("-") && fechaDB.indexOf("-") == 4 -> "$fechaDB-01"
                fechaDB.length == 10 && fechaDB.contains("-") && fechaDB.indexOf("-") == 2 -> {
                    val p = fechaDB.split("-")
                    if (p.size == 3) "${p[2]}-${p[1]}-${p[0]}" else fechaDB
                }
                else -> fechaDB
            }
            val fechaVenc = LocalDate.parse(normalizada, DateTimeFormatter.ISO_LOCAL_DATE)
            val dias = ChronoUnit.DAYS.between(hoy, fechaVenc)
            Log.d("VencLogic", "Moto - fechaDB=$fechaDB → venc=$fechaVenc, hoy=$hoy, dias=$dias")
            val estado = when {
                dias < 0   -> "Vencido"
                dias <= UMBRAL_DIAS_POR_VENCER -> "Próximo a Vencer"
                else       -> "Vigente"
            }
            Pair(estado, dias)
        } catch (e: Exception) {
            Log.e("VencLogic", "Error parseando fecha moto: $fechaDB", e)
            Pair("", 0L)
        }
    }

    private fun validate() {
        val s = _uiState.value
        val kmInt = s.kilometraje.toIntOrNull()
        val kmOk = when {
            s.kilometraje.isBlank() -> false
            kmInt == null -> false
            s.kilometrajeMinimo > 0 && kmInt < s.kilometrajeMinimo -> false
            else -> true
        }

        // Validación de documentos: bloquea el guardado solo si hay alguno VENCIDO
        // (próximo a vencer es solo advertencia, no bloquea)

        val valid = s.selectedMoto != null &&
                s.selectedUbicacion != null &&
                s.kilometraje.isNotBlank() &&
                s.estadoVehiculo.isNotBlank() &&
                s.checkNivelAceite.isNotBlank() &&
                s.checkEstadoLlantas.isNotBlank() &&
                s.checkEstadoLuces.isNotBlank() &&
                s.documentosVencidos.isEmpty()

        _uiState.update { it.copy(isSaveButtonEnabled = valid) }
    }

    fun onSaveClick() {
        if (!_uiState.value.isSaveButtonEnabled || _uiState.value.isSaving) return

        val s = _uiState.value
        val km = s.kilometraje.toIntOrNull() ?: 0
        val kmMin = s.kilometrajeMinimo
        val diff = incrementoKm(km, kmMin)

        // Alerta ROJA: km menor al registrado (BLOQUEANTE)
        if (km > 0 && diff < 0) {
            _uiState.update { it.copy(
                showKmAlert = true,
                kmAlertMessage = "El kilometraje ingresado es incorrecto. Verifique el valor."
            ) }
            return
        }

        // Alerta ROJA: exceso extremo >=1000 — BLOQUEANTE
        if (km > 0 && diff >= KM_RED_THRESHOLD) {
            _uiState.update { it.copy(
                showKmAlert = true,
                kmAlertMessage = "El valor del kilometraje no es válido. Verifique el valor."
            ) }
            return
        }

        // Alerta AMARILLA: incremento inusual > 200 — no bloquea si ya confirmó
        if (km > 0 && !s.kmYellowConfirmed && diff in (KM_YELLOW_THRESHOLD + 1) until KM_RED_THRESHOLD) {
            _uiState.update { it.copy(
                showKmYellowAlert = true,
                kmAlertMessage = "El kilómetraje parece inusual. ¿Está seguro de que es correcto?"
            ) }
            return
        }

        // Llantas fuera de rango: aviso que no bloquea (el operario puede guardar y calibrar después)
        if (s.presionLlantas.requiereAviso) {
            _uiState.update { it.copy(presionLlantas = it.presionLlantas.copy(mostrarAvisoCalibrar = true)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val s = _uiState.value

                Log.d("MotocicletaVM", "🔍 Validación pre-guardado:")
                Log.d("MotocicletaVM", "   - selectedMoto: ${s.selectedMoto?.placa} (ID=${s.selectedMoto?.id})")
                Log.d("MotocicletaVM", "   - selectedUbicacion: ${s.selectedUbicacion?.nombreUbicacion} (ID=${s.selectedUbicacion?.id})")
                Log.d("MotocicletaVM", "   - kilometraje: ${s.kilometraje}")
                Log.d("MotocicletaVM", "   - estadoVehiculo: ${s.estadoVehiculo}")

                if (s.selectedMoto!!.id == 0) {
                    Log.e("MotocicletaVM", "❌ ERROR: Moto con ID=0 no puede sincronizarse!")
                }
                if (s.selectedUbicacion!!.id == 0) {
                    Log.e("MotocicletaVM", "❌ ERROR: Ubicación con ID=0 no puede sincronizarse!")
                }

                val inspeccion = InspeccionMotoPendiente(
                    uuid = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    idVehiculo = s.selectedMoto!!.id,
                    kilometrajeReportado = s.kilometraje.toInt(),
                    estadoVehiculo = s.estadoVehiculo,
                    observacionesFinales = s.observaciones,
                    conscienteResponsabilidad = s.conscienteResponsabilidad,
                    aprobadoRuta = s.aprobadoRuta,

                    // Guardar solo el estado real, igual que en vehículos.
                    checkSoat     = s.soat.estadoDoc.ifBlank { "Sin registro" },
                    checkTecno    = s.revisionTecno.estadoDoc.ifBlank { "Sin registro" },
                    checkLicencia = s.licencia.estadoDoc.ifBlank { "Sin registro" },
                    checkExtintor = s.checkExtintor,

                    // Inspección Mecánica Moto
                    checkNivelAceite  = s.checkNivelAceite,
                    checkEstadoLlantas = s.checkEstadoLlantas,
                    checkEstadoLuces  = s.checkEstadoLuces,

                    // Fechas para persistencia (fecha BD - master)
                    fechaSoat     = s.soat.vigenciaMaster.ifBlank { "" },
                    fechaTecno    = s.revisionTecno.vigenciaMaster.ifBlank { "" },
                    fechaLicencia = s.licencia.vigenciaMaster.ifBlank { "" },

                    idUbicacion = s.selectedUbicacion!!.id,
                    placaVehiculo = s.selectedMoto!!.placa,
                    tipoVehiculo = "MOTOCICLETA",
                    isSynced = false,
                    presionesLlantasJson = PresionLlantasJson.lecturasToJson(s.presionLlantas.lecturas())
                )

                saveInspeccionMotoLocalUseCase(inspeccion)
                Log.d("MotocicletaVM", "✅ Inspección guardada localmente: uuid=${inspeccion.uuid}, idVehiculo=${inspeccion.idVehiculo}")

                // --- ACTUALIZAR CACHÉ LOCAL ---
                try {
                    val listaDocs = listOf(
                        DocumentoMotoEntity(placa = s.selectedMoto!!.placa, tipoDocumento = "SOAT", vigencia = s.soat.vigenciaMaster, kilometrajeActual = s.kilometraje.toInt(), imagenUrl = s.soat.imagenUrl),
                        DocumentoMotoEntity(placa = s.selectedMoto!!.placa, tipoDocumento = "REVISION_TECNO", vigencia = s.revisionTecno.vigenciaMaster, kilometrajeActual = s.kilometraje.toInt(), imagenUrl = s.revisionTecno.imagenUrl),
                        DocumentoMotoEntity(placa = s.selectedMoto!!.placa, tipoDocumento = "LICENCIA", vigencia = s.licencia.vigenciaMaster, kilometrajeActual = s.kilometraje.toInt(), imagenUrl = s.licencia.imagenUrl)
                    )
                    documentoMotoDao.refreshForPlaca(s.selectedMoto!!.placa, listaDocs)
                } catch (e: Exception) {
                    android.util.Log.e("DocsMoto", "⚠️ No se pudo actualizar el cache local: ${e.message}")
                }

                // --- AUTO-SYNC INMEDIATO ---
                Log.d("MotocicletaVM", "🔄 Iniciando sincronización automática inmediata...")
                _uiState.update { it.copy(isSyncingPending = true, syncMessage = "Sincronizando con servidor...") }

                delay(500) // Pequeño delay para garantizar que se guarde en BD

                try {
                    val pending = getPendingInspeccionesMotoUseCase().first()
                    if (pending.isNotEmpty()) {
                        val lastInspeccion = pending.last() // La más reciente
                        val result = syncInspeccionMotoUseCase(lastInspeccion)
                        if (result.isSuccess) {
                            Log.d("MotocicletaVM", "✅ Sincronización inmediata exitosa")
                            _uiState.update { it.copy(isSyncingPending = false, syncMessage = "✅ Sincronizado con el servidor") }
                        } else {
                            Log.w("MotocicletaVM", "⚠️ Sync inmediato falló, se reintentará automáticamente")
                            _uiState.update { it.copy(isSyncingPending = false, syncMessage = "⚠️ Se sincronizará cuando haya conexión") }
                        }
                    }
                } catch (e: Exception) {
                    Log.w("MotocicletaVM", "⚠️ Error en auto-sync: ${e.message}, se reintentará automáticamente")
                    _uiState.update { it.copy(isSyncingPending = false, syncMessage = "⚠️ Se sincronizará cuando haya conexión") }
                }

                // Coordinador de sync como respaldo
                localSyncCoordinator.coordinateSync(
                    LocalSyncCoordinator.SyncTrigger.FormSaved("Motocicleta")
                )

                delay(2000)
                _uiState.update { it.copy(isSaving = false, saveCompleted = true) }

            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Error local: ${e.localizedMessage}") }
            }
        }
    }

    fun onNavigationDone() { _uiState.update { it.copy(saveCompleted = false) } }
    fun onErrorDismissed() { _uiState.update { it.copy(errorMessage = null) } }

    // ─── SINCRONIZACIÓN MANUAL ────────────────────────────────────────────────
    fun syncPendingInspections() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingPending = true, syncMessage = "Sincronizando inspecciones...") }
            try {
                val pending = getPendingInspeccionesMotoUseCase().first()
                Log.d("MotocicletaVM", "🔄 Sincronizando ${pending.size} inspecciones pendientes")

                var syncedCount = 0
                var errorCount = 0

                pending.forEach { inspeccion ->
                    try {
                        Log.d("MotocicletaVM", "📤 Sincronizando inspección: ${inspeccion.uuid} (Placa: ${inspeccion.placaVehiculo})")
                        val result = syncInspeccionMotoUseCase(inspeccion)
                        if (result.isSuccess) {
                            syncedCount++
                            Log.d("MotocicletaVM", "✅ Inspección sincronizada: ${inspeccion.uuid}")
                        } else {
                            errorCount++
                            val errorMsg = result.exceptionOrNull()?.message ?: "Error desconocido"
                            Log.e("MotocicletaVM", "❌ Error sincronizando ${inspeccion.uuid}: $errorMsg")
                        }
                    } catch (e: Exception) {
                        errorCount++
                        Log.e("MotocicletaVM", "💥 Excepción en sync de ${inspeccion.uuid}", e)
                    }
                }

                val message = when {
                    errorCount == 0 && syncedCount > 0 -> "✅ $syncedCount inspecciones sincronizadas"
                    syncedCount > 0 && errorCount > 0 -> "⚠️ $syncedCount sincronizadas, $errorCount errores"
                    errorCount > 0 -> "❌ Error al sincronizar ($errorCount fallos)"
                    else -> "✅ Sin inspecciones pendientes"
                }

                _uiState.update {
                    it.copy(
                        isSyncingPending = false,
                        syncMessage = message
                    )
                }

                // Limpiar mensaje después de 3 segundos
                delay(3000)
                _uiState.update { it.copy(syncMessage = null) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncingPending = false,
                        syncMessage = "❌ " + mensajeParaUsuario(e, "No se pudieron enviar las inspecciones. Intenta de nuevo.")
                    )
                }
                Log.e("MotocicletaVM", "Error en syncPendingInspections", e)
            }
        }
    }
}