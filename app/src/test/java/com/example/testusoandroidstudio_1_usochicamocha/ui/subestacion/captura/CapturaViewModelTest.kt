package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro
import android.content.Context
import com.example.testusoandroidstudio_1_usochicamocha.data.local.TokenManager
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toDto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ActividadCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionEdicion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EstacionCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.LocalSyncCoordinator
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.EditarEjecucionUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.GuardarEjecucionLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerObservacionesFrecuentesUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerActividadesCacheUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerDetalleEjecucionUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEstacionesCacheUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerCitaLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerPendientesUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerItemsIntervenidosUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemRef
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.claveObsFrecuentes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.EstadoCita
import androidx.lifecycle.SavedStateHandle
import io.mockk.MockKAnnotations
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Cubre la lógica de negocio más nueva y riesgosa de `CapturaViewModel`, construida y
 * revisada en esta misma sesión: la detección de "esta actividad libre en realidad ya
 * tenía una cita en el cronograma" (validada desde 4 puntos — estación, actividad,
 * mes/año y tipo de actividad/mantenimiento, no solo por estación, que dejaba
 * demasiados falsos positivos entre las 10-20 actividades de una estación), las
 * validaciones de cada paso del wizard, y el flujo de edición.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CapturaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @MockK
    lateinit var context: Context
    @MockK
    lateinit var guardarEjecucionLocalUseCase: GuardarEjecucionLocalUseCase
    @MockK
    lateinit var obtenerEstacionesCacheUseCase: ObtenerEstacionesCacheUseCase
    @MockK
    lateinit var obtenerActividadesCacheUseCase: ObtenerActividadesCacheUseCase
    @MockK
    lateinit var obtenerDetalleEjecucionUseCase: ObtenerDetalleEjecucionUseCase
    @MockK
    lateinit var editarEjecucionUseCase: EditarEjecucionUseCase
    @MockK
    lateinit var obtenerPendientesUseCase: ObtenerPendientesUseCase
    @MockK
    lateinit var obtenerCitaLocalUseCase: ObtenerCitaLocalUseCase
    @MockK
    lateinit var localSyncCoordinator: LocalSyncCoordinator
    @MockK
    lateinit var tokenManager: TokenManager
    @MockK
    lateinit var obtenerObservacionesFrecuentesUseCase: ObtenerObservacionesFrecuentesUseCase
    @MockK
    lateinit var obtenerOrdenAsignadaUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerOrdenAsignadaUseCase
    @MockK
    lateinit var obtenerItemsIntervenidosUseCase: ObtenerItemsIntervenidosUseCase
    @MockK
    lateinit var obtenerEquiposUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEquiposUseCase
    @MockK
    lateinit var obtenerMotivosRetrasoUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerMotivosRetrasoUseCase
    @MockK
    lateinit var borradoresCaptura: com.example.testusoandroidstudio_1_usochicamocha.data.local.BorradoresCaptura

    private lateinit var viewModel: CapturaViewModel

    // Estación y actividad usadas en los casos de "coincide con el cronograma".
    private val estacion = EstacionCatalogo(id = 10L, nombre = "Duitama", tipo = "BOMBEO", frecuenciaBase = "TRIMESTRAL")
    private val actividad = ActividadCatalogo(id = 20L, nombre = "Inspección y mantenimiento compuertas")

    private val hoy = LocalDate.now()

    private val orden = com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada(
        id = 7L, consecutivo = "OT-EB-00007", prioridad = "ALTA", fechaLimite = "2026-10-25", vencida = false,
        estacionId = estacion.id, estacionNombre = "Duitama", actividadId = 30L, actividadNombre = "Corrección hallazgos",
        instrucciones = "Sellar la fisura", hallazgoFecha = "2026-10-12", hallazgoResultado = "REQUIERE_INTERVENCION",
        hallazgoObservaciones = "Fisura en el muro norte", motivoDevolucion = null, fotosHallazgo = emptyList()
    )

    /** Cita PENDIENTE (mes/año actuales, sin cumplir) que calza exactamente con [estacion]+[actividad]. */
    private val citaCoincide = CitaProgramada(
        programacionId = 100L,
        anio = hoy.year,
        mes = hoy.monthValue,
        estacionId = estacion.id,
        estacionNombre = estacion.nombre,
        estacionTipo = estacion.tipo,
        actividadId = actividad.id,
        actividadNombre = actividad.nombre,
        ejecutado = 0,
        cumple = false
    )

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        Dispatchers.setMain(testDispatcher)

        every { obtenerEstacionesCacheUseCase() } returns flowOf(emptyList())
        every { obtenerActividadesCacheUseCase() } returns flowOf(emptyList())
        every { tokenManager.getUsername() } returns flowOf("tecnico.test")
        every { tokenManager.getNombreVisible() } returns flowOf("tecnico.test")
        every { tokenManager.getUltimaDisciplinaNoProgramada() } returns flowOf(null)
        coEvery { tokenManager.saveUltimaDisciplinaNoProgramada(any()) } just Runs
        every { obtenerObservacionesFrecuentesUseCase() } returns flowOf(emptyMap())
        every { obtenerObservacionesFrecuentesUseCase.criticos() } returns flowOf(emptyMap())
        every { obtenerObservacionesFrecuentesUseCase.repuestosEnCola() } returns flowOf(emptyMap())
        coEvery { localSyncCoordinator.coordinateSync(any()) } returns Result.success(Unit)
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(emptyList())
        coEvery { obtenerCitaLocalUseCase(any()) } returns null
        every { guardarEjecucionLocalUseCase.observarEnvio(any()) } returns flowOf(null)
        coEvery { obtenerOrdenAsignadaUseCase(any()) } returns null
        coEvery { obtenerOrdenAsignadaUseCase(7L) } returns orden
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(emptyList())
        every { obtenerEquiposUseCase() } returns flowOf(emptyList())
        every { obtenerMotivosRetrasoUseCase() } returns flowOf(emptyList())
        coEvery { borradoresCaptura.leer(any()) } returns null
        coEvery { borradoresCaptura.guardar(any(), any()) } just Runs
        coEvery { borradoresCaptura.borrar(any()) } just Runs
    }

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) {
        viewModel = CapturaViewModel(
            context,
            guardarEjecucionLocalUseCase,
            obtenerEstacionesCacheUseCase,
            obtenerActividadesCacheUseCase,
            obtenerDetalleEjecucionUseCase,
            editarEjecucionUseCase,
            obtenerPendientesUseCase,
            obtenerCitaLocalUseCase,
            localSyncCoordinator,
            tokenManager,
            obtenerObservacionesFrecuentesUseCase,
            obtenerOrdenAsignadaUseCase,
            obtenerItemsIntervenidosUseCase,
            obtenerEquiposUseCase,
            obtenerMotivosRetrasoUseCase,
            borradoresCaptura,
            savedStateHandle
        )
    }

    // ---- Sugerencias de observaciones: las más usadas de verdad (top 5), con respaldo fijo ----

    @Test
    fun `sugerencias - con historial salen las mas usadas (top 5) con titulo MAS USADAS`() = runTest {
        val top = listOf("A", "B", "C", "D", "E", "F")
        every { obtenerObservacionesFrecuentesUseCase() } returns flowOf(mapOf(claveObsFrecuentes("CIVIL", "MANTENIMIENTO") to top))
        createViewModel()
        advanceUntilIdle()
        viewModel.onTipoActividadChange("MANTENIMIENTO")

        val s = viewModel.uiState.value
        assertEquals(listOf("A", "B", "C", "D", "E"), s.observacionesRapidas)
        assertEquals("MÁS USADAS EN MANTENIMIENTO", s.observacionesRapidasTitulo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    // ---- iniciarLibre ya no fuerza nada (se discutió y se quitó el preset) ----

    @Test
    fun `iniciarLibre no fuerza modoLibre ni tipos`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()

        viewModel.iniciarLibre()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.modoLibre)
        assertEquals("", viewModel.uiState.value.tipoActividad)
        assertEquals("", viewModel.uiState.value.tipoMantenimiento)
    }

    // ---- Coincidencia validada desde 4 puntos ----

    @Test
    fun `sugiere vincular cuando estacion actividad mes y tipos coinciden con una cita`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()

        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()

        assertEquals(citaCoincide, viewModel.uiState.value.citaSugerida)
        assertEquals(EstadoCita.PENDIENTE, viewModel.uiState.value.citaSugeridaEstado)
    }

    @Test
    fun `no sugiere nada si el mes no coincide con la cita`() = runTest {
        val otroMes = if (hoy.monthValue == 12) 6 else 12
        val citaOtroMes = citaCoincide.copy(mes = otroMes)
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaOtroMes))
        createViewModel()

        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.citaSugerida)
    }

    @Test
    fun `no sugiere nada si el tipo de actividad elegido no coincide con el de la cita`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()

        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        // La cita implica INSPECCION (el nombre empieza con "Inspecci"); el técnico eligió MANTENIMIENTO.
        viewModel.onTipoActividadChange("MANTENIMIENTO")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.citaSugerida)
    }

    @Test
    fun `no sugiere nada si la actividad elegida no es la de la cita`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()

        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(ActividadCatalogo(id = 999L, nombre = "Otra actividad cualquiera"))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.citaSugerida)
    }

    @Test
    fun `vincularCitaSugerida liga el registro a la cita y limpia la sugerencia`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()
        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()
        assertEquals(citaCoincide, viewModel.uiState.value.citaSugerida)

        viewModel.vincularCitaSugerida()

        val estado = viewModel.uiState.value
        assertEquals(citaCoincide.programacionId, estado.programacionId)
        assertFalse(estado.modoLibre)
        assertNull(estado.citaSugerida)
        assertNull(estado.citaSugeridaEstado)
    }

    @Test
    fun `descartarCitaSugerida limpia la sugerencia sin tocar el resto del formulario`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()
        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()

        viewModel.descartarCitaSugerida()

        val estado = viewModel.uiState.value
        assertNull(estado.citaSugerida)
        assertEquals(actividad.id, estado.actividadId)
        assertEquals(estacion.id, estado.estacionId)
    }

    @Test
    fun `pasar a texto libre limpia cualquier sugerencia ya calculada`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()
        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()
        assertEquals(citaCoincide, viewModel.uiState.value.citaSugerida)

        viewModel.onToggleModoLibre()

        val estado = viewModel.uiState.value
        assertTrue(estado.modoLibre)
        assertNull(estado.actividadId)
        assertNull(estado.citaSugerida)
    }

    @Test
    fun `cita de una actividad que ya no esta en el catalogo del movil muestra su nombre`() = runTest {
        // Actividad con "captura desde el móvil" deshabilitada: sus citas publicadas siguen
        // llegando, pero la actividad no viene en el catálogo. Antes se mostraba "—".
        coEvery { obtenerCitaLocalUseCase(100L) } returns CitaProgramada(
            programacionId = 100L, anio = 2026, mes = 10, estacionId = estacion.id,
            estacionNombre = "Holanda", estacionTipo = "BOMBEO", actividadId = 555L,
            actividadNombre = "Compuertas", ejecutado = 0, cumple = false
        )
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = 555L,
            esInspeccion = true, vencida = false
        )
        advanceUntilIdle()

        assertEquals("Compuertas", viewModel.uiState.value.actividadNombre)
    }

    // ---- Desvinculación de la cita al cambiar de actividad (bug de campo: se
    // marcaba "cumplida" la cita original aunque en realidad se hizo otra actividad) ----

    @Test
    fun `cambiar de actividad prellenada desde una cita desvincula programacionId`() = runTest {
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )

        val otraActividad = ActividadCatalogo(id = 999L, nombre = "Otra actividad cualquiera")
        viewModel.onActividadSeleccionada(otraActividad)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertNull(estado.programacionId)
        assertEquals(otraActividad.id, estado.actividadId)
    }

    @Test
    fun `reseleccionar la misma actividad de la cita no desvincula nada`() = runTest {
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )

        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()

        assertEquals(100L, viewModel.uiState.value.programacionId)
    }

    @Test
    fun `primera seleccion de actividad sin cita previa no desvincula nada (sigue null)`() = runTest {
        createViewModel()

        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.programacionId)
        assertEquals(actividad.id, viewModel.uiState.value.actividadId)
    }

    @Test
    fun `cambiar de actividad prellenada desde una cita sugiere la cita real que corresponde a la nueva actividad`() = runTest {
        // Segunda cita del cronograma: misma estación, otra actividad, mismo mes/año.
        val otraActividad = ActividadCatalogo(id = 30L, nombre = "Inspección de cerramiento")
        val citaDeLaOtraActividad = citaCoincide.copy(
            programacionId = 200L, actividadId = otraActividad.id, actividadNombre = otraActividad.nombre
        )
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(
            listOf(citaCoincide, citaDeLaOtraActividad)
        )
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = citaCoincide.programacionId, estacionId = estacion.id,
            actividadId = actividad.id, esInspeccion = true, vencida = false
        )
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")

        viewModel.onActividadSeleccionada(otraActividad)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertNull(estado.programacionId)
        assertEquals(citaDeLaOtraActividad, estado.citaSugerida)
    }

    // ---- citaMode: 3 pasos y bloqueo de datos que ya define el cronograma ----

    @Test
    fun `citaMode es true solo cuando hay programacionId y no esta en modo libre`() = runTest {
        createViewModel()
        assertFalse(viewModel.uiState.value.citaMode)
        assertEquals(4, viewModel.uiState.value.nSteps)

        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )

        assertTrue(viewModel.uiState.value.citaMode)
        assertEquals(3, viewModel.uiState.value.nSteps)
    }

    @Test
    fun `el primer paso se llama ORDEN en una orden de trabajo y CITA en una cita del cronograma`() {
        assertEquals("ORDEN", CapturaUiState(ordenId = 1L).stepName)
        assertEquals("CITA", CapturaUiState(programacionId = 100L).stepName)
        assertEquals("CONTEXTO", CapturaUiState().stepName)
    }

    @Test
    fun `onToggleModoLibre desde una cita limpia programacionId — cierra el hueco senalado en el fix anterior`() = runTest {
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        assertEquals(100L, viewModel.uiState.value.programacionId)
        assertTrue(viewModel.uiState.value.citaMode)

        viewModel.onToggleModoLibre()

        val estado = viewModel.uiState.value
        assertNull(estado.programacionId)
        assertTrue(estado.modoLibre)
        assertFalse(estado.citaMode)
        assertEquals(4, estado.nSteps)
    }

    @Test
    fun `onToggleModoLibre fuera de modo cita no tiene programacionId que limpiar y sigue funcionando igual`() = runTest {
        createViewModel()
        // Flujo libre normal (sin cita): activar y desactivar modo libre no debe verse
        // afectado por el fix — programacionId ya era null y se mantiene null.
        viewModel.onToggleModoLibre()
        assertTrue(viewModel.uiState.value.modoLibre)
        assertNull(viewModel.uiState.value.programacionId)

        viewModel.onToggleModoLibre()
        assertFalse(viewModel.uiState.value.modoLibre)
        assertNull(viewModel.uiState.value.programacionId)
    }

    @Test
    fun `paso 1 en modo cita solo exige fecha y tipo de actividad realizada`() = runTest {
        createViewModel()
        // cargarDesdeCita ya deja tipoActividad prellenado segun esInspeccion (regla
        // existente de openCita()) y fecha viene con LocalDate.now() por defecto —
        // el paso 1 en modo cita ya queda valido sin digitar nada mas.
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        assertEquals("INSPECCION", viewModel.uiState.value.tipoActividad)
        assertTrue(viewModel.esPasoValido(1))

        // Pero si el tecnico corrige el tipo de actividad realizada (no coincidio
        // exactamente con lo previsto), el paso sigue siendo valido mientras haya algo elegido.
        viewModel.onTipoActividadChange("MANTENIMIENTO")
        assertTrue(viewModel.esPasoValido(1))

        // No hay forma real desde la UI de dejar tipoActividad en blanco en modo cita
        // (cargarDesdeCita siempre lo prellena) — pero la regla de esPasoValido(1) en
        // si misma exige que no este vacio, cubierto indirectamente arriba.
    }

    @Test
    fun `paso 2 en modo cita es el resultado (no hay paso de actividad separado)`() = runTest {
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        assertFalse(viewModel.esPasoValido(2))

        viewModel.onResultadoChange("CON_HALLAZGOS")
        assertFalse("Con hallazgo las observaciones son obligatorias", viewModel.esPasoValido(2))

        viewModel.onObservacionesChange("Fuga en la válvula")
        assertTrue(viewModel.esPasoValido(2))

        viewModel.onObservacionesChange("")
        viewModel.onResultadoChange("CONFORME")
        assertTrue("Con Conforme son opcionales", viewModel.esPasoValido(2))
    }

    @Test
    fun `paso 3 en modo cita es la evidencia, igual regla que el ultimo paso en modo libre`() = runTest {
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        viewModel.onResultadoChange("CON_HALLAZGOS")
        assertFalse(viewModel.esPasoValido(3))

        viewModel.onResultadoChange("CONFORME")
        assertFalse("Conforme también pide foto", viewModel.esPasoValido(3))

        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        assertTrue(viewModel.esPasoValido(3))
    }

    @Test
    fun `onSiguiente en modo cita avanza solo 3 pasos y despues guarda`() = runTest {
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } just Runs
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        viewModel.onTipoActividadChange("INSPECCION")

        viewModel.onSiguiente()
        assertEquals(2, viewModel.uiState.value.currentStep)

        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        assertEquals(3, viewModel.uiState.value.currentStep)

        // Aunque quede Conforme, sin foto no guarda.
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.saveCompleted)

        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        // El 3er "Siguiente" guarda en vez de avanzar a un paso 4 que no existe.
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.currentStep)
        assertTrue(viewModel.uiState.value.saveCompleted)
    }

    @Test
    fun `modo cita sugiere el tipo de mantenimiento pero el tecnico puede cambiarlo`() = runTest {
        var guardada: Ejecucion? = null
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } answers { guardada = firstArg() }
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = false, vencida = false
        )
        assertEquals("PREVENTIVO", viewModel.uiState.value.tipoMantenimiento)

        // Se encontró un daño y se reparó: el técnico lo marca como correctivo.
        viewModel.onTipoMantenimientoChange("CORRECTIVO")
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Se reparó la puerta")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertEquals("CORRECTIVO", guardada?.tipoMantenimiento)
        assertEquals(100L, guardada?.programacionId)
    }

    // ---- «¿Por qué no se hizo a tiempo?» (cita vencida) ----

    private val motivoRepuestos = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso(1L, "Faltaron repuestos o materiales", 1)

    @Test
    fun `cita vencida no deja pasar del paso de la cita sin motivo y lo envia en la cola`() = runTest {
        var guardada: Ejecucion? = null
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } answers { guardada = firstArg() }
        every { obtenerMotivosRetrasoUseCase() } returns flowOf(listOf(motivoRepuestos))
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = true, mesProgramado = 10
        )
        advanceUntilIdle()
        val s = viewModel.uiState.value
        assertTrue(s.pideMotivoRetraso)
        assertEquals("Elige por qué se retrasó", s.faltaRetraso)
        assertFalse(viewModel.esPasoValido(1))
        viewModel.onSiguiente()
        assertEquals(1, viewModel.uiState.value.currentStep)

        viewModel.onMotivoRetrasoOtro()
        assertEquals("Escribe el motivo", viewModel.uiState.value.faltaRetraso)
        viewModel.onMotivoRetrasoElegido(motivoRepuestos.id)
        assertTrue(viewModel.esPasoValido(1))

        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertEquals(1L, guardada?.motivoRetrasoId)
        assertNull(guardada?.motivoRetrasoDetalle)
    }

    @Test
    fun `otro motivo viaja como texto sin id`() = runTest {
        var guardada: Ejecucion? = null
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } answers { guardada = firstArg() }
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = true
        )
        viewModel.onMotivoRetrasoOtro()
        viewModel.onMotivoRetrasoTexto("  Paro de transporte  ")
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertNull(guardada?.motivoRetrasoId)
        assertEquals("Paro de transporte", guardada?.motivoRetrasoDetalle)
    }

    @Test
    fun `cita a tiempo no pregunta el motivo y lo envia vacio`() = runTest {
        var guardada: Ejecucion? = null
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } answers { guardada = firstArg() }
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        assertFalse(viewModel.uiState.value.pideMotivoRetraso)
        assertTrue(viewModel.esPasoValido(1))
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertNull(guardada?.motivoRetrasoId)
        assertNull(guardada?.motivoRetrasoDetalle)
    }

    @Test
    fun `una orden de trabajo vencida no pregunta el motivo`() = runTest {
        createViewModel()
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.pideMotivoRetraso)
    }

    @Test
    fun `vincular una cita sugerida vencida vuelve al paso de la cita y pide el motivo`() = runTest {
        coEvery { obtenerPendientesUseCase(any(), any()) } returns Result.success(listOf(citaCoincide))
        createViewModel()
        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()
        viewModel.onSiguiente()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()
        // La cita sugerida se marca vencida a mano (con una cita real del mes pasado, en enero no calzaría el año).
        val forzada = viewModel.uiState.value.copy(citaSugerida = citaCoincide, citaSugeridaEstado = EstadoCita.VENCIDA)
        val campo = CapturaViewModel::class.java.getDeclaredField("_uiState").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (campo.get(viewModel) as kotlinx.coroutines.flow.MutableStateFlow<CapturaUiState>).value = forzada

        viewModel.vincularCitaSugerida()

        val s = viewModel.uiState.value
        assertEquals(1, s.currentStep)
        assertEquals(PASO_CITA, s.pasoActual)
        assertTrue(s.pideMotivoRetraso)
        assertEquals(citaCoincide.mes, s.mesProgramado)
        assertFalse(viewModel.esPasoValido(1))
    }

    @Test
    fun `el borrador guarda y restaura la eleccion del retraso`() {
        val s = CapturaUiState(programacionId = 100L, citaVencida = true, retraso = EleccionRetraso(otro = true, texto = "Paro"))
        val vuelta = BorradorCaptura.desdeJson(BorradorCaptura.de(s).aJson())!!.aplicarA(CapturaUiState())
        assertTrue(vuelta.citaVencida)
        assertEquals(EleccionRetraso(otro = true, texto = "Paro"), vuelta.retraso)
        assertTrue(vuelta.pideMotivoRetraso)
    }

    @Test
    fun `un borrador anterior sin el dato conserva que la cita vencio`() {
        val viejo = BorradorCaptura.desdeJson("""{"currentStep":1,"programacionId":100,"fecha":"2026-12-10","estacionNombre":"","mesEjecucion":12,"semanaEjecucion":2,"periodoAjustadoManualmente":false,"tipoActividad":"INSPECCION","tipoMantenimiento":"CORRECTIVO","modoLibre":false,"descripcionLibre":"","resultado":"","observaciones":"","fotos":[]}""")!!
        val s = viejo.aplicarA(CapturaUiState(citaVencida = true))
        assertTrue(s.citaVencida)
        assertEquals(EleccionRetraso(), s.retraso)
    }

    @Test
    fun `modo cita vencida sigue sugiriendo preventivo`() = runTest {
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = false, vencida = true
        )
        // Una cita del cronograma es preventiva aunque se haga tarde (el técnico puede cambiarlo).
        assertEquals("PREVENTIVO", viewModel.uiState.value.tipoMantenimiento)
        assertTrue(viewModel.uiState.value.citaVencida)
    }

    // ---- Validación de pasos del wizard (modo libre — sin cambios respecto a como estaba) ----

    @Test
    fun `paso 1 requiere estacion seleccionada`() = runTest {
        createViewModel()
        assertFalse(viewModel.esPasoValido(1))

        viewModel.onEstacionSeleccionada(estacion)
        advanceUntilIdle()

        assertTrue(viewModel.esPasoValido(1))
    }

    @Test
    fun `paso 2 en modo catalogo requiere tipos y una actividad elegida`() = runTest {
        createViewModel()
        assertFalse(viewModel.esPasoValido(2))

        viewModel.onTipoActividadChange("MANTENIMIENTO")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        assertFalse(viewModel.esPasoValido(2))

        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()
        assertTrue(viewModel.esPasoValido(2))
    }

    @Test
    fun `paso 2 en modo libre requiere descripcion de mas de 3 caracteres`() = runTest {
        createViewModel()
        viewModel.onTipoActividadChange("MANTENIMIENTO")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onToggleModoLibre()
        assertFalse(viewModel.esPasoValido(2))

        viewModel.onDescripcionLibreChange("ab")
        assertFalse(viewModel.esPasoValido(2))

        viewModel.onDescripcionLibreChange("Se revisó la compuerta")
        assertTrue(viewModel.esPasoValido(2))
    }

    @Test
    fun `paso 3 requiere resultado y, salvo con Conforme, observaciones`() = runTest {
        createViewModel()
        assertFalse(viewModel.esPasoValido(3))
        assertTrue("Sin resultado se marcan de entrada", viewModel.uiState.value.faltaObservaciones)

        viewModel.onResultadoChange("CONFORME")
        assertTrue("Con Conforme son opcionales", viewModel.esPasoValido(3))
        assertFalse(viewModel.uiState.value.observacionesObligatorias)
        assertEquals("Con Conforme y vacías viaja cadena vacía", "", viewModel.uiState.value.observacionesAEnviar)

        viewModel.onResultadoChange("REQUIERE_INTERVENCION")
        assertFalse(viewModel.esPasoValido(3))
        assertTrue(viewModel.uiState.value.faltaObservaciones)

        viewModel.onObservacionesChange("   ")
        assertFalse("Solo espacios no cuenta", viewModel.esPasoValido(3))

        viewModel.onObservacionesChange("Rodamiento con ruido")
        assertTrue(viewModel.esPasoValido(3))
    }

    @Test
    fun `paso 4 sin edicion exige foto siempre, tambien si queda conforme`() = runTest {
        createViewModel()
        viewModel.onResultadoChange("CON_HALLAZGOS")
        assertFalse(viewModel.esPasoValido(4))

        viewModel.onResultadoChange("CONFORME")
        assertFalse(viewModel.esPasoValido(4))

        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        assertTrue(viewModel.esPasoValido(4))
    }

    @Test
    fun `paso 4 en edicion exige motivo de al menos 15 caracteres`() = runTest {
        val detalle = detalleFixture()
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalle)
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()

        assertFalse(viewModel.esPasoValido(4))

        viewModel.onMotivoEdicionChange("corto")
        assertFalse(viewModel.esPasoValido(4))

        viewModel.onMotivoEdicionChange("Se corrigió el tipo de mantenimiento reportado")
        assertTrue(viewModel.esPasoValido(4))
    }

    // ---- Flujo de edición ----

    @Test
    fun `cargarParaEditar precarga los campos del registro`() = runTest {
        val detalle = detalleFixture()
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalle)
        createViewModel()

        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertTrue(estado.esEdicion)
        assertFalse(estado.cargandoEdicion)
        assertEquals(detalle.estacionId, estado.estacionId)
        assertEquals(detalle.tipoActividad, estado.tipoActividad)
        assertEquals(detalle.tipoMantenimiento, estado.tipoMantenimiento)
        assertEquals(detalle.actividadId, estado.actividadId)
        assertFalse(estado.modoLibre)
        // Quien registró se conserva aparte: el usuario en sesión solo queda como quien edita.
        assertEquals(detalle.responsable, estado.responsableOriginal)
    }

    @Test
    fun `guardarEdicion envia el payload correcto y marca saveCompleted`() = runTest {
        val detalle = detalleFixture().copy(version = 3)
        var edicionEnviada: EjecucionEdicion? = null
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalle)
        coEvery { editarEjecucionUseCase(any(), any()) } answers {
            edicionEnviada = secondArg()
            Result.success(detalle)
        }
        createViewModel()

        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()
        viewModel.onMotivoEdicionChange("Se corrigió el resultado reportado en campo")

        // Avanza los 4 pasos — cargarParaEditar ya dejó 1-3 válidos.
        repeat(4) { viewModel.onSiguiente() }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals("Se corrigió el resultado reportado en campo", edicionEnviada?.motivoEdicion)
        assertEquals(detalle.tipoActividad, edicionEnviada?.tipoActividad)
        assertEquals(detalle.actividadId, edicionEnviada?.actividadId)
        // S-03: devuelve la versión que leyó para que el servidor no pise la edición de otra persona.
        assertEquals(3, edicionEnviada?.version)
    }

    // ---- MOV-02: registro de cita en edición ----

    @Test
    fun `editar un registro de cita bloquea la actividad y el paso a registro libre`() = runTest {
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalleFixture())
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.actividadBloqueada)
        viewModel.onToggleModoLibre()
        viewModel.onActividadSeleccionada(actividad.copy(id = actividad.id + 1, nombre = "Otra"))
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertFalse(estado.modoLibre)
        assertEquals(actividad.id, estado.actividadId)
        assertEquals(actividad.nombre, estado.actividadNombre)
    }

    @Test
    fun `editar la visita de una orden de trabajo tambien bloquea la actividad`() = runTest {
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns
            Result.success(detalleFixture().copy(esProgramada = false, deOrden = true))
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.actividadBloqueada)
    }

    @Test
    fun `editar un registro libre deja cambiar la actividad como hoy`() = runTest {
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(
            detalleFixture().copy(esProgramada = false, actividadId = null, actividadNombre = null, descripcionLibre = "Arreglo puntual")
        )
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.actividadBloqueada)
        assertTrue(viewModel.uiState.value.modoLibre)
        viewModel.onToggleModoLibre()
        viewModel.onActividadSeleccionada(actividad)
        advanceUntilIdle()
        assertEquals(actividad.id, viewModel.uiState.value.actividadId)
    }

    @Test
    fun `en edicion la estacion queda fija porque el backend no la recibe`() = runTest {
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalleFixture())
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()

        viewModel.onEstacionSeleccionada(estacion.copy(id = estacion.id + 1, nombre = "Otra"))
        assertEquals(estacion.id, viewModel.uiState.value.estacionId)
    }

    @Test
    fun `al editar, el periodo solo se marca ajustado a mano si no coincide con la fecha`() = runTest {
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(
            detalleFixture().copy(fecha = "2026-09-17", mesEjecucion = 9, semanaEjecucion = 3)
        )
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.periodoAjustadoManualmente)
    }

    @Test
    fun `al editar, un periodo distinto al de la fecha se conserva como ajustado a mano`() = runTest {
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(
            detalleFixture().copy(fecha = "2026-09-17", mesEjecucion = 8, semanaEjecucion = 4)
        )
        createViewModel()
        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.periodoAjustadoManualmente)
        assertEquals(8, viewModel.uiState.value.mesEjecucion)
    }

    @Test
    fun `editar un registro con motivo de retraso lo precarga y envia el que quede`() = runTest {
        val detalle = detalleFixture().copy(motivoRetrasoId = 9L, motivoRetraso = "Motivo retirado")
        var edicionEnviada: EjecucionEdicion? = null
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalle)
        coEvery { editarEjecucionUseCase(any(), any()) } answers { edicionEnviada = secondArg(); Result.success(detalle) }
        every { obtenerMotivosRetrasoUseCase() } returns flowOf(listOf(motivoRepuestos))
        createViewModel()

        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()
        val s = viewModel.uiState.value
        assertTrue(s.pideMotivoRetraso)
        assertEquals(PASO_CONTEXTO, s.pasoRetraso)
        assertEquals(EleccionRetraso(motivoId = 9L), s.retraso)
        // El motivo del registro sigue en la lista aunque ya no esté en el teléfono.
        assertEquals(listOf(1L, 9L), s.opcionesMotivoRetraso.map { it.id })

        viewModel.onMotivoRetrasoOtro()
        assertFalse(viewModel.esPasoValido(1))
        viewModel.onMotivoRetrasoTexto("Lluvias")
        viewModel.onMotivoEdicionChange("Se corrigió el motivo del retraso en campo")
        repeat(4) { viewModel.onSiguiente() }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertNull(edicionEnviada?.motivoRetrasoId)
        assertEquals("Lluvias", edicionEnviada?.motivoRetrasoDetalle)
    }

    @Test
    fun `editar un registro sin motivo no muestra el bloque y envia ambos null`() = runTest {
        val detalle = detalleFixture()
        var edicionEnviada: EjecucionEdicion? = null
        coEvery { obtenerDetalleEjecucionUseCase(any()) } returns Result.success(detalle)
        coEvery { editarEjecucionUseCase(any(), any()) } answers { edicionEnviada = secondArg(); Result.success(detalle) }
        createViewModel()

        viewModel.cargarParaEditar(1L)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.pideMotivoRetraso)
        viewModel.onMotivoEdicionChange("Se corrigió el resultado reportado en campo")
        repeat(4) { viewModel.onSiguiente() }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertNull(edicionEnviada?.motivoRetrasoId)
        assertNull(edicionEnviada?.motivoRetrasoDetalle)
    }

    private fun detalleFixture() = EjecucionDetalle(
        id = 1L,
        fecha = hoy.toString(),
        mesEjecucion = hoy.monthValue,
        semanaEjecucion = 1,
        estacionId = estacion.id,
        estacionNombre = estacion.nombre,
        disciplina = "CIVIL",
        tipoMantenimiento = "PREVENTIVO",
        tipoActividad = "INSPECCION",
        actividadId = actividad.id,
        actividadNombre = actividad.nombre,
        esProgramada = true,
        motivoNoCatalogado = null,
        resultado = "CONFORME",
        observaciones = "Sin novedades",
        descripcionLibre = null,
        responsable = "tecnico.test",
        uuidCliente = "uuid-1",
        evidencias = emptyList(),
        evidenciaPendiente = false,
        ediciones = emptyList()
    )

    @Test
    fun `la confirmacion sigue el estado real del envio y no solo la red`() = runTest {
        val envio = MutableStateFlow<Ejecucion?>(null)
        var guardada: Ejecucion? = null
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } answers { guardada = firstArg() }
        every { guardarEjecucionLocalUseCase.observarEnvio(any()) } returns envio
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertEquals(EstadoEnvio.EN_EQUIPO, viewModel.uiState.value.estadoEnvio)

        // Backend caído con señal en el teléfono: el envío falla.
        envio.value = guardada!!.copy(syncFallido = true)
        advanceUntilIdle()
        assertEquals(EstadoEnvio.NO_ENVIADO, viewModel.uiState.value.estadoEnvio)

        envio.value = guardada!!.copy(isSynced = true, serverId = 68)
        advanceUntilIdle()
        assertEquals(EstadoEnvio.ENVIADO, viewModel.uiState.value.estadoEnvio)
    }

    @Test
    fun `con red pero sin envio confirmado nunca dice que se envio`() {
        listOf(null, EstadoEnvio.EN_EQUIPO, EstadoEnvio.ENVIANDO, EstadoEnvio.NO_ENVIADO).forEach { estado ->
            val texto = textoConfirmacion(esEdicion = false, online = true, estadoEnvio = estado)
            assertFalse("$estado: $texto", texto.contains("se envió"))
        }
        assertTrue(textoConfirmacion(false, true, EstadoEnvio.ENVIADO).contains("se envió"))
        assertTrue(textoConfirmacion(false, true, EstadoEnvio.NO_ENVIADO).contains("todavía no se pudo enviar"))
    }

    @Test
    fun `si Android mata el proceso el borrador se recupera y la cita no lo pisa`() = runTest {
        val handle = SavedStateHandle()
        createViewModel(handle)
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        viewModel.onTipoMantenimientoChange("CORRECTIVO")
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CON_HALLAZGOS")
        viewModel.onObservacionesChange("Fisura en el muro norte")
        advanceUntilIdle()

        // Proceso nuevo: mismo SavedStateHandle (Android lo conserva), ViewModel nuevo.
        createViewModel(handle)
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertEquals(2, s.currentStep)
        assertEquals("CON_HALLAZGOS", s.resultado)
        assertEquals("Fisura en el muro norte", s.observaciones)
        assertEquals("CORRECTIVO", s.tipoMantenimiento)
        assertEquals(100L, s.programacionId)
    }

    @Test
    fun `al guardar se borra el borrador`() = runTest {
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } just Runs
        val handle = SavedStateHandle()
        createViewModel(handle)
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertTrue(handle.contains("borrador_captura"))

        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertFalse(handle.contains("borrador_captura"))
    }

    @Test
    fun `solo pide confirmar la salida si hay algo capturado`() {
        createViewModel()
        assertFalse(viewModel.uiState.value.tieneDatosCapturados)
        viewModel.onObservacionesChange("algo")
        assertTrue(viewModel.uiState.value.tieneDatosCapturados)
    }

    @Test
    fun `las observaciones y la descripcion se cortan en 500 caracteres`() {
        createViewModel()
        viewModel.onObservacionesChange("x".repeat(800))
        viewModel.onDescripcionLibreChange("y".repeat(800))
        assertEquals(500, viewModel.uiState.value.observaciones.length)
        assertEquals(500, viewModel.uiState.value.descripcionLibre.length)
    }

    // ---- Órdenes de trabajo (OT-EB) ----

    /** Una foto sin pasar por la compresión real (necesita Android): ImageUtils devuelve la misma. */
    private fun fotoComprimida(): android.net.Uri {
        val uri = io.mockk.mockk<android.net.Uri>(relaxed = true)
        io.mockk.mockkObject(com.example.testusoandroidstudio_1_usochicamocha.util.ImageUtils)
        coEvery { com.example.testusoandroidstudio_1_usochicamocha.util.ImageUtils.compressAndSaveImage(any(), any()) } returns uri
        return uri
    }

    @Test
    fun `una orden de trabajo fija estacion actividad y correctivo, sin cita del cronograma`() = runTest {
        createViewModel()
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertTrue(s.ordenMode)
        assertTrue(s.citaMode)
        assertEquals(3, s.nSteps)
        assertEquals(7L, s.ordenId)
        assertEquals(null, s.programacionId)
        assertEquals(estacion.id, s.estacionId)
        assertEquals(30L, s.actividadId)
        assertEquals("CORRECTIVO", s.tipoMantenimiento)
        assertEquals("MANTENIMIENTO", s.tipoActividad)
        assertEquals("OT-EB-00007", s.orden?.consecutivo)
    }

    @Test
    fun `en una orden de trabajo la foto del despues es obligatoria aunque quede conforme`() = runTest {
        createViewModel()
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Fisura sellada")

        assertFalse(viewModel.esPasoValido(3))
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        assertTrue(viewModel.esPasoValido(3))
    }

    @Test
    fun `al guardar una orden de trabajo el registro lleva su ordenId y no es programado`() = runTest {
        val guardada = io.mockk.slot<com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        createViewModel()
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()

        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Fisura sellada")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        assertEquals(7L, guardada.captured.ordenId)
        assertEquals(null, guardada.captured.programacionId)
        assertFalse(guardada.captured.esProgramada)
        assertEquals("CORRECTIVO", guardada.captured.tipoMantenimiento)
        assertEquals(30L, guardada.captured.actividadId)
    }

    @Test
    fun `si Android mata el proceso la orden de trabajo se recupera del borrador`() = runTest {
        val handle = SavedStateHandle()
        createViewModel(handle)
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()
        viewModel.onSiguiente()
        viewModel.onObservacionesChange("A medio camino")
        advanceUntilIdle()

        createViewModel(handle)
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertEquals(7L, s.ordenId)
        assertEquals(2, s.currentStep)
        assertEquals("A medio camino", s.observaciones)
        assertEquals("OT-EB-00007", s.orden?.consecutivo)
    }

    // ---- Disciplina Eléctrico: catálogo propio y paso «¿Qué se intervino?» ----

    private val actividadElectrica = ActividadCatalogo(id = 21L, nombre = "Inspección eléctrica general", disciplina = "ELECTRICO")
    private val transformador = ItemIntervenido(
        id = 101L, nombre = "Transformador", disciplina = "ELECTRICO", tipo = ItemIntervenido.CONJUNTO,
        elementos = listOf(ElementoDeConjunto(301L, "Fusibles"), ElementoDeConjunto(302L, "Estado físico", pideDetalle = true))
    )
    private val subestacion = ItemIntervenido(
        id = 102L, nombre = "Subestación", disciplina = "ELECTRICO", tipo = ItemIntervenido.CONJUNTO,
        elementos = listOf(ElementoDeConjunto(301L, "Fusibles"), ElementoDeConjunto(303L, "Medidor de energía"))
    )

    /** Lo que sirve el backend desde V54: en Eléctrico el conjunto es obligatorio. */
    private fun conDisciplinasDelBackend() = DisciplinasVigentes.actualizar(
        listOf(
            Disciplina("CIVIL", "Civil", "C", 1, true, Disciplina.CONJUNTOS_NO, false, false, false),
            Disciplina("ELECTRICO", "Eléctrico", "E", 2, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, false, false),
            Disciplina("ELECTROMECANICO", "Electromecánico", "M", 3, false, Disciplina.CONJUNTOS_OBLIGATORIO, true, false, false)
        )
    )

    @After
    fun sinDisciplinas() = DisciplinasVigentes.actualizar(emptyList())

    private fun conCatalogoElectrico() {
        conDisciplinasDelBackend()
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividad, actividadElectrica))
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(transformador, subestacion))
    }

    /** Lleva un registro libre de Eléctrico hasta el paso «¿Qué se intervino?». */
    private fun kotlinx.coroutines.test.TestScope.hastaIntervenido() {
        viewModel.onEstacionSeleccionada(estacion)
        viewModel.onDisciplinaSeleccionada("ELECTRICO")
        viewModel.onSiguiente()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividadElectrica)
        advanceUntilIdle()
        viewModel.onSiguiente()
    }

    @Test
    fun `electrico agrega el paso Que se intervino y exige un conjunto`() = runTest {
        conCatalogoElectrico()
        createViewModel()
        advanceUntilIdle()
        assertEquals(4, viewModel.uiState.value.nSteps)
        assertEquals(listOf(actividad), viewModel.uiState.value.actividadesDisciplina)

        viewModel.onDisciplinaSeleccionada("ELECTRICO")

        val s = viewModel.uiState.value
        assertEquals(listOf(PASO_CONTEXTO, PASO_ACTIVIDAD, PASO_INTERVENIDO, PASO_RESULTADO, PASO_EVIDENCIA), s.pasos)
        assertEquals(listOf(actividadElectrica), s.actividadesDisciplina)
        assertEquals(listOf(transformador, subestacion), s.conjuntosDisciplina)
        assertFalse("Sin conjunto no se sabe dónde se trabajó", viewModel.esPasoValido(3))
        viewModel.onConjuntoToggle(transformador.id)
        assertTrue("Los elementos son opcionales", viewModel.esPasoValido(3))
    }

    @Test
    fun `cambiar de disciplina limpia la actividad y lo marcado de la otra`() = runTest {
        conCatalogoElectrico()
        createViewModel()
        advanceUntilIdle()
        viewModel.onDisciplinaSeleccionada("ELECTRICO")
        viewModel.onActividadSeleccionada(actividadElectrica)
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoToggle(transformador.id, 301L)

        viewModel.onDisciplinaSeleccionada("CIVIL")

        val s = viewModel.uiState.value
        assertEquals("CIVIL", s.disciplinaSeleccionada)
        assertNull(s.actividadId)
        assertTrue(s.conjuntosSeleccionados.isEmpty())
        assertTrue(s.elementosMarcados.isEmpty())
        assertEquals(4, s.nSteps)
    }

    @Test
    fun `electromecanico muestra el aviso y no cambia la disciplina`() = runTest {
        conDisciplinasDelBackend()
        createViewModel()
        advanceUntilIdle()
        viewModel.onDisciplinaSeleccionada("ELECTROMECANICO")

        assertTrue(viewModel.uiState.value.mostrarAlertaDisciplinaEnDesarrollo)
        assertEquals("CIVIL", viewModel.uiState.value.disciplinaSeleccionada)
        viewModel.onAlertaDisciplinaEnDesarrolloCerrada()
        assertFalse(viewModel.uiState.value.mostrarAlertaDisciplinaEnDesarrollo)
    }

    @Test
    fun `los elementos salen de los conjuntos marcados y el mismo elemento cuenta en cada uno`() = runTest {
        conCatalogoElectrico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        assertEquals(PASO_INTERVENIDO, viewModel.uiState.value.pasoActual)
        assertTrue(viewModel.uiState.value.conjuntosMarcados.isEmpty())

        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onConjuntoToggle(subestacion.id)
        viewModel.onElementoToggle(transformador.id, 301L)
        viewModel.onElementoToggle(subestacion.id, 301L)

        val s = viewModel.uiState.value
        assertEquals(listOf(transformador, subestacion), s.conjuntosMarcados)
        assertEquals(
            listOf(ElementoMarcado(transformador.id, 301L), ElementoMarcado(subestacion.id, 301L)),
            s.elementosAEnviar.sortedBy { it.conjuntoId }
        )
        assertEquals(4, s.totalIntervenido)
        assertEquals("El botón cuenta solo elementos, como el encabezado", 2, s.nElementosMarcados)
    }

    @Test
    fun `desmarcar un conjunto se lleva sus elementos, su texto y su Otro`() = runTest {
        conCatalogoElectrico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoToggle(transformador.id, 302L)
        viewModel.onDetalleElementoChange(transformador.id, 302L, "Con óxido")
        viewModel.onElementoOtroToggle(transformador.id)
        viewModel.onElementoOtroChange(transformador.id, "Bornera auxiliar")

        viewModel.onConjuntoToggle(transformador.id)

        val s = viewModel.uiState.value
        assertTrue(s.elementosMarcados.isEmpty())
        assertTrue(s.detallesElemento.isEmpty())
        assertTrue(s.otrosAEnviar.isEmpty())
    }

    @Test
    fun `al guardar un registro electrico lleva cada elemento con su conjunto, su texto y el Otro`() = runTest {
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        conCatalogoElectrico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoToggle(transformador.id, 301L)
        viewModel.onElementoToggle(transformador.id, 302L)
        viewModel.onDetalleElementoChange(transformador.id, 302L, "  Con óxido ")
        viewModel.onElementoOtroToggle(transformador.id)
        viewModel.onElementoOtroChange(transformador.id, "  Bornera auxiliar ")
        assertEquals(
            listOf(ResumenEquipo("Transformador", lineas = listOf(
                ResumenLinea("Fusibles"), ResumenLinea("Estado físico (Con óxido)"), ResumenLinea("Bornera auxiliar")))),
            resumenPorEquipo(viewModel.uiState.value)
        )
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Sin novedades")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.saveCompleted)
        val e = guardada.captured
        assertEquals("ELECTRICO", e.disciplina)
        assertEquals(listOf(transformador.id), e.conjuntoIds)
        assertTrue("La lista vieja sin conjunto ya no se usa", e.elementoIds.isEmpty())
        assertEquals(
            setOf(ElementoMarcado(transformador.id, 301L), ElementoMarcado(transformador.id, 302L, "Con óxido")),
            e.elementosMarcados.toSet()
        )
        assertEquals(listOf(ElementoOtro(transformador.id, "Bornera auxiliar")), e.elementosOtros)
    }

    @Test
    fun `apagar Otro borra lo escrito`() = runTest {
        createViewModel()
        viewModel.onConjuntoOtroToggle()
        viewModel.onConjuntoOtroChange("Tablero auxiliar")
        viewModel.onConjuntoOtroToggle()

        assertFalse(viewModel.uiState.value.conjuntoOtroActivo)
        assertEquals("", viewModel.uiState.value.conjuntoOtro)
    }

    @Test
    fun `una cita electrica toma la disciplina de su actividad y tiene 4 pasos`() = runTest {
        conCatalogoElectrico()
        createViewModel()
        advanceUntilIdle()
        viewModel.cargarDesdeCita(
            programacionId = 300L, estacionId = estacion.id, actividadId = actividadElectrica.id,
            esInspeccion = true, vencida = false
        )

        val s = viewModel.uiState.value
        assertEquals("ELECTRICO", s.disciplinaSeleccionada)
        assertEquals(listOf(PASO_CITA, PASO_INTERVENIDO, PASO_RESULTADO, PASO_EVIDENCIA), s.pasos)
    }

    @Test
    fun `una orden de trabajo electrica se registra en Electrico`() = runTest {
        conDisciplinasDelBackend()
        coEvery { obtenerOrdenAsignadaUseCase(8L) } returns orden.copy(id = 8L, disciplina = "ELECTRICO")
        createViewModel()
        viewModel.cargarDesdeOrden(8L)
        advanceUntilIdle()

        assertEquals("ELECTRICO", viewModel.uiState.value.disciplinaSeleccionada)
        assertEquals(PASO_INTERVENIDO, viewModel.uiState.value.pasos[1])
    }

    @Test
    fun `editar carga lo marcado por conjunto y conserva lo viejo sin conjunto`() = runTest {
        conCatalogoElectrico()
        coEvery { obtenerDetalleEjecucionUseCase(55L) } returns Result.success(
            detalleFixture().copy(
                id = 55L, disciplina = "ELECTRICO",
                conjuntos = listOf(ItemRef(transformador.id, transformador.nombre)),
                elementos = listOf(
                    ItemRef(302L, "Estado físico", conjuntoId = transformador.id, detalle = "Bien"),
                    ItemRef(999L, "Breaker")
                ),
                conjuntoOtro = "Tablero auxiliar", elementoOtro = null
            )
        )
        var enviada: EjecucionEdicion? = null
        coEvery { editarEjecucionUseCase(55L, any()) } answers { enviada = secondArg(); Result.success(detalleFixture()) }
        createViewModel()
        viewModel.cargarParaEditar(55L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertEquals(setOf(transformador.id), s.conjuntosSeleccionados)
        assertEquals(setOf(MarcaElemento(transformador.id, 302L)), s.elementosMarcados)
        assertEquals("Bien", s.detallesElemento[MarcaElemento(transformador.id, 302L)])
        assertEquals(listOf(999L), s.elementosSinConjunto.map { it.id })

        viewModel.onDetalleElementoChange(transformador.id, 302L, "Con fuga de aceite")
        viewModel.onConjuntoOtroToggle()
        viewModel.onMotivoEdicionChange("Se corrige el estado del transformador")
        repeat(s.nSteps) { viewModel.onSiguiente() }
        advanceUntilIdle()

        assertEquals(listOf(transformador.id), enviada?.conjuntoIds)
        assertEquals("", enviada?.conjuntoOtro)
        assertEquals(listOf(ElementoMarcado(transformador.id, 302L, "Con fuga de aceite")), enviada?.elementosMarcados)
        assertEquals("Lo viejo sin conjunto se conserva", listOf(999L), enviada?.elementoIds)
    }

    @Test
    fun `editar sin conjuntos en Electrico no deja guardar`() = runTest {
        conCatalogoElectrico()
        coEvery { obtenerDetalleEjecucionUseCase(56L) } returns Result.success(
            detalleFixture().copy(id = 56L, disciplina = "ELECTRICO",
                conjuntos = listOf(ItemRef(transformador.id, transformador.nombre)), elementos = emptyList())
        )
        createViewModel()
        viewModel.cargarParaEditar(56L)
        advanceUntilIdle()

        viewModel.onConjuntoToggle(transformador.id)

        val paso = viewModel.uiState.value.pasos.indexOf(PASO_INTERVENIDO) + 1
        assertFalse(viewModel.esPasoValido(paso))
    }

    @Test
    fun `las sugerencias de observaciones son las de la disciplina elegida`() = runTest {
        // Sin las disciplinas del backend, Eléctrico no se deja elegir.
        conDisciplinasDelBackend()
        every { obtenerObservacionesFrecuentesUseCase() } returns flowOf(
            mapOf(
                claveObsFrecuentes("CIVIL", "INSPECCION") to listOf("Muro en buen estado"),
                claveObsFrecuentes("ELECTRICO", "INSPECCION") to listOf("Tablero sin novedades")
            )
        )
        createViewModel()
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        assertEquals(listOf("Muro en buen estado"), viewModel.uiState.value.observacionesRapidas)

        viewModel.onDisciplinaSeleccionada("ELECTRICO")
        assertEquals(listOf("Tablero sin novedades"), viewModel.uiState.value.observacionesRapidas)
    }

    // ---- Hoja de vida: «¿Cuál motor?», paso «Repuestos» y horas del horómetro ----

    private val terminal = com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo(
        id = 12L, nombre = "Terminal de ojo 4/0", vidaUtilMeses = 6
    )
    private val motores = ItemIntervenido(
        id = 103L, nombre = "Motores", disciplina = "ELECTRICO", tipo = ItemIntervenido.CONJUNTO,
        variosEquipos = true, llevaHoras = true,
        elementos = listOf(
            ElementoDeConjunto(311L, "Borneras de potencia", repuestos = listOf(terminal)),
            ElementoDeConjunto(312L, "Cableado y conexiones", vidaCompletoMeses = 24)
        )
    )
    private val motor1 = com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo(
        id = 31L, estacionId = estacion.id, conjuntoId = motores.id, nombre = "Motor eléctrico 1", llevaHoras = true, orden = 1
    )
    private val motor3 = com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo(
        id = 33L, estacionId = estacion.id, conjuntoId = motores.id, nombre = "Motor eléctrico 3", llevaHoras = true, orden = 3,
        ultimaLecturaHoras = 1200, ultimaLecturaFecha = hoy.minusDays(30).toString()
    )
    /** Un motor de otra estación: no sale en «¿Cuál?». */
    private val motorOtraEstacion = motor1.copy(id = 99L, estacionId = 77L, nombre = "Motor eléctrico 9")

    /** Eléctrico como lo sirve el backend desde V55: con equipos y con el paso «Repuestos». */
    private fun conHojaDeVida() {
        DisciplinasVigentes.actualizar(
            listOf(
                Disciplina("CIVIL", "Civil", "C", 1, true, Disciplina.CONJUNTOS_NO, false, false, false),
                Disciplina("ELECTRICO", "Eléctrico", "E", 2, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false, usaRepuestos = true)
            )
        )
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividad, actividadElectrica))
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(transformador, motores))
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motor1, motor3, motorOtraEstacion))
    }

    @Test
    fun `la correccion de una orden empieza con el problema ya marcado`() = runTest {
        // Prueba de punta a punta 15/12/2026: la orden decía «Motores › Motor 3 › Borneras» y había que marcarlo de nuevo.
        conHojaDeVida()
        coEvery { obtenerOrdenAsignadaUseCase(7L) } returns orden.copy(
            disciplina = "ELECTRICO",
            dondeProblema = listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProblemaOrden(
                "Motores", "Motor eléctrico 3", "Borneras de potencia", "Borne caliente",
                elementoId = 311L, conjuntoId = motores.id, equipoId = motor3.id))
        )
        createViewModel()
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertEquals(setOf(motores.id), s.conjuntosSeleccionados)
        assertEquals(mapOf(motores.id to setOf(motor3.id)), s.equiposElegidos)
        assertEquals(listOf(MarcaElemento(motores.id, 311L, motor3.id)), s.marcasValidas)
        assertTrue("con eso marcado ya puede seguir", s.conjuntosSinElegir.isEmpty())
    }

    @Test
    fun `con varios motores pregunta cual y no deja seguir sin elegir`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        assertEquals(listOf(PASO_CONTEXTO, PASO_ACTIVIDAD, PASO_INTERVENIDO, PASO_REPUESTOS, PASO_RESULTADO, PASO_EVIDENCIA), viewModel.uiState.value.pasos)

        viewModel.onConjuntoToggle(motores.id)
        var s = viewModel.uiState.value
        assertTrue(s.preguntaCual(motores))
        assertEquals("Solo los de la estación elegida", listOf(motor1, motor3), s.equiposDe(motores.id))
        assertEquals(listOf(motores), s.conjuntosSinElegir)
        assertFalse("Hay que decir cuál motor", viewModel.esPasoValido(3))

        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        s = viewModel.uiState.value
        assertTrue(viewModel.esPasoValido(3))
        assertEquals(listOf("Motor eléctrico 3"), s.gruposElementos.map { it.titulo })
        assertEquals(listOf(ElementoMarcado(motores.id, 311L, null, motor3.id)), s.elementosAEnviar)
        assertEquals(listOf(ResumenEquipo("Motor eléctrico 3", lineas = listOf(ResumenLinea("Borneras de potencia")))), resumenPorEquipo(s))
        assertEquals("Conjunto + motor + elemento", 3, s.totalIntervenido)
        assertEquals("Solo el elemento", 1, s.nElementosMarcados)
    }

    @Test
    fun `quitar un motor se lleva sus elementos, su repuesto y sus horas`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor1.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 311L, motor1.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        viewModel.onRepuestoElegido(MarcaElemento(motores.id, 311L, motor3.id), terminal.id)
        viewModel.onHorasChange(motor3.id, "1250")

        viewModel.onEquipoToggle(motores.id, motor3.id)

        val s = viewModel.uiState.value
        assertEquals(setOf(MarcaElemento(motores.id, 311L, motor1.id)), s.elementosMarcados)
        assertTrue(s.repuestosElegidos.isEmpty())
        assertNull(s.horasEscritas[motor3.id])
    }

    @Test
    fun `al guardar lleva el equipo de cada elemento, el repuesto con su proximo cambio y las horas`() = runTest {
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        viewModel.onSiguiente()
        assertEquals(PASO_REPUESTOS, viewModel.uiState.value.pasoActual)
        assertFalse("Hay que responder Sí o No", viewModel.esPasoValido(4))

        viewModel.onCambioRepuestos(true)
        val parte = MarcaElemento(motores.id, 311L, motor3.id)
        assertEquals("Con Sí se abre la primera parte", parte, viewModel.uiState.value.parteAbierta)
        assertFalse("Con Sí hay que tocar la parte del repuesto", viewModel.esPasoValido(4))
        viewModel.onRepuestoElegido(parte, terminal.id)
        viewModel.onCantidadRepuesto(parte, "r${terminal.id}", 1)
        assertEquals(listOf(motor3), viewModel.uiState.value.equiposConHoras.filter { it.id == motor3.id })
        viewModel.onHorasChange(motor3.id, "1.240 h")
        assertTrue(viewModel.esPasoValido(4))
        val proximo = hoy.plusMonths(6).toString()
        assertEquals(
            "El repuesto y las horas quedan dentro de su motor",
            listOf(ResumenEquipo("Motor eléctrico 3", "1.240 h", listOf(ResumenLinea("Borneras de potencia",
                repuestos = listOf("Terminal de ojo 4/0 · 2 unidades · próximo cambio ${fechaDiaMesAnio(proximo)}"))))),
            resumenPorEquipo(viewModel.uiState.value)
        )

        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Se cambia terminal")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        val e = guardada.captured
        assertEquals(listOf(ElementoMarcado(motores.id, 311L, null, motor3.id)), e.elementosMarcados)
        assertEquals(
            listOf(
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado(
                    equipoId = motor3.id, conjuntoId = motores.id, elementoId = 311L, repuestoId = terminal.id,
                    cantidad = 2, nombre = "Terminal de ojo 4/0", unidad = "unidad", proximoCambioFecha = proximo
                )
            ),
            e.repuestos
        )
        assertEquals(listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(motor3.id, 1240)), e.lecturasHoras)
    }

    @Test
    fun `con No no se mandan repuestos y Otro sin escribir no deja seguir`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoToggle(transformador.id, 301L)
        viewModel.onSiguiente()

        viewModel.onCambioRepuestos(true)
        val parte = MarcaElemento(transformador.id, 301L)
        viewModel.onRepuestoOtro(parte)
        assertTrue(viewModel.uiState.value.repuestoOtroSinTexto)
        assertFalse(viewModel.esPasoValido(4))
        viewModel.onRepuestoOtroTexto(parte, "  Fusible de 10 A ")
        assertTrue(viewModel.esPasoValido(4))
        val r = viewModel.uiState.value.repuestosAEnviar.single()
        assertEquals("Fusible de 10 A", r.repuestoOtro)
        assertNull(r.repuestoId)
        assertFalse(r.elementoCompleto)

        viewModel.onCambioRepuestos(false)
        assertTrue(viewModel.esPasoValido(4))
        assertTrue(viewModel.uiState.value.repuestosAEnviar.isEmpty())
        assertTrue(resumenPorEquipo(viewModel.uiState.value).single().lineas.single().repuestos.isEmpty())
    }

    @Test
    fun `con hallazgo y varios elementos hay que decir donde esta el problema y solo ese va marcado`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor1.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 312L, motor1.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        val problema = MarcaElemento(motores.id, 311L, motor3.id)

        viewModel.onResultadoChange("CON_HALLAZGOS")
        viewModel.onObservacionesChange("Recalentamiento en bornes")
        assertTrue(viewModel.uiState.value.faltaDondeProblema)
        assertFalse("Con dos elementos hay que señalar dónde", viewModel.esPasoValido(viewModel.uiState.value.pasos.indexOf(PASO_RESULTADO) + 1))

        viewModel.onProblemaToggle(problema)
        assertTrue("«¿Qué le encontraste?» es obligatorio", viewModel.uiState.value.faltaQueEncontro)
        assertFalse(viewModel.esPasoValido(viewModel.uiState.value.pasos.indexOf(PASO_RESULTADO) + 1))
        viewModel.onProblemaDetalle(problema, "   ")
        assertTrue("Solo espacios no cuenta", viewModel.uiState.value.faltaQueEncontro)
        viewModel.onProblemaDetalle(problema, "  Borne T2 recalentado ")
        assertFalse(viewModel.uiState.value.faltaQueEncontro)
        assertTrue(viewModel.esPasoValido(viewModel.uiState.value.pasos.indexOf(PASO_RESULTADO) + 1))
        val enviados = viewModel.uiState.value.elementosAEnviar
        assertEquals(listOf(false, true), enviados.map { it.conHallazgo })
        assertEquals("Borne T2 recalentado", enviados.single { it.conHallazgo }.hallazgoDetalle)
        assertNull(enviados.single { !it.conHallazgo }.hallazgoDetalle)
        val resumen = resumenPorEquipo(viewModel.uiState.value)
        assertEquals(listOf(false, true), resumen.map { it.conProblema })
        assertEquals(
            ResumenLinea("Borneras de potencia", problema = true, queSeEncontro = "Borne T2 recalentado"),
            resumen.single { it.titulo == "Motor eléctrico 3" }.lineas.single()
        )

        // Si al final es Conforme, primero pregunta («No, dejarlo» no toca nada) y no se manda ningún problema.
        viewModel.onResultadoChange("CONFORME")
        assertTrue(viewModel.uiState.value.confirmarConforme)
        viewModel.onConfirmarConforme(false)
        assertEquals("CON_HALLAZGOS", viewModel.uiState.value.resultado)
        assertEquals("Borne T2 recalentado", viewModel.uiState.value.elementosAEnviar.single { it.conHallazgo }.hallazgoDetalle)
        viewModel.onResultadoChange("CONFORME")
        viewModel.onConfirmarConforme(true)
        assertEquals("CONFORME", viewModel.uiState.value.resultado)
        assertTrue(viewModel.uiState.value.elementosAEnviar.none { it.conHallazgo || it.hallazgoDetalle != null })
        assertTrue(resumenPorEquipo(viewModel.uiState.value).none { it.conProblema })
    }

    @Test
    fun `con un solo elemento marcado el problema queda ahi sin preguntar`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        viewModel.onResultadoChange("REQUIERE_INTERVENCION")
        assertFalse(viewModel.uiState.value.faltaDondeProblema)
        assertTrue(viewModel.uiState.value.elementosAEnviar.single().conHallazgo)
        assertTrue("Igual hay que decir qué le encontró", viewModel.uiState.value.faltaQueEncontro)
        viewModel.onResultadoChange("CONFORME")
        assertFalse("Conforme no lo pide", viewModel.uiState.value.faltaQueEncontro)
    }

    @Test
    fun `el problema se guarda en el borrador y se recupera`() {
        val problema = MarcaElemento(motores.id, 311L, motor3.id)
        val estado = CapturaUiState(elementosMarcados = setOf(problema, MarcaElemento(motores.id, 312L, motor1.id)),
            problemas = setOf(problema), detallesProblema = mapOf(problema to "Borne T2"))
        val recuperado = BorradorCaptura.desdeJson(BorradorCaptura.de(estado).aJson())?.aplicarA(CapturaUiState())
        assertEquals(setOf(problema), recuperado?.problemas)
        assertEquals(mapOf(problema to "Borne T2"), recuperado?.detallesProblema)
    }

    @Test
    fun `en una parte se marcan varias opciones, cada una con su cantidad, y tocar otra vez la quita`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        viewModel.onSiguiente()
        viewModel.onCambioRepuestos(true)
        val parte = MarcaElemento(motores.id, 311L, motor3.id)

        // «Se cambió completo» (3), el terminal del catálogo (2) y un «Otro» (1): las tres a la vez.
        viewModel.onElementoCompleto(parte)
        viewModel.onCantidadRepuesto(parte, CLAVE_COMPLETO, 1)
        viewModel.onCantidadRepuesto(parte, CLAVE_COMPLETO, 1)
        viewModel.onRepuestoElegido(parte, terminal.id)
        viewModel.onCantidadRepuesto(parte, "r${terminal.id}", 1)
        viewModel.onRepuestoOtro(parte)
        assertFalse("«Otro» sin escribir no deja seguir", viewModel.esPasoValido(4))
        viewModel.onRepuestoOtroTexto(parte, "Bornera auxiliar")
        assertTrue(viewModel.esPasoValido(4))

        val enviados = viewModel.uiState.value.repuestosAEnviar
        assertEquals(3, enviados.size)
        assertEquals(3, enviados.single { it.elementoCompleto }.cantidad)
        assertEquals(2, enviados.single { it.repuestoId == terminal.id }.cantidad)
        assertEquals(1, enviados.single { it.repuestoOtro == "Bornera auxiliar" }.cantidad)
        assertTrue("Las tres en la misma parte y equipo", enviados.all { it.elementoId == 311L && it.equipoId == motor3.id })
        assertEquals(
            "Cambio total · 3 unidades · Terminal de ojo 4/0 · 2 unidades · Bornera auxiliar · 1 unidad",
            resumenParte(viewModel.uiState.value.partesMarcadas.single(), viewModel.uiState.value.repuestosElegidos[parte].orEmpty())
        )
        // En el resumen, «completo» no repite el nombre del elemento («Borneras de potencia: Borneras de potencia»).
        val enResumen = resumenPorEquipo(viewModel.uiState.value).single().lineas.single().repuestos
        assertTrue(enResumen.first(), enResumen.first().startsWith("Cambio total · 3 unidades"))
        assertTrue(enResumen.none { it.startsWith("Borneras de potencia") })

        // Tocar otra vez el terminal lo quita; las otras dos quedan con su cantidad.
        viewModel.onRepuestoElegido(parte, terminal.id)
        val quedan = viewModel.uiState.value.repuestosAEnviar
        assertEquals(listOf(true, false), quedan.map { it.elementoCompleto })
        assertEquals(listOf(3, 1), quedan.map { it.cantidad })

        // Quitar todas deja la parte sin nada.
        viewModel.onElementoCompleto(parte)
        viewModel.onRepuestoOtro(parte)
        assertTrue(viewModel.uiState.value.repuestosElegidos.isEmpty())
    }

    @Test
    fun `el borrador guarda varias opciones de la misma parte y las recupera`() {
        val parte = MarcaElemento(motores.id, 311L, motor3.id)
        val estado = CapturaUiState(repuestosElegidos = mapOf(parte to listOf(
            EleccionRepuesto(completo = true, cantidad = 3), EleccionRepuesto(repuestoId = terminal.id, cantidad = 2))))
        val recuperado = BorradorCaptura.desdeJson(BorradorCaptura.de(estado).aJson())?.aplicarA(CapturaUiState())
        assertEquals(estado.repuestosElegidos, recuperado?.repuestosElegidos)
    }

    @Test
    fun `unas horas menores que la vez pasada o muy altas piden confirmar`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onSiguiente()
        viewModel.onCambioRepuestos(false)

        // Menores (QA 2026-12-21, 3.ª ronda): se avisa y se confirman con «Sí, está bien».
        viewModel.onHorasChange(motor3.id, "1000")
        assertEquals(listOf(motor3), viewModel.uiState.value.horasPorConfirmar)
        assertFalse(viewModel.esPasoValido(4))
        viewModel.onHorasConfirmadas(motor3.id)
        assertTrue("Confirmadas, deja seguir", viewModel.esPasoValido(4))

        // Vacías sí deja seguir: las horas son opcionales.
        viewModel.onHorasChange(motor3.id, "")
        assertTrue(viewModel.esPasoValido(4))

        // Muy altas para los días que pasaron: se pueden confirmar.
        viewModel.onHorasChange(motor3.id, "${1200 + 31 * 24}")
        assertFalse(viewModel.esPasoValido(4))
        assertEquals(listOf(motor3), viewModel.uiState.value.horasPorConfirmar)
        viewModel.onHorasConfirmadas(motor3.id)
        assertTrue(viewModel.esPasoValido(4))
        // Si las cambia, hay que volver a confirmar.
        viewModel.onHorasChange(motor3.id, "${1200 + 40 * 24}")
        assertFalse(viewModel.esPasoValido(4))
    }

    @Test
    fun `editar carga el motor elegido, el repuesto y las horas y los manda de vuelta`() = runTest {
        conHojaDeVida()
        coEvery { obtenerDetalleEjecucionUseCase(56L) } returns Result.success(
            detalleFixture().copy(
                id = 56L, disciplina = "ELECTRICO", estacionId = estacion.id,
                conjuntos = listOf(ItemRef(motores.id, motores.nombre)),
                elementos = listOf(ItemRef(311L, "Borneras de potencia", conjuntoId = motores.id, equipoId = motor3.id, equipoNombre = motor3.nombre)),
                repuestos = listOf(
                    com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoDetalle(
                        equipoId = motor3.id, equipoNombre = motor3.nombre, conjuntoId = motores.id, conjuntoNombre = "Motores",
                        elementoId = 311L, elementoNombre = "Borneras de potencia", elementoCompleto = false, repuestoId = terminal.id,
                        repuestoNombre = terminal.nombre, porRevisar = false, cantidad = 1.0, unidad = "unidad",
                        proximoCambioFecha = null, proximoCambioHoras = null
                    )
                ),
                lecturasHoras = listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaDetalle(motor3.id, motor3.nombre, 1240, false))
            )
        )
        var enviada: EjecucionEdicion? = null
        coEvery { editarEjecucionUseCase(56L, any()) } answers { enviada = secondArg(); Result.success(detalleFixture()) }
        createViewModel()
        advanceUntilIdle()
        viewModel.cargarParaEditar(56L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertEquals(mapOf(motores.id to setOf(motor3.id)), s.equiposElegidos)
        assertEquals(true, s.cambioRepuestos)
        assertEquals(listOf(terminal.id), s.repuestosElegidos[MarcaElemento(motores.id, 311L, motor3.id)]?.map { it.repuestoId })

        viewModel.onMotivoEdicionChange("Se corrige la cantidad de terminales")
        repeat(s.nSteps) { viewModel.onSiguiente() }
        advanceUntilIdle()

        assertEquals(listOf(ElementoMarcado(motores.id, 311L, null, motor3.id)), enviada?.elementosMarcados)
        assertEquals(listOf(terminal.id), enviada?.repuestos?.map { it.repuestoId })
        assertEquals(listOf(1240), enviada?.lecturasHoras?.map { it.horas })
    }

    @Test
    fun `el nombre de los equipos sale de lo que tienen en comun`() {
        val e = { n: String -> motor1.copy(nombre = n) }
        assertEquals("motor eléctrico", nombreDeLosEquipos(listOf(e("Motor eléctrico 1"), e("Motor eléctrico 3"))))
        assertEquals("motor", nombreDeLosEquipos(listOf(e("Motor 1"), e("Motor 10"))))
        assertEquals("No corta a mitad de palabra", "equipo", nombreDeLosEquipos(listOf(e("Motor 1"), e("Motobomba 2"))))
        assertEquals("gabinete de potencia", nombreDeLosEquipos(listOf(e("Gabinete de potencia 1"), e("Gabinete de potencia 2"))))
        assertEquals("equipo", nombreDeLosEquipos(emptyList()))
    }

    @Test
    fun `se cambio completo toma la vida util del elemento para el proximo cambio`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 312L, motor3.id)
        viewModel.onSiguiente()
        viewModel.onCambioRepuestos(true)
        val parte = MarcaElemento(motores.id, 312L, motor3.id)
        viewModel.onElementoCompleto(parte)

        val s = viewModel.uiState.value
        val proximo = java.time.LocalDate.parse(s.fecha).plusMonths(24).toString()
        assertEquals(proximo, s.repuestosAEnviar.single().proximoCambioFecha)
        val p = s.partesMarcadas.single()
        val eleccion = s.repuestosElegidos[parte]!!.single()
        assertTrue(textoProximoCambio(eleccion, p.repuestoDe(eleccion), s.fecha, null).startsWith("Próximo cambio: en 2 años"))
    }

    @Test
    fun `cantidades y avisos de horas`() {
        assertEquals("1 unidad", cantidadTexto(1, "unidad"))
        assertEquals("2 unidades", cantidadTexto(2, "unidad"))
        assertEquals("3 metro", cantidadTexto(3, "metro"))
        assertEquals("1.240", miles(1240))
        assertNull("Sin lectura anterior no hay con qué comparar", avisoHoras(5, motor1, hoy.toString()))
        assertNull(avisoHoras(1250, motor3, hoy.toString()))
        assertEquals(
            "Es menor que la última lectura (1.200 h del ${hoy.minusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))}): ¿seguro?",
            avisoHoras(1100, motor3, hoy.toString())
        )
        assertTrue(horasMenores(1199, motor3))
        assertFalse(horasMenores(1200, motor3))
        assertFalse("Sin lectura anterior", horasMenores(5, motor1))
        assertTrue("Más de 24 horas por día", avisoHoras(1200 + 31 * 24, motor3, hoy.toString())!!.contains("solo pasaron 30 días"))
    }

    @Test
    fun `editar una visita cuyo motor ya se dio de baja no pierde sus elementos, repuestos ni horas`() = runTest {
        conHojaDeVida()
        // El motor 3 se dio de baja: el teléfono ya no lo tiene, pero hay otros dos activos en la estación.
        val motor2 = motor1.copy(id = 32L, nombre = "Motor eléctrico 2", orden = 2)
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motor1, motor2))
        coEvery { obtenerDetalleEjecucionUseCase(57L) } returns Result.success(
            detalleFixture().copy(
                id = 57L, disciplina = "ELECTRICO", estacionId = estacion.id,
                conjuntos = listOf(ItemRef(motores.id, motores.nombre)),
                elementos = listOf(ItemRef(311L, "Borneras de potencia", conjuntoId = motores.id, equipoId = 33L, equipoNombre = "Motor eléctrico 3")),
                repuestos = listOf(
                    com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoDetalle(
                        equipoId = 33L, equipoNombre = "Motor eléctrico 3", conjuntoId = motores.id, conjuntoNombre = "Motores",
                        elementoId = 311L, elementoNombre = "Borneras de potencia", elementoCompleto = false, repuestoId = terminal.id,
                        repuestoNombre = terminal.nombre, porRevisar = false, cantidad = 1.0, unidad = "unidad",
                        proximoCambioFecha = null, proximoCambioHoras = null
                    )
                ),
                lecturasHoras = listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaDetalle(33L, "Motor eléctrico 3", 1240, false))
            )
        )
        var enviada: EjecucionEdicion? = null
        coEvery { editarEjecucionUseCase(57L, any()) } answers { enviada = secondArg(); Result.success(detalleFixture()) }
        createViewModel()
        advanceUntilIdle()
        viewModel.cargarParaEditar(57L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertTrue("El motor de la visita se ve aunque ya no esté en el teléfono",
            s.gruposElementos.any { it.equipoId == 33L && it.titulo == "Motor eléctrico 3" })
        viewModel.onMotivoEdicionChange("Se corrige la observación de la visita")
        repeat(s.nSteps) { viewModel.onSiguiente() }
        advanceUntilIdle()

        assertEquals(listOf(ElementoMarcado(motores.id, 311L, null, 33L)), enviada?.elementosMarcados)
        assertEquals(listOf(terminal.id), enviada?.repuestos?.map { it.repuestoId })
        assertEquals(listOf(1240), enviada?.lecturasHoras?.map { it.horas })
    }

    @Test
    fun `con un solo motor cargado en la estacion no pregunta cual y lo manda solo`() = runTest {
        conHojaDeVida()
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motor3))
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        val s = viewModel.uiState.value
        assertFalse(s.preguntaCual(motores))
        assertTrue(viewModel.esPasoValido(3))
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        assertEquals(listOf(ElementoMarcado(motores.id, 311L, null, motor3.id)), viewModel.uiState.value.elementosAEnviar)
    }

    @Test
    fun `cambiar de estacion borra lo marcado en los equipos de la otra`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        viewModel.onEquipoToggle(motores.id, motor3.id)
        viewModel.onElementoToggle(motores.id, 311L, motor3.id)
        viewModel.onRepuestoElegido(MarcaElemento(motores.id, 311L, motor3.id), terminal.id)
        viewModel.onHorasChange(motor3.id, "1300")

        viewModel.onEstacionSeleccionada(EstacionCatalogo(id = 77L, nombre = "Otra", tipo = "BOMBEO", frecuenciaBase = "TRIMESTRAL"))

        val s = viewModel.uiState.value
        assertTrue(s.elementosMarcados.isEmpty())
        assertTrue(s.equiposElegidos.isEmpty())
        assertTrue(s.repuestosElegidos.isEmpty())
        assertTrue(s.horasEscritas.isEmpty())
    }

    @Test
    fun `las horas solo aceptan numeros y hasta 7 cifras`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        viewModel.onHorasChange(motor3.id, "1.2a3 h 45678901")
        assertEquals("1234567", viewModel.uiState.value.horasEscritas[motor3.id])
    }

    // ---- Electromecánico (backend V59): equipos compartidos (D10), subsistemas (D12), medidas (D13) y críticos ----

    private val medDesalineacion = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
        id = 41L, nombre = "Desalineación horizontal inicial", tipo = "NUMERO", unidad = "mm",
        minimo = java.math.BigDecimal("-10"), maximo = java.math.BigDecimal("10")
    )
    private val medPataCoja = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
        id = 42L, nombre = "Pata coja", tipo = "SI_NO"
    )
    private val medResultado = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
        id = 43L, nombre = "Resultado", tipo = "OPCION",
        opciones = listOf("Dentro de tolerancia", "Aceptable con observación", "Fuera de tolerancia")
    )
    private val medAnillos = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
        id = 44L, nombre = "Anillos", tipo = "NUMERO", minimo = java.math.BigDecimal.ONE, maximo = java.math.BigDecimal("20"), entero = true
    )
    private val actividadMecanica = ActividadCatalogo(id = 22L, nombre = "Mantenimiento electromecánico", disciplina = "ELECTROMECANICO")
    private val motorEM = ItemIntervenido(
        id = 201L, nombre = "Motor", disciplina = "ELECTROMECANICO", tipo = ItemIntervenido.CONJUNTO, variosEquipos = true,
        elementos = listOf(
            ElementoDeConjunto(401L, "Alineación láser", medidas = listOf(medDesalineacion, medPataCoja, medResultado)),
            ElementoDeConjunto(402L, "Rodamientos"),
            ElementoDeConjunto(403L, "Cordón plomajinado", medidas = listOf(medAnillos))
        )
    )
    /** El Motor 1 y el 3 son los mismos de Eléctrico, también en el conjunto «Motor» de Electromecánico (D10). */
    private val motor1Compartido = motor1.copy(conjuntoIds = listOf(motores.id, motorEM.id), subsistemaId = 1L, subsistemaNombre = "Subsistema 1")
    private val motor3Compartido = motor3.copy(conjuntoIds = listOf(motores.id, motorEM.id), ultimaLecturaHoras = null)
    /** Solo de Eléctrico. */
    private val motor5 = motor1.copy(id = 35L, nombre = "Motor eléctrico 5", orden = 5, conjuntoIds = listOf(motores.id))

    private fun conElectromecanico() {
        DisciplinasVigentes.actualizar(
            listOf(
                Disciplina("CIVIL", "Civil", "C", 1, true, Disciplina.CONJUNTOS_NO, false, false, false),
                Disciplina("ELECTRICO", "Eléctrico", "E", 2, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false, usaRepuestos = true),
                Disciplina("ELECTROMECANICO", "Electromecánico", "M", 3, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false,
                    usaRepuestos = true, usaCriticos = true)
            )
        )
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividad, actividadElectrica, actividadMecanica))
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(transformador, motores, motorEM))
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motor1Compartido, motor3Compartido, motor5, motorOtraEstacion))
    }

    private fun kotlinx.coroutines.test.TestScope.hastaIntervenidoMecanico() {
        viewModel.onEstacionSeleccionada(estacion)
        viewModel.onDisciplinaSeleccionada("ELECTROMECANICO")
        viewModel.onSiguiente()
        viewModel.onTipoActividadChange("MANTENIMIENTO")
        viewModel.onTipoMantenimientoChange("PREVENTIVO")
        viewModel.onActividadSeleccionada(actividadMecanica)
        advanceUntilIdle()
        viewModel.onSiguiente()
    }

    private val pasoResultado get() = viewModel.uiState.value.pasos.indexOf(PASO_RESULTADO) + 1

    @Test
    fun `un motor de Electrico aparece en el conjunto de Electromecanico por sus conjuntoIds`() = runTest {
        conElectromecanico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenidoMecanico()
        val s = viewModel.uiState.value
        assertEquals(PASO_INTERVENIDO, s.pasoActual)
        assertEquals("Los compartidos, no el que solo es de Eléctrico", listOf(motor1Compartido, motor3Compartido), s.equiposDe(motorEM.id))
        assertEquals(listOf(motor1Compartido, motor3Compartido, motor5), s.equiposDe(motores.id))
        assertTrue(s.preguntaCual(motorEM))
        assertEquals("Motor eléctrico 1 · Subsistema 1", motor1Compartido.nombreConSubsistema)
        assertEquals("Sin subsistema, solo el nombre", "Motor eléctrico 3", motor3Compartido.nombreConSubsistema)
        // Caché vieja (sin conjuntoIds): solo su conjunto de origen.
        assertTrue(motor1.estaEn(motores.id))
        assertFalse(motor1.estaEn(motorEM.id))

        viewModel.onConjuntoToggle(motorEM.id)
        viewModel.onEquipoToggle(motorEM.id, motor1Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 402L, motor1Compartido.id)
        assertEquals(listOf(ElementoMarcado(motorEM.id, 402L, null, motor1Compartido.id)), viewModel.uiState.value.elementosAEnviar)
        assertEquals("El horómetro del motor compartido se pide igual", listOf(motor1Compartido.id), viewModel.uiState.value.equiposConHoras.map { it.id })
    }

    @Test
    fun `las medidas se validan como el backend y no dejan seguir con un valor que no cuadra`() = runTest {
        conElectromecanico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenidoMecanico()
        viewModel.onConjuntoToggle(motorEM.id)
        viewModel.onEquipoToggle(motorEM.id, motor1Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 401L, motor1Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 403L, motor1Compartido.id)
        val alineacion = MarcaElemento(motorEM.id, 401L, motor1Compartido.id)
        val cordon = MarcaElemento(motorEM.id, 403L, motor1Compartido.id)
        assertEquals(listOf(medDesalineacion, medPataCoja, medResultado), viewModel.uiState.value.medidasDe(alineacion))
        assertTrue("Todas opcionales: sin medir se puede seguir", viewModel.esPasoValido(3))

        // Fuera de rango (¿lo escribió en cm?): avisa, pero deja seguir y se envía igual.
        viewModel.onMedidaChange(alineacion, medDesalineacion.id, "15")
        var s = viewModel.uiState.value
        val fuera = s.lecturaMedida(alineacion, medDesalineacion) as LecturaMedida.Valida
        assertEquals("15", fuera.valor)
        assertTrue(fuera.aviso!!.contains("-10 a 10 mm"))
        assertTrue(s.medidasConError.isEmpty())
        assertTrue(viewModel.esPasoValido(3))
        assertEquals(listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(medDesalineacion.id, "15")), s.medidasAEnviar(alineacion))
        // Con coma del teclado en español y negativo: vale.
        viewModel.onMedidaChange(alineacion, medDesalineacion.id, "-0,120")
        assertEquals(LecturaMedida.Valida("-0.12"), viewModel.uiState.value.lecturaMedida(alineacion, medDesalineacion))
        assertTrue(viewModel.esPasoValido(3))

        // Entero: con decimales no.
        viewModel.onMedidaChange(cordon, medAnillos.id, "2,5")
        assertFalse(viewModel.esPasoValido(3))
        viewModel.onMedidaChange(cordon, medAnillos.id, "")
        assertTrue("Borrarla también deja seguir", viewModel.esPasoValido(3))
        viewModel.onMedidaChange(cordon, medAnillos.id, "3 anillos")
        assertEquals("El campo numérico solo deja el número", "3", viewModel.uiState.value.medidasEscritas[cordon]?.get(medAnillos.id))

        // Sí / No y opciones: una; tocar la elegida la quita.
        viewModel.onMedidaOpcion(alineacion, medPataCoja.id, "SI")
        viewModel.onMedidaOpcion(alineacion, medResultado.id, "Fuera de tolerancia")
        viewModel.onMedidaOpcion(alineacion, medResultado.id, "Dentro de tolerancia")
        s = viewModel.uiState.value
        assertEquals(
            "Se envían normalizadas, en el orden de la medida",
            listOf(
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(41L, "-0.12"),
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(42L, "SI"),
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(43L, "Dentro de tolerancia")
            ),
            s.elementosAEnviar.single { it.elementoId == 401L }.medidas
        )
        assertEquals(listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(44L, "3")),
            s.elementosAEnviar.single { it.elementoId == 403L }.medidas)
        viewModel.onMedidaOpcion(alineacion, medPataCoja.id, "SI")
        assertEquals("Vacía no se manda", listOf(41L, 43L), viewModel.uiState.value.elementosAEnviar.single { it.elementoId == 401L }.medidas.map { it.medidaId })

        // Quitar la marca se lleva sus medidas; quitar el equipo, las de todos sus elementos.
        viewModel.onElementoToggle(motorEM.id, 401L, motor1Compartido.id)
        assertNull(viewModel.uiState.value.medidasEscritas[alineacion])
        viewModel.onEquipoToggle(motorEM.id, motor1Compartido.id)
        assertTrue(viewModel.uiState.value.medidasEscritas.isEmpty())
    }

    @Test
    fun `al guardar cada elemento lleva sus medidas y si es critico`() = runTest {
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        conElectromecanico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenidoMecanico()
        viewModel.onConjuntoToggle(motorEM.id)
        viewModel.onEquipoToggle(motorEM.id, motor3Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 401L, motor3Compartido.id)
        val alineacion = MarcaElemento(motorEM.id, 401L, motor3Compartido.id)
        viewModel.onMedidaChange(alineacion, medDesalineacion.id, "0,12")
        viewModel.onMedidaOpcion(alineacion, medPataCoja.id, "NO")
        viewModel.onSiguiente()
        assertEquals(PASO_REPUESTOS, viewModel.uiState.value.pasoActual)
        viewModel.onCambioRepuestos(false)
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Alineación dentro de tolerancia")
        viewModel.onComponenteCritico(true)
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()

        val e = guardada.captured
        assertEquals("ELECTROMECANICO", e.disciplina)
        assertEquals(
            listOf(ElementoMarcado(motorEM.id, 401L, null, motor3Compartido.id, critico = true, medidas = listOf(
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(41L, "0.12"),
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(42L, "NO")
            ))),
            e.elementosMarcados
        )
        // Y así viaja al backend.
        val dto = e.elementosMarcados.single().toDto()
        assertEquals(true, dto.critico)
        assertEquals(listOf("0.12", "NO"), dto.medidas?.map { it.valor })
    }

    @Test
    fun `la pregunta del componente critico no depende del resultado y con un solo elemento lo marca a el`() = runTest {
        conElectromecanico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenidoMecanico()
        viewModel.onConjuntoToggle(motorEM.id)
        viewModel.onEquipoToggle(motorEM.id, motor1Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 402L, motor1Compartido.id)
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Sin novedad")
        var s = viewModel.uiState.value
        assertTrue(s.conCriticos)
        assertFalse("Viene en No", s.componenteCritico)
        assertTrue(s.elementosAEnviar.none { it.critico })

        viewModel.onComponenteCritico(true)
        s = viewModel.uiState.value
        assertEquals("En Conforme también, y con uno solo es ese", listOf(true), s.elementosAEnviar.map { it.critico })
        assertFalse(s.faltaCritico)
        assertTrue(viewModel.esPasoValido(pasoResultado))
        assertTrue("Crítico no es hallazgo", s.elementosAEnviar.none { it.conHallazgo })
    }

    @Test
    fun `con varios elementos y Si hay que marcar cual es critico`() = runTest {
        conElectromecanico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenidoMecanico()
        viewModel.onConjuntoToggle(motorEM.id)
        viewModel.onEquipoToggle(motorEM.id, motor1Compartido.id)
        viewModel.onEquipoToggle(motorEM.id, motor3Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 402L, motor1Compartido.id)
        viewModel.onElementoToggle(motorEM.id, 402L, motor3Compartido.id)
        val rodamientos3 = MarcaElemento(motorEM.id, 402L, motor3Compartido.id)
        viewModel.onResultadoChange("CON_HALLAZGOS")
        viewModel.onObservacionesChange("Rodamiento con ruido")
        viewModel.onProblemaToggle(rodamientos3)
        viewModel.onProblemaDetalle(rodamientos3, "Ruido en el rodamiento")
        viewModel.onComponenteCritico(true)
        assertTrue(viewModel.uiState.value.faltaCritico)
        assertFalse(viewModel.esPasoValido(pasoResultado))

        viewModel.onCriticoToggle(rodamientos3)
        var s = viewModel.uiState.value
        assertTrue(viewModel.esPasoValido(pasoResultado))
        assertEquals("El mismo elemento puede ser crítico y tener el problema", listOf(false to false, true to true),
            s.elementosAEnviar.map { it.critico to it.conHallazgo })
        assertEquals(listOf(false, true), resumenPorEquipo(s).flatMap { r -> r.lineas.map { it.critico } })

        // Con No se quitan, aunque las casillas sigan marcadas.
        viewModel.onComponenteCritico(false)
        s = viewModel.uiState.value
        assertTrue(s.elementosAEnviar.none { it.critico })
        assertFalse(s.faltaCritico)
        // Quitar la marca se lleva el crítico.
        viewModel.onComponenteCritico(true)
        viewModel.onElementoToggle(motorEM.id, 402L, motor3Compartido.id)
        assertFalse(rodamientos3 in viewModel.uiState.value.criticos)
    }

    @Test
    fun `en una disciplina sin criticos no se pregunta ni se manda`() = runTest {
        conElectromecanico()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoToggle(transformador.id, 301L)
        viewModel.onComponenteCritico(true)
        val s = viewModel.uiState.value
        assertEquals("ELECTRICO", s.disciplinaSeleccionada)
        assertFalse(s.conCriticos)
        assertFalse(s.faltaCritico)
        assertTrue(s.criticosEfectivos.isEmpty())
        assertTrue(s.elementosAEnviar.none { it.critico })
    }

    @Test
    fun `el borrador guarda las medidas escritas y los criticos y los recupera`() {
        val alineacion = MarcaElemento(motorEM.id, 401L, motor1Compartido.id)
        val rodamientos = MarcaElemento(motorEM.id, 402L, motor3Compartido.id)
        val estado = CapturaUiState(
            disciplinaSeleccionada = "ELECTROMECANICO",
            elementosMarcados = setOf(alineacion, rodamientos),
            // Lo escrito tal cual, aunque todavía no cuadre: al volver se corrige.
            medidasEscritas = mapOf(alineacion to mapOf(41L to "15", 42L to "SI")),
            componenteCritico = true,
            criticos = setOf(rodamientos)
        )
        val recuperado = BorradorCaptura.desdeJson(BorradorCaptura.de(estado).aJson())!!.aplicarA(CapturaUiState())
        assertEquals(estado.medidasEscritas, recuperado.medidasEscritas)
        assertTrue(recuperado.componenteCritico)
        assertEquals(setOf(rodamientos), recuperado.criticos)

        // Un borrador de la versión anterior (sin medidas ni críticos) se abre igual.
        val viejo = """{"currentStep":3,"fecha":"2026-12-01","estacionNombre":"Duitama","mesEjecucion":12,"semanaEjecucion":1,""" +
            """"periodoAjustadoManualmente":false,"tipoActividad":"INSPECCION","tipoMantenimiento":"PREVENTIVO","modoLibre":false,""" +
            """"descripcionLibre":"","resultado":"","observaciones":"","fotos":[],"disciplina":"ELECTRICO",""" +
            """"marcas":[{"conjuntoId":103,"elementoId":311,"equipoId":33}]}"""
        val deViejo = BorradorCaptura.desdeJson(viejo)!!.aplicarA(CapturaUiState())
        assertEquals(setOf(MarcaElemento(103L, 311L, 33L)), deViejo.elementosMarcados)
        assertTrue(deViejo.medidasEscritas.isEmpty())
        assertFalse(deViejo.componenteCritico)
        assertTrue(deViejo.criticos.isEmpty())
    }

    @Test
    fun `editar carga las medidas y los criticos del servidor y los manda de vuelta`() = runTest {
        conElectromecanico()
        coEvery { obtenerDetalleEjecucionUseCase(57L) } returns Result.success(
            detalleFixture().copy(
                id = 57L, disciplina = "ELECTROMECANICO", estacionId = estacion.id, actividadId = actividadMecanica.id,
                actividadNombre = actividadMecanica.nombre,
                conjuntos = listOf(ItemRef(motorEM.id, motorEM.nombre)),
                elementos = listOf(
                    ItemRef(401L, "Alineación láser", conjuntoId = motorEM.id, equipoId = motor1Compartido.id, equipoNombre = motor1Compartido.nombre,
                        critico = true, medidas = listOf(
                            com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaDetalle(41L, "Desalineación horizontal inicial", "mm", "0.12"),
                            com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaDetalle(42L, "Pata coja", null, "SI")
                        )),
                    ItemRef(402L, "Rodamientos", conjuntoId = motorEM.id, equipoId = motor1Compartido.id, equipoNombre = motor1Compartido.nombre)
                )
            )
        )
        var enviada: EjecucionEdicion? = null
        coEvery { editarEjecucionUseCase(57L, any()) } answers { enviada = secondArg(); Result.success(detalleFixture()) }
        createViewModel()
        advanceUntilIdle()
        viewModel.cargarParaEditar(57L)
        advanceUntilIdle()

        val alineacion = MarcaElemento(motorEM.id, 401L, motor1Compartido.id)
        var s = viewModel.uiState.value
        assertTrue(s.componenteCritico)
        assertEquals(setOf(alineacion), s.criticos)
        assertEquals(mapOf(alineacion to mapOf(41L to "0.12", 42L to "SI")), s.medidasEscritas)
        assertEquals(
            ResumenLinea("Alineación láser", medidas = "Desalineación horizontal inicial 0.12 mm · Pata coja Sí", critico = true),
            resumenPorEquipo(s).single().lineas.first()
        )

        viewModel.onMedidaChange(alineacion, medDesalineacion.id, "0,2")
        viewModel.onMotivoEdicionChange("Se corrige la desalineación medida")
        s = viewModel.uiState.value
        repeat(s.nSteps) { viewModel.onSiguiente() }
        advanceUntilIdle()

        val e = enviada!!.elementosMarcados!!
        assertEquals(listOf(true, false), e.map { it.critico })
        assertEquals(listOf("0.2", "SI"), e.first().medidas.map { it.valor })
        assertTrue(e.last().medidas.isEmpty())
    }

    // ---- Edición de una visita por par (backend V61) ----

    private val parEM = ItemIntervenido(
        id = 510L, nombre = "Motor-bomba", disciplina = "ELECTROMECANICO", tipo = ItemIntervenido.CONJUNTO,
        elementos = listOf(ElementoDeConjunto(603L, "Acople")), variosEquipos = true, esPar = true
    )
    private val motorL1 = EquipoCatalogo(
        id = 61L, estacionId = estacion.id, conjuntoId = parEM.id, nombre = "Motor 1", conjuntoIds = listOf(parEM.id),
        subsistemaId = 11L, subsistemaNombre = "Línea 1", rolPar = EquipoCatalogo.ROL_MOTOR
    )
    private val bombaL1 = motorL1.copy(id = 62L, nombre = "Bomba 1", rolPar = EquipoCatalogo.ROL_BOMBA)

    @Test
    fun `editar una visita por par vuelve lo marcado a su linea y manda estado y critico escrito`() = runTest {
        DisciplinasVigentes.actualizar(
            listOf(
                Disciplina("ELECTROMECANICO", "Electromecánico", "M", 3, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false,
                    usaRepuestos = false, usaCriticos = true, usaEstado = true)
            )
        )
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividadMecanica))
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(parEM))
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motorL1, bombaL1))
        // El servidor guardó el acople repartido: una fila en el motor y otra en la bomba.
        coEvery { obtenerDetalleEjecucionUseCase(58L) } returns Result.success(
            detalleFixture().copy(
                id = 58L, disciplina = "ELECTROMECANICO", estacionId = estacion.id, actividadId = actividadMecanica.id,
                actividadNombre = actividadMecanica.nombre, conjuntos = listOf(ItemRef(parEM.id, parEM.nombre)),
                elementos = listOf(
                    ItemRef(603L, "Acople", conjuntoId = parEM.id, equipoId = motorL1.id, estado = "REGULAR"),
                    ItemRef(603L, "Acople", conjuntoId = parEM.id, equipoId = bombaL1.id, estado = "REGULAR")
                ),
                criticoOtro = "Válvula de pie"
            )
        )
        var enviada: EjecucionEdicion? = null
        coEvery { editarEjecucionUseCase(58L, any()) } answers { enviada = secondArg(); Result.success(detalleFixture()) }
        createViewModel()
        advanceUntilIdle()
        viewModel.cargarParaEditar(58L)
        advanceUntilIdle()

        val marca = MarcaElemento(parEM.id, 603L, subsistemaId = 11L)
        val s = viewModel.uiState.value
        assertEquals(setOf(marca), s.elementosMarcados)
        assertEquals(mapOf(marca to "REGULAR"), s.estados)
        assertTrue(s.componenteCritico)
        assertEquals("Válvula de pie", s.criticoOtro)

        viewModel.onMotivoEdicionChange("Se corrige el estado del acople")
        repeat(viewModel.uiState.value.nSteps) { viewModel.onSiguiente() }
        advanceUntilIdle()

        val e = enviada!!
        assertEquals(listOf(11L), e.elementosMarcados!!.map { it.subsistemaId })
        assertEquals(listOf<Long?>(null), e.elementosMarcados!!.map { it.equipoId })
        assertEquals(listOf("REGULAR"), e.elementosMarcados!!.map { it.estado })
        assertEquals("Válvula de pie", e.criticoOtro)
    }

    @Test
    fun `editar una visita con lo calificado carga su estado sin marcarlo y lo vuelve a mandar`() = runTest {
        DisciplinasVigentes.actualizar(
            listOf(
                Disciplina("ELECTROMECANICO", "Electromecánico", "M", 3, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false,
                    usaRepuestos = false, usaCriticos = false, usaEstado = true)
            )
        )
        val parCompleto = parEM.copy(elementos = parEM.elementos + ElementoDeConjunto(605L, "Ejes") + ElementoDeConjunto(606L, "Base"))
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividadMecanica))
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(parCompleto))
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motorL1, bombaL1))
        coEvery { obtenerDetalleEjecucionUseCase(59L) } returns Result.success(
            detalleFixture().copy(
                id = 59L, disciplina = "ELECTROMECANICO", estacionId = estacion.id, actividadId = actividadMecanica.id,
                actividadNombre = actividadMecanica.nombre, resultado = "CONFORME", conjuntos = listOf(ItemRef(parEM.id, parEM.nombre)),
                elementos = listOf(
                    ItemRef(603L, "Acople", conjuntoId = parEM.id, equipoId = motorL1.id, estado = "BUENO"),
                    ItemRef(605L, "Ejes", conjuntoId = parEM.id, equipoId = motorL1.id, estado = "REGULAR", intervenido = false),
                    ItemRef(605L, "Ejes", conjuntoId = parEM.id, equipoId = bombaL1.id, estado = "REGULAR", intervenido = false)
                )
            )
        )
        var enviada: EjecucionEdicion? = null
        coEvery { editarEjecucionUseCase(59L, any()) } answers { enviada = secondArg(); Result.success(detalleFixture()) }
        createViewModel()
        advanceUntilIdle()
        viewModel.cargarParaEditar(59L)
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertEquals(setOf(MarcaElemento(parEM.id, 603L, subsistemaId = 11L)), s.elementosMarcados)
        assertEquals("REGULAR", s.estados[MarcaElemento(parEM.id, 605L, subsistemaId = 11L)])
        // «Base» no venía calificada en un grupo que ya estaba: no se exige.
        assertFalse(s.faltaEstado)

        viewModel.onMotivoEdicionChange("Se corrige el estado del acople")
        repeat(viewModel.uiState.value.nSteps) { viewModel.onSiguiente() }
        advanceUntilIdle()
        assertEquals(listOf(603L to true, 605L to false), enviada!!.elementosMarcados!!.map { it.elementoId to it.intervenido })

        // Quitar el conjunto se lleva también lo calificado.
        viewModel.onConjuntoToggle(parEM.id)
        assertTrue(viewModel.uiState.value.estados.isEmpty())
    }

    @Test
    fun `normalizacion de medidas y textos del resumen`() {
        assertEquals(LecturaMedida.Vacia, leerMedida(medDesalineacion, "  "))
        assertEquals(LecturaMedida.Valida("0.12"), leerMedida(medDesalineacion, "0,120"))
        assertEquals(LecturaMedida.Valida("10"), leerMedida(medDesalineacion, "10.0"))
        assertEquals("-10.01", (leerMedida(medDesalineacion, "-10.01") as LecturaMedida.Valida).valor)
        assertTrue((leerMedida(medDesalineacion, "-10.01") as LecturaMedida.Valida).aviso != null)
        assertTrue(leerMedida(medDesalineacion, "1,2,3") is LecturaMedida.Invalida)
        assertEquals(LecturaMedida.Valida("SI"), leerMedida(medPataCoja, "Sí"))
        assertEquals(LecturaMedida.Valida("Aceptable con observación"), leerMedida(medResultado, "aceptable con OBSERVACION"))
        assertTrue(leerMedida(medResultado, "Regular") is LecturaMedida.Invalida)
        assertEquals("Un segundo separador se ignora", "-0,57", limpiarNumeroMedida("-0,5,7 mm"))
        assertEquals("12", limpiarNumeroMedida("1-2"))
        assertEquals("-10 a 10 mm", textoRango(medDesalineacion))
        assertEquals("Pata coja No", textoMedida("Pata coja", null, "NO"))
        assertEquals("Longitud 120 cm", textoMedida("Longitud", "cm", "120"))
        assertEquals("Resultado Fuera de tolerancia", textoMedida("Resultado", "mm", "Fuera de tolerancia"))
    }

    // ---- Doble toque en Guardar y borrador en disco ----

    /** Lleva una cita (3 pasos) hasta el último paso listo para guardar. */
    private fun kotlinx.coroutines.test.TestScope.citaListaParaGuardar() {
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        advanceUntilIdle()
        viewModel.onTipoActividadChange("INSPECCION")
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Todo en orden")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
    }

    @Test
    fun `dos toques seguidos en Guardar guardan un solo registro`() = runTest {
        var guardados = 0
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } answers { guardados++; Unit }
        createViewModel()
        citaListaParaGuardar()

        // Mismo frame: el segundo toque llega antes de que corra el guardado del primero.
        viewModel.onSiguiente()
        viewModel.onSiguiente()
        advanceUntilIdle()

        assertEquals(1, guardados)
        assertTrue(viewModel.uiState.value.saveCompleted)
        // Ya guardado: otro toque tampoco guarda.
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertEquals(1, guardados)
    }

    @Test
    fun `el uuidCliente es uno por captura y se borra el borrador del disco al guardar`() = runTest {
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        createViewModel()
        val uuidDeLaCaptura = viewModel.uiState.value.uuidCliente
        citaListaParaGuardar()

        viewModel.onSiguiente()
        advanceUntilIdle()

        assertEquals(uuidDeLaCaptura, guardada.captured.uuidCliente)
        io.mockk.coVerify { borradoresCaptura.borrar("cita_100") }
    }

    @Test
    fun `volver desde la Cola a un registro ya guardado no deja otra vez su borrador`() = runTest {
        coEvery { guardarEjecucionLocalUseCase(any(), any()) } just Runs
        createViewModel()
        citaListaParaGuardar()
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.saveCompleted)
        io.mockk.clearMocks(borradoresCaptura, answers = false)

        // Cola → Atrás: la pantalla vuelve a pedir la cita; luego sale y el ciclo de vida manda guardar lo que lleva.
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        advanceUntilIdle()
        viewModel.onConfirmacionMostrada()
        viewModel.persistirBorrador()
        advanceUntilIdle()

        io.mockk.coVerify(exactly = 0) { borradoresCaptura.guardar(any(), any()) }
    }

    private fun borradorDeCita(uuid: String = "uuid-del-borrador") = BorradorCaptura.de(
        CapturaUiState(
            currentStep = 2, programacionId = 100L, estacionId = estacion.id, estacionNombre = "Duitama",
            actividadId = actividad.id, actividadNombre = actividad.nombre, tipoActividad = "INSPECCION",
            tipoMantenimiento = "PREVENTIVO", resultado = "CON_HALLAZGOS", observaciones = "Fisura en el muro",
            uuidCliente = uuid
        )
    ).aJson()

    @Test
    fun `con un borrador en disco de la misma cita pregunta y Continuar lo retoma con su uuidCliente`() = runTest {
        coEvery { borradoresCaptura.leer("cita_100") } returns borradorDeCita()
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.ofrecerBorrador)
        // Mientras decide no se pisa el borrador guardado.
        io.mockk.coVerify(exactly = 0) { borradoresCaptura.guardar(any(), any()) }

        viewModel.continuarBorrador()

        val s = viewModel.uiState.value
        assertFalse(s.ofrecerBorrador)
        assertEquals(2, s.currentStep)
        assertEquals("CON_HALLAZGOS", s.resultado)
        assertEquals("Fisura en el muro", s.observaciones)
        assertEquals("uuid-del-borrador", s.uuidCliente)

        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertEquals("uuid-del-borrador", guardada.captured.uuidCliente)
    }

    @Test
    fun `Empezar de nuevo borra el borrador y deja el formulario vacio`() = runTest {
        coEvery { borradoresCaptura.leer("cita_100") } returns borradorDeCita()
        createViewModel()
        viewModel.cargarDesdeCita(
            programacionId = 100L, estacionId = estacion.id, actividadId = actividad.id,
            esInspeccion = true, vencida = false
        )
        advanceUntilIdle()

        viewModel.empezarDeNuevo()
        advanceUntilIdle()

        val s = viewModel.uiState.value
        assertFalse(s.ofrecerBorrador)
        assertEquals(1, s.currentStep)
        assertEquals("", s.resultado)
        assertTrue(s.uuidCliente != "uuid-del-borrador")
        io.mockk.coVerify { borradoresCaptura.borrar("cita_100") }
    }

    @Test
    fun `sin borrador no pregunta y lo capturado se guarda en disco al cambiar de paso y al salir de la app`() = runTest {
        conDisciplinasDelBackend()
        createViewModel()
        viewModel.iniciarLibre()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.ofrecerBorrador)

        viewModel.onEstacionSeleccionada(estacion)
        viewModel.onDisciplinaSeleccionada("CIVIL")
        viewModel.onSiguiente()
        advanceUntilIdle()
        io.mockk.coVerify { borradoresCaptura.guardar("libre", match { it.contains("\"currentStep\":2") }) }

        viewModel.onObservacionesChange("Se cambió la chapa")
        viewModel.persistirBorrador() // ON_STOP
        advanceUntilIdle()
        io.mockk.coVerify { borradoresCaptura.guardar("libre", match { it.contains("Se cambió la chapa") }) }
    }

    @Test
    fun `salir sin guardar borra el borrador del disco`() = runTest {
        createViewModel()
        viewModel.cargarDesdeOrden(7L)
        advanceUntilIdle()

        viewModel.descartarBorrador()
        advanceUntilIdle()

        io.mockk.coVerify { borradoresCaptura.borrar("orden_7") }
    }

    // ---- Sugerencias por disciplina (solo del servidor) ----

    @Test
    fun `sugerencias - ninguna disciplina tiene frases fijas, todas salen del servidor`() {
        for (d in listOf("CIVIL", "ELECTRICO", "ELECTROMECANICO")) {
            assertEquals(emptyList<String>(), CapturaUiState(disciplinaSeleccionada = d, tipoActividad = "INSPECCION").observacionesRapidas)
        }
        val conHistorial = CapturaUiState(
            disciplinaSeleccionada = "ELECTROMECANICO", tipoActividad = "INSPECCION",
            obsFrecuentes = mapOf(claveObsFrecuentes("ELECTROMECANICO", "INSPECCION") to listOf("Motor sin vibración"))
        )
        assertEquals(listOf("Motor sin vibración"), conHistorial.observacionesRapidas)
    }

    // ---- QA usuario nuevo 2026-12-21 ----

    /** Ayalas: «Motores» de Eléctrico es de uno por estación y no tiene equipos; el Motor A1 solo está en Electromecánico. */
    private val motoresUnico = motores.copy(variosEquipos = false)
    private val parAyalas = ItemIntervenido(
        id = 500L, nombre = "Motor y bomba", disciplina = "ELECTROMECANICO", tipo = ItemIntervenido.CONJUNTO,
        variosEquipos = true, llevaHoras = true, esPar = true, elementos = listOf(ElementoDeConjunto(601L, "Acople"))
    )
    private val motorA1 = com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo(
        id = 41L, estacionId = estacion.id, conjuntoId = parAyalas.id, nombre = "Motor A1", llevaHoras = true, orden = 1,
        conjuntoIds = listOf(parAyalas.id), subsistemaId = 7L, subsistemaNombre = "Línea 1",
        rolPar = com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo.ROL_MOTOR
    )

    private fun enAyalas() {
        conElectromecanico()
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(transformador, motoresUnico, parAyalas))
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motorA1, motorOtraEstacion))
    }

    @Test
    fun `Ayalas - al marcar Motores de Electrico ofrece el Motor A1 de Electromecanico`() = runTest {
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        enAyalas()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motoresUnico.id)
        var s = viewModel.uiState.value
        assertTrue(s.preguntaCual(motoresUnico))
        val pregunta = s.preguntaEquipoDe(motoresUnico)!!
        assertEquals(listOf(motorA1), pregunta.opciones)
        assertTrue(pregunta.conOtro)
        assertFalse(pregunta.varios)
        assertEquals("¿Cuál Motores?", tituloCual(motoresUnico, pregunta))
        assertEquals("ya está en Electromecánico", s.pistaDe(motorA1))
        assertEquals(listOf(motoresUnico), s.conjuntosSinElegir)
        assertEquals("Elige cuál Motores", faltaCual(motoresUnico, pregunta))

        viewModel.onEquipoToggle(motoresUnico.id, motorA1.id)
        viewModel.onElementoToggle(motoresUnico.id, 311L, motorA1.id)
        s = viewModel.uiState.value
        assertTrue(s.conjuntosSinElegir.isEmpty())
        assertEquals(listOf(ElementoMarcado(motoresUnico.id, 311L, null, motorA1.id)), s.elementosAEnviar)
        assertEquals("Pide las horas del motor elegido (Motores lleva horas)", listOf(motorA1.id), s.equiposConHoras.map { it.id })

        // «Otro: no está en la lista» reemplaza al Motor A1 (se elige uno) y se lleva lo marcado en él.
        viewModel.onEquipoToggle(motoresUnico.id, EQUIPO_OTRO)
        s = viewModel.uiState.value
        assertEquals(mapOf(motoresUnico.id to setOf(EQUIPO_OTRO)), s.equiposElegidos)
        assertTrue(s.elementosMarcados.isEmpty())
        assertEquals(listOf(null), s.gruposElementos.map { it.equipoId })
        viewModel.onElementoToggle(motoresUnico.id, 311L, null)
        assertEquals(listOf(ElementoMarcado(motoresUnico.id, 311L, null, null)), viewModel.uiState.value.elementosAEnviar)

        // Y de vuelta al Motor A1, que es lo que se guarda.
        viewModel.onEquipoToggle(motoresUnico.id, motorA1.id)
        viewModel.onElementoToggle(motoresUnico.id, 311L, motorA1.id)
        assertEquals(mapOf(motoresUnico.id to setOf(motorA1.id)), viewModel.uiState.value.equiposElegidos)
        viewModel.onSiguiente()
        viewModel.onCambioRepuestos(false)
        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Sin novedad")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertEquals(listOf(ElementoMarcado(motoresUnico.id, 311L, null, motorA1.id)), guardada.captured.elementosMarcados)
    }

    @Test
    fun `una estacion sin equipos de otra especialidad no pregunta cual, como antes`() = runTest {
        enAyalas()
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motorOtraEstacion))
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motoresUnico.id)
        val s = viewModel.uiState.value
        assertFalse(s.preguntaCual(motoresUnico))
        assertTrue(s.conjuntosSinElegir.isEmpty())
        assertEquals(listOf(GrupoElementos(motoresUnico, null, "Motores")), s.gruposElementos)
    }

    @Test
    fun `con varios por estacion ofrece los del conjunto mas los de otra especialidad y Otro`() = runTest {
        enAyalas()
        every { obtenerItemsIntervenidosUseCase() } returns flowOf(listOf(transformador, motores, parAyalas))
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motor1, motorA1))
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(motores.id)
        val pregunta = viewModel.uiState.value.preguntaEquipoDe(motores)!!
        assertEquals(listOf(motor1, motorA1), pregunta.opciones)
        assertEquals(setOf(motorA1.id), pregunta.candidatos)
        assertTrue(pregunta.conOtro && pregunta.varios)

        viewModel.onEquipoToggle(motores.id, motor1.id)
        viewModel.onEquipoToggle(motores.id, EQUIPO_OTRO)
        assertEquals("Varios: se suman", listOf(motor1.id, null), viewModel.uiState.value.gruposElementos.map { it.equipoId })
    }

    @Test
    fun `en Electromecanico el par no cambia aunque la estacion tenga equipos de Electrico`() = runTest {
        enAyalas()
        every { obtenerEquiposUseCase() } returns flowOf(listOf(motorA1, motor1))
        createViewModel()
        advanceUntilIdle()
        hastaIntervenidoMecanico()
        viewModel.onConjuntoToggle(parAyalas.id)
        val s = viewModel.uiState.value
        assertTrue(s.candidatosDe(parAyalas).isEmpty())
        assertFalse(s.preguntaCual(parAyalas))
        assertTrue(s.esParConLineas(parAyalas))
    }

    @Test
    fun `un Otro elemento escrito se puede elegir en Repuestos con Cambio total u Otro`() = runTest {
        val guardada = io.mockk.slot<Ejecucion>()
        coEvery { guardarEjecucionLocalUseCase(capture(guardada), any()) } just Runs
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoOtroToggle(transformador.id)
        viewModel.onElementoOtroChange(transformador.id, "Contactor principal")
        viewModel.onSiguiente()
        assertEquals(PASO_REPUESTOS, viewModel.uiState.value.pasoActual)

        viewModel.onCambioRepuestos(true)
        val parte = MarcaElemento(transformador.id, ELEMENTO_OTRO)
        val partes = viewModel.uiState.value.partesDeRepuestos
        assertEquals(listOf(parte), partes.map { it.marca })
        assertEquals("Contactor principal", partes.single().elementoNombre)
        assertTrue("Sin catálogo", partes.single().repuestos.isEmpty())
        assertEquals("Con Sí se abre esa parte", parte, viewModel.uiState.value.parteAbierta)

        viewModel.onElementoCompleto(parte)
        viewModel.onRepuestoOtro(parte)
        viewModel.onRepuestoOtroTexto(parte, "Bobina 220 V")
        assertTrue(viewModel.esPasoValido(4))
        val enviados = viewModel.uiState.value.repuestosAEnviar
        assertEquals(listOf(null, null), enviados.map { it.elementoId })
        assertEquals(listOf("Contactor principal", "Contactor principal"), enviados.map { it.elementoOtro })
        assertEquals(listOf(true, false), enviados.map { it.elementoCompleto })
        assertEquals(listOf(null, "Bobina 220 V"), enviados.map { it.repuestoOtro })
        assertEquals(
            listOf(ResumenEquipo("Transformador", lineas = listOf(ResumenLinea("Contactor principal",
                repuestos = listOf("Cambio total · 1 unidad", "Bobina 220 V · 1 unidad · por revisar"))))),
            resumenPorEquipo(viewModel.uiState.value)
        )
        val dto = enviados.first().toDto()
        assertEquals(null, dto.elementoId)
        assertEquals("Contactor principal", dto.elementoOtro)
        assertEquals(transformador.id, dto.conjuntoId)

        viewModel.onSiguiente()
        viewModel.onResultadoChange("CONFORME")
        viewModel.onObservacionesChange("Sin novedad")
        viewModel.onSiguiente()
        viewModel.onFotoSeleccionada(fotoComprimida())
        advanceUntilIdle()
        viewModel.onSiguiente()
        advanceUntilIdle()
        assertEquals(enviados, guardada.captured.repuestos)
        // La cola los guarda como JSON: el campo nuevo sobrevive la vuelta.
        val json = com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosAJson(guardada.captured.repuestos)
        assertEquals(enviados, com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosDeJson(json))
    }

    @Test
    fun `apagar el Otro elemento se lleva su repuesto`() = runTest {
        conHojaDeVida()
        createViewModel()
        advanceUntilIdle()
        hastaIntervenido()
        viewModel.onConjuntoToggle(transformador.id)
        viewModel.onElementoOtroToggle(transformador.id)
        viewModel.onElementoOtroChange(transformador.id, "Contactor principal")
        viewModel.onSiguiente()
        viewModel.onCambioRepuestos(true)
        viewModel.onElementoCompleto(MarcaElemento(transformador.id, ELEMENTO_OTRO))
        viewModel.onElementoOtroToggle(transformador.id)
        assertTrue(viewModel.uiState.value.repuestosElegidos.isEmpty())
        assertTrue(viewModel.uiState.value.repuestosAEnviar.isEmpty())
    }

    @Test
    fun `sin actividades de la disciplina dice si falta sincronizar o si no las han creado`() {
        assertEquals("El catálogo de actividades aún no se ha sincronizado.", avisoSinActividades(emptyList()))
        assertEquals(
            "Esta disciplina todavía no tiene actividades. Pídele al administrador que las cree en Configuración.",
            CapturaUiState(disciplinaSeleccionada = "ELECTROMECANICO", actividades = listOf(actividad)).avisoSinActividades
        )
    }

    // ---- «Actividad no programada»: arranca con la disciplina de la última (QA 2026-12-21, 4.ª ronda) ----

    @Test
    fun `una no programada arranca sin disciplina y no deja seguir hasta elegirla`() = runTest {
        conDisciplinasDelBackend()
        createViewModel()
        viewModel.iniciarLibre()
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.disciplinaSeleccionada)
        viewModel.onEstacionSeleccionada(estacion)
        assertFalse(viewModel.esPasoValido(1))
        viewModel.onDisciplinaSeleccionada("CIVIL")
        assertTrue(viewModel.esPasoValido(1))
    }

    @Test
    fun `una no programada arranca con la disciplina de la ultima si todavia tiene actividades`() = runTest {
        conDisciplinasDelBackend()
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividad, actividadElectrica))
        every { tokenManager.getUltimaDisciplinaNoProgramada() } returns flowOf("ELECTRICO")
        createViewModel()
        viewModel.iniciarLibre()
        advanceUntilIdle()
        assertEquals("ELECTRICO", viewModel.uiState.value.disciplinaSeleccionada)
    }

    @Test
    fun `una no programada no arranca con una disciplina que ya no tiene actividades`() = runTest {
        conDisciplinasDelBackend()
        every { obtenerActividadesCacheUseCase() } returns flowOf(listOf(actividadElectrica))
        every { tokenManager.getUltimaDisciplinaNoProgramada() } returns flowOf("CIVIL")
        createViewModel()
        viewModel.iniciarLibre()
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.disciplinaSeleccionada)
    }
}
