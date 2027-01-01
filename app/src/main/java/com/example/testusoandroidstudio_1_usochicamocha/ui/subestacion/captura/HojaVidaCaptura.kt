package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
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
    val subsistemaId: Long? = null,
    /** Conjunto por par: en qué se trabajó de la línea (MOTOR, BOMBA o AMBOS); null si la línea no tiene los dos. */
    val parte: String? = null,
    /** En un par, el título sin el equipo: para el estado, que se pide del motor y de la bomba. */
    val tituloLinea: String? = null,
    /** La línea nueva de un par (la estación no tiene motor ni bomba): sin subsistema ni equipo, lo crea el servidor. */
    val lineaNueva: Boolean = false
) {
    /** Los elementos que se pueden marcar: con «Motor» o «Bomba», solo los de ese equipo. */
    val elementos: List<ElementoDeConjunto> get() = conjunto.elementos.filter { esDeLaParte(it, parte) }

    /**
     * Los elementos que se califican: con «Bomba», todos menos los propios del motor (y al revés). Sin los de paso
     * propio (la alineación láser): ya tienen su paso con sus medidas (QA 2026-12-21, 3.ª ronda).
     */
    val elementosPorCalificar: List<ElementoDeConjunto> get() = conjunto.elementos.filter { !it.pasoPropio && seCalificaEnLaParte(it, parte) }

    /** Es una línea de un par (una cargada o la nueva): lo marcado lleva la parte y el servidor lo reparte. */
    val esDeLinea: Boolean get() = subsistemaId != null || lineaNueva

    /** Trabajó solo en el motor o solo en la bomba. */
    val soloUnaParte: Boolean get() = parte == ElementoDeConjunto.MOTOR || parte == ElementoDeConjunto.BOMBA

    /** Un elemento que vale en este grupo: de su parte, o uno que el teléfono ya no tiene en su catálogo (al editar). */
    fun admite(elementoId: Long): Boolean =
        conjunto.elementos.firstOrNull { it.id == elementoId }?.let { esDeLaParte(it, parte) } ?: true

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
    val nombreConocido: String? = null,
    /**
     * «¿En cuál? Motor · Bomba» de un repuesto de algo compartido de un par con «Los dos» (decisión 2026-12-21): el
     * equipo elegido. null = el de la parte (el motor de la línea). Ver [ParteMarcada.equipoDe].
     */
    val equipoId: Long? = null,
    /**
     * «¿En cuál?» = «Los dos» (decisión 2026-12-21): el repuesto se cambió en el motor y en la bomba; viaja como dos
     * filas, una por equipo, cada una con su cantidad: [cantidad] en el motor y [cantidadBomba] en la bomba (QA
     * 2026-12-21, 4.ª ronda). Ver [ParteMarcada.cantidadesPorEquipo].
     */
    val ambos: Boolean = false,
    /** Con «Los dos», cuántos en la bomba; al elegir «Los dos» arranca igual a [cantidad]. Sin «Los dos» no se usa. */
    val cantidadBomba: Int = cantidad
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
    val listaNombre: String? = null,
    /** En un par, el equipo al que va el repuesto: «Bomba 1». Con los dos, lo compartido sale una vez (ver [compartidoDelPar]). */
    val equipoNombre: String? = null,
    /** Un «Otro elemento» escrito a mano: no tiene catálogo (solo «Cambio total» u «Otro»); su marca lleva [ELEMENTO_OTRO]. */
    val elementoOtro: Boolean = false,
    /**
     * Lo compartido de un par con «Los dos» (acoplamiento, rodamientos…): sale una sola vez, como «Acoplamiento
     * (motor-bomba)»; cada repuesto dice en cuál equipo fue ([opcionesEquipo]), el motor si no se dice.
     */
    val compartidoDelPar: Boolean = false,
    /**
     * Lo compartido de una línea con motor y bomba: entre cuáles se elige en «¿En cuál?» (motor primero, preelegido).
     * Vacío = no se pregunta (con «Motor» o «Bomba», una línea con un solo equipo o la línea nueva).
     */
    val opcionesEquipo: List<EquipoCatalogo> = emptyList()
) {
    /** El equipo al que va un repuesto: el elegido en «¿En cuál?» si es de la línea; si no, el de la parte. */
    fun equipoDe(eleccion: EleccionRepuesto): Long? =
        eleccion.equipoId?.takeIf { id -> opcionesEquipo.any { it.id == id } } ?: marca.equipoId

    /** «Los dos» vale solo donde se pregunta «¿En cuál?» con motor y bomba. */
    fun enLosDos(eleccion: EleccionRepuesto): Boolean = eleccion.ambos && opcionesEquipo.size == 2

    /** Los equipos a los que va un repuesto: los dos de la línea con «Los dos»; si no, uno solo ([equipoDe]). */
    fun equiposDe(eleccion: EleccionRepuesto): List<Long?> =
        if (enLosDos(eleccion)) opcionesEquipo.map { it.id } else listOf(equipoDe(eleccion))

    /**
     * Una fila por equipo con su cantidad: con «Los dos», el motor (el primero de [opcionesEquipo]) con [EleccionRepuesto.cantidad]
     * y la bomba con [EleccionRepuesto.cantidadBomba]; si no, un solo equipo con la cantidad.
     */
    fun cantidadesPorEquipo(eleccion: EleccionRepuesto): List<Pair<Long?, Int>> =
        if (enLosDos(eleccion)) opcionesEquipo.mapIndexed { i, e -> e.id to (if (i == 0) eleccion.cantidad else eleccion.cantidadBomba) }
        else listOf(equipoDe(eleccion) to eleccion.cantidad)

    /** El nombre que se muestra en «Repuestos»: lo compartido de un par dice que es de los dos. */
    val nombreVisible: String get() = if (compartidoDelPar) "$elementoNombre (motor-bomba)" else elementoNombre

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

/**
 * Una referencia para compararla: sin tildes, mayúsculas, espacios ni guiones («6311-ZZ» = «6311 zz»), igual que
 * mant_clave_referencia del servidor. La barra y el punto cuentan.
 */
internal fun claveReferencia(texto: String): String = sinTildes(texto).replace(Regex("[\\s_-]"), "")

/** Lo que va a pasar con lo escrito en «Otro»: [yaEsta] = es uno de la lista. */
internal data class AvisoRepuestoOtro(val texto: String, val yaEsta: Boolean)

/** El aviso mientras se escribe un «Otro» repuesto; null si no ha escrito nada. */
internal fun avisoRepuestoOtro(parte: ParteMarcada, escrito: String): AvisoRepuestoOtro? {
    val clave = claveReferencia(escrito)
    if (clave.isEmpty()) return null
    val igual = parte.repuestos.firstOrNull { claveReferencia(it.nombre) == clave }
    return if (igual != null) AvisoRepuestoOtro("Ya está en la lista como «${igual.nombre}»: se usa esa, no se crea otra.", true)
    else AvisoRepuestoOtro("Es nueva: queda «Por revisar» hasta que el administrador la confirme.", false)
}

/**
 * Cuántos con «Los dos», cada equipo con lo suyo (QA 2026-12-21, 4.ª ronda): iguales, «2 unidades en cada uno (4 en
 * total)»; distintas, «2 unidades en el motor y 1 en la bomba (3 en total)». Nunca «2 unidades · Motor 1 y Bomba 1».
 */
internal fun textoCantidadEnLosDos(motor: Int, bomba: Int, unidad: String): String =
    if (motor == bomba) "${cantidadTexto(motor, unidad)} en cada uno (${miles(motor + bomba)} en total)"
    else "${cantidadTexto(motor, unidad)} en el motor y ${miles(bomba)} en la bomba (${miles(motor + bomba)} en total)"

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
        "Próximo cambio: cada ${miles(repuesto.vidaUtilHoras)} horas de funcionamiento. Escribe arriba las horas del horómetro."
    eleccion.esOtro && eleccion.otro.isNullOrBlank() -> "Escribe arriba qué repuesto pusiste."
    eleccion.esOtro -> "Listo. El supervisor lo revisa y le pone cada cuánto se cambia."
    else -> "Listo. Este repuesto no tiene fecha de cambio."
}

