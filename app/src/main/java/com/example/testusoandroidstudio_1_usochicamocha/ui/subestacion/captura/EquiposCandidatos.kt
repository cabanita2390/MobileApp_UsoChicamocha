package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.de

/*
 * «¿Cuál …?» con los equipos que la estación ya tiene en otra especialidad (QA 2026-12-21). En Ayalas el «Motor A1»
 * existía solo en Electromecánico; una visita de Eléctrico marcó «Motores» (uno por estación, sin equipos ahí) y el
 * servidor creó otro equipo: dos hojas de vida del mismo motor. Ahora se ofrece el que ya existe; el servidor lo
 * vincula al conjunto (D10). Funciones puras, para probarlas sin la pantalla.
 */

/** «Otro: no está en la lista» en «¿Cuál …?»: lo marcado queda sin equipo (equipoId null), como hoy. */
const val EQUIPO_OTRO = -1L

/** El texto de la opción «Otro» en «¿Cuál …?». */
const val TEXTO_EQUIPO_OTRO = "Otro: no está en la lista"

/**
 * Lo que se pregunta en «¿Cuál …?» de un conjunto. [opciones]: los equipos a elegir, en orden (primero los del
 * conjunto). [candidatos]: cuáles de ellos son de otra especialidad. [conOtro]: se agrega «Otro: no está en la
 * lista». [varios]: se pueden marcar varios (conjunto con variosEquipos); si no, se elige uno.
 */
data class PreguntaEquipo(
    val opciones: List<EquipoCatalogo>,
    val candidatos: Set<Long>,
    val conOtro: Boolean,
    val varios: Boolean
)

/** Los conjuntos de un equipo (con caché vieja, sin conjuntoIds, el de origen). */
private fun EquipoCatalogo.conjuntosDelEquipo(): List<Long> = conjuntoIds.ifEmpty { listOf(conjuntoId) }

/**
 * Equipos activos de la estación que no aparecen en ningún conjunto de [disciplina]: son de otra especialidad
 * (se pide que al menos uno de sus conjuntos sea conocido y de otra disciplina, para no ofrecer uno que el
 * teléfono no sabe de dónde es). [conjuntos]: todos los conjuntos de la caché, de todas las disciplinas.
 * Sin las bombas ni las válvulas de una línea: no se comparten con otra especialidad (en «Motores» salía «Bomba 1»,
 * QA 2026-12-21, 3.ª ronda); quedan los motores y los equipos sin papel en una línea.
 */
internal fun candidatosDeOtraEspecialidad(
    equipos: List<EquipoCatalogo>,
    estacionId: Long?,
    conjuntos: List<ItemIntervenido>,
    disciplina: String
): List<EquipoCatalogo> {
    if (estacionId == null) return emptyList()
    val disciplinaDe = conjuntos.filter { it.tipo == ItemIntervenido.CONJUNTO }.associate { it.id to it.disciplina }
    return equipos.filter { e ->
        val suyos = e.conjuntosDelEquipo()
        e.estacionId == estacionId && e.rolPar != EquipoCatalogo.ROL_BOMBA && e.rolPar != EquipoCatalogo.ROL_VALVULA &&
            suyos.none { disciplinaDe[it] == disciplina } &&
            suyos.any { disciplinaDe[it] != null }
    }.sortedWith(compareBy({ it.orden }, { it.nombre }))
}

/**
 * De los candidatos de otra especialidad, los que pueden ser un equipo de [conjunto] (decisión 2026-12-23: en un
 * conjunto nuevo «¿Cuál?» ofrecía válvulas y sensores que no tenían nada que ver). Un equipo con tipo solo se ofrece
 * si su tipo aplica al conjunto: es el tipo por defecto del conjunto, o el conjunto ya tiene filas de ese tipo (el
 * tipo tiene componentes de esta disciplina y hay equipos suyos en el conjunto). Un equipo sin tipo, si es de la misma
 * clase de máquina ([esDeLaMismaClase]). [conjuntos]: los de todas las disciplinas. La misma regla que el servidor
 * (CatalogoEquipos.suTipoAplica).
 */
internal fun candidatosParaConjunto(
    candidatos: List<EquipoCatalogo>,
    conjunto: ItemIntervenido,
    conjuntos: List<ItemIntervenido>
): List<EquipoCatalogo> {
    val tiposDelConjunto = (conjunto.todasLasFilas.mapNotNull { it.tipoEquipoId } + listOfNotNull(conjunto.tipoEquipoId)).toSet()
    return candidatos.filter { e ->
        if (e.tipoEquipoId != null) e.tipoEquipoId in tiposDelConjunto else esDeLaMismaClase(e, conjunto, conjuntos)
    }
}

