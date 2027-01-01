package com.example.testusoandroidstudio_1_usochicamocha.domain.model

/** Payload de dominio para PUT /ejecuciones/{id} — corrección de una ejecución ya sincronizada. */
data class EjecucionEdicion(
    val fecha: String,
    val mesEjecucion: Int,
    val semanaEjecucion: Int,
    val tipoMantenimiento: String,
    val tipoActividad: String,
    val actividadId: Long?,
    val motivoNoCatalogado: String?,
    val resultado: String,
    val observaciones: String,
    val descripcionLibre: String?,
    val motivoEdicion: String,
    /** Eléctrico: lo marcado en «¿Qué se intervino?». null = no se envía y el servidor lo deja igual (Civil). */
    val conjuntoIds: List<Long>? = null,
    val elementoIds: List<Long>? = null,
    val conjuntoOtro: String? = null,
    val elementoOtro: String? = null,
    /** Elementos marcados con su conjunto. null = no se envía (Civil). */
    val elementosMarcados: List<ElementoMarcado>? = null,
    val elementosOtros: List<ElementoOtro>? = null,
    /** Hoja de vida. null = no se envían y el servidor los deja igual; lista vacía = se quitan. */
    val repuestos: List<RepuestoCambiado>? = null,
    val lecturasHoras: List<LecturaHoras>? = null,
    /** Motivo del retraso. Ambos null = no cambia; id = ese motivo; id null + texto = «Otro motivo». */
    val motivoRetrasoId: Long? = null,
    val motivoRetrasoDetalle: String? = null,
    /** «¿Otro componente crítico?» (V61): null = no cambia; "" = se quita. */
    val criticoOtro: String? = null,
    /** Versión de la visita que se abrió (V66): si otra persona la editó después, el servidor responde 409. */
    val version: Int? = null
)
