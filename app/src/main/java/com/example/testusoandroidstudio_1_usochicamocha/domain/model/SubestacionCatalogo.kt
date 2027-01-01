package com.example.testusoandroidstudio_1_usochicamocha.domain.model

/** Catálogos de solo lectura del módulo Subestaciones, cacheados en Room para uso offline. */
data class EstacionCatalogo(
    val id: Long,
    val nombre: String,
    val tipo: String,
    val frecuenciaBase: String
)

data class ActividadCatalogo(
    val id: Long,
    val nombre: String,
    /** Código de la disciplina (CIVIL, ELECTRICO…): el wizard muestra solo las de la disciplina elegida. */
    val disciplina: String = "CIVIL"
)

/**
 * Conjunto o elemento que el operario puede marcar en «¿Qué se intervino?» (las disciplinas que lo usan).
 * [tipo] es [ItemIntervenido.CONJUNTO] o [ItemIntervenido.ELEMENTO].
 */
data class ItemIntervenido(
    val id: Long,
    val nombre: String,
    val disciplina: String,
    val tipo: String,
    /** Solo conjuntos: código del ícono elegido en la web (SUBESTACION, GABINETE…); null = genérico. */
    val icono: String? = null,
    /** Solo conjuntos: lo que tiene adentro, en orden (el conjunto es la caja y estos su contenido). */
    val elementos: List<ElementoDeConjunto> = emptyList(),
    /** Solo conjuntos: cada estación tiene varios (Motores): el operario dice cuál («¿Cuál motor?»). */
    val variosEquipos: Boolean = false,
    /** Solo conjuntos: sus equipos tienen horómetro y la visita pregunta las horas. */
    val llevaHoras: Boolean = false,
    /**
     * Solo conjuntos (backend V61): par motor-bomba. Se elige la línea y el servidor reparte cada elemento al
     * motor, a la bomba o a los dos según su [ElementoDeConjunto.destino].
     */
    val esPar: Boolean = false,
    /**
     * Solo conjuntos (backend V74): tipo de los equipos que nacen con la primera visita en él (en un par, el del motor de
     * la línea nueva); null = ninguno.
     */
    val tipoEquipoId: Long? = null,
    /** Solo conjuntos por par (backend V74): tipo de la bomba de la línea nueva; null = ninguno. */
    val tipoEquipoBombaId: Long? = null,
    /**
     * Solo conjuntos (backend V74): todas sus filas, las propias y las que vienen de los tipos de equipo (el mismo
     * elemento puede venir varias veces), en el orden del servidor. Vacío = solo [elementos] (sin tipos o caché vieja).
     * [elementos] son las propias; lo que se le pregunta a un equipo lo arma `PlantillaCaptura` con estas filas.
     */
    val filas: List<ElementoDeConjunto> = emptyList()
) {
    /** Todas las filas del conjunto: [filas], o [elementos] si no llegaron filas de tipos. */
    val todasLasFilas: List<ElementoDeConjunto> get() = filas.ifEmpty { elementos }

    companion object {
        const val CONJUNTO = "CONJUNTO"
        const val ELEMENTO = "ELEMENTO"
    }
}

/**
 * Un elemento dentro de un conjunto. [pideDetalle]: al marcarlo se escribe cómo se encuentra.
 * [repuestos]: los botones del paso «Repuestos» (los de Configuración, sin los «Por revisar»).
 */
