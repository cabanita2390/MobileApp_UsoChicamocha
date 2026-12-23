package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido

/*
 * El tipo de equipo como plantilla (backend V74). El servidor manda cada conjunto con sus filas propias y con las que
 * vienen de los componentes de los tipos de equipo (cada una con su tipoEquipoId). Lo que se le pregunta a un equipo
 * en un conjunto es lo mismo que calcula el backend (CatalogoElementos.paraEquipo):
 *
 *   filas propias (sin tipo) + filas del tipo del equipo cuyo componente el equipo sí tiene;
 *   si un elemento está en los dos, vale la del tipo (la propia se oculta). Equipo sin tipo = solo las propias.
 *
 * La visita no cambia: se manda conjuntoId, elementoId y equipoId, y el servidor resuelve la fila por el equipo.
 * Funciones puras, para probarlas sin la pantalla.
 */

/** Lo que decide qué filas ve un equipo: su tipo y los componentes de ese tipo que no tiene. */
data class Plantilla(val tipoEquipoId: Long?, val componentesQuitados: Set<Long> = emptySet())

/** La plantilla de un equipo cargado en el teléfono. */
fun EquipoCatalogo.plantilla(): Plantilla = Plantilla(tipoEquipoId, componentesQuitados)

/**
 * La plantilla de un equipo que nace con la primera visita en este conjunto (todavía no hay equipo en la estación):
 * el servidor lo crea con el tipo por defecto del conjunto.
 */
fun ItemIntervenido.plantillaPorDefecto(): Plantilla = Plantilla(tipoEquipoId)

private fun ElementoDeConjunto.esDe(p: Plantilla): Boolean =
    p.tipoEquipoId != null && tipoEquipoId == p.tipoEquipoId && tipoComponenteId !in p.componentesQuitados

/**
 * Las filas que valen para un equipo con esa plantilla, en el orden del conjunto (igual que el backend). Sin
 * plantilla (null), las propias.
 */
fun filasParaEquipo(filas: List<ElementoDeConjunto>, plantilla: Plantilla?): List<ElementoDeConjunto> {
    val p = plantilla ?: Plantilla(null)
    val delTipo = filas.filter { it.esDe(p) }.map { it.id }.toSet()
    return filas.filter { if (it.tipoEquipoId == null) it.id !in delTipo else it.esDe(p) }.distinctBy { it.id }
}

/**
 * Lo que se pregunta a varios equipos a la vez (la línea de un par: el motor y la bomba): la unión de lo de cada uno,
 * sin repetir elemento y en el orden del conjunto. Si un elemento vale para uno por su tipo y para otro como propio,
 * queda la fila del tipo (así lo une también el servidor, que reparte cada elemento por su destino). Sin plantillas,
 * las propias.
 */
fun filasParaEquipos(filas: List<ElementoDeConjunto>, plantillas: List<Plantilla>): List<ElementoDeConjunto> {
    if (plantillas.size <= 1) return filasParaEquipo(filas, plantillas.firstOrNull())
    val valen = plantillas.flatMap { filasParaEquipo(filas, it) }.toSet()
    val elegidas = LinkedHashMap<Long, ElementoDeConjunto>()
    filas.filter { it in valen }.forEach { e ->
        val antes = elegidas[e.id]
        // Reemplazar el valor deja la fila en el lugar donde apareció primero el elemento.
        if (antes == null || (antes.tipoEquipoId == null && e.tipoEquipoId != null)) elegidas[e.id] = e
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
    return copy(elementos = filasParaEquipos(filas, plantillas))
}

/**
 * La fila de un elemento del conjunto que vale para un equipo (como ConjuntoElementoRepository.paraEquipo del
 * backend): la de su tipo si la tiene; si no, la propia; si tampoco, la de cualquier tipo. Para buscar un elemento
 * fuera de un grupo (al editar, un problema de una orden); null si el teléfono no lo tiene.
 */
fun ItemIntervenido.filaPara(elementoId: Long, plantilla: Plantilla? = null): ElementoDeConjunto? =
    todasLasFilas.filter { it.id == elementoId }.minByOrNull { e ->
        when {
            plantilla != null && e.esDe(plantilla) -> 0
            e.tipoEquipoId == null -> 1
            else -> 2
        }
    }

/** El conjunto tiene ese elemento (propio o de algún tipo de equipo). */
fun ItemIntervenido.tieneElemento(elementoId: Long): Boolean = todasLasFilas.any { it.id == elementoId }

/**
 * Las plantillas de una línea de un par: la del motor y la de la bomba. La línea nueva todavía no tiene equipos: el
 * servidor crea el motor y la bomba con los tipos por defecto del conjunto (el del motor y el de la bomba).
 */
fun LineaPar.plantillas(conjunto: ItemIntervenido): List<Plantilla> =
    if (nueva) listOf(Plantilla(conjunto.tipoEquipoId), Plantilla(conjunto.tipoEquipoBombaId))
    else equiposDe(null).map { it.plantilla() }
