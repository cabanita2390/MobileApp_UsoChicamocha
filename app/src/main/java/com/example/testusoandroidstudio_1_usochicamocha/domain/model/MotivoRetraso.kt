package com.example.testusoandroidstudio_1_usochicamocha.domain.model

/**
 * Por qué no se hizo a tiempo una cita vencida («Faltaron repuestos o materiales»…). Lo define la web
 * (GET /substation/motivos-retraso); el teléfono guarda solo los activos, por [orden].
 */
data class MotivoRetraso(
    val id: Long,
    val nombre: String,
    val orden: Int
)
