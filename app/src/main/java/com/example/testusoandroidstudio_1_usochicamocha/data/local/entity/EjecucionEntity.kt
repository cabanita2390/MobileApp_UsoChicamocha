package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado

@Entity(tableName = "pending_mant_ejecucion")
data class EjecucionEntity(
    @PrimaryKey(autoGenerate = true) val localId: Int = 0,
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
    var isSynced: Boolean = false,
    var isSyncing: Boolean = false,
    var syncFallido: Boolean = false,
    /** Usuario que hizo el registro (ver PropietarioColas); null = de la sesión actual. */
    val propietarioId: Long? = null,
    /** Orden de trabajo (OT-EB) que este registro ejecuta; null en citas y registros libres. */
    val ordenId: Long? = null,
    /** Disciplina del registro; los encolados antes de Eléctrico quedan en CIVIL. */
    @ColumnInfo(defaultValue = "CIVIL") val disciplina: String = "CIVIL",
    /** Eléctrico: ids marcados en «¿Qué se intervino?», separados por coma ("" = ninguno). */
    @ColumnInfo(defaultValue = "") val conjuntoIds: String = "",
    @ColumnInfo(defaultValue = "") val elementoIds: String = "",
    val conjuntoOtro: String? = null,
    val elementoOtro: String? = null,
    /** Elementos marcados con su conjunto, en JSON ("" = ninguno o registro anterior a Room 58). */
    @ColumnInfo(defaultValue = "") val elementosMarcadosJson: String = "",
    /** "Otro" por conjunto, en JSON ("" = ninguno). */
    @ColumnInfo(defaultValue = "") val elementosOtrosJson: String = "",
    /** Repuestos cambiados, en JSON ("" = ninguno o registro anterior a Room 59). */
    @ColumnInfo(defaultValue = "") val repuestosJson: String = "",
    /** Horas leídas por equipo, en JSON ("" = ninguna). */
    @ColumnInfo(defaultValue = "") val lecturasHorasJson: String = "",
    /** Motivo con el que el servidor rechazó el registro (null = no lo ha rechazado). */
    val errorServidor: String? = null,
    /** El servidor lo rechazó (4xx): ya no se reintenta solo; la Cola deja reintentarlo o descartarlo. */
    @ColumnInfo(defaultValue = "0") val rechazado: Boolean = false,
    /** El técnico lo descartó desde la Cola: ya no se envía ni se muestra (borrado lógico, nunca DELETE). */
    @ColumnInfo(defaultValue = "0") val descartado: Boolean = false,
    /** Cita vencida (Room 65): motivo del catálogo, o null con el texto de «Otro motivo» en [motivoRetrasoDetalle]. */
    val motivoRetrasoId: Long? = null,
    val motivoRetrasoDetalle: String? = null,
    /** «¿Otro componente crítico?» escrito (backend V61, Room 66); null = nada. */
    val criticoOtro: String? = null,
    /**
     * Room 70 (auditoría S-04): el servidor guardó la visita pero NO la enlazó a la cita (ya la había
     * registrado otra persona o no coincidía). Queda en la Cola con este aviso hasta «Entendido».
     */
    val avisoCita: String? = null
)

private val gsonMarcas = com.google.gson.Gson()

fun marcasAJson(marcas: List<ElementoMarcado>): String = if (marcas.isEmpty()) "" else gsonMarcas.toJson(marcas)

fun otrosAJson(otros: List<ElementoOtro>): String = if (otros.isEmpty()) "" else gsonMarcas.toJson(otros)

// Lo encolado antes de Room 62 no trae "medidas" (Gson la deja en null aunque el tipo diga que no) ni
// "critico" (queda en false): se completa aquí para que la cola vieja se siga enviando igual.
internal fun marcasDeJson(json: String): List<ElementoMarcado> =
    if (json.isBlank()) emptyList()
    else runCatching {
        gsonMarcas.fromJson(json, Array<ElementoMarcado>::class.java).toList().map { m ->
            m.copy(medidas = (m.medidas as List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor>?).orEmpty())
        }
    }.getOrDefault(emptyList())

internal fun otrosDeJson(json: String): List<ElementoOtro> =
    if (json.isBlank()) emptyList()
    else runCatching { gsonMarcas.fromJson(json, Array<ElementoOtro>::class.java).toList() }.getOrDefault(emptyList())

fun repuestosAJson(repuestos: List<RepuestoCambiado>): String = if (repuestos.isEmpty()) "" else gsonMarcas.toJson(repuestos)

fun lecturasAJson(lecturas: List<LecturaHoras>): String = if (lecturas.isEmpty()) "" else gsonMarcas.toJson(lecturas)

