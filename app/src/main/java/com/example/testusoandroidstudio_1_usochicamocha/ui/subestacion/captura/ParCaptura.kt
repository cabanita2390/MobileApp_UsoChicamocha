package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo

/*
 * Par motor-bomba en la captura (backend V61, D16/D24/D25). En un conjunto por par no se elige el motor ni la
 * bomba como equipos sueltos: se elige la línea («¿Cuál línea?») y en qué se trabajó («¿En qué trabajaste?»: motor,
 * bomba o los dos). El servidor guarda cada elemento en el motor, en la bomba o en los dos según eso y su destino. La bomba usa las horas de su motor. Funciones puras, para probarlas sin la pantalla.
 */

/**
 * Una línea de bombeo con su par: el motor y la bomba que haya (P4: puede faltar uno). [nueva]: la estación todavía
 * no tiene motor ni bomba en el conjunto (QA 2026-12-21): es la línea que el servidor crea con la primera marca, con
 * un «Motor» y una «Bomba»; en el teléfono se llama [LINEA_NUEVA] y viaja sin subsistema ni equipo.
 */
data class LineaPar(
    val id: Long,
    val nombre: String,
    val motor: EquipoCatalogo?,
    val bomba: EquipoCatalogo?,
    val nueva: Boolean = false
) {
    /** Lo que se lee primero al elegir la línea: «Motor 1 + Bomba 1». */
    val equipos: String get() = listOfNotNull(motor?.nombre, bomba?.nombre).joinToString(" + ")

    /** Tiene los dos: se pregunta en cuál se trabajó. Con uno solo no hay nada que preguntar. */
    val completa: Boolean get() = motor != null && bomba != null

    /** Se pregunta «¿En qué trabajaste?»: tiene los dos, o es la línea nueva (con la visita se crean los dos). */
    val preguntaParte: Boolean get() = completa || nueva

    /** El subsistema que viaja con lo marcado: la línea nueva todavía no tiene (lo crea el servidor). */
    val subsistemaId: Long? get() = id.takeIf { !nueva }

    /** En el título del grupo, el equipo en el que se trabajó si fue uno solo: «Bomba 1»; en la línea nueva, «Bomba». */
    fun nombreSolo(parte: String?): String? = when {
        nueva -> DESTINOS_OTRO.firstOrNull { it.first == parte && parte != ElementoDeConjunto.AMBOS }?.second
        completa -> equiposDe(parte).singleOrNull()?.nombre
        else -> null
    }

    /** Los equipos en los que se trabajó según la respuesta. */
    fun equiposDe(parte: String?): List<EquipoCatalogo> = listOfNotNull(
        motor.takeIf { parte != ElementoDeConjunto.BOMBA }, bomba.takeIf { parte != ElementoDeConjunto.MOTOR }
    )
}

/**
 * Las líneas con par entre los equipos de un conjunto en la estación: las de los equipos con papel (motor o
 * bomba) y línea, en el orden de sus equipos. Sin ninguna, el conjunto se marca como uno normal. Una válvula de la
 * línea (V68) no forma par: no arma línea ni cuenta en ella.
 */
internal fun lineasDelPar(equipos: List<EquipoCatalogo>): List<LineaPar> =
    equipos.filter { it.esDelPar }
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

/** El id de la línea nueva en el teléfono (en «¿En qué trabajaste?» y el borrador); nunca viaja al servidor. */
const val LINEA_NUEVA = -1L

/** La línea nueva de un conjunto por par en una estación sin motor ni bomba cargados. */
internal val LINEA_PAR_NUEVA = LineaPar(LINEA_NUEVA, "Línea nueva", null, null, nueva = true)

/** Lo que se le explica al técnico sobre la línea nueva. */
internal const val AVISO_LINEA_NUEVA =
    "Esta estación aún no tiene motor ni bomba: al enviar se crean «Motor» y «Bomba» en la primera línea libre de la " +
        "estación (o en una nueva). El administrador puede renombrarlos en Configuración."

