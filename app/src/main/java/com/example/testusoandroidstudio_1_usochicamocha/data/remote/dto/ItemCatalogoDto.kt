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
    @SerializedName("llevaHoras") val llevaHoras: Boolean? = null,
    /** Solo conjuntos (backend V61): se marca por línea y el servidor reparte al motor y a la bomba. */
    @SerializedName("esPar") val esPar: Boolean? = null,
    /** Solo conjuntos (backend V74): tipo de los equipos que nacen con la primera visita; null = ninguno. */
    @SerializedName("tipoEquipoId") val tipoEquipoId: Long? = null,
    /** Solo conjuntos por par (backend V74): tipo de la bomba que nace con la primera visita (tipoEquipoId es el del motor). */
    @SerializedName("tipoEquipoBombaId") val tipoEquipoBombaId: Long? = null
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
    @SerializedName("medidas") val medidas: List<MedidaDto>? = null,
    /** Backend V61, conjunto por par: MOTOR, BOMBA o AMBOS; null = los dos. */
    @SerializedName("destino") val destino: String? = null,
    /** Backend V61: se pregunta en su propio paso (alineación láser). */
    @SerializedName("pasoPropio") val pasoPropio: Boolean? = null,
    /** Backend V61: lista de repuestos compartida que usa; null = los suyos (repuestos ya trae los de la lista). */
    @SerializedName("listaRepuestosId") val listaRepuestosId: Long? = null,
    @SerializedName("listaRepuestosNombre") val listaRepuestosNombre: String? = null,
    /**
     * Lo compartido de un par (destino AMBOS o null) que es UNA pieza física del motor y la bomba («Acoplamiento»):
     * su repuesto no pregunta «¿En cuál?». null en backends anteriores = false.
     */
    @SerializedName("piezaUnica") val piezaUnica: Boolean? = null,
    /**
     * Backend V74 (con `conTipos=true`): la fila viene de un componente de ese tipo de equipo y solo vale para los
     * equipos de ese tipo; null = propia del conjunto (la ven todos).
     */
    @SerializedName("tipoEquipoId") val tipoEquipoId: Long? = null,
    /** Backend V74: el componente del tipo (un equipo puede no tenerlo, ver EquipoDto.componentesQuitados). */
    @SerializedName("tipoComponenteId") val tipoComponenteId: Long? = null,
    /** Backend V78 (con `conPiezas=true`): pieza solo de este equipo, ningún otro la ve; null = del conjunto o de un tipo. */
    @SerializedName("equipoId") val equipoId: Long? = null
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
    @SerializedName("opciones") val opciones: List<String>? = null,
    /** Backend V61: grupo con que se muestra («Antes de alinear»); null = sin grupo. */
    @SerializedName("grupo") val grupo: String? = null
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
 * Los repuestos que el operario ve como botones, los de la lista compartida incluidos (backend V61, D19). Los
 * «Por revisar» (escritos por otro operario con «Otro» y aún sin revisar) también salen, al final y marcados:
 * así nadie vuelve a escribir la misma referencia. Si alguien escribe lo mismo, el servidor lo reconoce (D26).
 */
internal fun ElementoDeConjuntoDto.repuestosCatalogo() = repuestos.orEmpty().sortedBy { it.provisional == true }.map {
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo(
        id = it.id, nombre = it.nombre,
        unidad = it.unidad?.takeIf { u -> u.isNotBlank() }
            ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO,
        vidaUtilMeses = it.vidaUtilMeses, vidaUtilHoras = it.vidaUtilHoras,
        provisional = it.provisional == true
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
        minimo = m.minimo, maximo = m.maximo, entero = m.entero == true, opciones = opciones,
        grupo = m.grupo?.trim()?.takeIf { it.isNotEmpty() }
    )
}

/** Destinos que el teléfono entiende; uno desconocido (versión nueva del backend) cuenta como «los dos». */
private val DESTINOS = setOf(
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto.MOTOR,
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto.BOMBA,
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto.AMBOS
)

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
        medidasJson = if (medidas.isEmpty()) "" else gsonRepuestos.toJson(medidas),
        destino = e.destino?.trim()?.uppercase()?.takeIf { it in DESTINOS },
        pasoPropio = e.pasoPropio == true,
        listaRepuestosId = e.listaRepuestosId,
        listaRepuestosNombre = e.listaRepuestosNombre?.trim()?.takeIf { e.listaRepuestosId != null && it.isNotEmpty() },
        piezaUnica = e.piezaUnica == true,
        tipoEquipoId = e.tipoEquipoId ?: 0L,
        tipoComponenteId = e.tipoComponenteId.takeIf { e.tipoEquipoId != null || e.equipoId != null },
        equipoId = e.equipoId ?: 0L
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
    variosEquipos = variosEquipos == true, llevaHoras = llevaHoras == true, esPar = esPar == true,
    tipoEquipoId = tipoEquipoId, tipoEquipoBombaId = tipoEquipoBombaId
)
