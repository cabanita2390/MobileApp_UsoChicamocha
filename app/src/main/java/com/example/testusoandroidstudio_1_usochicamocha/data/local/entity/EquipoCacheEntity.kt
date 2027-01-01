package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo

/**
 * Equipos de cada estación (GET /substation/equipos, backend V55), para preguntar «¿Cuál motor?» y
 * mostrar la última lectura de horas sin señal. Un equipo compartido entre disciplinas va una sola vez.
 */
@Entity(tableName = "mant_equipo_cache")
data class EquipoCacheEntity(
    @PrimaryKey val id: Long,
    val estacionId: Long,
    val conjuntoId: Long,
    val nombre: String,
    val llevaHoras: Boolean,
    val orden: Int,
    val ultimaLecturaHoras: Int? = null,
    val ultimaLecturaFecha: String? = null,
    /**
     * Todos los conjuntos donde aparece, separados por coma (D10, Room 62): el mismo motor en «Motores» de
     * Eléctrico y en «Motor» de Electromecánico. "" = caché anterior: solo el de origen ([conjuntoId]).
     */
    @ColumnInfo(defaultValue = "") val conjuntoIds: String = "",
    /** Subsistema o línea de bombeo (D12, Room 62); null si no es de una línea. */
    val subsistemaId: Long? = null,
    val subsistemaNombre: String? = null,
    /** Backend V61 (Room 66): MOTOR o BOMBA en el par de su línea, o VALVULA de la línea (V68); null si no es de una línea. */
    val rolPar: String? = null,
    /** Backend V61/V74 (Room 72): su tipo de equipo, la plantilla de lo que se le pregunta; null = sin tipo. */
    val tipoEquipoId: Long? = null,
    /** Backend V74 (Room 72): componentes de su tipo que no tiene, separados por coma ("" = tiene todos). */
    @ColumnInfo(defaultValue = "") val componentesQuitados: String = ""
)

fun EquipoCacheEntity.toDomain() = EquipoCatalogo(
    id = id, estacionId = estacionId, conjuntoId = conjuntoId, nombre = nombre, llevaHoras = llevaHoras,
    orden = orden, ultimaLecturaHoras = ultimaLecturaHoras, ultimaLecturaFecha = ultimaLecturaFecha,
    conjuntoIds = idsDeCsv(conjuntoIds), subsistemaId = subsistemaId, subsistemaNombre = subsistemaNombre,
    rolPar = rolPar, tipoEquipoId = tipoEquipoId, componentesQuitados = idsDeCsv(componentesQuitados).toSet()
)
