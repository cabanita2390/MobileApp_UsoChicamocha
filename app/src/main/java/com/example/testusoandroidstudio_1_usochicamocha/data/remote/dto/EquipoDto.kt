package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EquipoCacheEntity
import com.google.gson.annotations.SerializedName

/** Espejo de EquipoResponse (GET substation/equipos), solo con lo que usa el móvil. */
data class EquipoDto(
    @SerializedName("id") val id: Long,
    @SerializedName("estacionId") val estacionId: Long,
    @SerializedName("conjuntoId") val conjuntoId: Long,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("llevaHoras") val llevaHoras: Boolean? = null,
    @SerializedName("orden") val orden: Int? = null,
    @SerializedName("activo") val activo: Boolean? = null,
    @SerializedName("ultimaLecturaHoras") val ultimaLecturaHoras: Int? = null,
    @SerializedName("ultimaLecturaFecha") val ultimaLecturaFecha: String? = null
)

fun EquipoDto.toEntity() = EquipoCacheEntity(
    id = id, estacionId = estacionId, conjuntoId = conjuntoId, nombre = nombre, llevaHoras = llevaHoras == true,
    orden = orden ?: 0, ultimaLecturaHoras = ultimaLecturaHoras, ultimaLecturaFecha = ultimaLecturaFecha
)