data class ElementoDeConjunto(
    val id: Long,
    val nombre: String,
    val pideDetalle: Boolean = false,
    val repuestos: List<RepuestoCatalogo> = emptyList(),
    /** Cada cuánto se cambia el elemento entero («Se cambió completo»); null si no aplica. */
    val vidaCompletoMeses: Int? = null,
    val vidaCompletoHoras: Int? = null,
    /** Lo que se mide al marcarlo (D13, backend V59), en su orden; definido en Configuración (web). */
    val medidas: List<MedidaCatalogo> = emptyList(),
    /** Conjunto por par (backend V61): [MOTOR], [BOMBA] o [AMBOS]; null = los dos. */
    val destino: String? = null,
    /** Se pregunta en su propio paso (alineación láser), no en «¿Qué se intervino?» (backend V61). */
    val pasoPropio: Boolean = false,
    /** Lista de repuestos compartida que usa (backend V61); null = los suyos. [repuestos] ya trae los de la lista. */
    val listaRepuestosId: Long? = null,
    /** Nombre de esa lista, para decir de dónde salen los botones; null si no hay o aún no llegó. */
    val listaRepuestosNombre: String? = null,
    /**
     * Lo compartido de un par que es una sola pieza del motor y la bomba («Acoplamiento»): su repuesto va a la parte
     * elegida en «¿En qué trabajaste?» (con «Los dos», el motor) y no se pregunta «¿En cuál?».
     */
    val piezaUnica: Boolean = false,
    /** Backend V74: tipo de equipo de donde viene esta fila (solo la ven sus equipos); null = propia del conjunto. */
    val tipoEquipoId: Long? = null,
    /** Backend V74: el componente del tipo; un equipo que no lo tiene no ve la fila. null en las propias. */
    val tipoComponenteId: Long? = null,
    /** Backend V78: pieza solo de este equipo («+ Pieza solo de este equipo»); null = del conjunto o de un tipo. */
    val equipoId: Long? = null
) {
    /** Propia del conjunto: ni de un tipo de equipo ni de un solo equipo. */
    val delConjunto: Boolean get() = tipoEquipoId == null && equipoId == null

    companion object {
        const val MOTOR = "MOTOR"
        const val BOMBA = "BOMBA"
        const val AMBOS = "AMBOS"
    }
}

/**
 * Una medida de un elemento (D13): número con unidad y rango, Sí / No, o una opción. Todas opcionales;
 * el tipo, la unidad, el rango y las opciones vienen del backend, nunca escritos en la app.
 */
data class MedidaCatalogo(
    val id: Long,
    val nombre: String,
    /** [NUMERO], [SI_NO] u [OPCION]. */
    val tipo: String,
    val unidad: String? = null,
    val minimo: java.math.BigDecimal? = null,
    val maximo: java.math.BigDecimal? = null,
    val entero: Boolean = false,
    val opciones: List<String> = emptyList(),
    /** Grupo con que se muestra («Antes de alinear», backend V61); null = sin grupo. */
    val grupo: String? = null
) {
    companion object {
        const val NUMERO = "NUMERO"
        const val SI_NO = "SI_NO"
        const val OPCION = "OPCION"
        /** Valores de una medida Sí / No, como los guarda el backend. */
        const val SI = "SI"
        const val NO = "NO"
    }
}

/** Lo medido en un elemento de la visita: el valor ya normalizado (número con punto, SI / NO o el texto de la opción). */
data class MedidaValor(
    val medidaId: Long,
    val valor: String
)

/** Un repuesto de un elemento, con cada cuánto se cambia (en meses o en horas, o ninguno). */
data class RepuestoCatalogo(
    val id: Long,
    val nombre: String,
    val unidad: String = UNIDAD_POR_DEFECTO,
    val vidaUtilMeses: Int? = null,
    val vidaUtilHoras: Int? = null,
    /** «Por revisar»: lo escribió un operario con «Otro» y el administrador aún no lo revisa (D19). */
    val provisional: Boolean = false
) {
    companion object {
        const val UNIDAD_POR_DEFECTO = "unidad"
    }
}

/**
 * Un equipo de una estación (Motor eléctrico 3), guardado en el teléfono para preguntar «¿Cuál?» sin
 * señal. [ultimaLecturaHoras] es lo que marcaba el horómetro la última vez (referencia para el operario).
 */
