package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido

/*
 * El tipo de equipo como plantilla (backend V74). El servidor manda cada conjunto con sus filas propias y con las que
 * vienen de los componentes de los tipos de equipo (cada una con su tipoEquipoId). Lo que se le pregunta a un equipo
 * en un conjunto es lo mismo que calcula el backend (CatalogoElementos.paraEquipo):
 *
 *   una sola fuente (2026-12-24): si el tipo del equipo tiene componentes en el conjunto, manda el tipo (los que el
 *   equipo sí tiene). De las propias queda solo lo que es de la línea y no de la máquina: paso propio, pieza única y,
 *   en un par, lo de los dos que el tipo no nombre ya. Equipo sin tipo, o con uno que no tiene nada ahí = las propias.
 *   A eso se suman siempre las piezas solo de ese equipo (V78, con su equipoId), que no cambian de dónde sale lo demás; si el
 *   tipo o el conjunto traen una con el mismo nombre, queda la del equipo.
 *
 * La visita no cambia: se manda conjuntoId, elementoId y equipoId, y el servidor resuelve la fila por el equipo.
 * Funciones puras, para probarlas sin la pantalla.
 */

/** Lo que decide qué filas ve un equipo: su tipo, los componentes de ese tipo que no tiene, en un par su papel, y él mismo. */
data class Plantilla(val tipoEquipoId: Long?, val componentesQuitados: Set<Long> = emptySet(), val rol: String? = null,
    val equipoId: Long? = null)

/** La plantilla de un equipo cargado en el teléfono. */
fun EquipoCatalogo.plantilla(): Plantilla = Plantilla(tipoEquipoId, componentesQuitados, equipoId = id)

/**
 * La plantilla de un equipo que nace con la primera visita en este conjunto (todavía no hay equipo en la estación):
 * el servidor lo crea con el tipo por defecto del conjunto.
 */
fun ItemIntervenido.plantillaPorDefecto(): Plantilla = Plantilla(tipoEquipoId)

private fun ElementoDeConjunto.esDe(p: Plantilla): Boolean =
    p.tipoEquipoId != null && tipoEquipoId == p.tipoEquipoId && tipoComponenteId !in p.componentesQuitados

/** Pieza solo de ese equipo (backend V78). */
private fun ElementoDeConjunto.esSoloDe(p: Plantilla): Boolean = equipoId != null && equipoId == p.equipoId

/** El equipo tiene una pieza suya con ese nombre: vale esa y no la del tipo ni la del conjunto. */
private fun laTieneSuya(nombre: String, filas: List<ElementoDeConjunto>, p: Plantilla): Boolean =
    p.equipoId != null && filas.any { it.esSoloDe(p) && claveSinRol(it.nombre) == claveSinRol(nombre) }

private val ElementoDeConjunto.deLosDos: Boolean get() = destino == null || destino == ElementoDeConjunto.AMBOS

/** «Rodamientos del motor» y «Rodamientos de la bomba» son «rodamientos»: el papel lo agrega la plantilla en un par. */
private fun claveSinRol(nombre: String): String =
    claveNombre(nombre).replace(Regex(" (del motor|de la bomba)$"), "")

/** Una fila propia del conjunto se le pregunta a ese equipo (CatalogoElementos.propioValePara). */
private fun propioValePara(propio: ElementoDeConjunto, filas: List<ElementoDeConjunto>, p: Plantilla, esPar: Boolean): Boolean {
    if (esPar && p.rol != null && !propio.deLosDos && propio.destino != p.rol) return false
    if (laTieneSuya(propio.nombre, filas, p)) return false
    // Cuenta también lo que el equipo no tiene: quitarle un componente no hace volver el del conjunto.
    val delTipo = if (p.tipoEquipoId == null) emptyList() else filas.filter { it.tipoEquipoId == p.tipoEquipoId }
    if (delTipo.isEmpty() || propio.pasoPropio || propio.piezaUnica) return true
    return esPar && propio.deLosDos && delTipo.none { claveSinRol(it.nombre) == claveSinRol(propio.nombre) }
}

/**
 * Las filas que valen para un equipo con esa plantilla, en el orden del conjunto (igual que el backend). Sin
 * plantilla (null), las propias. [esPar]: el conjunto es por par.
 */
fun filasParaEquipo(filas: List<ElementoDeConjunto>, plantilla: Plantilla?, esPar: Boolean = false): List<ElementoDeConjunto> {
    val p = plantilla ?: Plantilla(null)
    val valen = filas.filter {
        when {
            it.equipoId != null -> it.esSoloDe(p)
            it.tipoEquipoId != null -> it.esDe(p) && !laTieneSuya(it.nombre, filas, p)
            else -> propioValePara(it, filas, p, esPar)
        }
    }
    val deLaMaquina = valen.filter { !it.delConjunto }.map { it.id }.toSet()
    return valen.filter { !it.delConjunto || it.id !in deLaMaquina }.distinctBy { it.id }
}