/**
 * Las líneas de un conjunto por par en la estación: las armadas con sus equipos o, si no hay ninguna con motor o
 * bomba, la línea nueva (la captura no se queda muda: se pregunta en qué se trabajó y se marcan sus elementos). Al
 * editar no se ofrece: la visita ya está en el servidor con lo que tenga.
 */
internal fun lineasDelConjuntoPar(equiposDelConjunto: List<EquipoCatalogo>, conLineaNueva: Boolean): List<LineaPar> =
    lineasDelPar(equiposDelConjunto).ifEmpty { if (conLineaNueva) listOf(LINEA_PAR_NUEVA) else emptyList() }

/*
 * Horas en la visita que crea la línea (QA 2026-12-21, 4.ª ronda): el motor de la línea nueva todavía no existe, así
 * que en el teléfono se le da un id propio (negativo, nunca viaja) para su casilla de horas, y la lectura se manda sin
 * equipo y con el conjunto: el servidor la pone en el motor de la línea que la visita marcó (o creó) en ese conjunto.
 */
private const val BASE_MOTOR_LINEA_NUEVA = -1_000_000L

/** El id en el teléfono del motor de la línea nueva de un conjunto (para sus horas). */
internal fun idMotorLineaNueva(conjuntoId: Long): Long = BASE_MOTOR_LINEA_NUEVA - conjuntoId

/** Es el motor de una línea nueva (no un equipo del servidor). */
internal fun esMotorLineaNueva(equipoId: Long): Boolean = equipoId <= BASE_MOTOR_LINEA_NUEVA

/** El motor de la línea nueva de un conjunto por par: lleva horas si el conjunto las lleva (como el que crea el servidor). */
internal fun motorLineaNueva(conjunto: com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido, estacionId: Long?): EquipoCatalogo =
    EquipoCatalogo(
        id = idMotorLineaNueva(conjunto.id), estacionId = estacionId ?: 0L, conjuntoId = conjunto.id,
        nombre = "Motor de la línea nueva", llevaHoras = conjunto.llevaHoras, conjuntoIds = listOf(conjunto.id),
        rolPar = EquipoCatalogo.ROL_MOTOR
    )

/** La lectura que viaja: la del motor de una línea nueva va sin equipo y con su conjunto. */
internal fun lecturaAEnviar(equipoId: Long, horas: Int): com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras =
    if (esMotorLineaNueva(equipoId)) com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(null, horas, BASE_MOTOR_LINEA_NUEVA - equipoId)
    else com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(equipoId, horas)

/** El título de la casilla de horas: «Horas del horómetro · Motor de la línea nueva» o «Horas de Motor 1». */
internal fun etiquetaHoras(equipo: EquipoCatalogo): String =
    if (esMotorLineaNueva(equipo.id)) "Horas del horómetro · ${equipo.nombre}" else "Horas de ${equipo.nombre}"

/** El subsistema de lo marcado en una línea: el id de la línea, o null en la línea nueva. */
internal fun subsistemaDeLinea(lineaId: Long): Long? = lineaId.takeIf { it != LINEA_NUEVA }

/**
 * El conjunto con ese id en el catálogo del teléfono. La lista trae también los elementos, con su propia numeración:
 * el elemento 11 no es el conjunto 11.
 */
private fun conjuntoConId(
    items: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>, id: Long
) = items.firstOrNull { it.id == id && it.tipo == com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido.CONJUNTO }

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
    val linea = equipo?.subsistemaId?.takeIf { esPar && equipo.esDelPar }
    return if (linea != null) MarcaElemento(conjuntoId, elementoId, null, linea) else MarcaElemento(conjuntoId, elementoId, equipoId)
}

/**
 * Un elemento es de la parte en la que se trabajó: los del motor con «Motor», los de la bomba con «Bomba», y los
 * compartidos (rodamientos, eje) con cualquiera. Lo compartido que tiene su propio paso (la alineación) es del motor
 * con la bomba: solo se pregunta con «Los dos». Sin parte (null) valen todos.
 */
