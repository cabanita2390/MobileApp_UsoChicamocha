package com.example.testusoandroidstudio_1_usochicamocha.ui.login

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class MensajeErrorLoginTest {

    @Test
    fun `sin red - DNS, conexion rechazada, IO generico y TLS`() {
        assertEquals(MENSAJE_LOGIN_SIN_CONEXION, mensajeErrorLogin(UnknownHostException("back-test.usochicamocha.co")))
        assertEquals(MENSAJE_LOGIN_SIN_CONEXION, mensajeErrorLogin(ConnectException("Failed to connect")))
        assertEquals(MENSAJE_LOGIN_SIN_CONEXION, mensajeErrorLogin(IOException("unexpected end of stream")))
        assertEquals(MENSAJE_LOGIN_SIN_CONEXION, mensajeErrorLogin(SSLHandshakeException("handshake")))
    }

    @Test
    fun `timeout - de socket o de la llamada completa`() {
        assertEquals(MENSAJE_LOGIN_TIMEOUT, mensajeErrorLogin(SocketTimeoutException("timeout")))
        assertEquals(MENSAJE_LOGIN_TIMEOUT, mensajeErrorLogin(InterruptedIOException("timeout")))
    }

    @Test
    fun `red envuelta en otra excepcion tambien cuenta`() {
        assertEquals(MENSAJE_LOGIN_TIMEOUT, mensajeErrorLogin(RuntimeException("x", SocketTimeoutException())))
        assertEquals(MENSAJE_LOGIN_SIN_CONEXION, mensajeErrorLogin(RuntimeException("x", UnknownHostException())))
    }

    @Test
    fun `credenciales y otros errores conservan su mensaje`() {
        assertEquals("Usuario o contraseña incorrectos", mensajeErrorLogin(Exception("Usuario o contraseña incorrectos")))
        assertEquals(MENSAJE_LOGIN_GENERICO, mensajeErrorLogin(Exception()))
        assertEquals(MENSAJE_LOGIN_GENERICO, mensajeErrorLogin(null))
    }

    @Test
    fun `textos exactos`() {
        assertEquals("No hay conexión con el servidor. Revisa tu señal o datos e intenta de nuevo.", MENSAJE_LOGIN_SIN_CONEXION)
        assertEquals("El servidor tardó demasiado en responder. Intenta de nuevo.", MENSAJE_LOGIN_TIMEOUT)
    }
}
