package com.example.testusoandroidstudio_1_usochicamocha.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotivoRechazoServidorTest {

    @Test
    fun `ErrorResponse - usa message, no el nombre del codigo`() {
        val cuerpo = """{"status":400,"error":"Bad Request","message":"La actividad ya no está activa"}"""
        assertEquals("La actividad ya no está activa", motivoRechazoServidor(cuerpo, 400))
    }

    @Test
    fun `mapa del GlobalExceptionHandler - usa error`() {
        assertEquals("Argumento inválido", motivoRechazoServidor("""{"error":"Argumento inválido","status":400}""", 400))
    }

    @Test
    fun `respuesta por defecto de Spring sin message - texto generico`() {
        val cuerpo = """{"timestamp":"2026-12-05T10:00:00","status":403,"error":"Forbidden","message":"","path":"/api/v1/x"}"""
        assertEquals("El servidor rechazó el registro (código 403)", motivoRechazoServidor(cuerpo, 403))
    }

    @Test
    fun `texto plano corto se muestra tal cual, vacio o HTML usa el generico`() {
        assertEquals("La cita ya fue registrada", motivoRechazoServidor("La cita ya fue registrada", 409))
        assertEquals("El servidor rechazó el registro (código 400)", motivoRechazoServidor("", 400))
        assertEquals("El servidor rechazó el registro (código 400)", motivoRechazoServidor(null, 400))
        assertEquals("El servidor rechazó el registro (código 413)", motivoRechazoServidor("<html>Too large</html>", 413))
    }

    @Test
    fun `que codigos son rechazo permanente`() {
        assertTrue(esRechazoPermanente(400))
        assertTrue(esRechazoPermanente(403))
        assertTrue(esRechazoPermanente(404))
        assertTrue(esRechazoPermanente(422))
        assertFalse(esRechazoPermanente(401))
        assertFalse(esRechazoPermanente(408))
        assertFalse(esRechazoPermanente(429))
        assertFalse(esRechazoPermanente(500))
        assertFalse(esRechazoPermanente(503))
    }
}