data class EquipoCatalogo(
    val id: Long,
    val estacionId: Long,
    /** Conjunto de origen. */
    val conjuntoId: Long,
    val nombre: String,
    val llevaHoras: Boolean = false,
    val orden: Int = 0,
    val ultimaLecturaHoras: Int? = null,
    val ultimaLecturaFecha: String? = null,
    /**
     * Todos los conjuntos donde aparece, el de origen incluido (D10, backend V59): el Motor 1 está en
     * «Motores» de Eléctrico y en «Motor» de Electromecánico. Vacío en caché anterior a Room 62.
     */
    val conjuntoIds: List<Long> = emptyList(),
    /** Subsistema o línea de bombeo (D12); null si el equipo no es de una línea. */
    val subsistemaId: Long? = null,
    val subsistemaNombre: String? = null,
    /**
     * Su lugar en la línea: «MOTOR» o «BOMBA» (el par, backend V61) o «VALVULA» (backend V68: está en la línea pero
     * no hace parte del par); null si no es de una línea.
     */
    val rolPar: String? = null,
    /** Su tipo de equipo (backend V74: la plantilla de lo que se le pregunta); null = sin tipo. */
    val tipoEquipoId: Long? = null,
    /** Backend V74: componentes de su tipo que este equipo no tiene (no se le preguntan). */
    val componentesQuitados: Set<Long> = emptySet()
) {
    /** Aparece en ese conjunto (con caché vieja, sin [conjuntoIds], solo en el de origen). */
    fun estaEn(conjunto: Long): Boolean = if (conjuntoIds.isEmpty()) conjuntoId == conjunto else conjunto in conjuntoIds

    companion object {
        const val ROL_MOTOR = "MOTOR"
        const val ROL_BOMBA = "BOMBA"
        const val ROL_VALVULA = "VALVULA"
        /** Los lugares de la línea que conoce el teléfono. */
        val ROLES = listOf(ROL_MOTOR, ROL_BOMBA, ROL_VALVULA)
    }

    /** Es el motor o la bomba de una línea (una válvula de la línea no). */
    val esDelPar: Boolean get() = subsistemaId != null && (rolPar == ROL_MOTOR || rolPar == ROL_BOMBA)

    /** «Motor eléctrico 1 · Subsistema 1», o solo el nombre si no es de una línea. */
    val nombreConSubsistema: String
        get() = subsistemaNombre?.trim()?.takeIf { it.isNotEmpty() }?.let { "$nombre · $it" } ?: nombre
}

/**
 * Un elemento marcado en la visita, dentro de su conjunto, con el texto si lo pide. [equipoId] dice en
 * cuál equipo (Motor 3); null en conjuntos de un solo equipo sin cargar o registros anteriores.
 */
data class ElementoMarcado(
    val conjuntoId: Long,
    val elementoId: Long,
    val detalle: String? = null,
    val equipoId: Long? = null,
    /** Visita con hallazgo: aquí se encontró el problema (backend V57). */
    val conHallazgo: Boolean = false,
    /** Lo que el operario le encontró (opcional). */
    val hallazgoDetalle: String? = null,
    /** Pregunta 21: es un componente crítico (backend V59; solo en disciplinas con usaCriticos). */
    val critico: Boolean = false,
    /** Lo medido en el elemento (D13); vacío = nada. */
    val medidas: List<MedidaValor> = emptyList(),
    /** Cómo quedó: BUENO, REGULAR o MALO (backend V61); null = no se reportó. */
    val estado: String? = null,
    /** Conjunto por par: la línea marcada; el servidor reparte al motor y a la bomba (backend V61). */
    val subsistemaId: Long? = null,
    /**
     * Backend V68, solo en disciplinas que piden el estado: true = se trabajó en él, false = solo se calificó cómo
     * está. null (las demás disciplinas, y todo lo guardado en el teléfono antes de esta versión) = se trabajó. Es
     * nullable a propósito: Gson dejaría un Boolean en false cuando el JSON viejo no trae el campo.
     */
    val intervenido: Boolean? = null,
    /**
     * Conjunto por par: en qué se trabajó de esa línea, MOTOR, BOMBA o AMBOS; el servidor guarda la marca solo ahí.
     * null = no se preguntó (la línea no tiene los dos, o se guardó antes de esta versión): cuenta como los dos.
     */
    val parte: String? = null
) {
    /** Solo se calificó (Bueno, Regular o Malo): no cuenta como intervenido. */
    val soloCalificado: Boolean get() = intervenido == false
}

/**
 * Un repuesto cambiado en la visita (paso «Repuestos»). Va uno de tres: [repuestoId] (botón del
 * catálogo), [elementoCompleto] («Se cambió completo») o [repuestoOtro] («Otro», queda «Por revisar»).
 * [nombre], [unidad] y [proximoCambioFecha] son para mostrarlo en el teléfono; el servidor los calcula.
 */
