package com.example.testusoandroidstudio_1_usochicamocha.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * Lo que tiene adentro cada conjunto de «¿Qué se intervino?» (backend V54), cacheado para registrar
 * sin señal: el conjunto es la caja y estos son su contenido. El mismo elemento puede estar en varios
 * conjuntos ("Fusibles" en el Transformador y en la Subestación).
 *
 * Backend V74 (Room 72): el mismo elemento puede venir varias veces en un conjunto, una propia ([tipoEquipoId] = 0)
 * y una por cada tipo de equipo cuyos componentes lo traen; cada fila con sus repuestos, medidas y destino. Desde V78
 * (Room 74), también una por cada equipo que lo tiene como pieza solo suya ([equipoId]). Cuál vale para un equipo lo decide
 * `PlantillaCaptura`.
 */
@Entity(tableName = "mant_conjunto_elemento_cache", primaryKeys = ["conjuntoId", "elementoId", "tipoEquipoId", "equipoId"])
data class ConjuntoElementoCacheEntity(
    val conjuntoId: Long,
    val elementoId: Long,
    val nombre: String,
    /** Al marcarlo el operario escribe cómo se encuentra (ej. "Estado físico"). */
    val pideDetalle: Boolean,
    val orden: Int,
    /** Repuestos de este elemento en este conjunto, en JSON ("" = ninguno o caché anterior a Room 59). */
    @ColumnInfo(defaultValue = "") val repuestosJson: String = "",
    /** Cada cuánto se cambia el elemento entero («Se cambió completo», backend V58; Room 60); null si no aplica. */
    val vidaCompletoMeses: Int? = null,
    val vidaCompletoHoras: Int? = null,
    /** Lo que se mide al marcarlo (D13, backend V59; Room 62), en JSON ("" = nada o caché anterior). */
    @ColumnInfo(defaultValue = "") val medidasJson: String = "",
    /** Backend V61 (Room 66), conjunto por par: MOTOR, BOMBA o AMBOS; null = los dos. */
    val destino: String? = null,
    /** Backend V61 (Room 66): se pregunta en su propio paso. */
    @ColumnInfo(defaultValue = "0") val pasoPropio: Boolean = false,
    /** Backend V61 (Room 66): lista de repuestos compartida; null = los suyos. */
    val listaRepuestosId: Long? = null,
    /** Nombre de esa lista («Rodamientos de bombas», Room 68); null = sin lista o caché anterior. */
    val listaRepuestosNombre: String? = null,
    /** Backend: lo compartido de un par que es una sola pieza para el motor y la bomba (Acoplamiento, Room 71). */
    @ColumnInfo(defaultValue = "0") val piezaUnica: Boolean = false,
    /** Backend V74 (Room 72): tipo de equipo de donde viene la fila; 0 = propia del conjunto (la ven todos). */
    @ColumnInfo(defaultValue = "0") val tipoEquipoId: Long = 0,
    /** Backend V74: el componente del tipo (para los componentes que un equipo no tiene); null en las propias. */
    val tipoComponenteId: Long? = null,
    /** Backend V78 (Room 74): pieza solo de este equipo; 0 = del conjunto o de un tipo. */
    @ColumnInfo(defaultValue = "0") val equipoId: Long = 0
)
