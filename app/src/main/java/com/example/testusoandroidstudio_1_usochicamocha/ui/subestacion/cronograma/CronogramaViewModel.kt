package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.cronograma

import com.example.testusoandroidstudio_1_usochicamocha.ui.shared.mensajeParaUsuario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerCronogramaUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEjecucionPorProgramacionUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEstacionesCacheUseCase
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.CitaUi
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.estadoDeCita
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.porSemana
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalDate
import javax.inject.Inject

/** Minúsculas + sin tildes/diacríticos — igual a `norm()` del mock, para que "sotaquira" encuentre "Sotaquirá". */
private fun norm(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}"), "")

data class EstacionGrupo(
    val estacionId: Long,
    val estacionNombre: String,
    val estacionTipo: String,
    val estacionFrecuencia: String?,
    val citas: List<CitaUi>
)

/** Una semana del mes con sus estaciones; una estación con citas en dos semanas sale en las dos. */
data class SemanaEstaciones(val semana: Int?, val titulo: String?, val estaciones: List<EstacionGrupo>)

/** El mes por semanas, de la última a la primera (ver [porSemana]); en cada una, las estaciones en su orden. */
fun estacionesPorSemana(grupos: List<EstacionGrupo>): List<SemanaEstaciones> =
    porSemana(grupos.flatMap { it.citas }).map { s ->
        val delaSemana = s.citas.toSet()
        SemanaEstaciones(s.semana, s.titulo, grupos.mapNotNull { g ->
            g.citas.filter { it in delaSemana }.takeIf { it.isNotEmpty() }?.let { g.copy(citas = it) }
        })
    }

data class CronogramaUiState(
    val anio: Int = LocalDate.now().year,
    val mes: Int = LocalDate.now().monthValue,
    val query: String = "",
    /** Disciplina filtrada (CIVIL, ELECTRICO); null = todas. */
    val filtroDisciplina: String? = null,
    /** Citas del mes por disciplina, sin filtrar (para los conteos del filtro). */
    val citasPorDisciplina: Map<String, Int> = emptyMap(),
    val grupos: List<EstacionGrupo> = emptyList(),
    /** Citas sin mes del año en curso (backend V62), por estación: «Cuando se pueda», debajo del mes. */
    val sinMes: List<EstacionGrupo> = emptyList(),
    /** El grupo «Cuando se pueda» viene plegado; se abre al tocarlo. Buscando algo siempre se ve. */
    val sinMesDesplegado: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val sinMesAbierto: Boolean get() = sinMesDesplegado || query.isNotBlank()

    fun conteoDisciplina(codigo: String?): Int =
        if (codigo == null) citasPorDisciplina.values.sum() else citasPorDisciplina[codigo] ?: 0
}

