package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Espejo exacto de EjecucionRequest del backend (substation.application.dto). */
data class EjecucionRequestDto(
    @SerializedName("fecha") val fecha: String,
    @SerializedName("mesEjecucion") val mesEjecucion: Int,
    @SerializedName("semanaEjecucion") val semanaEjecucion: Int,
    @SerializedName("estacionId") val estacionId: Long,
    @SerializedName("disciplina") val disciplina: String,
    @SerializedName("tipoMantenimiento") val tipoMantenimiento: String,
    @SerializedName("tipoActividad") val tipoActividad: String,
    @SerializedName("actividadId") val actividadId: Long?,
    @SerializedName("programacionId") val programacionId: Long?,
    @SerializedName("motivoNoCatalogado") val motivoNoCatalogado: String?,
    @SerializedName("resultado") val resultado: String,
    @SerializedName("observaciones") val observaciones: String,
    @SerializedName("descripcionLibre") val descripcionLibre: String?,
    @SerializedName("uuidCliente") val uuidCliente: String,
    /** Orden de trabajo (OT-EB) que esta visita ejecuta; null en citas y registros libres. */
    @SerializedName("ordenId") val ordenId: Long? = null,
    /** Eléctrico: lo marcado en «¿Qué se intervino?» (el backend ignora los de otra disciplina). */
    @SerializedName("conjuntoIds") val conjuntoIds: List<Long>? = null,
    @SerializedName("elementoIds") val elementoIds: List<Long>? = null,
    @SerializedName("conjuntoOtro") val conjuntoOtro: String? = null,
    @SerializedName("elementoOtro") val elementoOtro: String? = null,
    /** Elementos marcados, cada uno con su conjunto (backend V54). */
    @SerializedName("elementosMarcados") val elementosMarcados: List<ElementoMarcadoDto>? = null,
    /** "Otro" en los elementos de un conjunto. */
    @SerializedName("elementosOtros") val elementosOtros: List<ElementoOtroDto>? = null,
    /** Hoja de vida (backend V55): repuestos cambiados y horas leídas; null = ninguno. */
    @SerializedName("repuestos") val repuestos: List<RepuestoVisitaDto>? = null,
    @SerializedName("lecturasHoras") val lecturasHoras: List<LecturaHorasDto>? = null,
    /**
     * Cita vencida: por qué no se hizo a tiempo. Del catálogo = id y detalle null; «Otro motivo» = id null y
     * el texto (máx. 300). Ambos null si la cita no estaba vencida (el servidor no los exige).
     */
    @SerializedName("motivoRetrasoId") val motivoRetrasoId: Long? = null,
    @SerializedName("motivoRetrasoDetalle") val motivoRetrasoDetalle: String? = null,
    /** «¿Otro componente crítico?»: lo que escribió el operario (backend V61); null = nada. */
    @SerializedName("criticoOtro") val criticoOtro: String? = null
)

/** Espejo de ElementoMarcadoRequest del backend. */
data class ElementoMarcadoDto(
    @SerializedName("conjuntoId") val conjuntoId: Long,
    @SerializedName("elementoId") val elementoId: Long,
    @SerializedName("detalle") val detalle: String? = null,
    /** Equipo donde se trabajó (Motor 3); null = el servidor lo resuelve o queda en el conjunto. */
    @SerializedName("equipoId") val equipoId: Long? = null,
    /** Con hallazgo: aquí está el problema (V57); null = no (y en servidores anteriores se ignora). */
    @SerializedName("conHallazgo") val conHallazgo: Boolean? = null,
    @SerializedName("hallazgoDetalle") val hallazgoDetalle: String? = null,
    /** Pregunta 21 (V59): componente crítico; null = no (y en servidores anteriores se ignora). */
    @SerializedName("critico") val critico: Boolean? = null,
    /** Lo medido en el elemento (D13); null = nada. */
    @SerializedName("medidas") val medidas: List<MedidaValorDto>? = null,
    /** Cómo quedó: BUENO, REGULAR o MALO (backend V61); null = no se reportó. */
    @SerializedName("estado") val estado: String? = null,
    /** Conjunto por par: la línea; el servidor reparte al motor y a la bomba (backend V61). */
    @SerializedName("subsistemaId") val subsistemaId: Long? = null,
    /**
     * Backend V68: false = solo se calificó. Donde se pide el estado va siempre explícito (true o false): al editar,
     * el servidor toma null como «este cliente no conoce el campo» y conserva lo guardado.
     */
    @SerializedName("intervenido") val intervenido: Boolean? = null,
    /** Conjunto por par: en qué se trabajó de la línea, MOTOR, BOMBA o AMBOS; null = los dos. */
    @SerializedName("parte") val parte: String? = null
)

