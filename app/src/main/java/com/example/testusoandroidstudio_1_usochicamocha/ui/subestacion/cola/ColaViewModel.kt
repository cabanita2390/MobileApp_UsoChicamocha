package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.cola

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.LocalSyncCoordinator
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.FotosPerdidasUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEjecucionesColaUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.RegistrosRechazadosUseCase
import com.example.testusoandroidstudio_1_usochicamocha.util.ImageUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ColaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    obtenerEjecucionesColaUseCase: ObtenerEjecucionesColaUseCase,
    private val localSyncCoordinator: LocalSyncCoordinator,
    private val fotosPerdidasUseCase: FotosPerdidasUseCase,
    private val registrosRechazadosUseCase: RegistrosRechazadosUseCase
) : ViewModel() {

    /** Descartados en esta pantalla: salen de la cola pero no se cuentan como confirmados. */
    private val descartados: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /**
     * `actuales = null` marca la semilla inicial de `scan` (antes de la primera
     * emisión real) — distinto de una lista real vacía, para no contar el primer
     * fetch entero como "recién confirmado". Un uuidCliente que estaba en la
     * emisión anterior y ya no está en la actual se sincronizó con éxito y salió
     * de `getColaFlow()` (que solo trae `isSynced=0`) — se cuenta como confirmado.
     * Mismo espíritu que `st.enviados`/`queueEmptyMsg` en el mock.
     */
    private data class Acumulado(val actuales: List<Ejecucion>?, val confirmadosSesion: Int)

    private val acumulado: StateFlow<Acumulado> = obtenerEjecucionesColaUseCase()
        .scan(Acumulado(actuales = null, confirmadosSesion = 0)) { previo, nuevos ->
            val confirmadosNuevos = previo.actuales?.let { anteriores ->
                val uuidsAntes = anteriores.map { it.uuidCliente }.toSet()
                val uuidsAhora = nuevos.map { it.uuidCliente }.toSet()
                (uuidsAntes - uuidsAhora - descartados).size
            } ?: 0
            Acumulado(nuevos, previo.confirmadosSesion + confirmadosNuevos)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Acumulado(null, 0))

    val pendientes: StateFlow<List<Ejecucion>> = acumulado
        .map { it.actuales ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Cuántos registros se confirmaron (sincronizaron con éxito) desde que se abrió esta pantalla. */
    val confirmadosSesion: StateFlow<Int> = acumulado
        .map { it.confirmadosSesion }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val syncStatus: StateFlow<LocalSyncCoordinator.SyncStatus> = localSyncCoordinator.syncStatus

    /** Foto tomada de nuevo para reponer una perdida: se comprime igual que en la captura y se sube. */
    fun reponerFotoPerdida(ejecucionUuid: String, uri: Uri) {
        viewModelScope.launch {
            val comprimida = ImageUtils.compressAndSaveImage(context, uri) ?: return@launch
            if (fotosPerdidasUseCase.reemplazar(ejecucionUuid, comprimida.toString())) sincronizarAhora()
        }
    }

    fun descartarFotosPerdidas(ejecucionUuid: String) {
        viewModelScope.launch { fotosPerdidasUseCase.descartar(ejecucionUuid) }
    }

    /** El servidor lo rechazó y el técnico quiere probar otra vez (p. ej. el admin reactivó la actividad). */
    fun reintentarRechazado(ejecucionUuid: String) {
        viewModelScope.launch {
            registrosRechazadosUseCase.reintentar(ejecucionUuid)
            localSyncCoordinator.coordinateSync(
                LocalSyncCoordinator.SyncTrigger.SubstationSaved("reintento")
            )
        }
    }

    /** Ya confirmado en el diálogo: borrado lógico, deja de enviarse y de mostrarse. */
    fun descartarRegistro(ejecucionUuid: String) {
        descartados += ejecucionUuid
        viewModelScope.launch { registrosRechazadosUseCase.descartar(ejecucionUuid) }
    }

    /** «Entendido» en el aviso de una visita que se guardó sin la cita: sale de la Cola. */
    fun quitarAvisoCita(ejecucionUuid: String) {
        viewModelScope.launch { registrosRechazadosUseCase.quitarAvisoCita(ejecucionUuid) }
    }

    fun sincronizarAhora() {
        viewModelScope.launch {
            localSyncCoordinator.coordinateSync(
                LocalSyncCoordinator.SyncTrigger.SubstationSaved("manual")
            )
        }
    }
}