@HiltViewModel
class CronogramaViewModel @Inject constructor(
    private val obtenerCronogramaUseCase: ObtenerCronogramaUseCase,
    private val obtenerEjecucionPorProgramacionUseCase: ObtenerEjecucionPorProgramacionUseCase,
    obtenerEstacionesCacheUseCase: ObtenerEstacionesCacheUseCase,
    savedStateHandle: androidx.lifecycle.SavedStateHandle
) : ViewModel() {

    // Desde el Inicio ("Civil · 4 por hacer") el Cronograma abre ya filtrado por esa disciplina.
    private val _uiState = MutableStateFlow(CronogramaUiState(filtroDisciplina = savedStateHandle.get<String>("disciplina")))
    val uiState = _uiState.asStateFlow()

    private var citasCrudas: List<CitaProgramada> = emptyList()
    private var sinMesCrudas: List<CitaProgramada> = emptyList()
    private var sinMesJob: Job? = null

    /** Fecha de la visita de las citas sin mes ya hechas, por cita. Solo en memoria: el cronograma no la trae. */
    private var fechaPorCita: Map<Long, String> = emptyMap()
    private var fechasJob: Job? = null

    // El endpoint de cumplimiento no trae la frecuencia base de la estación (solo
    // el catálogo la tiene) — se cruza por estacionId con lo que ya está cacheado
    // en Room para el wizard, sin pedirle nada nuevo al backend.
    private var frecuenciaPorEstacion: Map<Long, String> = emptyMap()

    // Observa el caché local del mes actual — se reinicia cada vez que cambia el mes
    // (ver `cargar()`). La UI se alimenta de este Flow, no de la respuesta directa de
    // `refrescar()`: así sobrevive sin red mostrando lo último cacheado.
    private var localJob: Job? = null

    init {
        viewModelScope.launch {
            obtenerEstacionesCacheUseCase().collect { estaciones ->
                frecuenciaPorEstacion = estaciones.associate { it.id to it.frecuenciaBase }
                _uiState.update {
                    it.copy(grupos = agrupar(citasCrudas, it.query, it.filtroDisciplina), sinMes = agrupar(sinMesCrudas, it.query, it.filtroDisciplina))
                }
            }
        }
        cargar()
    }

    /**
     * Suscribe al caché local del mes en curso (Room, offline-first) y dispara un
     * refresco en segundo plano contra el backend — best-effort: si falla (sin red),
     * la pantalla se queda con lo último cacheado en vez de quedar vacía/rota.
     */
    fun cargar() {
        val s = _uiState.value
        _uiState.update { it.copy(isLoading = true, error = null) }

        localJob?.cancel()
        localJob = viewModelScope.launch {
            obtenerCronogramaUseCase.local(s.anio, s.mes).collect { citas ->
                citasCrudas = citas
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        grupos = agrupar(citas, it.query, it.filtroDisciplina),
                        citasPorDisciplina = citas.groupingBy { c -> c.disciplina }.eachCount()
                    )
                }
            }
        }

        // Las sin mes son solo del año en curso: se ven en cualquier mes de ese año.
        sinMesJob?.cancel()
        sinMesCrudas = emptyList()
        _uiState.update { it.copy(sinMes = emptyList()) }
        if (s.anio == LocalDate.now().year) {
            sinMesJob = viewModelScope.launch {
                obtenerCronogramaUseCase.sinMes(s.anio).collect { citas ->
                    sinMesCrudas = citas
                    _uiState.update { it.copy(sinMes = agrupar(citas, it.query, it.filtroDisciplina)) }
                    buscarFechasDeLasHechas()
                }
            }
            viewModelScope.launch { obtenerCronogramaUseCase.refrescarSinMes(s.anio) }
        }

        viewModelScope.launch {
            obtenerCronogramaUseCase.refrescar(s.anio, s.mes)
                .onFailure { e ->
                    _uiState.update {
                        if (citasCrudas.isEmpty()) {
                            it.copy(isLoading = false, error = mensajeParaUsuario(e, "Sin conexión. No hay datos guardados para este mes."))
                        } else {
                            it.copy(error = null)
                        }
                    }
                }
                .onSuccess {
                    _uiState.update { it.copy(error = null) }
                }
        }
    }

    fun mesAnterior() {
        val s = _uiState.value
        if (s.mes == 1) onMesCambiado(s.anio - 1, 12) else onMesCambiado(s.anio, s.mes - 1)
    }

    fun mesSiguiente() {
        val s = _uiState.value
        if (s.mes == 12) onMesCambiado(s.anio + 1, 1) else onMesCambiado(s.anio, s.mes + 1)
    }

    private fun onMesCambiado(anio: Int, mes: Int) {
        _uiState.update { it.copy(anio = anio, mes = mes) }
        cargar()
    }

    /** Salto directo a un mes elegido del selector (equivalente al `<select>` del mock). */
    fun irAMes(anio: Int, mes: Int) = onMesCambiado(anio, mes)

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(query = query, grupos = agrupar(citasCrudas, query, it.filtroDisciplina), sinMes = agrupar(sinMesCrudas, query, it.filtroDisciplina))
        }
    }

    fun onFiltroDisciplina(disciplina: String?) {
        _uiState.update {
            it.copy(filtroDisciplina = disciplina, grupos = agrupar(citasCrudas, it.query, disciplina), sinMes = agrupar(sinMesCrudas, it.query, disciplina))
        }
    }

    /** Pliega o despliega «Cuando se pueda». */
    fun onSinMesToggle() {
        _uiState.update { it.copy(sinMesDesplegado = !it.sinMesDesplegado) }
        buscarFechasDeLasHechas()
    }

    /**
     * «Ejecutada el dd/MM» en las sin mes ya hechas: el cumplimiento no trae la fecha, así que se pide la visita de
     * cada una (son pocas) solo con el grupo desplegado. Sin señal queda «Ejecutada en el año».
     */
    private fun buscarFechasDeLasHechas() {
        if (!_uiState.value.sinMesDesplegado || fechasJob?.isActive == true) return
        val faltan = sinMesCrudas.filter { it.cumple && !it.enCola && it.fechaEjecucion == null && it.programacionId !in fechaPorCita }
        if (faltan.isEmpty()) return
        fechasJob = viewModelScope.launch {
            for (cita in faltan) {
                // Si una falla (sin red) no se insiste con las demás; se reintenta al volver a abrir.
                val visita = obtenerEjecucionPorProgramacionUseCase(cita.programacionId).getOrElse { return@launch } ?: continue
                fechaPorCita = fechaPorCita + (cita.programacionId to visita.fecha)
                _uiState.update { it.copy(sinMes = agrupar(sinMesCrudas, it.query, it.filtroDisciplina)) }
            }
        }
    }

    /** Resuelve el ejecucionId de una cita ya EJECUTADA para poder abrir su Detalle. */
    fun resolverDetalle(programacionId: Long, onResuelto: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            obtenerEjecucionPorProgramacionUseCase(programacionId)
                .onSuccess { detalle ->
                    if (detalle != null) onResuelto(detalle.id) else onError("Aún no hay un registro para esta cita.")
                }
                .onFailure { e -> onError(mensajeParaUsuario(e, "No se pudo abrir el detalle.")) }
        }
    }

    private fun agrupar(citas: List<CitaProgramada>, query: String, disciplina: String?): List<EstacionGrupo> {
        val hoy = LocalDate.now()
        val q = norm(query)
        val deLaDisciplina = if (disciplina == null) citas else citas.filter { it.disciplina == disciplina }
        val filtradas = if (q.isBlank()) deLaDisciplina else deLaDisciplina.filter {
            norm(it.estacionNombre).contains(q) || norm(it.actividadNombre).contains(q)
        }
        return filtradas.groupBy { it.estacionId }
            .map { (id, citasEstacion) ->
                EstacionGrupo(
                    estacionId = id,
                    estacionNombre = citasEstacion.first().estacionNombre,
                    estacionTipo = citasEstacion.first().estacionTipo,
                    estacionFrecuencia = frecuenciaPorEstacion[id],
                    citas = citasEstacion.map { c ->
                        val cita = if (c.fechaEjecucion != null) c else c.copy(fechaEjecucion = fechaPorCita[c.programacionId])
                        CitaUi(cita, estadoDeCita(cita, hoy))
                    }
                )
            }
            .sortedBy { it.estacionNombre }
    }
}