/**
 * Lo que se pregunta a varios equipos a la vez (la línea de un par: el motor y la bomba): la unión de lo de cada uno,
 * sin repetir elemento y en el orden del conjunto. Si un elemento vale para uno por su tipo y para otro como propio,
 * queda la fila del tipo (así lo une también el servidor, que reparte cada elemento por su destino). Uno de los dos
 * que solo vale para uno (el tipo del motor ya trae «Rodamientos del motor») queda con el destino y el nombre del otro («Rodamientos de la bomba»). Sin
 * plantillas, las propias.
 */
fun filasParaEquipos(filas: List<ElementoDeConjunto>, plantillas: List<Plantilla>, esPar: Boolean = false): List<ElementoDeConjunto> {
    if (plantillas.size <= 1) return filasParaEquipo(filas, plantillas.firstOrNull(), esPar)
    val porEquipo = plantillas.map { it to filasParaEquipo(filas, it, esPar).toSet() }
    val elegidas = LinkedHashMap<Long, ElementoDeConjunto>()
    filas.mapNotNull { fila ->
        val quienes = porEquipo.filter { (_, suyas) -> fila in suyas }.map { it.first }
        val rol = quienes.singleOrNull()?.rol
        when {
            quienes.isEmpty() -> null
            esPar && fila.delConjunto && fila.deLosDos && rol != null -> fila.copy(nombre = nombreConDestino(fila.nombre, rol), destino = rol)
            else -> fila
        }
    }.forEach { e ->
        val antes = elegidas[e.id]
        // Reemplazar el valor deja la fila en el lugar donde apareció primero el elemento.
        if (antes == null || (antes.delConjunto && !e.delConjunto)) elegidas[e.id] = e
    }
    return elegidas.values.toList()
}

/**
 * El conjunto como lo ve un grupo de «¿Qué elementos revisaste?»: con [ItemIntervenido.elementos] = lo que se le
 * pregunta a esos equipos. Las demás pantallas que usan el grupo (estados, repuestos, medidas, paso propio, lo que
 * falta) leen de ahí.
 */
fun ItemIntervenido.paraPlantillas(plantillas: List<Plantilla>): ItemIntervenido {
    if (filas.isEmpty()) return this // sin filas de tipos: las propias, como siempre
    return copy(elementos = filasParaEquipos(filas, plantillas, esPar))
}

/**
 * La fila de un elemento del conjunto que vale para un equipo (como ConjuntoElementoRepository.paraEquipo del
 * backend): la que es solo suya; si no, la de su tipo; si no, la propia; si tampoco, la de cualquier tipo. La pieza de otro
 * equipo no vale para este; sin equipo, solo si no hay otra. Para buscar un elemento fuera de un grupo (al editar, un
 * problema de una orden); null si el teléfono no lo tiene.
 */
fun ItemIntervenido.filaPara(elementoId: Long, plantilla: Plantilla? = null): ElementoDeConjunto? =
    todasLasFilas.filter { it.id == elementoId && (it.equipoId == null || plantilla?.equipoId == null || it.esSoloDe(plantilla)) }.minByOrNull { e ->
        when {
            plantilla != null && e.esSoloDe(plantilla) -> 0
            plantilla != null && e.esDe(plantilla) -> 1
            e.delConjunto -> 2
            e.equipoId == null -> 3
            else -> 4
        }
    }

/** El conjunto tiene ese elemento (propio o de algún tipo de equipo). */
fun ItemIntervenido.tieneElemento(elementoId: Long): Boolean = todasLasFilas.any { it.id == elementoId }

/**
 * Las plantillas de una línea de un par: la del motor y la de la bomba. La línea nueva todavía no tiene equipos: el
 * servidor crea el motor y la bomba con los tipos por defecto del conjunto (el del motor y el de la bomba).
 */
fun LineaPar.plantillas(conjunto: ItemIntervenido): List<Plantilla> =
    if (nueva) listOf(
        Plantilla(conjunto.tipoEquipoId, rol = ElementoDeConjunto.MOTOR),
        Plantilla(conjunto.tipoEquipoBombaId, rol = ElementoDeConjunto.BOMBA)
    )
    // Con uno solo en la línea no se filtra por papel: lo marcado de la línea va a ese equipo, como siempre.
    else equiposDe(null).map { e -> e.plantilla().let { if (completa) it.copy(rol = e.rolPar) else it } }
