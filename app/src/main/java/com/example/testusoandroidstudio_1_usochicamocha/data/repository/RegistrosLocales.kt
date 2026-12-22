package com.example.testusoandroidstudio_1_usochicamocha.data.repository

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada

/**
 * Marca como cumplidas las citas que ya tienen un registro hecho en este equipo, aunque el
 * servidor todavía no lo sepa (registro en cola, o enviado pero sin refrescar el caché).
 * Una cita que el servidor ya da por cumplida no se toca. Un registro que el servidor rechazó o que
 * el técnico descartó no la cumple; si solo hay rechazados, la cita queda marcada [CitaProgramada.noEnviada].
 */
internal fun marcarRegistrosLocales(
    citas: List<CitaProgramada>,
    locales: List<EjecucionEntity>
): List<CitaProgramada> {
    if (locales.isEmpty()) return citas
    val vigentes = locales.filter { !it.descartado }
    val porCita = vigentes.filter { !it.rechazado }.groupBy { it.programacionId }
    val rechazadas = vigentes.filter { it.rechazado }.mapNotNull { it.programacionId }.toSet()
    return citas.map { cita ->
        val propios = porCita[cita.programacionId]
        if (cita.cumple) {
            // Solo se le suma la fecha, y solo si el servidor ya tiene la visita de este teléfono.
            val fecha = propios?.filter { it.serverId != null }?.maxOfOrNull { it.fecha }
            if (fecha == null) cita else cita.copy(fechaEjecucion = fecha)
        } else if (propios.isNullOrEmpty()) {
            if (cita.programacionId in rechazadas) cita.copy(noEnviada = true) else cita
        } else {
            val serverId = propios.firstNotNullOfOrNull { it.serverId }
            cita.copy(
                cumple = true,
                ejecutado = maxOf(cita.ejecutado, propios.size),
                ejecucionId = serverId,
                enCola = serverId == null,
                fechaEjecucion = propios.maxOf { it.fecha }
            )
        }
    }
}
