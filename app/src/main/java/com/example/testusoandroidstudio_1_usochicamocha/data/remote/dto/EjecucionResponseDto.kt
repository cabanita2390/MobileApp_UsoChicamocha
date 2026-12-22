package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionNoProgramadaCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EdicionDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EvidenciaDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemRef
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoDetalle
import com.google.gson.annotations.SerializedName

data class EvidenciaSubestacionDto(
    @SerializedName("id") val id: Long,
    @SerializedName("rutaArchivo") val rutaArchivo: String,
    @SerializedName("nombreOriginal") val nombreOriginal: String,
    @SerializedName("subidoEn") val subidoEn: String?
)

data class EdicionSubestacionDto(
    @SerializedName("usuario") val usuario: String,
    @SerializedName("motivo") val motivo: String,
    @SerializedName("editadoEn") val editadoEn: String?
)

/** Espejo exacto de EjecucionResponse del backend. */
data class EjecucionResponseDto(
    @SerializedName("id") val id: Long,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("mesEjecucion") val mesEjecucion: Int,
    @SerializedName("semanaEjecucion") val semanaEjecucion: Int,
    @SerializedName("estacionId") val estacionId: Long,
    @SerializedName("estacionNombre") val estacionNombre: String,
    @SerializedName("disciplina") val disciplina: String,
    @SerializedName("tipoMantenimiento") val tipoMantenimiento: String,
    @SerializedName("tipoActividad") val tipoActividad: String,
    @SerializedName("actividadId") val actividadId: Long?,
    @SerializedName("actividadNombre") val actividadNombre: String?,
    @SerializedName("esProgramada") val esProgramada: Boolean,
    @SerializedName("motivoNoCatalogado") val motivoNoCatalogado: String?,
    @SerializedName("resultado") val resultado: String,
    @SerializedName("observaciones") val observaciones: String,
    @SerializedName("descripcionLibre") val descripcionLibre: String?,
    @SerializedName("responsable") val responsable: String,
    @SerializedName("uuidCliente") val uuidCliente: String,
    @SerializedName("evidencias") val evidencias: List<EvidenciaSubestacionDto>,
    @SerializedName("evidenciaPendiente") val evidenciaPendiente: Boolean,
    @SerializedName("ediciones") val ediciones: List<EdicionSubestacionDto>,
    /** Orden de trabajo (OT-EB) que esta visita ejecutó; null en citas e imprevistos. */
    @SerializedName("orden") val orden: OrdenRefDto? = null,
    // Eléctrico. Nulos en respuestas de backends anteriores y en detalles ya cacheados (Gson no usa los default).
    @SerializedName("conjuntos") val conjuntos: List<ItemRefDto>? = null,
    @SerializedName("elementos") val elementos: List<ItemRefDto>? = null,
    @SerializedName("conjuntoOtro") val conjuntoOtro: String? = null,
    @SerializedName("elementoOtro") val elementoOtro: String? = null,
    // Hoja de vida (backend V55). Nulos en backends anteriores y detalles ya cacheados.
    @SerializedName("repuestos") val repuestos: List<RepuestoVisitaResponseDto>? = null,
    @SerializedName("lecturasHoras") val lecturasHoras: List<LecturaHorasResponseDto>? = null,
    /** Cita vencida: motivo del catálogo (id y nombre) o el texto de «Otro motivo». Nulos si no hubo retraso. */
    @SerializedName("motivoRetrasoId") val motivoRetrasoId: Long? = null,
    @SerializedName("motivoRetraso") val motivoRetraso: String? = null,
    @SerializedName("motivoRetrasoDetalle") val motivoRetrasoDetalle: String? = null,
    /** Backend V61: «¿Otro componente crítico?» escrito; null si nada. */
    @SerializedName("criticoOtro") val criticoOtro: String? = null,
    /** Cita del cronograma que quedó cumplida con esta visita; null si se guardó sin cita. */
    @SerializedName("programacionId") val programacionId: Long? = null,
    /** Versión de la visita (backend V66): se devuelve al editar; null en backends anteriores. */
    @SerializedName("version") val version: Int? = null
)

data class ItemRefDto(
    @SerializedName("id") val id: Long,
    @SerializedName("nombre") val nombre: String,
    /** Solo elementos (backend V54): conjunto donde se trabajó; null = "sin conjunto". */
    @SerializedName("conjuntoId") val conjuntoId: Long? = null,
    @SerializedName("detalle") val detalle: String? = null,
    /** Solo elementos (backend V55): equipo donde se trabajó. */
    @SerializedName("equipoId") val equipoId: Long? = null,
    @SerializedName("equipoNombre") val equipoNombre: String? = null,
    /** Solo elementos (backend V57): aquí se encontró el problema de la visita. */
    @SerializedName("conHallazgo") val conHallazgo: Boolean? = null,
    @SerializedName("hallazgoDetalle") val hallazgoDetalle: String? = null,
    /** Solo elementos (backend V59): componente crítico y lo medido. */
    @SerializedName("critico") val critico: Boolean? = null,
    @SerializedName("medidas") val medidas: List<MedidaValorResponseDto>? = null,
    /** Solo elementos (backend V61): BUENO, REGULAR o MALO; null si no se dijo. */
    @SerializedName("estado") val estado: String? = null,
    /** Backend V68: false = solo se calificó; null (backend anterior o detalle ya cacheado) = se trabajó. */
    @SerializedName("intervenido") val intervenido: Boolean? = null
)

