package com.example.testusoandroidstudio_1_usochicamocha.ui.shared

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Auditoría H-32: el operario no debe ver textos técnicos ni en inglés. */
class MensajeParaUsuarioTest {

    private val generico = "No se pudo guardar."

    @Test
    fun `sin red y timeout dan mensajes claros aunque vengan envueltos`() {
        assertEquals(MENSAJE_SIN_CONEXION, mensajeParaUsuario(UnknownHostException("server.x"), generico))
        assertEquals(MENSAJE_TIMEOUT, mensajeParaUsuario(RuntimeException(SocketTimeoutException("t")), generico))
        assertEquals(MENSAJE_SIN_CONEXION, mensajeParaUsuario(IOException("reset"), generico))
    }

    @Test
    fun `el motivo del servidor en espanol se muestra tal cual`() {
        assertEquals("La estación no existe", mensajeParaUsuario(Exception("La estación no existe"), generico))
    }

    @Test
    fun `lo tecnico, vacio o muy largo se cambia por el generico`() {
        assertEquals(generico, mensajeParaUsuario(Exception("Error del servidor: 500"), generico))
        assertEquals(generico, mensajeParaUsuario(IllegalStateException("java.lang.NullPointerException"), generico))
        assertEquals(generico, mensajeParaUsuario(Exception(), generico))
        assertEquals(generico, textoParaUsuario("x".repeat(201), generico))
        assertEquals(generico, textoParaUsuario("Failed to connect to /10.0.2.2", generico))
    }
}