internal fun esDeLaParte(e: ElementoDeConjunto, parte: String?): Boolean = when {
    parte == null || parte == ElementoDeConjunto.AMBOS -> true
    e.destino == null || e.destino == ElementoDeConjunto.AMBOS -> !e.pasoPropio
    else -> e.destino == parte
}

/**
 * Un elemento se califica (estado) en la parte en la que se trabajó: con «Bomba» no se piden ni se mandan los propios
 * del motor, y al revés (decisión 2026-12-21, reemplaza la de 2026-12-20). Lo compartido sí. Con «Los dos» o sin parte,
 * todos. Lo de paso aparte (la alineación) no se califica nunca: ver [GrupoElementos.elementosPorCalificar].
 */
internal fun seCalificaEnLaParte(e: ElementoDeConjunto, parte: String?): Boolean = when (parte) {
    ElementoDeConjunto.MOTOR -> e.destino != ElementoDeConjunto.BOMBA
    ElementoDeConjunto.BOMBA -> e.destino != ElementoDeConjunto.MOTOR
    else -> true
}

/** Algo guardado en un equipo: un elemento de una visita (trabajado o solo calificado), un repuesto o un problema. */
internal data class FilaDePar(val conjuntoId: Long, val elementoId: Long, val equipoId: Long?, val intervenido: Boolean = true)

/**
 * En qué se trabajó en cada línea, según lo que ya está guardado (una visita que se edita o el problema de una orden).
 * Cuenta lo trabajado y lo compartido, que se guarda solo en la parte trabajada; lo propio del otro equipo que solo se
 * calificó no dice nada (el estado se pide de todos), salvo que sea lo único que hay. La alineación hecha es de los dos.
 */
internal fun partesDeLasFilas(
    filas: List<FilaDePar>,
    conjuntos: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>,
    equipos: List<EquipoCatalogo>
): Map<Pair<Long, Long>, String> =
    filas.mapNotNull { f ->
        val linea = marcaDeVisita(f.conjuntoId, f.elementoId, f.equipoId, conjuntos, equipos).subsistemaId ?: return@mapNotNull null
        val rol = equipos.first { it.id == f.equipoId }.rolPar ?: return@mapNotNull null
        val e = conjuntoConId(conjuntos, f.conjuntoId)?.filaPara(f.elementoId, equipos.firstOrNull { it.id == f.equipoId }?.plantilla())
        val compartido = e != null && (e.destino == null || e.destino == ElementoDeConjunto.AMBOS)
        (f.conjuntoId to linea) to
            ((if (compartido && e?.pasoPropio == true && f.intervenido) ElementoDeConjunto.AMBOS else rol) to (f.intervenido || compartido))
    }.groupBy({ it.first }, { it.second }).mapValues { (_, l) ->
        val dicen = l.filter { it.second }.ifEmpty { l }
        dicen.map { it.first }.distinct().singleOrNull() ?: ElementoDeConjunto.AMBOS
    }

/**
 * La llave de un repuesto: la de su elemento y, en una línea con motor y bomba, también el equipo. Así el rodamiento
 * de la bomba no se confunde con el del motor.
 */
internal fun marcaDeRepuesto(
    conjuntoId: Long,
    elementoId: Long,
    equipoId: Long?,
    conjuntos: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>,
    equipos: List<EquipoCatalogo>
): MarcaElemento {
    val marca = marcaDeVisita(conjuntoId, elementoId, equipoId, conjuntos, equipos)
    val estacion = equipos.firstOrNull { it.id == equipoId }?.estacionId
    val completa = marca.subsistemaId != null && lineasDelPar(equipos.filter { it.estacionId == estacion && it.estaEn(conjuntoId) })
        .any { it.id == marca.subsistemaId && it.completa }
    return if (completa) marca.copy(equipoId = equipoId) else marca
}

