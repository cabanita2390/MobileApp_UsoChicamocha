package com.example.testusoandroidstudio_1_usochicamocha.data.remote

import com.google.gson.Gson
import com.google.gson.JsonObject

/**
 * Mensaje legible de una respuesta de error del backend. El backend responde en dos
 * formatos según la excepción: JSON `{"error": "...", "status": 400}` o el texto plano
 * del motivo (p. ej. "La edición no modifica ningún campo"). Si el cuerpo no trae nada
 * usable (vacío, HTML de un proxy, demasiado largo), se usa [generico].
 */
fun mensajeErrorBackend(cuerpo: String?, generico: String): String {
    val texto = cuerpo?.trim().orEmpty()
    if (texto.isEmpty()) return generico
    if (texto.startsWith("{")) {
        return runCatching {
            val json = Gson().fromJson(texto, JsonObject::class.java)
            listOf("error", "message", "mensaje")
                .firstNotNullOfOrNull { campo ->
                    json.get(campo)?.takeIf { it.isJsonPrimitive() }?.getAsString()?.trim()?.takeIf { it.isNotEmpty() }
                }
        }.getOrNull() ?: generico
    }
    if (texto.startsWith("<") || texto.length > 300) return generico
    return texto
}
/**
 * Un 4xx que no se arregla reintentando: datos que el servidor no acepta. 401 (sesión), 408 (tiempo) y
 * 429 (demasiadas peticiones) sí se reintentan.
 */
fun esRechazoPermanente(codigo: Int): Boolean = codigo in 400..499 && codigo != 401 && codigo != 408 && codigo != 429

/**
 * Por qué el servidor rechazó un registro, para mostrarlo en la Cola. El backend responde `ErrorResponse`
 * (`message` con el motivo y `error` con el nombre del código, p. ej. "Bad Request") o `{"error": "motivo"}`;
 * el `error` solo se usa cuando no viene la respuesta por defecto de Spring (que trae `path`).
 */
fun motivoRechazoServidor(cuerpo: String?, codigo: Int): String {
    val generico = "El servidor rechazó el registro (código $codigo)"
    val texto = cuerpo?.trim().orEmpty()
    if (texto.startsWith("{")) {
        val json = runCatching { Gson().fromJson(texto, JsonObject::class.java) }.getOrNull() ?: return generico
        fun campo(nombre: String) =
            json.get(nombre)?.takeIf { it.isJsonPrimitive() }?.getAsString()?.trim()?.takeIf { it.isNotEmpty() }
        val motivo = campo("message") ?: campo("mensaje") ?: campo("error")?.takeIf { !json.has("path") }
        return motivo?.take(LARGO_MAXIMO_MOTIVO) ?: generico
    }
    return mensajeErrorBackend(texto, generico).take(LARGO_MAXIMO_MOTIVO)
}

private const val LARGO_MAXIMO_MOTIVO = 300
