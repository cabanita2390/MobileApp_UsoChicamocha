package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotivoRetrasoCacheEntity
import com.google.gson.annotations.SerializedName

/** Espejo de MotivoRetrasoResponse del backend (GET /substation/motivos-retraso). */
data class MotivoRetrasoDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("nombre") val nombre: String?,
    @SerializedName("orden") val orden: Int?,
    @SerializedName("activo") val activo: Boolean?
)

/** null si le falta el id o el nombre, o si está inactivo: no se ofrece. */
fun MotivoRetrasoDto.toEntity(): MotivoRetrasoCacheEntity? {
    if (id == null || nombre.isNullOrBlank() || activo == false) return null
    return MotivoRetrasoCacheEntity(id = id, nombre = nombre.trim(), orden = orden ?: Int.MAX_VALUE)
}
