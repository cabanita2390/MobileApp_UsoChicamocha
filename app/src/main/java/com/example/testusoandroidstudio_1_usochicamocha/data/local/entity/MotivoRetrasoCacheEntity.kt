package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso

/** Motivos de retraso activos (GET /substation/motivos-retraso), para preguntarlos sin señal. */
@Entity(tableName = "mant_motivo_retraso_cache")
data class MotivoRetrasoCacheEntity(
    @PrimaryKey val id: Long,
    val nombre: String,
    val orden: Int
)

fun MotivoRetrasoCacheEntity.toDomain() = MotivoRetraso(id = id, nombre = nombre, orden = orden)
