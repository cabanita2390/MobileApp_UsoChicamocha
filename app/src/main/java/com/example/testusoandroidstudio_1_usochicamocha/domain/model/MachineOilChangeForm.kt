package com.example.testusoandroidstudio_1_usochicamocha.domain.model

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MachineOilChangeEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.request.OilChangeRequest
import com.example.testusoandroidstudio_1_usochicamocha.util.ServiceDateTime

data class MachineOilChangeForm(
    val id: Int = 0,
    val machineId: Int,
    val dateTime: Long,
    val brand: String,
    val brandId: Int,
    val quantity: Double,
    val currentHourMeter: Int,
    val averageHoursChange: Int,
    val type: String,
    val isSynced: Boolean = false,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val uuidCliente: String = java.util.UUID.randomUUID().toString(),
    /** El servidor lo rechazó: no se reintenta solo (ver [syncError]). */
    val rechazado: Boolean = false
)

fun MachineOilChangeForm.toEntity(): MachineOilChangeEntity {
    return MachineOilChangeEntity(
        id = this.id,
        machineId = this.machineId,
        dateTime = this.dateTime,
        brand = this.brand,
        brandId = this.brandId,
        quantity = this.quantity,
        currentHourMeter = this.currentHourMeter,
        averageHoursChange = this.averageHoursChange,
        type = this.type,
        isSynced = this.isSynced,
        isSyncing = this.isSyncing,
        syncError = this.syncError,
        uuidCliente = this.uuidCliente,
        rechazado = this.rechazado
    )
}
fun MachineOilChangeForm.toOilChangeRequest(): OilChangeRequest {
    return OilChangeRequest(
        machineId = this.machineId,
        dateTime = ServiceDateTime.toBackendLocal(this.dateTime),
        brandId = this.brandId.toLong(),
        quantity = this.quantity.toDouble(),
        currentHourMeter = this.currentHourMeter.toDouble(),
        averageHoursChange = this.averageHoursChange,
        uuidCliente = this.uuidCliente
    )
}
