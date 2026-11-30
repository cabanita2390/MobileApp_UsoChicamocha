package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo

/**
 * Equipos de cada estación (GET /substation/equipos, backend V55), para preguntar «¿Cuál motor?» y
 * mostrar la última lectura de horas sin señal. Un equipo compartido entre disciplinas va una sola vez.
 */
@Entity(tableName = "mant_equipo_cache")
data class EquipoCacheEntity(
    @PrimaryKey val id: Long,
    val estacionId: Long,
    val conjuntoId: Long,
    val nombre: String,
    val llevaHoras: Boolean,
    val orden: Int,
    val ultimaLecturaHoras: Int? = null,
    val ultimaLecturaFecha: String? = null
)

fun EquipoCacheEntity.toDomain() = EquipoCatalogo(
    id = id, estacionId = estacionId, conjuntoId = conjuntoId, nombre = nombre, llevaHoras = llevaHoras,
    orden = orden, ultimaLecturaHoras = ultimaLecturaHoras, ultimaLecturaFecha = ultimaLecturaFecha
)
