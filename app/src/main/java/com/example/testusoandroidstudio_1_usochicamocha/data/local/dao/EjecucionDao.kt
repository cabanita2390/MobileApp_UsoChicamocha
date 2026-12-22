package com.example.testusoandroidstudio_1_usochicamocha.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import kotlinx.coroutines.flow.Flow

/** Fila de `getColaFlow()` con el conteo de fotos ya resuelto por SQL (subquery a `pending_images`). */
data class EjecucionConFotos(
    @Embedded val entity: EjecucionEntity,
    val fotosCount: Int,
    val fotosSincronizadas: Int,
    val fotosPerdidas: Int = 0,
    val deOtroUsuario: Boolean = false
)

@Dao
interface EjecucionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEjecucion(ejecucion: EjecucionEntity)

    /**
     * Órdenes de trabajo ya registradas en el teléfono que todavía no llegan al servidor. Una visita
     * descartada ya no ejecuta su orden: la orden vuelve a «Prioritarias».
     */
    @Query("SELECT ordenId FROM pending_mant_ejecucion WHERE ordenId IS NOT NULL AND isSynced = 0 AND descartado = 0")
    suspend fun ordenesEnCola(): List<Long>

    @Query("SELECT * FROM pending_mant_ejecucion WHERE uuidCliente = :uuid")
    suspend fun getByUuid(uuid: String): EjecucionEntity?

    @Query("SELECT * FROM pending_mant_ejecucion WHERE uuidCliente = :uuid")
    fun getByUuidFlow(uuid: String): Flow<EjecucionEntity?>

    @Query("UPDATE pending_mant_ejecucion SET isSynced = 1, serverId = :serverId, isSyncing = 0, avisoCita = :avisoCita WHERE uuidCliente = :uuid")
    suspend fun markAsSynced(uuid: String, serverId: Long, avisoCita: String? = null)

    /** El técnico leyó el aviso de la cita («Entendido»): la visita ya enviada sale de la Cola. */
    @Query("UPDATE pending_mant_ejecucion SET avisoCita = NULL WHERE uuidCliente = :uuid")
    suspend fun quitarAvisoCita(uuid: String)

    /**
     * ATOMIC LOCK: 1 si obtuvo el lock, 0 si ya estaba siendo sincronizado. Mismo
     * patrón que FormDao.acquireFormLock. También limpia `syncFallido` — un nuevo
     * intento de envío borra el error previo hasta que (si acaso) vuelva a fallar.
     */
    @Query("UPDATE pending_mant_ejecucion SET isSyncing = 1, syncFallido = 0 WHERE uuidCliente = :uuid AND isSyncing = 0 AND isSynced = 0 AND rechazado = 0 AND descartado = 0")
    suspend fun acquireLock(uuid: String): Int

    @Query("UPDATE pending_mant_ejecucion SET isSyncing = 0 WHERE uuidCliente = :uuid")
    suspend fun markAsNotSyncing(uuid: String)

    /** Fallo real de envío (respuesta no exitosa / excepción) — distinto de "todavía sin intentar". */
    @Query("UPDATE pending_mant_ejecucion SET isSyncing = 0, syncFallido = 1 WHERE uuidCliente = :uuid")
    suspend fun markSyncFailed(uuid: String)

    /**
     * Rechazo permanente del servidor (4xx que no es de sesión ni de espera): guarda el motivo, suelta el
     * lock y deja de enviarse solo hasta que el técnico lo reintente desde la Cola.
     */
    @Query("UPDATE pending_mant_ejecucion SET isSyncing = 0, syncFallido = 1, rechazado = 1, errorServidor = :motivo WHERE uuidCliente = :uuid")
    suspend fun marcarRechazado(uuid: String, motivo: String)

    /** «Reintentar» en la Cola: vuelve a la cola normal (útil si el admin reactivó lo que faltaba). */
    @Query("UPDATE pending_mant_ejecucion SET rechazado = 0, errorServidor = NULL, syncFallido = 0 WHERE uuidCliente = :uuid AND isSynced = 0")
    suspend fun quitarRechazo(uuid: String)

    /** «Descartar» en la Cola: borrado lógico, nunca DELETE. Ya no se envía ni se muestra. */
    @Query("UPDATE pending_mant_ejecucion SET descartado = 1, isSyncing = 0 WHERE uuidCliente = :uuid AND isSynced = 0")
    suspend fun descartar(uuid: String)

    @Query("SELECT 1 FROM pending_mant_ejecucion WHERE uuidCliente = :uuid AND isSynced = 1 LIMIT 1")
    suspend fun isAlreadySynced(uuid: String): Boolean?

    @Query("UPDATE pending_mant_ejecucion SET isSyncing = 0 WHERE isSyncing = 1")
    suspend fun resetStuckSyncing()

    /** Rechazados del usuario en sesión que esperan decisión en la Cola (cuentan en la píldora del encabezado). */
    @Query("SELECT COUNT(*) FROM pending_mant_ejecucion WHERE isSynced = 0 AND rechazado = 1 AND descartado = 0 AND (propietarioId IS NULL OR propietarioId = (SELECT usuarioId FROM sesion_actual WHERE id = 1))")
    fun contarRechazadosFlow(): Flow<Int>

    /** Lo que falta enviar: sin los rechazados (esperan al técnico en la Cola) ni los descartados. */
    @Query("SELECT * FROM pending_mant_ejecucion WHERE isSynced = 0 AND isSyncing = 0 AND rechazado = 0 AND descartado = 0 AND (propietarioId IS NULL OR propietarioId = (SELECT usuarioId FROM sesion_actual WHERE id = 1)) ORDER BY fecha DESC")
    fun getPendingFlow(): Flow<List<EjecucionEntity>>

    /**
     * Registros de citas del cronograma hechos en este equipo (enviados o todavía en cola).
     * El caché de cumplimiento solo cambia cuando vuelve a hablar con el servidor; sin esto,
     * una cita registrada sin señal seguía "Pendiente" y se podía registrar dos veces.
     * Los descartados no cuentan; los rechazados vienen para avisar en la cita (ver marcarRegistrosLocales).
     */
    @Query("SELECT * FROM pending_mant_ejecucion WHERE programacionId IS NOT NULL AND descartado = 0")
    fun getConCitaFlow(): Flow<List<EjecucionEntity>>

    /** Repuestos (JSON) de las visitas que siguen en la cola de este teléfono, para sugerir lo escrito con «Otro». */
    @Query("SELECT repuestosJson FROM pending_mant_ejecucion WHERE isSynced = 0 AND descartado = 0 AND repuestosJson != ''")
    fun repuestosEnColaFlow(): Flow<List<String>>

    /**
     * Las horas leídas en las visitas guardadas en este teléfono (en cola o ya enviadas, de cualquier usuario: el
     * horómetro es el mismo), con su fecha. La caché de equipos solo trae las del último sync con el servidor; sin
     * esto, una visita en cola con 1.240 h no avisaba que 1.200 era menos (QA 2026-12-21, 3.ª ronda).
     */
    @Query("SELECT fecha, lecturasHorasJson FROM pending_mant_ejecucion WHERE descartado = 0 AND rechazado = 0 AND lecturasHorasJson != ''")
    fun lecturasHorasFlow(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.LecturasDeVisita>>

    @Query("SELECT * FROM pending_mant_ejecucion WHERE programacionId IS NOT NULL AND descartado = 0")
    suspend fun getConCita(): List<EjecucionEntity>

    /**
     * Para la pantalla Cola: a diferencia de `getPendingFlow()` (usada por el worker
     * y el badge del header, que solo necesitan "qué falta subir" del registro en sí),
     * esta SÍ incluye los registros con `isSyncing=1` — así el técnico ve "Enviando…"
     * en vez de que el registro desaparezca de la lista mientras se sube.
     *
     * AÑADIDO: un registro también se queda en la cola si su ejecución YA sincronizó
     * pero todavía le faltan fotos por subir (`EXISTS ... i.isSynced = 0`) — mismo
     * patrón que `FormDao.getPendingFormsWithImageCount()` (HAVING con OR). Antes de
     * esto, en cuanto `mant_ejecucion` sincronizaba el registro desaparecía de la cola
     * sin importar si su evidencia seguía pendiente/reintentando, dejando al técnico
     * sin ninguna señal de que faltaba algo. `fotosSincronizadas` viaja junto a
     * `fotosCount` para poder mostrar "X/Y fotos" en vez de solo el total.
     */
    @Query("""
        SELECT e.*,
            (SELECT COUNT(*) FROM pending_images i WHERE i.ejecucionUUID = e.uuidCliente) AS fotosCount,
            (SELECT COUNT(*) FROM pending_images i WHERE i.ejecucionUUID = e.uuidCliente AND i.isSynced = 1) AS fotosSincronizadas,
            (SELECT COUNT(*) FROM pending_images i WHERE i.ejecucionUUID = e.uuidCliente AND i.isSynced = 0 AND i.perdida = 1) AS fotosPerdidas,
            (e.propietarioId IS NOT NULL AND e.propietarioId IS NOT (SELECT usuarioId FROM sesion_actual WHERE id = 1)) AS deOtroUsuario
        FROM pending_mant_ejecucion e
        WHERE e.descartado = 0
          AND (e.isSynced = 0
           OR e.avisoCita IS NOT NULL
           OR EXISTS (SELECT 1 FROM pending_images i WHERE i.ejecucionUUID = e.uuidCliente AND i.isSynced = 0))
        ORDER BY e.fecha DESC
    """)
    fun getColaFlow(): Flow<List<EjecucionConFotos>>
}