/** Menos horas que la última lectura del equipo (el horómetro no se devuelve): se avisa y se pide confirmar. */
internal fun horasMenores(horas: Int, equipo: EquipoCatalogo): Boolean =
    equipo.ultimaLecturaHoras?.let { horas < it } ?: false

private val DD_MM = DateTimeFormatter.ofPattern("dd/MM")

/**
 * Aviso de unas horas que no cuadran con la última lectura: menores (el horómetro no se devuelve) o más de las que
 * caben en los días que pasaron (24 por día). Las dos se pueden confirmar («Sí, está bien»; QA 2026-12-21, 3.ª ronda:
 * antes las menores no se aceptaban). La última lectura es la del servidor o la de una visita guardada en este
 * teléfono, la más reciente (ver conLecturasLocales). null si se ven bien o no hay con qué comparar.
 */
internal fun avisoHoras(horas: Int, equipo: EquipoCatalogo, fechaVisita: String): String? {
    val anterior = equipo.ultimaLecturaHoras ?: return null
    if (horas < anterior) {
        val del = equipo.ultimaLecturaFecha
            ?.let { runCatching { LocalDate.parse(it.take(10)).format(DD_MM) }.getOrNull() }?.let { " del $it" }.orEmpty()
        return "Es menor que la última lectura (${miles(anterior)} h$del): ¿seguro?"
    }
    val desde = equipo.ultimaLecturaFecha?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val hasta = runCatching { LocalDate.parse(fechaVisita) }.getOrNull()
    // Una lectura anterior con fecha posterior a la visita no deja contar los días: no se compara.
    if (desde != null && hasta != null && !hasta.isBefore(desde)) {
        val dias = ChronoUnit.DAYS.between(desde, hasta)
        // El mismo día caben hasta 24 horas, igual que con un día.
        if (horas - anterior > dias.coerceAtLeast(1) * 24) {
            val cuanto = when (dias) {
                0L -> "y fue el mismo día"
                1L -> "y solo pasó 1 día"
                else -> "y solo pasaron $dias días"
            }
            return "Son ${miles(horas - anterior)} horas más que la vez pasada $cuanto. ¿Seguro?"
        }
    }
    return null
}
