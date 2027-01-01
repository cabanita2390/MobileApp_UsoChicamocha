package com.example.testusoandroidstudio_1_usochicamocha.domain.repository

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ActividadCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionEdicion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EstacionCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProgramacionCita
import kotlinx.coroutines.flow.Flow

/**
 * Contrato del módulo Subestaciones (mantenimiento civil). Análogo a FormRepository
 * para la parte de captura offline (Room + cola de sync). Cronograma/Pendientes/
 * indicadores/Detalle también son offline-first desde esta sesión (antes eran
 * online-first puro y dejaban esas 4 pantallas vacías/rotas en modo avión): la UI lee
 * de Room (`getCumplimientoLocal*Flow`, `getDetalleLocalFlow`) y la red solo alimenta
 * ese caché en segundo plano (`sincronizarCumplimiento*`, `sincronizarDetalle`) — ver
 * CumplimientoCacheEntity/EjecucionDetalleCacheEntity.
 */
interface SubestacionRepository {

    // --- Captura offline (ejecuciones pendientes) ---
    fun getPendingEjecuciones(): Flow<List<Ejecucion>>

    /** Para la pantalla Cola — a diferencia de [getPendingEjecuciones], incluye los que están `isSyncing=true`. */
    fun getEjecucionesCola(): Flow<List<Ejecucion>>

    suspend fun saveEjecucionLocally(ejecucion: Ejecucion, imageUris: List<String>)

    /** Reemplaza la primera foto perdida del registro por una nueva; false si no tenía. */
    suspend fun reemplazarFotoPerdida(ejecucionUuid: String, nuevaUri: String): Boolean

    /** El técnico decide no reponer las fotos perdidas: salen de la cola. */
    suspend fun descartarFotosPerdidas(ejecucionUuid: String)

    /** Cuántos registros rechazados esperan al técnico en la Cola. */
    fun contarRechazados(): Flow<Int>

    /** «Reintentar» un registro que el servidor rechazó: vuelve a la cola normal. */
    suspend fun reintentarRechazado(ejecucionUuid: String)

    /** «Descartar» un registro que no se envió: borrado lógico, ya no se envía ni se muestra. */
    suspend fun descartarEjecucion(ejecucionUuid: String)

    /** Quita el aviso «se guardó sin la cita» de una visita ya enviada. */
    suspend fun quitarAvisoCita(ejecucionUuid: String)

    /** Estado de envío del registro local (null si no existe): alimenta la confirmación de captura. */
    fun observarEjecucionLocal(uuidCliente: String): Flow<Ejecucion?>
    suspend fun syncEjecucion(ejecucion: Ejecucion): Result<Unit>

    // --- Evidencia (comparte ImageDao/ImageEntity con Form/Vehículo) ---
    suspend fun syncEvidencia(ejecucionServerId: Long, imageUri: String): Result<Unit>

