package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.nombreMes

/*
 * «¿Por qué no se hizo a tiempo?» al registrar una cita vencida (lógica pura, sin Compose ni Android).
 * Los motivos vienen del catálogo del servidor (mant_motivo_retraso_cache); «Otro motivo» siempre está
 * al final y pide el texto. El servidor no lo exige: lo obligatorio es solo de la pantalla.
 */

/** Largo máximo del texto de «Otro motivo» (lo mismo que acepta el backend). */
const val LARGO_MAXIMO_RETRASO = 300

/** Lo elegido en el bloque: un motivo del catálogo, «Otro motivo» con su texto, o nada todavía. */
data class EleccionRetraso(
    val motivoId: Long? = null,
    val otro: Boolean = false,
    val texto: String = ""
)

/**
 * Lo que dice el botón mientras falta el motivo; null = ya se puede continuar.
 * Sin opción: «Elige por qué se retrasó». «Otro motivo» sin texto (tras trim): «Escribe el motivo».
 */
fun faltaMotivoRetraso(e: EleccionRetraso): String? = when {
    e.otro -> if (e.texto.trim().isEmpty()) "Escribe el motivo" else null
    e.motivoId == null -> "Elige por qué se retrasó"
    else -> null
}

/** Lo que viaja al servidor: (motivoRetrasoId, motivoRetrasoDetalle). Sin elección: (null, null). */
fun motivoRetrasoAEnviar(e: EleccionRetraso): Pair<Long?, String?> = when {
    e.otro -> null to e.texto.trim().take(LARGO_MAXIMO_RETRASO).takeIf { it.isNotEmpty() }
    e.motivoId != null -> e.motivoId to null
    else -> null to null
}

/**
 * «Era para octubre y se está registrando en diciembre.»; si no se sabe el mes programado, «Su fecha ya pasó.».
 */
fun avisoRetraso(mesProgramado: Int?, mesEjecucion: Int): String =
    if (mesProgramado != null && mesProgramado in 1..12) {
        "Era para ${nombreMes(mesProgramado).lowercase()} y se está registrando en ${nombreMes(mesEjecucion).lowercase()}."
    } else {
        "Su fecha ya pasó."
    }

/**
 * Los motivos a ofrecer, por orden. Al editar, si el registro trae un motivo que ya no está en el teléfono
 * (lo desactivaron en la web), se agrega con su nombre para que siga elegido y no se pierda.
 */
fun opcionesRetraso(cache: List<MotivoRetraso>, idActual: Long?, nombreActual: String?): List<MotivoRetraso> {
    val ordenados = cache.sortedWith(compareBy<MotivoRetraso> { it.orden }.thenBy { it.nombre })
    if (idActual == null || nombreActual.isNullOrBlank() || ordenados.any { it.id == idActual }) return ordenados
    return ordenados + MotivoRetraso(idActual, nombreActual, Int.MAX_VALUE)
}

/** Lo que se muestra del motivo elegido (resumen): el nombre del catálogo o el texto de «Otro motivo». */
fun textoRetraso(e: EleccionRetraso, opciones: List<MotivoRetraso>): String? = when {
    e.otro -> e.texto.trim().takeIf { it.isNotEmpty() }
    e.motivoId != null -> opciones.firstOrNull { it.id == e.motivoId }?.nombre
    else -> null
}
