package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/*
 * Hoja de vida en la captura (backend V55): en cuál equipo se trabajó («¿Cuál motor?»), qué repuestos
 * se cambiaron y las horas del horómetro. Funciones puras, para probarlas sin la pantalla.
 */

/**
 * Un grupo de «¿Qué elementos revisaste?»: los elementos de un conjunto en un equipo. Con varios equipos
 * por estación (Motores) hay un grupo por cada equipo elegido; si no, uno por conjunto.
 * [equipoId] es la llave de lo que se marca dentro (null = conjunto sin equipos en el teléfono).
 */
data class GrupoElementos(
    val conjunto: ItemIntervenido,
    val equipoId: Long?,
    val titulo: String,
    /** El equipo se eligió en «¿Cuál?» (su título siempre se muestra). */
    val elegido: Boolean = false,
    /** Conjunto por par (backend V61): la línea del grupo; lo marcado en él va con ella y el servidor lo reparte. */
    val subsistemaId: Long? = null
) {
    /** La llave de un elemento de este grupo. */
    fun marca(elementoId: Long): MarcaElemento = MarcaElemento(conjunto.id, elementoId, equipoId, subsistemaId)

    /** Lo que distingue a un grupo de otro (y a qué grupo pertenece una marca). */
    val llave: Triple<Long, Long?, Long?> get() = Triple(conjunto.id, equipoId, subsistemaId)
}

/**
 * Una opción marcada en una parte del paso «Repuestos». Es una de tres: [repuestoId] (botón del
 * catálogo), [completo] («Se cambió completo») u «Otro» ([otro] distinto de null, con lo que escribió).
 * Una parte puede tener varias a la vez (p. ej. «Se cambió completo» y un «Otro»), cada una con su
 * cantidad; nunca dos iguales (ver [clave]).
 */
data class EleccionRepuesto(
    val repuestoId: Long? = null,
    val completo: Boolean = false,
    val otro: String? = null,
    val cantidad: Int = 1,
    /** Al editar: el nombre que trae el servidor (un «Por revisar» no está entre los botones del teléfono). */
    val nombreConocido: String? = null
) {
    val esOtro: Boolean get() = otro != null
    val elegido: Boolean get() = repuestoId != null || completo || otro != null

    /** Elegido y completo: con «Otro» hay que escribir qué repuesto. */
    val lista: Boolean get() = repuestoId != null || completo || !otro.isNullOrBlank()

    /** Qué opción es: «r12» (repuesto del catálogo), [CLAVE_COMPLETO] u [CLAVE_OTRO]. */
    val clave: String get() = when {
        repuestoId != null -> "r$repuestoId"
        completo -> CLAVE_COMPLETO
        else -> CLAVE_OTRO
    }
}

internal const val CLAVE_COMPLETO = "completo"
internal const val CLAVE_OTRO = "otro"

/**
 * Una parte marcada que se muestra en el paso «Repuestos», con el nombre de su elemento.
 * [completo]: «Se cambió completo» como repuesto (el elemento mismo, con su vida útil de Configuración).
 */
data class ParteMarcada(
    val marca: MarcaElemento,
    val grupo: GrupoElementos,
    val elementoNombre: String,
    val repuestos: List<RepuestoCatalogo>,
    val completo: RepuestoCatalogo = RepuestoCatalogo(0, elementoNombre),
    /** Lista compartida de donde salen sus repuestos («Rodamientos de bombas», backend V61); null = los suyos. */
    val listaNombre: String? = null
) {
    /** Lo elegido como repuesto del catálogo (unidad y vida útil): el botón, o el elemento si fue «completo». */
    fun repuestoDe(eleccion: EleccionRepuesto): RepuestoCatalogo? =
        eleccion.repuestoId?.let { id -> repuestos.firstOrNull { it.id == id } } ?: completo.takeIf { eleccion.completo }
}

/**
 * Lo escrito con «Otro» en esta misma parte en visitas que siguen en cola (hasta 5): los que contienen lo que se
 * va escribiendo, sin el que ya quedó escrito igual ni los que ya son botones del catálogo.
 */
internal fun sugerenciasRepuestoOtro(enCola: Map<String, List<String>>, parte: ParteMarcada, escrito: String): List<String> {
    val e = sinTildes(escrito)
    val botones = parte.repuestos.map { sinTildes(it.nombre) }.toSet()
    return enCola[com.example.testusoandroidstudio_1_usochicamocha.domain.repository.claveParteRepuesto(parte.marca.conjuntoId, parte.marca.elementoId)]
        .orEmpty()
        .filter { val t = sinTildes(it); t != e && t !in botones && (e.isEmpty() || t.contains(e)) }
        .take(5)
}

/** Cuántos repuestos caben como máximo en «¿Cuántos?». */
internal const val CANTIDAD_MAXIMA = 999

/** Dígitos del horómetro que se aceptan (hasta 9.999.999 horas). */
internal const val LARGO_MAXIMO_HORAS = 7

private val LOCALE_CO = Locale("es", "CO")
private val DD_MM_AAAA = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** «1.240» (separador de miles, como en la web). */
internal fun miles(n: Int): String = String.format(LOCALE_CO, "%,d", n)

/** «2026-03-22» → «22/03/2026»; si no es una fecha, la deja igual. */
internal fun fechaDiaMesAnio(iso: String?): String =
    iso?.let { runCatching { LocalDate.parse(it.take(10)).format(DD_MM_AAAA) }.getOrDefault(it) } ?: "—"

