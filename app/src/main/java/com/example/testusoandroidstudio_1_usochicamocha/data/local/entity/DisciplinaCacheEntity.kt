package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina

/** Disciplinas y sus características (GET /substation/disciplinas), para trabajar sin señal. */
@Entity(tableName = "mant_disciplina_cache")
data class DisciplinaCacheEntity(
    @PrimaryKey val codigo: String,
    val nombre: String,
    val sigla: String,
    val orden: Int,
    val capturaMovil: Boolean,
    val conjuntos: String,
    val usaElementos: Boolean,
    val usaEquipos: Boolean,
    val usaControles: Boolean,
    /** Backend V55: la visita tiene el paso «Repuestos». */
    @ColumnInfo(defaultValue = "0") val usaRepuestos: Boolean = false,
    /** Backend V59 (Room 62): el paso Resultado pregunta por componentes críticos. */
    @ColumnInfo(defaultValue = "0") val usaCriticos: Boolean = false,
    /** Backend V61 (Room 66): cada elemento marcado dice cómo quedó. */
    @ColumnInfo(defaultValue = "0") val usaEstado: Boolean = false
)

fun DisciplinaCacheEntity.toDomain() = Disciplina(
    codigo = codigo, nombre = nombre, sigla = sigla, orden = orden, capturaMovil = capturaMovil,
    conjuntos = conjuntos, usaElementos = usaElementos, usaEquipos = usaEquipos, usaControles = usaControles,
    usaRepuestos = usaRepuestos, usaCriticos = usaCriticos, usaEstado = usaEstado
)
