package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.CumplimientoCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.google.gson.annotations.SerializedName

data class CumplimientoDto(
    @SerializedName("programacionId") val programacionId: Long,
    @SerializedName("anio") val anio: Int,
    /** null = cita sin mes (backend V62): solo llega con incluirSinMes=true. */
    @SerializedName("mes") val mes: Int?,
    @SerializedName("estacionId") val estacionId: Long,
    @SerializedName("estacionNombre") val estacionNombre: String,
    @SerializedName("estacionTipo") val estacionTipo: String,
    @SerializedName("actividadId") val actividadId: Long,
    @SerializedName("actividadNombre") val actividadNombre: String,
    @SerializedName("disciplina") val disciplina: String,
    @SerializedName("ejecutado") val ejecutado: Int,
    @SerializedName("cumple") val cumple: Boolean,
    /** Backend V62: hasta cuándo se puede hacer (fin del mes, o 31/12 sin mes). */
    @SerializedName("plazo") val plazo: String? = null
)

fun CumplimientoDto.toDomain(): CitaProgramada {
    return CitaProgramada(
        programacionId = programacionId,
        anio = anio,
        mes = mes,
        estacionId = estacionId,
        estacionNombre = estacionNombre,
        estacionTipo = estacionTipo,
        actividadId = actividadId,
        actividadNombre = actividadNombre,
        ejecutado = ejecutado,
        cumple = cumple,
        disciplina = disciplina
    )
}

/** Para el caché offline-first (ver CumplimientoCacheEntity) — se guarda tal cual la calculó el backend. */
fun CumplimientoDto.toEntity(): CumplimientoCacheEntity {
    return CumplimientoCacheEntity(
        programacionId = programacionId,
        anio = anio,
        mes = mes,
        estacionId = estacionId,
        estacionNombre = estacionNombre,
        estacionTipo = estacionTipo,
        actividadId = actividadId,
        actividadNombre = actividadNombre,
        disciplina = disciplina,
        ejecutado = ejecutado,
        cumple = cumple,
        plazo = plazo
    )
}
