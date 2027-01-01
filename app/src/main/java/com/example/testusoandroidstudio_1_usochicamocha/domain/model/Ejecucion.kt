package com.example.testusoandroidstudio_1_usochicamocha.domain.model

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.marcasAJson
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.otrosAJson
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.lecturasAJson
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosAJson

/**
 * Ejecución de mantenimiento civil de subestaciones en la capa de Dominio — el objeto
 * "limpio" que usan ViewModel/UI, análogo a Form pero para el módulo Subestaciones.
 */
data class Ejecucion(
    val localId: Int = 0,
    val serverId: Long? = null,
    val uuidCliente: String,
    val fecha: String,
    val mesEjecucion: Int,
    val semanaEjecucion: Int,
    val estacionId: Long,
    val estacionNombre: String,
    val tipoMantenimiento: String,
    val tipoActividad: String,
    val actividadId: Long? = null,
    val actividadNombre: String? = null,
    val programacionId: Long? = null,
    val esProgramada: Boolean,
    val motivoNoCatalogado: String? = null,
    val resultado: String,
    val observaciones: String,
    val descripcionLibre: String? = null,
    val isSynced: Boolean = false,
    val isSyncing: Boolean = false,
    val syncFallido: Boolean = false,
    /** Solo poblado por `SubestacionRepository.getEjecucionesCola()` (para el detalle de la Cola) — 0 en el resto de usos. */
    val fotosCount: Int = 0,
    /** Ídem `fotosCount`: cuántas de esas fotos ya confirmó el servidor. */
    val fotosSincronizadas: Int = 0,
    /** Fotos cuyo archivo ya no existe en el equipo: hay que tomarlas de nuevo o descartarlas. */
    val fotosPerdidas: Int = 0,
    /** Registro pendiente de otro usuario: se envía cuando él vuelva a iniciar sesión. */
    val deOtroUsuario: Boolean = false,
    /** Orden de trabajo (OT-EB) que este registro ejecuta; null en citas y registros libres. */
    val ordenId: Long? = null,
    /** Código de la disciplina del registro (CIVIL, ELECTRICO). */
    val disciplina: String = "CIVIL",
    /** Eléctrico: conjuntos y elementos marcados en «¿Qué se intervino?», y sus textos de "Otro". */
    val conjuntoIds: List<Long> = emptyList(),
    val elementoIds: List<Long> = emptyList(),
    val conjuntoOtro: String? = null,
    val elementoOtro: String? = null,
    /** Elementos marcados, cada uno con su conjunto (en vez de [elementoIds], que queda para la cola vieja). */
    val elementosMarcados: List<ElementoMarcado> = emptyList(),
    val elementosOtros: List<ElementoOtro> = emptyList(),
    /** Hoja de vida: repuestos cambiados y horas leídas (vacíos si no hubo o la disciplina no los usa). */
    val repuestos: List<RepuestoCambiado> = emptyList(),
    val lecturasHoras: List<LecturaHoras> = emptyList(),
    /** El servidor rechazó el registro (4xx): no se reintenta solo. [errorServidor] dice por qué. */
    val rechazado: Boolean = false,
    val errorServidor: String? = null,
    /** Cita vencida: motivo del catálogo, o null con el texto de «Otro motivo» en [motivoRetrasoDetalle]. */
    val motivoRetrasoId: Long? = null,
    val motivoRetrasoDetalle: String? = null,
    /** «¿Otro componente crítico?» escrito (backend V61); null = nada. */
    val criticoOtro: String? = null,
    /** El servidor la guardó sin enlazarla a la cita (ver EjecucionEntity.avisoCita); null = sin aviso. */
    val avisoCita: String? = null
)

fun Ejecucion.toEntity(): EjecucionEntity {
    return EjecucionEntity(
        localId = localId,
        serverId = serverId,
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
        programacionId = programacionId,
        esProgramada = esProgramada,
        motivoNoCatalogado = motivoNoCatalogado,
        resultado = resultado,
        observaciones = observaciones,
        descripcionLibre = descripcionLibre,
        isSynced = isSynced,
        isSyncing = isSyncing,
        syncFallido = syncFallido,
        ordenId = ordenId,
        disciplina = disciplina,
        conjuntoIds = conjuntoIds.joinToString(","),
        elementoIds = elementoIds.joinToString(","),
        conjuntoOtro = conjuntoOtro,
        elementoOtro = elementoOtro,
        elementosMarcadosJson = marcasAJson(elementosMarcados),
        elementosOtrosJson = otrosAJson(elementosOtros),
        repuestosJson = repuestosAJson(repuestos),
        lecturasHorasJson = lecturasAJson(lecturasHoras),
        motivoRetrasoId = motivoRetrasoId,
        motivoRetrasoDetalle = motivoRetrasoDetalle,
        criticoOtro = criticoOtro,
        avisoCita = avisoCita
    )
}
