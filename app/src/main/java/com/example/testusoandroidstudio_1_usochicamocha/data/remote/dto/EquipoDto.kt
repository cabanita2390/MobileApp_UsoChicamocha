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
    @SerializedName("ultimaLecturaFecha") val ultimaLecturaFecha: String? = null,
    /** Backend V59 (D10): todos los conjuntos donde aparece, el de origen incluido; null en backends anteriores. */
    @SerializedName("conjuntoIds") val conjuntoIds: List<Long>? = null,
    /** Backend V59 (D12): subsistema o línea de bombeo; null si no es de una línea. */
    @SerializedName("subsistemaId") val subsistemaId: Long? = null,
    @SerializedName("subsistemaNombre") val subsistemaNombre: String? = null,
    /** MOTOR o BOMBA en el par de su línea (backend V61), o VALVULA de la línea (V68); null si no es de una línea. */
    @SerializedName("rolPar") val rolPar: String? = null,
    /** Su tipo de equipo (backend V61; desde V74 la plantilla de lo que se le pregunta); null = sin tipo. */
    @SerializedName("tipoEquipoId") val tipoEquipoId: Long? = null,
    /** Backend V74: ids de los componentes de su tipo que este equipo no tiene; null en backends anteriores. */
    @SerializedName("componentesQuitados") val componentesQuitados: List<Long>? = null
)

fun EquipoDto.toEntity() = EquipoCacheEntity(
    id = id, estacionId = estacionId, conjuntoId = conjuntoId, nombre = nombre, llevaHoras = llevaHoras == true,
    orden = orden ?: 0, ultimaLecturaHoras = ultimaLecturaHoras, ultimaLecturaFecha = ultimaLecturaFecha,
    // Un backend anterior no manda la lista: queda solo el de origen.
    conjuntoIds = (conjuntoIds.orEmpty() + conjuntoId).distinct().joinToString(","),
    subsistemaId = subsistemaId,
    subsistemaNombre = subsistemaNombre?.trim()?.takeIf { it.isNotEmpty() },
    rolPar = rolPar?.trim()?.uppercase()?.takeIf { it in com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo.ROLES },
    tipoEquipoId = tipoEquipoId,
    componentesQuitados = componentesQuitados.orEmpty().distinct().sorted().joinToString(",")
)
