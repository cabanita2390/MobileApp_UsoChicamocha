package com.example.testusoandroidstudio_1_usochicamocha.domain.model

/** Detalle completo de una ejecución ya registrada en el servidor (pantalla Detalle, solo lectura + edición). */
data class EjecucionDetalle(
    val id: Long,
    val fecha: String,
    val mesEjecucion: Int,
    val semanaEjecucion: Int,
    val estacionId: Long,
    val estacionNombre: String,
    val disciplina: String,
    val tipoMantenimiento: String,
    val tipoActividad: String,
    val actividadId: Long?,
    val actividadNombre: String?,
    val esProgramada: Boolean,
    val motivoNoCatalogado: String?,
    val resultado: String,
    val observaciones: String,
    val descripcionLibre: String?,
    val responsable: String,
    val uuidCliente: String,
    val evidencias: List<EvidenciaDetalle>,
    val evidenciaPendiente: Boolean,
    val ediciones: List<EdicionDetalle>,
    /** Visita que ejecutó una orden de trabajo: como las de las citas, su actividad no se cambia al editar. */
    val deOrden: Boolean = false,
    /** Eléctrico: lo marcado en «¿Qué se intervino?»; vacío en Civil y en registros anteriores. */
    val conjuntos: List<ItemRef> = emptyList(),
    val elementos: List<ItemRef> = emptyList(),
    val conjuntoOtro: String? = null,
    val elementoOtro: String? = null,
    /** Hoja de vida: repuestos cambiados y horas leídas; vacíos en registros anteriores. */
    val repuestos: List<RepuestoDetalle> = emptyList(),
    val lecturasHoras: List<LecturaDetalle> = emptyList()
)

/** Un repuesto cambiado, como quedó en el servidor (con su próximo cambio ya calculado). */
data class RepuestoDetalle(
    val equipoId: Long?,
    val equipoNombre: String?,
    val conjuntoId: Long?,
    val conjuntoNombre: String?,
    val elementoId: Long,
    val elementoNombre: String,
    val elementoCompleto: Boolean,
    val repuestoId: Long?,
    val repuestoNombre: String,
    val porRevisar: Boolean,
    val cantidad: Double,
    val unidad: String,
    val proximoCambioFecha: String?,
    val proximoCambioHoras: Int?
)

/** Horas leídas en la visita. [sospechosa]: menor que la lectura anterior. */
data class LecturaDetalle(
    val equipoId: Long,
    val equipoNombre: String,
    val horas: Int,
    val sospechosa: Boolean
)

/**
 * Conjunto o elemento marcado en una visita (id para editar, nombre para mostrar). En los elementos,
 * [conjuntoId] es el conjunto donde se trabajó (null = visita anterior al ajuste, "sin conjunto") y
 * [detalle] el texto de los que lo piden ("Estado físico").
 */
data class ItemRef(
    val id: Long,
    val nombre: String,
    val conjuntoId: Long? = null,
    val detalle: String? = null,
    /** Equipo donde se trabajó (Motor 3); null en visitas viejas o conjuntos sin equipos. */
    val equipoId: Long? = null,
    val equipoNombre: String? = null,
    /** Aquí se encontró el problema de la visita (V57). */
    val conHallazgo: Boolean = false,
    val hallazgoDetalle: String? = null
)

data class EvidenciaDetalle(
    val id: Long,
    val rutaArchivo: String,
    val nombreOriginal: String,
    val subidoEn: String?
)

data class EdicionDetalle(
    val usuario: String,
    val motivo: String,
    val editadoEn: String?
)