/**
 * «¿En qué trabajaste?» de una línea: guarda la respuesta y quita lo trabajado que ya no aplica (con «Bomba», lo que se
 * hubiera marcado o cambiado en el motor). Lo propio del otro equipo tampoco se califica: se le quitan el estado y el
 * problema. Lo compartido que deja de estar marcado conserva su estado (se sigue pidiendo).
 */
internal fun conParteDeLinea(s: CapturaUiState, conjuntoId: Long, lineaId: Long, parte: String): CapturaUiState {
    val n = s.copy(partesLinea = s.partesLinea + ((conjuntoId to lineaId) to parte))
    val conjunto = conjuntoConId(n.itemsIntervenidos, conjuntoId) ?: return n
    val subsistemaId = subsistemaDeLinea(lineaId)
    val linea = n.lineasDe(conjunto).firstOrNull { it.id == lineaId }
    // Lo que se le pregunta a la línea (backend V74: lo del tipo del motor y de la bomba, y lo que es de la línea).
    val deLaPlantilla = conjunto.paraPlantillas(linea?.plantillas(conjunto).orEmpty())
    val grupo = GrupoElementos(deLaPlantilla, null, "", subsistemaId = subsistemaId, parte = parte)
    val equipos = linea?.equiposDe(parte).orEmpty().map { it.id }
    val deLaLinea = { m: MarcaElemento -> m.conjuntoId == conjuntoId && m.subsistemaId == subsistemaId }
    val sobra = { m: MarcaElemento -> deLaLinea(m) && !grupo.admite(m.elementoId) }
    val sobraRepuesto = { m: MarcaElemento -> sobra(m) || (deLaLinea(m) && m.equipoId != null && m.equipoId !in equipos) }
    // Lo del otro equipo ya no se califica: sin estado ni problema.
    val delOtroEquipo = { m: MarcaElemento ->
        deLaLinea(m) && deLaPlantilla.elementos.firstOrNull { it.id == m.elementoId }?.let { !seCalificaEnLaParte(it, parte) } == true
    }
    // Lo compartido que deja de estar marcado solo sigue siendo un problema si quedó en Malo.
    val sinProblema = { m: MarcaElemento -> delOtroEquipo(m) || (sobra(m) && n.estados[m] != ESTADO_MALO) }
    return n.copy(
        elementosMarcados = n.elementosMarcados.filterNot(sobra).toSet(),
        detallesElemento = n.detallesElemento.filterKeys { !sobra(it) },
        repuestosElegidos = n.repuestosElegidos.filterKeys { !sobraRepuesto(it) },
        parteAbierta = n.parteAbierta?.takeIf { !sobraRepuesto(it) },
        medidasEscritas = n.medidasEscritas.filterKeys { !sobra(it) },
        criticos = n.criticos.filterNot(sobra).toSet(),
        estados = n.estados.filterKeys { !delOtroEquipo(it) },
        problemas = n.problemas.filterNot(sinProblema).toSet(),
        detallesProblema = n.detallesProblema.filterKeys { !sinProblema(it) },
        pasoPropioNo = n.pasoPropioNo.filterNot(sobra).toSet()
    )
}

/**
 * Las respuestas de «¿En qué trabajaste?» y de «¿De cuál es?» (un «Otro elemento») en un conjunto por par, en el
 * orden de la pantalla.
 */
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
 * El nombre de un elemento con su destino para el resumen: «Rodamientos del motor» → tal cual, «Acople» de la
 * bomba → «Acople de la bomba». No se agrega si el nombre ya nombra ese equipo como palabra suelta, sin importar
 * mayúsculas ni tildes («Motor eléctrico», «Bomba», «Rodamientos del motor»): salía «Motor eléctrico del motor».
 */
