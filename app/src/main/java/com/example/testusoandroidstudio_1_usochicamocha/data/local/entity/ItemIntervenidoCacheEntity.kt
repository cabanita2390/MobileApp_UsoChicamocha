package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido

/**
 * Conjuntos y elementos de «¿Qué se intervino?» (Eléctrico), cacheados para registrar sin señal.
 * Una sola tabla para los dos catálogos: [tipo] es CONJUNTO o ELEMENTO (los ids se repiten entre ellos).
 */
@Entity(tableName = "mant_intervenido_cache", primaryKeys = ["tipo", "id"])
data class ItemIntervenidoCacheEntity(
    val tipo: String,
    val id: Long,
    val nombre: String,
    val disciplina: String,
    /** Solo conjuntos: código del ícono elegido en la web; null = genérico. */
    val icono: String? = null,
    /** Solo conjuntos (backend V55): varios equipos por estación y si llevan horas. */
    @ColumnInfo(defaultValue = "0") val variosEquipos: Boolean = false,
    @ColumnInfo(defaultValue = "0") val llevaHoras: Boolean = false,
    /** Solo conjuntos (backend V61, Room 66): por par motor-bomba, se marca por línea. */
    @ColumnInfo(defaultValue = "0") val esPar: Boolean = false,
    /** Solo conjuntos (backend V74, Room 72): tipo de los equipos que nacen con la primera visita; null = ninguno. */
    val tipoEquipoId: Long? = null,
    /** Solo conjuntos por par (backend V74, Room 72): tipo de la bomba de la línea nueva; tipoEquipoId es el del motor. */
    val tipoEquipoBombaId: Long? = null
)

fun ItemIntervenidoCacheEntity.toDomain() = ItemIntervenido(
    id = id, nombre = nombre, disciplina = disciplina, tipo = tipo, icono = icono,
    variosEquipos = variosEquipos, llevaHoras = llevaHoras, esPar = esPar, tipoEquipoId = tipoEquipoId,
    tipoEquipoBombaId = tipoEquipoBombaId
)
