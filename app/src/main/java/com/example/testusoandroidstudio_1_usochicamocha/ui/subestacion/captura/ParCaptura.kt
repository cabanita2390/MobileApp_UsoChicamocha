package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo

/*
 * Par motor-bomba en la captura (backend V61, D16/D24/D25). En un conjunto por par no se elige el motor ni la
 * bomba: se elige la línea («¿Cuál línea?») y el servidor reparte cada elemento al motor, a la bomba o a los dos
 * según su destino. La bomba usa las horas de su motor. Funciones puras, para probarlas sin la pantalla.
 */

/** Una línea de bombeo con su par: el motor y la bomba que haya (P4: puede faltar uno). */
data class LineaPar(
    val id: Long,
    val nombre: String,
    val motor: EquipoCatalogo?,
    val bomba: EquipoCatalogo?
) {
    /** Lo que se ve debajo del nombre: «Motor 1 + Bomba 1». */
    val equipos: String get() = listOfNotNull(motor?.nombre, bomba?.nombre).joinToString(" + ")
}

/**
 * Las líneas con par entre los equipos de un conjunto en la estación: las de los equipos con papel (motor o
 * bomba) y línea, en el orden de sus equipos. Sin ninguna, el conjunto se marca como uno normal.
 */
internal fun lineasDelPar(equipos: List<EquipoCatalogo>): List<LineaPar> =
    equipos.filter { it.rolPar != null && it.subsistemaId != null }
        .sortedWith(compareBy({ it.orden }, { it.nombre }))
        .groupBy { it.subsistemaId!! }
        .map { (id, del) ->
            LineaPar(
                id = id,
                nombre = del.firstNotNullOfOrNull { it.subsistemaNombre } ?: "Línea $id",
                motor = del.firstOrNull { it.rolPar == EquipoCatalogo.ROL_MOTOR },
                bomba = del.firstOrNull { it.rolPar == EquipoCatalogo.ROL_BOMBA }
            )
        }

/**
 * El equipo que guarda las horas (D25): la bomba de un par usa las de su motor (el de su misma línea); cualquier
 * otro equipo, las suyas. Si la línea no tiene motor, la bomba usa las suyas.
 */
internal fun equipoDeHoras(equipo: EquipoCatalogo, todos: List<EquipoCatalogo>): EquipoCatalogo {
    if (equipo.rolPar != EquipoCatalogo.ROL_BOMBA || equipo.subsistemaId == null) return equipo
    return todos.firstOrNull {
        it.rolPar == EquipoCatalogo.ROL_MOTOR && it.subsistemaId == equipo.subsistemaId && it.estacionId == equipo.estacionId
    } ?: equipo
}

/**
 * La llave con que se edita una marca que ya está en el servidor. El servidor guarda una fila por equipo (ya
 * repartida); en un conjunto por par se vuelve a la línea del equipo, como se marcó, y el servidor la reparte otra
 * vez al guardar. Fuera de un par, o con un equipo sin papel o sin línea, queda en su equipo.
 */
internal fun marcaDeVisita(
    conjuntoId: Long,
    elementoId: Long,
    equipoId: Long?,
    conjuntos: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>,
    equipos: List<EquipoCatalogo>
): MarcaElemento {
    val esPar = conjuntos.any { it.id == conjuntoId && it.esPar }
    val equipo = equipoId?.let { id -> equipos.firstOrNull { it.id == id } }
    val linea = equipo?.subsistemaId?.takeIf { esPar && equipo.rolPar != null }
    return if (linea != null) MarcaElemento(conjuntoId, elementoId, null, linea) else MarcaElemento(conjuntoId, elementoId, equipoId)
}

/** Las tres respuestas de «¿De cuál es?» en un «Otro elemento» de un conjunto por par, en el orden de la pantalla. */
internal val DESTINOS_OTRO: List<Pair<String, String>> = listOf(
    ElementoDeConjunto.MOTOR to "Motor",
    ElementoDeConjunto.BOMBA to "Bomba",
    ElementoDeConjunto.AMBOS to "Los dos"
)

/** Cómo se lee el destino de un elemento en el resumen: «del motor», «de la bomba»; null = de los dos. */
internal fun textoDestino(destino: String?): String? = when (destino) {
    ElementoDeConjunto.MOTOR -> "del motor"
    ElementoDeConjunto.BOMBA -> "de la bomba"
    else -> null
}

/**
 * Lo que la orden trae como «dónde está el problema», ya como marcas de la captura. Solo lo que tiene ids y cuyo
 * elemento sigue en su conjunto en el catálogo del teléfono (una caché vieja o algo desactivado no marca nada).
 */
internal fun marcasDelProblema(
    problemas: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProblemaOrden>,
    conjuntos: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>,
    equipos: List<EquipoCatalogo>
): List<MarcaElemento> = problemas.mapNotNull { p ->
    val conjuntoId = p.conjuntoId ?: return@mapNotNull null
    val elementoId = p.elementoId ?: return@mapNotNull null
    val conjunto = conjuntos.firstOrNull { it.id == conjuntoId } ?: return@mapNotNull null
    if (conjunto.elementos.none { it.id == elementoId }) return@mapNotNull null
    marcaDeVisita(conjuntoId, elementoId, p.equipoId, conjuntos, equipos)
}.distinct()