/** Espejo de MedidaValorResponse: valor normalizado («0.12», «SI» / «NO», texto de la opción). */
data class MedidaValorResponseDto(
    @SerializedName("medidaId") val medidaId: Long?,
    @SerializedName("nombre") val nombre: String?,
    @SerializedName("unidad") val unidad: String? = null,
    @SerializedName("valor") val valor: String?,
    /** Grupo de la medida al registrarla («Antes de alinear», backend V61); null = sin grupo. */
    @SerializedName("grupo") val grupo: String? = null
)

/** Las medidas que traen id y valor (detalles cacheados antes de V59 no traen la lista: Gson la deja en null). */
internal fun ItemRefDto.medidasValidas(): List<MedidaValorResponseDto> =
    (medidas as List<MedidaValorResponseDto?>?).orEmpty().filterNotNull().filter { it.medidaId != null && !it.valor.isNullOrBlank() }

/** Espejo de RepuestoVisitaResponse. */
data class RepuestoVisitaResponseDto(
    @SerializedName("equipoId") val equipoId: Long? = null,
    @SerializedName("equipoNombre") val equipoNombre: String? = null,
    @SerializedName("conjuntoId") val conjuntoId: Long? = null,
    @SerializedName("conjuntoNombre") val conjuntoNombre: String? = null,
    @SerializedName("elementoId") val elementoId: Long,
    @SerializedName("elementoNombre") val elementoNombre: String,
    @SerializedName("elementoCompleto") val elementoCompleto: Boolean? = null,
    @SerializedName("repuestoId") val repuestoId: Long? = null,
    @SerializedName("repuestoNombre") val repuestoNombre: String,
    @SerializedName("porRevisar") val porRevisar: Boolean? = null,
    @SerializedName("cantidad") val cantidad: Double? = null,
    @SerializedName("unidad") val unidad: String? = null,
    @SerializedName("proximoCambioFecha") val proximoCambioFecha: String? = null,
    @SerializedName("proximoCambioHoras") val proximoCambioHoras: Int? = null
)

/** Espejo de LecturaHorasResponse. */
data class LecturaHorasResponseDto(
    @SerializedName("equipoId") val equipoId: Long,
    @SerializedName("equipoNombre") val equipoNombre: String,
    @SerializedName("horas") val horas: Int,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("sospechosa") val sospechosa: Boolean? = null
)

data class OrdenRefDto(
    @SerializedName("id") val id: Long,
    @SerializedName("consecutivo") val consecutivo: String,
    @SerializedName("estado") val estado: String
)

/** Usado tras un POST/GET por uuid: refleja el resultado ya confirmado por el servidor en la fila local. */
fun EjecucionResponseDto.toEntity(localId: Int): EjecucionEntity {
    return EjecucionEntity(
        localId = localId,
        serverId = id,
        uuidCliente = uuidCliente,
        fecha = fecha,
        mesEjecucion = mesEjecucion,
        semanaEjecucion = semanaEjecucion,
        estacionId = estacionId,
        estacionNombre = estacionNombre,
        tipoMantenimiento = tipoMantenimiento,
        tipoActividad = tipoActividad,
        actividadId = actividadId,
        actividadNombre = actividadNombre,
        programacionId = null,
        esProgramada = esProgramada,
        motivoNoCatalogado = motivoNoCatalogado,
        resultado = resultado,
        observaciones = observaciones,
        descripcionLibre = descripcionLibre,
        isSynced = true,
        isSyncing = false,
        disciplina = disciplina,
        conjuntoIds = conjuntos.orEmpty().joinToString(",") { it.id.toString() },
        elementoIds = elementos.orEmpty().filter { it.conjuntoId == null }.joinToString(",") { it.id.toString() },
        conjuntoOtro = conjuntoOtro,
        elementoOtro = elementoOtro,
        elementosMarcadosJson = com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.marcasAJson(
            elementos.orEmpty().mapNotNull { e ->
                e.conjuntoId?.let {
                    com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado(
                        it, e.id, e.detalle, e.equipoId, conHallazgo = e.conHallazgo == true, hallazgoDetalle = e.hallazgoDetalle,
                        critico = e.critico == true, medidas = e.medidasValidas().map { m ->
                            com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor(m.medidaId!!, m.valor!!)
                        },
                        estado = e.estado, intervenido = e.intervenido
                    )
                }
            }
        ),
        repuestosJson = com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosAJson(
            repuestos.orEmpty().map { r ->
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado(
                    equipoId = r.equipoId, conjuntoId = r.conjuntoId ?: 0L, elementoId = r.elementoId,
                    repuestoId = r.repuestoId, elementoCompleto = r.elementoCompleto == true,
                    cantidad = (r.cantidad ?: 1.0).toInt().coerceAtLeast(1), nombre = r.repuestoNombre,
                    unidad = r.unidad ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO,
                    proximoCambioFecha = r.proximoCambioFecha
                )
            }
        ),
        lecturasHorasJson = com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.lecturasAJson(
            lecturasHoras.orEmpty().map { com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(it.equipoId, it.horas) }
        ),
        motivoRetrasoId = motivoRetrasoId,
        motivoRetrasoDetalle = motivoRetrasoDetalle,
        criticoOtro = criticoOtro?.takeIf { it.isNotBlank() }
    )
}