/** Espejo de MedidaValorRequest: número como texto, «SI» / «NO» o el texto exacto de la opción. */
data class MedidaValorDto(
    @SerializedName("medidaId") val medidaId: Long,
    @SerializedName("valor") val valor: String
)

/**
 * Espejo de RepuestoVisitaRequest: va repuestoId, elementoCompleto o repuestoOtro. En un elemento escrito a mano
 * («Otro elemento») elementoId va null y [elementoOtro] lleva su texto.
 */
data class RepuestoVisitaDto(
    @SerializedName("equipoId") val equipoId: Long? = null,
    @SerializedName("conjuntoId") val conjuntoId: Long,
    @SerializedName("elementoId") val elementoId: Long?,
    @SerializedName("repuestoId") val repuestoId: Long? = null,
    @SerializedName("elementoCompleto") val elementoCompleto: Boolean? = null,
    @SerializedName("repuestoOtro") val repuestoOtro: String? = null,
    @SerializedName("cantidad") val cantidad: java.math.BigDecimal,
    /** Conjunto por par: la línea donde se cambió (backend V61). */
    @SerializedName("subsistemaId") val subsistemaId: Long? = null,
    /** El texto del «Otro elemento» donde se cambió, cuando elementoId es null. */
    @SerializedName("elementoOtro") val elementoOtro: String? = null
)

/** Espejo de LecturaHorasRequest. Sin equipo y con [conjuntoId]: el motor de la línea que la visita marcó (o creó) ahí. */
data class LecturaHorasDto(
    @SerializedName("equipoId") val equipoId: Long?,
    @SerializedName("horas") val horas: Int,
    @SerializedName("conjuntoId") val conjuntoId: Long? = null
)

/** Espejo de ElementoOtroRequest del backend. */
data class ElementoOtroDto(
    @SerializedName("conjuntoId") val conjuntoId: Long,
    @SerializedName("texto") val texto: String,
    @SerializedName("equipoId") val equipoId: Long? = null,
    /** Backend V61: cómo quedó, y en un conjunto por par a qué va (MOTOR, BOMBA o AMBOS) y la línea. */
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("destino") val destino: String? = null,
    @SerializedName("subsistemaId") val subsistemaId: Long? = null,
    @SerializedName("parte") val parte: String? = null
)

fun com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado.toDto() =
    ElementoMarcadoDto(
        conjuntoId = conjuntoId, elementoId = elementoId, detalle = detalle, equipoId = equipoId,
        conHallazgo = conHallazgo.takeIf { it }, hallazgoDetalle = hallazgoDetalle.takeIf { conHallazgo },
        critico = critico.takeIf { it },
        // Vacío = no se midió: no se manda.
        medidas = medidas.filter { it.valor.isNotBlank() }.map { MedidaValorDto(it.medidaId, it.valor.trim()) }.takeIf { it.isNotEmpty() },
        estado = estado, subsistemaId = subsistemaId, intervenido = intervenido,
        parte = parte
    )

fun com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro.toDto() =
    ElementoOtroDto(
        conjuntoId = conjuntoId, texto = texto, equipoId = equipoId, estado = estado, destino = destino,
        subsistemaId = subsistemaId, parte = parte
    )

fun com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado.toDto() = RepuestoVisitaDto(
    equipoId = equipoId,
    conjuntoId = conjuntoId,
    elementoId = elementoId,
    repuestoId = repuestoId,
    elementoCompleto = elementoCompleto.takeIf { it },
    repuestoOtro = repuestoOtro?.trim()?.takeIf { it.isNotEmpty() },
    cantidad = java.math.BigDecimal(cantidad.coerceAtLeast(1)),
    subsistemaId = subsistemaId,
    elementoOtro = elementoOtro?.trim()?.takeIf { it.isNotEmpty() && elementoId == null }
)

fun com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras.toDto() =
    LecturaHorasDto(equipoId = equipoId, horas = horas, conjuntoId = conjuntoId.takeIf { equipoId == null })