internal fun nombreConDestino(nombre: String, destino: String?): String {
    val sufijo = textoDestino(destino) ?: return nombre
    val equipo = when (destino) {
        ElementoDeConjunto.MOTOR -> "motor"
        ElementoDeConjunto.BOMBA -> "bomba"
        else -> return "$nombre $sufijo"
    }
    val yaLoDice = Regex("\\b$equipo\\b").containsMatchIn(sinTildes(nombre))
    return if (yaLoDice) nombre else "$nombre $sufijo"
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
    val conjunto = conjuntoConId(conjuntos, conjuntoId) ?: return@mapNotNull null
    if (!conjunto.tieneElemento(elementoId)) return@mapNotNull null
    marcaDeVisita(conjuntoId, elementoId, p.equipoId, conjuntos, equipos)
}.distinct()

/**
 * Al editar: el servidor guarda cada repuesto en su equipo. Un repuesto de algo compartido de una línea con motor y
 * bomba en la que se trabajó en «Los dos» se muestra en la única fila de lo compartido (la del motor) con la bomba
 * elegida en «¿En cuál?». Si la bomba y el motor tienen el mismo repuesto, queda uno solo con «Los dos», cada equipo
 * con su cantidad (QA 2026-12-21, 4.ª ronda; antes con cantidades distintas quedaban en dos filas). Una pieza única
 * (el acoplamiento) no pregunta «¿En cuál?»: lo que una visita vieja tenga en la bomba se queda en su fila.
 */
/** El mismo repuesto: mismo botón del catálogo, los dos «Cambio total» o el mismo «Otro» escrito. */
private fun mismoRepuesto(a: EleccionRepuesto, b: EleccionRepuesto): Boolean = a.clave == b.clave &&
    (!a.esOtro || claveReferencia(a.otro.orEmpty()) == claveReferencia(b.otro.orEmpty()))

internal fun repuestosCompartidosAlMotor(s: CapturaUiState): CapturaUiState {
    var elegidos = s.repuestosElegidos
    s.repuestosElegidos.forEach { (m, opciones) ->
        val linea = m.subsistemaId ?: return@forEach
        val equipo = m.equipoId ?: return@forEach
        val conjunto = conjuntoConId(s.itemsIntervenidos, m.conjuntoId) ?: return@forEach
        val par = s.lineasDe(conjunto).firstOrNull { it.id == linea }
        val elemento = conjunto.paraPlantillas(par?.plantillas(conjunto).orEmpty()).elementos.firstOrNull { it.id == m.elementoId }
        val compartido = elemento != null && (elemento.destino == null || elemento.destino == ElementoDeConjunto.AMBOS)
        if (elemento?.piezaUnica == true) return@forEach
        if (!compartido || par == null || !par.completa || par.motor == null || equipo == par.motor.id) return@forEach
        if (s.partesLinea[m.conjuntoId to linea] != ElementoDeConjunto.AMBOS) return@forEach
        val delMotor = m.copy(equipoId = par.motor.id)
        var enMotor = elegidos[delMotor].orEmpty()
        val quedan = mutableListOf<EleccionRepuesto>()
        opciones.forEach { o ->
            val igual = enMotor.firstOrNull { it.clave == o.clave }
            enMotor = when {
                // No está en el motor: pasa a la fila única con la bomba elegida.
                igual == null -> enMotor + o.copy(equipoId = equipo)
                // El mismo repuesto en los dos: es «Los dos», cada uno con su cantidad.
                !igual.ambos && igual.equipoId == null && mismoRepuesto(igual, o) ->
                    enMotor.map { if (it === igual) it.copy(ambos = true, cantidadBomba = o.cantidad) else it }
                // Otro texto distinto en «Otro» (o ya en «Los dos»): la de la bomba se queda en su fila.
                else -> { quedan += o; enMotor }
            }
        }
        if (quedan.size == opciones.size) return@forEach
        elegidos = elegidos + (delMotor to enMotor)
        elegidos = if (quedan.isEmpty()) elegidos - m else elegidos + (m to quedan.toList())
    }
    return s.copy(repuestosElegidos = elegidos)
}
