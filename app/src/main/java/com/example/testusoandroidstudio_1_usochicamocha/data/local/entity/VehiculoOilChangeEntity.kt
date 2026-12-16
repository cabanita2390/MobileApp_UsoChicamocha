package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehiculo_oil_changes")
data class VehiculoOilChangeEntity(
    @PrimaryKey(autoGenerate = true) val localId: Int = 0,
    val placa: String,
    val timestamp: Long,
    val oilType: String,
    val oilBrandId: Long,
    val oilBrandName: String,
    val quantity: Double? = null,
    val kmAtChange: Int,
    val intervalKm: Int,
    val airFilterChanged: Boolean = false,
    @ColumnInfo(defaultValue = "VEHICLE") val assetType: String = "VEHICLE",
    val isSynced: Boolean = false,
    val isSyncing: Boolean = false,
    /** Usuario que hizo el registro (ver PropietarioColas); null = de la sesión actual. */
    val propietarioId: Long? = null,
    /** Lo envía el móvil: si un reintento llega dos veces, el servidor no registra otro cambio (backend V64). */
    @ColumnInfo(defaultValue = "") val uuidCliente: String = java.util.UUID.randomUUID().toString(),
    /** El servidor rechazó el registro (4xx permanente): no se reintenta solo; [errorServidor] dice por qué (Room 69). */
    @ColumnInfo(defaultValue = "0") val rechazado: Boolean = false,
    val errorServidor: String? = null
)
