package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MachineOilChangeForm

@Entity(tableName = "maintenance_forms")
data class MachineOilChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val machineId: Int,
    val brandId: Int,
    val dateTime: Long,
    val brand: String,
    val quantity: Double,
    val currentHourMeter: Int,
    val averageHoursChange: Int,
    val type: String, // "motor" o "hydraulic"
    val isSynced: Boolean,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    /** Usuario que hizo el registro (ver PropietarioColas); null = de la sesión actual. */
    val propietarioId: Long? = null,
    /** Lo envía el móvil: si un reintento llega dos veces, el servidor no registra otro cambio (backend V64). */
    @ColumnInfo(defaultValue = "") val uuidCliente: String = java.util.UUID.randomUUID().toString(),
    /** El servidor lo rechazó (4xx permanente): no se reintenta solo; [syncError] dice por qué (Room 69). */
    @ColumnInfo(defaultValue = "0") val rechazado: Boolean = false
)

fun MachineOilChangeEntity.toDomain(): MachineOilChangeForm {
    return MachineOilChangeForm(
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
