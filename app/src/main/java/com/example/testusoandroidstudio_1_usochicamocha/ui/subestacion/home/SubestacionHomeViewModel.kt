package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testusoandroidstudio_1_usochicamocha.data.local.TokenManager
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerCumplimientoAnioLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEjecucionesNoProgramadasAnioLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEstacionesCacheUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.SincronizarCatalogosSubestacionUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.SincronizarCumplimientoAnioUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.SincronizarEjecucionesNoProgramadasAnioUseCase
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.EstadoCita
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.estadoDeCita
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreMes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * KPIs de la tarjeta "hero" del Home de Subestaciones (mock líneas ~36-55): citas
 * ejecutadas del mes en curso / total programadas, más los conteos de pendientes y
 * vencidas que ya usa PendientesScreen — reutiliza el mismo caso de uso y la misma
 * derivación de estado (`estadoDeCita`) en vez de duplicar la lógica.
 */
data class SubestacionHomeUiState(
    val mesLabel: String = "",
    val anio: Int = LocalDate.now().year,
    val ejecutadasDelMes: Int = 0,
    val programadasDelMes: Int = 0,
    val porcentaje: Int = 0,
    val pendientes: Int = 0,
    val pendientesDelMes: Int = 0,
    val vencidas: Int = 0,
    /** Citas sin mes del año que faltan (backend V62): «cuando se pueda»; no suman a pendientes ni a vencidas. */
    val cuandoSePuede: Int = 0,
    val realizadasCount: Int = 0,
    val estacionesTotal: Int = 0,
    val responsableNombre: String = "",
    /** Días que le quedan al mes en curso. */
    val diasRestantes: Int = 0,
    /** Citas del mes por hacer en cada disciplina que se registra desde el móvil (Civil, Eléctrico). */
    val porHacerPorDisciplina: List<Pair<String, Int>> = emptyList(),
    /** Órdenes de trabajo asignadas al operario (lista "Prioritarias"). */
    val ordenes: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class SubestacionHomeViewModel @Inject constructor(
    private val obtenerCumplimientoAnioLocalUseCase: ObtenerCumplimientoAnioLocalUseCase,
    private val sincronizarCumplimientoAnioUseCase: SincronizarCumplimientoAnioUseCase,
    private val obtenerEjecucionesNoProgramadasAnioLocalUseCase: ObtenerEjecucionesNoProgramadasAnioLocalUseCase,
    private val sincronizarEjecucionesNoProgramadasAnioUseCase: SincronizarEjecucionesNoProgramadasAnioUseCase,
    private val obtenerEstacionesCacheUseCase: ObtenerEstacionesCacheUseCase,
    private val sincronizarCatalogosSubestacionUseCase: SincronizarCatalogosSubestacionUseCase,
    private val obtenerOrdenesAsignadasUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerOrdenesAsignadasUseCase,
    private val sincronizarOrdenesAsignadasUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.SincronizarOrdenesAsignadasUseCase,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubestacionHomeUiState())
    val uiState = _uiState.asStateFlow()

    // `cargar()` se re-dispara en cada ON_RESUME de la pantalla — sin cancelar el
    // colector anterior se irían acumulando suscripciones duplicadas al mismo Flow.
    private var localJob: Job? = null

    init {
        cargar()
        viewModelScope.launch {
            obtenerEstacionesCacheUseCase().collect { lista ->
                _uiState.update { it.copy(estacionesTotal = lista.size) }
            }
        }
        viewModelScope.launch {
            obtenerOrdenesAsignadasUseCase().collect { lista ->
                _uiState.update { it.copy(ordenes = lista) }
            }
        }
        viewModelScope.launch {
            tokenManager.getNombreVisible().collect { nombre ->
                _uiState.update { it.copy(responsableNombre = nombre ?: "") }
            }
        }
    }

    /**
     * Suscribe al caché local del año en curso (Room, offline-first) y dispara un
     * refresco en segundo plano contra el backend — best-effort: si falla (sin red),
     * la pantalla se queda con los últimos KPIs cacheados en vez de quedar vacía/rota.
     * Se llama en cada regreso a la pantalla: del cumplimiento baja el mes en curso y el año
     * completo solo cada 6 horas; [forzarCompleto] (refresco manual) baja los 12 meses.
     */
    fun cargar(forzarCompleto: Boolean = false) {
        val hoy = LocalDate.now()
        _uiState.update { it.copy(isLoading = true) }

        localJob?.cancel()
        localJob = viewModelScope.launch {
            combine(
                obtenerCumplimientoAnioLocalUseCase(hoy.year),
                obtenerEjecucionesNoProgramadasAnioLocalUseCase(hoy.year),
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes.flujo
            ) { programadas, noProgramadas, disciplinas -> Triple(programadas, noProgramadas, disciplinas) }
                .collect { (todas, noProgramadas, disciplinas) ->
                // Lo que el operario registra en la app: una disciplina sin captura móvil se consulta pero no suma aquí.
                val conCaptura = disciplinas.filter { it.capturaMovil }.map { it.codigo }
                val citas = todas.filter { it.disciplina in conCaptura }
                val conEstado = citas.map { it to estadoDeCita(it, hoy) }
                val delMes = conEstado.filter { it.first.anio == hoy.year && it.first.mes == hoy.monthValue }
                val ejecutadasDelMes = delMes.count { it.second == EstadoCita.EJECUTADA }
                val pendientesDelMes = delMes.count { it.second == EstadoCita.PENDIENTE }
                val vencidas = conEstado.count { it.second == EstadoCita.VENCIDA }
                val programadasDelMes = delMes.size
                // Total real de actividades ejecutadas: citas del cronograma cumplidas +
                // actividades no programadas (ambas son trabajo ya realizado) — antes solo
                // contaba las citas del cronograma, dejando fuera todo lo ad-hoc.
                val realizadasCount = conEstado.count { it.second == EstadoCita.EJECUTADA } + noProgramadas.size
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        mesLabel = nombreMes(hoy.monthValue),
                        anio = hoy.year,
                        ejecutadasDelMes = ejecutadasDelMes,
                        programadasDelMes = programadasDelMes,
                        porcentaje = if (programadasDelMes > 0) (ejecutadasDelMes * 100 / programadasDelMes) else 0,
                        // Mock: pendMes = vencidas.length + pendientesMes.length — todo el
                        // backlog (vencidas de meses cerrados + pendientes del mes actual),
                        // no solo el mes en curso.
                        pendientes = pendientesDelMes + vencidas,
                        pendientesDelMes = pendientesDelMes,
                        vencidas = vencidas,
                        cuandoSePuede = conEstado.count { it.second == EstadoCita.CUANDO_SE_PUEDA && it.first.anio == hoy.year },
                        realizadasCount = realizadasCount,
                        diasRestantes = hoy.lengthOfMonth() - hoy.dayOfMonth,
                        // En el orden del backend.
                        porHacerPorDisciplina = conCaptura
                            .map { d -> d to delMes.count { c -> c.first.disciplina == d && c.second == EstadoCita.PENDIENTE } }
                    )
                }
            }
        }

        viewModelScope.launch {
            sincronizarCumplimientoAnioUseCase.paraHome(forzarCompleto)
                .onFailure { _uiState.update { it.copy(isLoading = false) } }
        }
        viewModelScope.launch {
            sincronizarEjecucionesNoProgramadasAnioUseCase(hoy.year)
        }
        // El catálogo solo se pedía al abrir el wizard: en el primer uso Home mostraba
        // "Las 0 estaciones". Best-effort: sin señal se queda con lo que haya en caché.
        viewModelScope.launch {
            sincronizarCatalogosSubestacionUseCase()
        }
        // Órdenes de trabajo nuevas o devueltas por el supervisor. Sin señal: la última lista.
        viewModelScope.launch {
            sincronizarOrdenesAsignadasUseCase()
        }
    }
}
