package com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion

import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.SubestacionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Acciones de la Cola sobre un registro que el servidor rechazó (o que el técnico ya no quiere enviar). */
class RegistrosRechazadosUseCase @Inject constructor(
    private val repository: SubestacionRepository
) {
    /** Cuántos esperan decisión (para la píldora roja del encabezado). */
    fun contar(): Flow<Int> = repository.contarRechazados()

    /** Vuelve a la cola normal; quien llama dispara la sincronización. */
    suspend fun reintentar(ejecucionUuid: String) = repository.reintentarRechazado(ejecucionUuid)

    /** Borrado lógico: ya no se envía ni se muestra. */
    suspend fun descartar(ejecucionUuid: String) = repository.descartarEjecucion(ejecucionUuid)

    /** «Entendido» en el aviso de una visita guardada sin su cita: deja de mostrarse en la Cola. */
    suspend fun quitarAvisoCita(ejecucionUuid: String) = repository.quitarAvisoCita(ejecucionUuid)
}
