package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ItemIntervenidoCacheEntity
import com.google.gson.annotations.SerializedName

/** Espejo de ItemCatalogoResponse (GET substation/conjuntos y substation/elementos). */
data class ItemCatalogoDto(
    @SerializedName("id") val id: Long,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("disciplina") val disciplina: String,
    /** Solo conjuntos: código del ícono elegido en la web; null = genérico. */
    @SerializedName("icono") val icono: String? = null,
    /** Solo conjuntos: lo que tiene adentro, en orden (backend V54); null en elementos y backends anteriores. */
    @SerializedName("elementos") val elementos: List<ElementoDeConjuntoDto>? = null,
    /** Solo conjuntos (backend V55): varios equipos por estación (Motores) y si llevan horas. */
    @SerializedName("variosEquipos") val variosEquipos: Boolean? = null,
    @SerializedName("llevaHoras") val llevaHoras: Boolean? = null
)

/** Espejo de ElementoDeConjuntoResponse: un elemento dentro de un conjunto. */
data class ElementoDeConjuntoDto(
    @SerializedName("id") val id: Long,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("pideDetalle") val pideDetalle: Boolean? = null,
    /** Backend V55: los repuestos de este elemento en este conjunto. */
    @SerializedName("repuestos") val repuestos: List<RepuestoDto>? = null,
    /** Backend V58: cada cuánto se cambia el elemento entero («Se cambió completo»); null si no aplica. */
    @SerializedName("vidaUtilMeses") val vidaUtilMeses: Int? = null,
    @SerializedName("vidaUtilHoras") val vidaUtilHoras: Int? = null
)

/** Espejo de RepuestoResponse: un botón del paso «Repuestos». */
data class RepuestoDto(
    @SerializedName("id") val id: Long,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("unidad") val unidad: String? = null,
    @SerializedName("vidaUtilMeses") val vidaUtilMeses: Int? = null,
    @SerializedName("vidaUtilHoras") val vidaUtilHoras: Int? = null,
    @SerializedName("provisional") val provisional: Boolean? = null
)

private val gsonRepuestos = com.google.gson.Gson()

/**
 * Los repuestos que el operario ve como botones: sin los «Por revisar» (los escribió otro operario
 * con «Otro» y nadie los ha revisado; si escribe lo mismo, el servidor lo reconoce).
 */
internal fun ElementoDeConjuntoDto.repuestosCatalogo() = repuestos.orEmpty().filter { it.provisional != true }.map {
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo(
        id = it.id, nombre = it.nombre,
        unidad = it.unidad?.takeIf { u -> u.isNotBlank() }
            ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO,
        vidaUtilMeses = it.vidaUtilMeses, vidaUtilHoras = it.vidaUtilHoras
    )
}

/** Contenido de un conjunto para la caché, en el orden que llegó (con sus repuestos en JSON). */
fun ItemCatalogoDto.elementosCache() = elementos.orEmpty().mapIndexed { i, e ->
    val repuestos = e.repuestosCatalogo()
    com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ConjuntoElementoCacheEntity(
        conjuntoId = id, elementoId = e.id, nombre = e.nombre, pideDetalle = e.pideDetalle == true, orden = i,
        repuestosJson = if (repuestos.isEmpty()) "" else gsonRepuestos.toJson(repuestos),
        vidaCompletoMeses = e.vidaUtilMeses, vidaCompletoHoras = e.vidaUtilHoras
    )
}

/** Repuestos guardados en la caché ("" o JSON dañado = ninguno). */
fun repuestosDeCache(json: String): List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo> =
    if (json.isBlank()) emptyList()
    else runCatching {
        gsonRepuestos.fromJson(json, Array<com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo>::class.java)
            .toList()
            // Gson deja null lo que no venía en el JSON aunque el tipo diga que no.
            .map { r -> r.copy(unidad = (r.unidad as String?) ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO) }
    }.getOrDefault(emptyList())

fun ItemCatalogoDto.toEntity(tipo: String) = ItemIntervenidoCacheEntity(
    tipo = tipo, id = id, nombre = nombre, disciplina = disciplina, icono = icono,
    variosEquipos = variosEquipos == true, llevaHoras = llevaHoras == true
)
