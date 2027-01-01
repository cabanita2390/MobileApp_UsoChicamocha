package com.example.testusoandroidstudio_1_usochicamocha.ui.shared

import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

const val MENSAJE_SIN_CONEXION = "No hay conexión con el servidor. Revisa tu señal o datos e intenta de nuevo."
const val MENSAJE_TIMEOUT = "El servidor tardó demasiado en responder. Intenta de nuevo."

/** Textos que no son para el operario: nombres de excepciones, inglés de librerías, códigos HTTP sueltos. */
private val TECNICO = Regex(
    """(Exception|Error:|java\.|kotlin\.|okhttp|retrofit|HTTP|https?://|Unable to|Failed to|failed|timeout|""" +
        """\bcode\b|:\s*\d{3}\s*$)""",
    RegexOption.IGNORE_CASE
)

/**
 * Lo que ve el operario cuando algo falla (auditoría H-32). Sin red o con timeout, un mensaje claro; el
 * motivo que da el servidor en español se muestra tal cual; todo lo técnico se cambia por [generico].
 */
fun mensajeParaUsuario(error: Throwable?, generico: String): String {
    val red = generateSequence(error) { it.cause }.take(5).firstOrNull { it is IOException }
    return when {
        red is SocketTimeoutException -> MENSAJE_TIMEOUT
        red is InterruptedIOException && red.message.equals("timeout", ignoreCase = true) -> MENSAJE_TIMEOUT
        red != null -> MENSAJE_SIN_CONEXION
        else -> textoParaUsuario(error?.message, generico)
    }
}

/** Un texto ya armado (p. ej. el motivo guardado de un error): se muestra solo si es legible. */
fun textoParaUsuario(texto: String?, generico: String): String {
    val t = texto?.trim().orEmpty()
    return if (t.isEmpty() || t.length > 200 || TECNICO.containsMatchIn(t)) generico else t
}