// Gson deja en null lo que falta en el JSON (no usa los valores por defecto): se completan aquí.
/**
 * Lo escrito con «Otro» en los repuestos de las visitas en cola, por parte ([claveParteRepuesto]): el servidor
 * todavía no lo tiene como «Por revisar», así que el teléfono lo sugiere mientras tanto. Sin repetir.
 */
internal fun repuestosOtroEnCola(jsons: List<String>): Map<String, List<String>> =
    jsons.flatMap(::repuestosDeJson)
        .mapNotNull { r ->
            // Uno de un «Otro elemento» (sin elementoId) no tiene parte del catálogo donde sugerirse.
            val elementoId = r.elementoId ?: return@mapNotNull null
            r.repuestoOtro?.trim()?.takeIf { it.isNotEmpty() }?.let { com.example.testusoandroidstudio_1_usochicamocha.domain.repository.claveParteRepuesto(r.conjuntoId, elementoId) to it }
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, textos) -> textos.distinctBy { it.lowercase() } }

internal fun repuestosDeJson(json: String): List<RepuestoCambiado> =
    if (json.isBlank()) emptyList()
    else runCatching {
        gsonMarcas.fromJson(json, Array<RepuestoCambiado>::class.java).toList().map { r ->
            r.copy(
                nombre = (r.nombre as String?) ?: "",
                unidad = (r.unidad as String?) ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO
            )
        }
    }.getOrDefault(emptyList())

/** Las horas de una visita guardada en el teléfono, con su fecha (consulta de [com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDao.lecturasHorasFlow]). */
data class LecturasDeVisita(val fecha: String, val lecturasHorasJson: String)

/**
 * Los equipos con la última lectura de horas que de verdad conoce el teléfono: la del servidor (del último sync) o la
 * de una visita guardada aquí, la más reciente por fecha (el mismo día, la mayor). La visita guarda las horas en el
 * equipo del horómetro (la bomba de una línea, en su motor), igual que el servidor llena la de la bomba con la de su
 * motor.
 */
internal fun conLecturasLocales(
    equipos: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo>,
    visitas: List<LecturasDeVisita>
): List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo> {
    if (visitas.isEmpty()) return equipos
    // La de un motor que la visita crea (sin equipo todavía) no se puede ubicar en el teléfono.
    val locales = visitas.flatMap { v -> lecturasDeJson(v.lecturasHorasJson).mapNotNull { l -> l.equipoId?.let { Triple(it, v.fecha.take(10), l.horas) } } }
        .groupBy { it.first }
        .mapValues { (_, l) -> l.maxWith(compareBy({ it.second }, { it.third })) }
    if (locales.isEmpty()) return equipos
    return equipos.map { e ->
        val (_, fecha, horas) = locales[com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura.equipoDeHoras(e, equipos).id]
            ?: return@map e
        val delServidor = e.ultimaLecturaHoras
        val fechaServidor = e.ultimaLecturaFecha?.take(10)
        val esMasReciente = delServidor == null || fechaServidor == null || fecha > fechaServidor ||
            (fecha == fechaServidor && horas > delServidor)
        if (esMasReciente) e.copy(ultimaLecturaHoras = horas, ultimaLecturaFecha = fecha) else e
    }
}

internal fun lecturasDeJson(json: String): List<LecturaHoras> =
    if (json.isBlank()) emptyList()
    else runCatching { gsonMarcas.fromJson(json, Array<LecturaHoras>::class.java).toList() }.getOrDefault(emptyList())

/** "3,7,12" → [3, 7, 12]; "" → []. */
internal fun idsDeCsv(csv: String): List<Long> = csv.split(',').mapNotNull { it.trim().toLongOrNull() }

fun EjecucionEntity.toDomain(): Ejecucion {
    return Ejecucion(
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
        conjuntoIds = idsDeCsv(conjuntoIds),
        elementoIds = idsDeCsv(elementoIds),
        conjuntoOtro = conjuntoOtro,
        elementoOtro = elementoOtro,
        elementosMarcados = marcasDeJson(elementosMarcadosJson),
        elementosOtros = otrosDeJson(elementosOtrosJson),
        repuestos = repuestosDeJson(repuestosJson),
        lecturasHoras = lecturasDeJson(lecturasHorasJson),
        errorServidor = errorServidor,
        rechazado = rechazado,
        motivoRetrasoId = motivoRetrasoId,
        motivoRetrasoDetalle = motivoRetrasoDetalle,
        criticoOtro = criticoOtro,
        avisoCita = avisoCita
    )
}
