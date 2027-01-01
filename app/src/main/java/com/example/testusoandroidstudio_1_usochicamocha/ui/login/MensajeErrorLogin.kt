package com.example.testusoandroidstudio_1_usochicamocha.ui.login

import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

const val MENSAJE_LOGIN_SIN_CONEXION = "No hay conexión con el servidor. Revisa tu señal o datos e intenta de nuevo."
const val MENSAJE_LOGIN_TIMEOUT = "El servidor tardó demasiado en responder. Intenta de nuevo."
const val MENSAJE_LOGIN_GENERICO = "No se pudo iniciar sesión. Intenta de nuevo."

/**
 * Lo que ve el operario cuando el login falla. Un timeout (de conexión, lectura o la llamada entera de
 * OkHttp, que llega como InterruptedIOException("timeout")) tiene su propio mensaje; cualquier otro fallo
 * de red (sin señal, servidor caído, DNS, TLS…) dice que no hay conexión. Lo demás (credenciales,
 * servidor caído con 5xx) ya trae su mensaje desde AuthRepositoryImpl.
 */
fun mensajeErrorLogin(error: Throwable?): String {
    val red = generateSequence(error) { it.cause }.take(5).firstOrNull { it is IOException }
    return when {
        red is SocketTimeoutException -> MENSAJE_LOGIN_TIMEOUT
        red is InterruptedIOException && red.message.equals("timeout", ignoreCase = true) -> MENSAJE_LOGIN_TIMEOUT
        red != null -> MENSAJE_LOGIN_SIN_CONEXION
        else -> error?.message?.takeIf { it.isNotBlank() } ?: MENSAJE_LOGIN_GENERICO
    }
}