fun EjecucionResponseDto.toDomain(): EjecucionDetalle {
    return EjecucionDetalle(
        id = id,
        fecha = fecha,
        mesEjecucion = mesEjecucion,
        semanaEjecucion = semanaEjecucion,
        estacionId = estacionId,
        estacionNombre = estacionNombre,
        disciplina = disciplina,
        tipoMantenimiento = tipoMantenimiento,
        tipoActividad = tipoActividad,
        actividadId = actividadId,
        actividadNombre = actividadNombre,
        esProgramada = esProgramada,
        motivoNoCatalogado = motivoNoCatalogado,
        resultado = resultado,
        observaciones = observaciones,
        descripcionLibre = descripcionLibre,
        responsable = responsable,
        uuidCliente = uuidCliente,
        evidencias = evidencias.map { EvidenciaDetalle(it.id, it.rutaArchivo, it.nombreOriginal, it.subidoEn) },
        evidenciaPendiente = evidenciaPendiente,
        ediciones = ediciones.map { EdicionDetalle(it.usuario, it.motivo, it.editadoEn) },
        deOrden = orden != null,
        conjuntos = conjuntos.orEmpty().map { ItemRef(it.id, it.nombre) },
        elementos = elementos.orEmpty().map {
            ItemRef(
                it.id, it.nombre, it.conjuntoId, it.detalle, it.equipoId, it.equipoNombre, it.conHallazgo == true, it.hallazgoDetalle,
                critico = it.critico == true,
                medidas = it.medidasValidas().map { m -> MedidaDetalle(m.medidaId!!, m.nombre?.takeIf { n -> n.isNotBlank() } ?: "Medida", m.unidad, m.valor!!, m.grupo?.takeIf { g -> g.isNotBlank() }) },
                estado = it.estado?.trim()?.uppercase()?.takeIf { e -> e.isNotEmpty() },
                intervenido = it.intervenido != false
            )
        },
        conjuntoOtro = conjuntoOtro,
        elementoOtro = elementoOtro,
        repuestos = repuestos.orEmpty().map { r ->
            RepuestoDetalle(
                equipoId = r.equipoId, equipoNombre = r.equipoNombre, conjuntoId = r.conjuntoId, conjuntoNombre = r.conjuntoNombre,
                elementoId = r.elementoId, elementoNombre = r.elementoNombre, elementoCompleto = r.elementoCompleto == true,
                repuestoId = r.repuestoId, repuestoNombre = r.repuestoNombre, porRevisar = r.porRevisar == true,
                cantidad = r.cantidad ?: 1.0, unidad = r.unidad ?: "unidad",
                proximoCambioFecha = r.proximoCambioFecha, proximoCambioHoras = r.proximoCambioHoras
            )
        },
        lecturasHoras = lecturasHoras.orEmpty().map { LecturaDetalle(it.equipoId, it.equipoNombre, it.horas, it.sospechosa == true) },
        motivoRetrasoId = motivoRetrasoId,
        motivoRetraso = motivoRetraso?.takeIf { it.isNotBlank() },
        motivoRetrasoDetalle = motivoRetrasoDetalle?.takeIf { it.isNotBlank() },
        criticoOtro = criticoOtro?.takeIf { it.isNotBlank() },
        version = version
    )
}

/**
 * Para el caché de "Realizadas" (ver EjecucionNoProgramadaCacheEntity): `anio` se deriva de
 * `fecha` (formato ISO "yyyy-MM-dd" del backend) porque EjecucionResponse no trae un campo
 * de año explícito; `mes` usa `mesEjecucion` (el campo pensado para "en qué mes cuenta" un
 * registro tardío, igual que en CumplimientoDto). El nombre a mostrar prioriza la actividad
 * del catálogo y cae a la descripción libre cuando no vino de una cita/catálogo.
 */
fun EjecucionResponseDto.toNoProgramadaCacheEntity(): EjecucionNoProgramadaCacheEntity {
    return EjecucionNoProgramadaCacheEntity(
        ejecucionId = id,
        anio = fecha.substring(0, 4).toInt(),
        mes = mesEjecucion,
        estacionId = estacionId,
        estacionNombre = estacionNombre,
        actividadNombre = actividadNombre ?: descripcionLibre ?: "Actividad no catalogada",
        disciplina = disciplina
    )
}