/**
 * Un equipo sin tipo cabe en el conjunto si es un motor y el conjunto es de motores, o si alguno de sus conjuntos tiene
 * el mismo ícono. Antes se ofrecía cualquiera (2026-12-24): en «Válvulas» salían el Transformador y los gabinetes.
 */
private fun esDeLaMismaClase(equipo: EquipoCatalogo, conjunto: ItemIntervenido, conjuntos: List<ItemIntervenido>): Boolean {
    val esMotor = equipo.rolPar == EquipoCatalogo.ROL_MOTOR || nombraMotor(equipo.nombre)
    if (esMotor && (conjunto.icono == "MOTOR" || nombraMotor(conjunto.nombre))) return true
    val suyos = equipo.conjuntosDelEquipo()
    return conjunto.icono != null &&
        conjuntos.any { it.tipo == ItemIntervenido.CONJUNTO && it.id in suyos && it.icono == conjunto.icono }
}

private val NOMBRE_MOTOR = Regex("motor(es)?(\\W.*)?")

/** «Motor», «Motores», «Motor eléctrico 1»: la primera palabra. */
private fun nombraMotor(nombre: String): Boolean = NOMBRE_MOTOR.matches(nombre.trim().lowercase())

/**
 * Qué se pregunta en «¿Cuál …?»; null = no se pregunta.
 * - Por par: como siempre (varios por estación y más de uno cargado); nunca se ofrecen de otra especialidad.
 * - Uno por estación: solo si no tiene equipo en este conjunto y hay candidatos; se elige uno o «Otro».
 * - Varios por estación: los del conjunto más los candidatos; si hay más de una opción, o la única es un candidato.
 */
internal fun preguntaEquipo(
    conjunto: ItemIntervenido,
    enConjunto: List<EquipoCatalogo>,
    candidatos: List<EquipoCatalogo>
): PreguntaEquipo? {
    if (conjunto.esPar) {
        return if (conjunto.variosEquipos && enConjunto.size > 1) PreguntaEquipo(enConjunto, emptySet(), conOtro = false, varios = true) else null
    }
    val extra = candidatos.filter { c -> enConjunto.none { it.id == c.id } }
    if (!conjunto.variosEquipos) {
        return if (enConjunto.isEmpty() && extra.isNotEmpty())
            PreguntaEquipo(extra, extra.map { it.id }.toSet(), conOtro = true, varios = false)
        else null
    }
    val opciones = enConjunto + extra
    val pregunta = opciones.size > 1 || extra.isNotEmpty()
    return if (!pregunta) null
    else PreguntaEquipo(opciones, extra.map { it.id }.toSet(), conOtro = extra.isNotEmpty(), varios = true)
}

/**
 * La pista de un equipo que está en otra especialidad: «ya está en Electromecánico» (los nombres de las disciplinas de
 * sus conjuntos, como los sirve el backend); null si no se sabe. Un equipo con tipo se ofrece solo si su tipo es de
 * este conjunto: es el mismo motor visto desde aquí, y no lleva pista (con «de Electromecánico» parecía que se
 * mezclaban las especialidades, 2026-12-24).
 */
internal fun pistaEspecialidad(equipo: EquipoCatalogo, conjuntos: List<ItemIntervenido>, disciplinas: List<Disciplina>): String? {
    if (equipo.tipoEquipoId != null) return null
    val disciplinaDe = conjuntos.filter { it.tipo == ItemIntervenido.CONJUNTO }.associate { it.id to it.disciplina }
    val nombres = equipo.conjuntosDelEquipo().mapNotNull { disciplinaDe[it] }.distinct()
        .map { codigo -> disciplinas.de(codigo)?.nombre ?: codigo.lowercase().replaceFirstChar { it.uppercase() } }
    return nombres.takeIf { it.isNotEmpty() }?.joinToString(" y ", prefix = "ya está en ")
}

/** El título de «¿Cuál …?»: uno por estación, con el nombre del conjunto («¿Cuál Motores?»). */
internal fun tituloCual(conjunto: ItemIntervenido, pregunta: PreguntaEquipo): String =
    if (pregunta.varios) "¿Cuál ${nombreDeLosEquipos(pregunta.opciones)}?" else "¿Cuál ${conjunto.nombre}?"

/** Lo que dice el botón mientras falta elegir. */
internal fun faltaCual(conjunto: ItemIntervenido, pregunta: PreguntaEquipo?): String =
    if (pregunta == null || pregunta.varios) "Elige cuál ${nombreDeLosEquipos(pregunta?.opciones.orEmpty())}" else "Elige cuál ${conjunto.nombre}"
