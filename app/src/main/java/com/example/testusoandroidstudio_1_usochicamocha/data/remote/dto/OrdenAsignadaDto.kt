package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Espejo de OrdenMovilResponse (GET /substation/ordenes/asignadas). Solo los campos que usa el móvil. */
data class OrdenAsignadaDto(
    @SerializedName("orden") val orden: OrdenResumenDto,
    @SerializedName("evidenciasHallazgo") val evidenciasHallazgo: List<EvidenciaSubestacionDto>?,
    @SerializedName("motivoDevolucion") val motivoDevolucion: String?,
    /** Elementos marcados con hallazgo en la visita de origen. Null con un backend viejo. */
    @SerializedName("dondeProblema") val dondeProblema: List<DondeProblemaDto>? = null
)

/**
 * Espejo parcial de ElementoMarcadoResponse: lo que se muestra en «Dónde está el problema» y los ids con los que
 * la captura de la orden deja eso ya marcado (null con una caché de antes: entonces no se marca nada).
 */
data class DondeProblemaDto(
    @SerializedName("nombre") val nombre: String?,
    @SerializedName("conjuntoNombre") val conjuntoNombre: String?,
    @SerializedName("equipoNombre") val equipoNombre: String?,
    @SerializedName("hallazgoDetalle") val hallazgoDetalle: String?,
    @SerializedName("id") val id: Long? = null,
    @SerializedName("conjuntoId") val conjuntoId: Long? = null,
    @SerializedName("equipoId") val equipoId: Long? = null
)

private val gsonDondeProblema = com.google.gson.Gson()

/** Lo que se guarda en la caché (`dondeProblemaJson`); "" si no hay nada. Se descartan los que llegan sin nombre. */
fun dondeProblemaACache(lista: List<DondeProblemaDto>?): String {
    val validos = lista.orEmpty().filter { !it.nombre.isNullOrBlank() }
    return if (validos.isEmpty()) "" else gsonDondeProblema.toJson(validos)
}

/** Lo guardado en la caché ("" o JSON dañado = nada). */
fun dondeProblemaDeCache(json: String): List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProblemaOrden> =
    if (json.isBlank()) emptyList()
    else runCatching {
        gsonDondeProblema.fromJson(json, Array<DondeProblemaDto>::class.java).toList()
            .filter { !it.nombre.isNullOrBlank() }
            .map {
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProblemaOrden(
                    conjunto = it.conjuntoNombre, equipo = it.equipoNombre, elemento = it.nombre!!, detalle = it.hallazgoDetalle,
                    elementoId = it.id, conjuntoId = it.conjuntoId, equipoId = it.equipoId
                )
            }
    }.getOrDefault(emptyList())

data class OrdenResumenDto(
    @SerializedName("id") val id: Long,
    @SerializedName("consecutivo") val consecutivo: String,
    @SerializedName("prioridad") val prioridad: String,
    @SerializedName("fechaLimite") val fechaLimite: String,
    @SerializedName("vencida") val vencida: Boolean?,
    @SerializedName("estacionId") val estacionId: Long,
    @SerializedName("estacionNombre") val estacionNombre: String,
    @SerializedName("actividadId") val actividadId: Long,
    @SerializedName("actividadNombre") val actividadNombre: String,
    @SerializedName("instrucciones") val instrucciones: String,
    @SerializedName("hallazgoFecha") val hallazgoFecha: String?,
    @SerializedName("hallazgoResultado") val hallazgoResultado: String?,
    @SerializedName("hallazgoObservaciones") val hallazgoObservaciones: String?,
    @SerializedName("paraCualquiera") val paraCualquiera: Boolean? = null,
    @SerializedName("disciplina") val disciplina: String? = null
)
