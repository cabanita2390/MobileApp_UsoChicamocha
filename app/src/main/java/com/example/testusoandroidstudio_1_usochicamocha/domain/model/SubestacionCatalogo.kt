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
    val llevaHoras: Boolean = false
) {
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
    val medidas: List<MedidaCatalogo> = emptyList()
)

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
    val opciones: List<String> = emptyList()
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
    val vidaUtilHoras: Int? = null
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
    val subsistemaNombre: String? = null
) {
    /** Aparece en ese conjunto (con caché vieja, sin [conjuntoIds], solo en el de origen). */
    fun estaEn(conjunto: Long): Boolean = if (conjuntoIds.isEmpty()) conjuntoId == conjunto else conjunto in conjuntoIds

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
    val medidas: List<MedidaValor> = emptyList()
)

/**
 * Un repuesto cambiado en la visita (paso «Repuestos»). Va uno de tres: [repuestoId] (botón del
 * catálogo), [elementoCompleto] («Se cambió completo») o [repuestoOtro] («Otro», queda «Por revisar»).
 * [nombre], [unidad] y [proximoCambioFecha] son para mostrarlo en el teléfono; el servidor los calcula.
 */
data class RepuestoCambiado(
    val equipoId: Long? = null,
    val conjuntoId: Long,
    val elementoId: Long,
    val repuestoId: Long? = null,
    val elementoCompleto: Boolean = false,
    val repuestoOtro: String? = null,
    val cantidad: Int = 1,
    val nombre: String = "",
    val unidad: String = RepuestoCatalogo.UNIDAD_POR_DEFECTO,
    val proximoCambioFecha: String? = null
)

/** Horas que marcaba el horómetro de un equipo en la visita. */
data class LecturaHoras(
    val equipoId: Long,
    val horas: Int
)

/** "Otro" en los elementos de un conjunto: el backend lo agrega a ese conjunto para la próxima vez. */
data class ElementoOtro(
    val conjuntoId: Long,
    val texto: String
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
    val mes: Int,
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
    /** Código de la disciplina (CIVIL, ELECTRICO, ELECTROMECANICO). */
    val disciplina: String = "CIVIL"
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