    // --- Catálogos cacheados (para que el wizard funcione sin señal) ---
    fun getEstacionesCache(): Flow<List<EstacionCatalogo>>
    fun getActividadesCache(): Flow<List<ActividadCatalogo>>
    /** Conjuntos y elementos de «¿Qué se intervino?» (Eléctrico), de todas las disciplinas. */
    fun getItemsIntervenidosCache(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>>

    /** Equipos de cada estación guardados en el teléfono (Motor 3…), con su última lectura de horas. */
    fun getEquiposCache(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo>>
    /** Motivos de retraso de una cita vencida guardados en el teléfono (solo activos, por orden). */
    fun getMotivosRetrasoCache(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso>>
    suspend fun sincronizarCatalogos(): Result<Unit>
    /** Top de observaciones por disciplina y tipo de actividad (clave: "ELECTRICO:INSPECCION", ver [claveObsFrecuentes]), del último sync. */
    fun getObservacionesFrecuentes(): Flow<Map<String, List<String>>>
    /** Componentes críticos escritos más usados, por código de disciplina, del último sync. */
    fun getCriticosFrecuentes(): Flow<Map<String, List<String>>>
    /** Repuestos escritos con «Otro» en las visitas que siguen en cola, por parte («conjuntoId:elementoId»). */
    fun getRepuestosOtroEnCola(): Flow<Map<String, List<String>>>

    // --- Consultas online (usadas hoy solo por el wizard de captura — CapturaViewModel;
    //     necesitan estar "al día" al momento de capturar, así que se dejan online-first) ---
    suspend fun getProgramacion(estacionId: Long, anio: Int, mes: Int): Result<List<ProgramacionCita>>
    suspend fun getCumplimientoPorMes(anio: Int, mes: Int): Result<List<CitaProgramada>>
    suspend fun getCumplimientoPorEstacion(estacionId: Long, anio: Int): Result<List<CitaProgramada>>
    suspend fun getPendientesDelAnio(anio: Int, mesActual: Int): Result<List<CitaProgramada>>
    suspend fun getDetalleEjecucion(id: Long): Result<EjecucionDetalle>

    /** null en el Result exitoso = todavía no hay ejecución para esa cita (404 esperado, no un error). */
    suspend fun getEjecucionPorProgramacion(programacionId: Long): Result<EjecucionDetalle?>

    suspend fun editarEjecucion(id: Long, edicion: EjecucionEdicion): Result<EjecucionDetalle>

    // --- Cumplimiento cacheado (offline-first: Cronograma/Pendientes/Home) ---

    /** Para Cronograma: un mes puntual, todas las estaciones, leído de Room. */
    fun getCumplimientoLocalPorMesFlow(anio: Int, mes: Int): Flow<List<CitaProgramada>>

    /** Una cita del caché, con los nombres que mandó el servidor (aunque la actividad ya no esté en el catálogo del móvil). */
    suspend fun getCitaLocal(programacionId: Long): CitaProgramada?

    /** Para Pendientes/Home: el año completo (incluye citas futuras ya ejecutadas), leído de Room. */
    fun getCumplimientoLocalDelAnioFlow(anio: Int): Flow<List<CitaProgramada>>

    /** Refresca el caché de un mes puntual desde el backend (best-effort, no bloquea la UI). */
    suspend fun sincronizarCumplimientoMes(anio: Int, mes: Int): Result<Unit>

    /** Citas sin mes de un año (backend V62), del caché: «cuando se pueda». */
    fun getCumplimientoSinMesFlow(anio: Int): Flow<List<CitaProgramada>>

    /** Baja las citas sin mes del año (backend V62) y reemplaza las del caché. */
    suspend fun sincronizarCumplimientoSinMes(anio: Int): Result<Unit>

    /** Refresca el caché de los 12 meses del año (usado por Pendientes/Home y el sync periódico). */
    suspend fun sincronizarCumplimientoDelAnio(anio: Int): Result<Unit>

    /** Cuándo terminó bien la última descarga de los 12 meses de [anio] (epoch ms); null = nunca. */
    suspend fun ultimaDescargaCumplimientoAnio(anio: Int): Long?

    // --- Ejecuciones NO programadas cacheadas (offline-first: pestaña "Realizadas" de Pendientes) ---

    /**
     * Para Pendientes: ejecuciones sin cita de cronograma (esProgramada=false) del año
     * completo, de todas las estaciones, leídas de Room. v_mant_cumplimiento nunca las
     * trae (arranca desde mant_programacion), así que necesitan esta fuente aparte.
     */
    fun getEjecucionesNoProgramadasLocalDelAnioFlow(anio: Int): Flow<List<CitaProgramada>>

    /** Refresca el caché de ejecuciones no programadas del año completo (best-effort, no bloquea la UI). */
    suspend fun sincronizarEjecucionesNoProgramadasDelAnio(anio: Int): Result<Unit>

    // --- Detalle de ejecución cacheado bajo demanda (offline-first: pantalla Detalle) ---

    /** null = todavía no se ha consultado (con éxito) esta ejecución desde este dispositivo. */
    fun getDetalleLocalFlow(id: Long): Flow<EjecucionDetalle?>

    /** Trae el detalle del backend y lo cachea en Room (best-effort, no bloquea la UI). */
    suspend fun sincronizarDetalle(id: Long): Result<Unit>

    // ---- Órdenes de trabajo (OT-EB) ----
    /** Las órdenes asignadas al usuario en sesión (caché offline), primero las de prioridad alta. */
    fun getOrdenesAsignadas(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada>>
    suspend fun getOrdenAsignada(id: Long): com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada?
    /** Ya se registró en el teléfono: sale de la lista sin esperar al servidor. */
    suspend fun quitarOrdenAsignada(id: Long)
    suspend fun sincronizarOrdenesAsignadas(): Result<Unit>
}

/** Clave del mapa de observaciones frecuentes: cada disciplina tiene las suyas. */
fun claveObsFrecuentes(disciplina: String, tipoActividad: String): String = "$disciplina:$tipoActividad"

/** Clave de una parte (conjunto y elemento) en los repuestos escritos con «Otro» que siguen en cola. */
fun claveParteRepuesto(conjuntoId: Long, elementoId: Long): String = "$conjuntoId:$elementoId"
