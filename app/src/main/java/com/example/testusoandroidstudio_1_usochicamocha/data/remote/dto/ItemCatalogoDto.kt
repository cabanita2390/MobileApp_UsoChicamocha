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
    @SerializedName("vidaUtilHoras") val vidaUtilHoras: Int? = null,
    /** Backend V59 (D13): lo que se mide al marcarlo, en orden; null en backends anteriores. */
    @SerializedName("medidas") val medidas: List<MedidaDto>? = null
)

/** Espejo de MedidaResponse: una medida de un elemento (NUMERO, SI_NO u OPCION). */
data class MedidaDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("nombre") val nombre: String?,
    @SerializedName("tipo") val tipo: String?,
    @SerializedName("unidad") val unidad: String? = null,
    @SerializedName("minimo") val minimo: java.math.BigDecimal? = null,
    @SerializedName("maximo") val maximo: java.math.BigDecimal? = null,
    @SerializedName("entero") val entero: Boolean? = null,
    @SerializedName("opciones") val opciones: List<String>? = null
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

/**
 * Las medidas que el teléfono sabe mostrar: sin las que llegan sin id, nombre o con un tipo desconocido (una
 * versión nueva del backend), y una OPCION sin opciones no se puede llenar.
 */
internal fun ElementoDeConjuntoDto.medidasCatalogo() = medidas.orEmpty().mapNotNull { m ->
    val tipo = m.tipo?.trim()?.uppercase()
    val opciones = m.opciones.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (m.id == null || m.nombre.isNullOrBlank() || tipo !in TIPOS_MEDIDA) return@mapNotNull null
    if (tipo == com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.OPCION && opciones.isEmpty()) return@mapNotNull null
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
        id = m.id, nombre = m.nombre.trim(), tipo = tipo!!, unidad = m.unidad?.trim()?.takeIf { it.isNotEmpty() },
        minimo = m.minimo, maximo = m.maximo, entero = m.entero == true, opciones = opciones
    )
}

private val TIPOS_MEDIDA = setOf(
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.NUMERO,
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.SI_NO,
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.OPCION
)

/** Contenido de un conjunto para la caché, en el orden que llegó (con sus repuestos y medidas en JSON). */
fun ItemCatalogoDto.elementosCache() = elementos.orEmpty().mapIndexed { i, e ->
    val repuestos = e.repuestosCatalogo()
    val medidas = e.medidasCatalogo()
    com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ConjuntoElementoCacheEntity(
        conjuntoId = id, elementoId = e.id, nombre = e.nombre, pideDetalle = e.pideDetalle == true, orden = i,
        repuestosJson = if (repuestos.isEmpty()) "" else gsonRepuestos.toJson(repuestos),
        vidaCompletoMeses = e.vidaUtilMeses, vidaCompletoHoras = e.vidaUtilHoras,
        medidasJson = if (medidas.isEmpty()) "" else gsonRepuestos.toJson(medidas)
    )
}

/** Medidas guardadas en la caché ("" o JSON dañado = ninguna). Gson deja null lo que falta: se completa aquí. */
fun medidasDeCache(json: String): List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo> =
    if (json.isBlank()) emptyList()
    else runCatching {
        gsonRepuestos.fromJson(json, Array<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo>::class.java)
            .toList()
            .filter { (it.nombre as String?) != null && (it.tipo as String?) != null }
            .map { m -> m.copy(opciones = (m.opciones as List<String>?).orEmpty()) }
    }.getOrDefault(emptyList())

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
