package com.example.testusoandroidstudio_1_usochicamocha.data.repository

import com.example.testusoandroidstudio_1_usochicamocha.data.remote.motivoRechazoServidor
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.esRechazoPermanente
import android.util.Log
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoOilChangeDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoOilChangeEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.request.VehicleOilChangeRequest
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.VehiculoOilChangeRepository
import com.example.testusoandroidstudio_1_usochicamocha.util.ServiceDateTime
import kotlinx.coroutines.flow.Flow

class VehiculoOilChangeRepositoryImpl(
    private val dao: VehiculoOilChangeDao,
    private val apiService: ApiService
) : VehiculoOilChangeRepository {

    companion object {
        private const val TAG = "VehiculoOilChangeRepo"
    }

    override suspend fun reintentar(localId: Int) = dao.reintentar(localId)

    override suspend fun saveLocally(entity: VehiculoOilChangeEntity): Long {
        Log.d(TAG, "Saving oil change locally for plate: ${entity.placa}")
        return dao.insert(entity)
    }

    override fun getAllFlow(): Flow<List<VehiculoOilChangeEntity>> = dao.getAllFlow()

    override suspend fun syncPending(): Result<Unit> {
        val pending = dao.getPending()
        Log.d(TAG, "🔄 Syncing ${pending.size} pending vehicle oil changes")
        var hasError = false

        for (item in pending) {
            // Registros guardados con versiones anteriores de la app, cuando la cantidad era
            // "opcional": el backend los rechaza siempre. No se reenvían; la pantalla los marca
            // para que el usuario los elimine y los registre de nuevo.
            if (item.quantity == null) continue
            val lock = dao.acquireLock(item.localId)
            if (lock == 0) continue

            try {
                val request = VehicleOilChangeRequest(
                    placa = item.placa,
                    dateStamp = ServiceDateTime.toBackendLocal(item.timestamp),
                    oilType = item.oilType,
                    brandId = item.oilBrandId,
                    quantity = item.quantity,
                    kmAtChange = item.kmAtChange,
                    intervalKm = item.intervalKm,
                    airFilterChanged = item.airFilterChanged,
                    uuidCliente = item.uuidCliente.ifBlank { null }
                )
                val response = apiService.registerVehicleOilChange(request)
                if (response.isSuccessful) {
                    dao.markAsSynced(item.localId)
                    Log.d(TAG, "✅ Oil change synced for ${item.placa}")
                } else if (esRechazoPermanente(response.code())) {
                    // Datos que el servidor no acepta: queda rechazado con el motivo y deja de reenviarse solo.
                    dao.marcarRechazado(item.localId, motivoRechazoServidor(response.errorBody()?.string(), response.code()))
                    Log.e(TAG, "⛔ Oil change ${item.localId} rechazado por el servidor (${response.code()})")
                    hasError = true
                } else {
                    dao.markAsNotSyncing(item.localId)
                    Log.e(TAG, "❌ Error syncing oil change ${item.localId}: ${response.code()}")
                    hasError = true
                }
            } catch (e: Exception) {
                dao.markAsNotSyncing(item.localId)
                Log.e(TAG, "❌ Exception syncing oil change ${item.localId}", e)
                hasError = true
            }
        }

        return if (hasError) Result.failure(Exception("Some oil changes failed to sync")) else Result.success(Unit)
    }

    override suspend fun deletePending(localId: Int) = dao.deletePending(localId)
}