data class RepuestoCambiado(
    val equipoId: Long? = null,
    val conjuntoId: Long,
    /** null en un elemento escrito a mano con «Otro elemento»: entonces va [elementoOtro]. */
    val elementoId: Long?,
    val repuestoId: Long? = null,
    val elementoCompleto: Boolean = false,
    val repuestoOtro: String? = null,
    val cantidad: Int = 1,
    val nombre: String = "",
    val unidad: String = RepuestoCatalogo.UNIDAD_POR_DEFECTO,
    val proximoCambioFecha: String? = null,
    /** Conjunto por par: la línea donde se cambió; el servidor elige motor o bomba (backend V61). */
    val subsistemaId: Long? = null,
    /**
     * El elemento escrito a mano con «Otro elemento» (mismo texto), cuando [elementoId] es null: el servidor lo crea
     * en el conjunto y le pone el repuesto. Solo con «Otro» o «Cambio total» (no hay catálogo). QA 2026-12-21.
     */
    val elementoOtro: String? = null
)

/**
 * Horas que marcaba el horómetro de un equipo en la visita. En la visita que crea la línea de un par el motor aún no
 * existe: [equipoId] va null y [conjuntoId] dice el conjunto por par; el servidor las pone en el motor de esa línea.
 * Lo guardado antes en la cola no trae [conjuntoId] (Gson lo deja null).
 */
data class LecturaHoras(
    val equipoId: Long?,
    val horas: Int,
    val conjuntoId: Long? = null
)

/** "Otro" en los elementos de un conjunto: el backend lo agrega a ese conjunto para la próxima vez. */
data class ElementoOtro(
    val conjuntoId: Long,
    val texto: String,
    /** Equipo donde se trabajó (Motor 3); null en conjuntos de un solo equipo o por par. */
    val equipoId: Long? = null,
    /** Cómo quedó (backend V61); null = no se reportó. */
    val estado: String? = null,
    /** Conjunto por par: si es del MOTOR, de la BOMBA o de AMBOS (backend V61). */
    val destino: String? = null,
    /** Conjunto por par: la línea marcada. */
    val subsistemaId: Long? = null,
    /** Conjunto por par: en qué se trabajó de esa línea (ver [ElementoMarcado.parte]). */
    val parte: String? = null
)

/**
 * Una cita del cronograma con su estado de cumplimiento, para las pantallas Cronograma/Pendientes.
 *
 * También se usa como envoltorio sintético para una ejecución NO programada (sin cita de
 * cronograma asociada — ver GET /ejecuciones esProgramada=false) dentro de la pestaña
 * "Realizadas" de Pendientes: esas ejecuciones nunca aparecen en v_mant_cumplimiento
 * (arranca desde mant_programacion), así que se modelan como una "cita" ya EJECUTADA
 * (`cumple=true`) con `programacionId = -ejecucionId` (negativo, nunca colisiona con un id
 * real de programación, solo para tener una key estable en la UI) y `esProgramada=false`.
 * `ejecucionId` viaja en ese caso para poder navegar directo a Detalle sin pasar por
 * "ejecución por programación" (que no existe para estos registros).
 */
data class CitaProgramada(
    val programacionId: Long,
    val anio: Int,
    /** null = cita sin mes (backend V62): «cuando se pueda» hasta el 31/12; no cuenta en el cumplimiento. */
    val mes: Int?,
    val estacionId: Long,
    val estacionNombre: String,
    val estacionTipo: String,
    val actividadId: Long,
    val actividadNombre: String,
    val ejecutado: Int,
    val cumple: Boolean,
    val esProgramada: Boolean = true,
    val ejecucionId: Long? = null,
    /** Registrada en este equipo pero todavía en la cola de envío (sin id del servidor). */
    val enCola: Boolean = false,
    /** Registrada en este equipo pero el servidor la rechazó: sigue sin cumplir y la Cola dice por qué. */
    val noEnviada: Boolean = false,
    /** Fecha (ISO) de la visita que la cumplió, si el teléfono la sabe (registrada aquí); el cronograma del servidor no la trae. */
    val fechaEjecucion: String? = null,
    /** Código de la disciplina (CIVIL, ELECTRICO, ELECTROMECANICO). */
    val disciplina: String = "CIVIL",
    /** Semana del mes en que está programada (1 a 4; la 4 llega a fin de mes). Solo orienta: la cita vence con su mes. */
    val semana: Int? = null
)
// Si una disciplina se registra desde el móvil lo dice el backend: ver Disciplina.capturaMovil.

/** Cita "cruda" del cronograma (sin estado de cumplimiento), para precargar el wizard de captura. */
data class ProgramacionCita(
    val id: Long,
    val anio: Int,
    val mes: Int,
    val estacionId: Long,
    val actividadId: Long,
    val actividadNombre: String
)