/** «1 unidad», «2 unidades», «3 metro»: igual que la web y el Excel. */
internal fun cantidadTexto(cantidad: Number, unidad: String): String {
    val n = cantidad.toDouble()
    val numero = if (n % 1.0 == 0.0) miles(n.toInt()) else String.format(LOCALE_CO, "%.2f", n).trimEnd('0').trimEnd(',')
    val u = if (unidad == RepuestoCatalogo.UNIDAD_POR_DEFECTO && n != 1.0) "unidades" else unidad
    return "$numero $u"
}

/**
 * Cómo se llaman los equipos de un conjunto, para preguntar «¿Cuál motor eléctrico?»: lo que tienen
 * en común sus nombres («Motor eléctrico 1», «Motor eléctrico 3» → «motor eléctrico»). Sale de los
 * nombres que se cargaron, no de una lista escrita en la app; si no hay nada en común, «equipo».
 */
internal fun nombreDeLosEquipos(equipos: List<EquipoCatalogo>): String {
    val nombres = equipos.map { it.nombre.trim() }.filter { it.isNotEmpty() }
    if (nombres.isEmpty()) return "equipo"
    var prefijo = nombres.reduce { a, b -> a.commonPrefixWith(b, ignoreCase = true) }
    // Si quedó cortado a mitad de palabra ("Mot" de Motor/Motobomba), se vuelve a la palabra anterior.
    val cortado = prefijo.isNotEmpty() && prefijo.last().isLetter() &&
        nombres.any { it.length > prefijo.length && it[prefijo.length].isLetter() }
    if (cortado) prefijo = prefijo.substringBeforeLast(' ', "")
    prefijo = prefijo.trimEnd { it.isDigit() || it.isWhitespace() || it in "-#.,:()" }
    return if (prefijo.length < 3) "equipo" else prefijo.replaceFirstChar { it.lowercase(LOCALE_CO) }
}

/** Fecha del próximo cambio por meses («22/09/2027»); null si el repuesto no se cambia por fecha. */
internal fun proximoCambioFecha(repuesto: RepuestoCatalogo?, fechaVisita: String): String? {
    val meses = repuesto?.vidaUtilMeses ?: return null
    return runCatching { LocalDate.parse(fechaVisita).plusMonths(meses.toLong()).toString() }.getOrNull()
}

/** «6 meses», «1 año», «18 meses». */
internal fun mesesTexto(meses: Int): String = when {
    meses == 12 -> "1 año"
    meses % 12 == 0 -> "${meses / 12} años"
    meses == 1 -> "1 mes"
    else -> "$meses meses"
}

/**
 * Lo que se le dice al operario debajo de «¿Cuántos?»: cuándo toca otra vez. Lo calcula la app con
 * la vida útil de Configuración; el operario no lo escribe.
 */
internal fun textoProximoCambio(eleccion: EleccionRepuesto?, repuesto: RepuestoCatalogo?, fechaVisita: String, horasLeidas: Int?): String = when {
    eleccion == null || !eleccion.elegido -> "Elige el repuesto y la app te dice cuándo toca otra vez."
    repuesto?.vidaUtilMeses != null ->
        "Próximo cambio: en ${mesesTexto(repuesto.vidaUtilMeses)} (${fechaDiaMesAnio(proximoCambioFecha(repuesto, fechaVisita))}). Lo calcula la app."
    repuesto?.vidaUtilHoras != null && horasLeidas != null ->
        "Próximo cambio: cuando el horómetro marque ${miles(horasLeidas + repuesto.vidaUtilHoras)} horas (cada ${miles(repuesto.vidaUtilHoras)})."
    repuesto?.vidaUtilHoras != null ->
        "Próximo cambio: cada ${miles(repuesto.vidaUtilHoras)} horas de funcionamiento. Escribe abajo las horas del horómetro."
    eleccion.esOtro && eleccion.otro.isNullOrBlank() -> "Escribe arriba qué repuesto pusiste."
    eleccion.esOtro -> "Listo. El supervisor lo revisa y le pone cada cuánto se cambia."
    else -> "Listo. Este repuesto no tiene fecha de cambio."
}

/**
 * Aviso de unas horas que no cuadran con la lectura anterior: menores (el horómetro no se devuelve; en una
 * visita nueva no se aceptan, ver [horasMenores]) o más de las que caben en los días que pasaron (24 por día;
 * se puede confirmar, porque entre visitas puede pasar mucho tiempo). null si se ven bien o no hay con qué comparar.
 */
/** Menos horas que la última lectura del equipo: en una visita nueva no se aceptan (decisión 01/12/2026). */
internal fun horasMenores(horas: Int, equipo: EquipoCatalogo): Boolean =
    equipo.ultimaLecturaHoras?.let { horas < it } ?: false

internal fun avisoHoras(horas: Int, equipo: EquipoCatalogo, fechaVisita: String): String? {
    val anterior = equipo.ultimaLecturaHoras ?: return null
    if (horas < anterior) {
        return "Es menos que la vez pasada (${miles(anterior)}). El horómetro no se devuelve."
    }
    val desde = equipo.ultimaLecturaFecha?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val hasta = runCatching { LocalDate.parse(fechaVisita) }.getOrNull()
    if (desde != null && hasta != null) {
        val dias = ChronoUnit.DAYS.between(desde, hasta).coerceAtLeast(1)
        if (horas - anterior > dias * 24) {
            return "Son ${miles(horas - anterior)} horas más que la vez pasada y solo pasaron $dias ${if (dias == 1L) "día" else "días"}. ¿Seguro?"
        }
    }
    return null
}
