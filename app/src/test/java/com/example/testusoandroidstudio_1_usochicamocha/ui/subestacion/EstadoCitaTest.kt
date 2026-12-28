package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class EstadoCitaTest {

    private val hoy = LocalDate.of(2026, 9, 16)

    private fun cita(anio: Int, mes: Int, cumple: Boolean) = CitaProgramada(
        programacionId = 1,
        anio = anio,
        mes = mes,
        estacionId = 1,
        estacionNombre = "Cuche",
        estacionTipo = "BOMBEO",
        actividadId = 1,
        actividadNombre = "Pintura muros estaciones",
        ejecutado = if (cumple) 1 else 0,
        cumple = cumple
    )

    @Test
    fun `cita de mes futuro sin ejecutar es PROGRAMADA`() {
        assertEquals(EstadoCita.PROGRAMADA, estadoDeCita(cita(2026, 10, cumple = false), hoy))
    }

    @Test
    fun `cita de mes futuro ya ejecutada es EJECUTADA, no PROGRAMADA`() {
        // Regresión: antes el chequeo de mes futuro corría antes que `cumple`, así que
        // una cita adelantada (registrada antes de que tocara) se seguía mostrando como
        // "Programada / Sin registrar" en Cronograma y Pendientes.
        assertEquals(EstadoCita.EJECUTADA, estadoDeCita(cita(2026, 10, cumple = true), hoy))
    }

    @Test
    fun `cita del mes actual sin ejecutar es PENDIENTE`() {
        assertEquals(EstadoCita.PENDIENTE, estadoDeCita(cita(2026, 9, cumple = false), hoy))
    }

    @Test
    fun `cita del mes actual ejecutada es EJECUTADA`() {
        assertEquals(EstadoCita.EJECUTADA, estadoDeCita(cita(2026, 9, cumple = true), hoy))
    }

    @Test
    fun `cita de mes pasado sin ejecutar es VENCIDA`() {
        assertEquals(EstadoCita.VENCIDA, estadoDeCita(cita(2026, 8, cumple = false), hoy))
    }

    @Test
    fun `cita de mes pasado ejecutada es EJECUTADA`() {
        assertEquals(EstadoCita.EJECUTADA, estadoDeCita(cita(2026, 8, cumple = true), hoy))
    }

    // ---- Citas sin mes (backend V62) ----

    @Test
    fun `cita sin mes sin ejecutar es CUANDO_SE_PUEDA y nunca vence, ejecutada es EJECUTADA`() {
        val sinMes = cita(2026, 1, cumple = false).copy(mes = null)
        assertEquals(EstadoCita.CUANDO_SE_PUEDA, estadoDeCita(sinMes, hoy))
        assertEquals(EstadoCita.CUANDO_SE_PUEDA, estadoDeCita(sinMes, LocalDate.of(2026, 12, 31)))
        assertEquals(EstadoCita.EJECUTADA, estadoDeCita(sinMes.copy(cumple = true, ejecutado = 1), hoy))
        assertEquals("Hasta el 31/12/2026", periodoDeCita(sinMes))
        assertEquals("9/2026", periodoDeCita(cita(2026, 9, cumple = false)))
        assertEquals("Cuando se pueda", etiquetaDeEstado(EstadoCita.CUANDO_SE_PUEDA))
    }

    @Test
    fun `el grupo sin mes resume como va y la hecha dice su fecha si se sabe`() {
        assertEquals("1 pendiente, 1 hecha", resumenCuandoSePueda(listOf(EstadoCita.CUANDO_SE_PUEDA, EstadoCita.EJECUTADA)))
        assertEquals("2 hechas", resumenCuandoSePueda(listOf(EstadoCita.EJECUTADA, EstadoCita.EJECUTADA)))
        assertEquals("Cuando se pueda · 2026", tituloCuandoSePueda(2026))
        val hecha = com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada(
            1L, 2026, null, 10L, "Duitama", "BOMBEO", 5L, "Pintura", 1, true
        )
        assertEquals("Ejecutada en el año", textoEjecutada(hecha))
        assertEquals("Ejecutada el 03/09", textoEjecutada(hecha.copy(fechaEjecucion = "2026-09-03")))
        assertEquals("Ejecutada en septiembre", textoEjecutada(hecha.copy(mes = 9)))
    }

    @Test
    fun `la semana de la cita dice sus dias y no la vence antes que su mes`() {
        val deSemana1 = cita(2026, 9, cumple = false).copy(semana = 1)
        assertEquals("9/2026 · Semana 1 (1 al 7)", periodoDeCita(deSemana1))
        assertEquals("Semana 4 (22 al 30)", semanaDeCita(deSemana1.copy(semana = 4)))
        assertEquals("Semana 4 (22 al 28)", semanaDeCita(deSemana1.copy(mes = 2, semana = 4)))
        assertEquals(null, semanaDeCita(deSemana1.copy(mes = null)))
        assertEquals(null, semanaDeCita(deSemana1.copy(semana = null)))
        assertEquals(EstadoCita.PENDIENTE, estadoDeCita(deSemana1, LocalDate.of(2026, 9, 30)))
    }
}
