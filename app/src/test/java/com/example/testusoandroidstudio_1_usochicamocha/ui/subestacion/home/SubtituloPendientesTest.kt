package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.home

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tarjeta «Pendientes por realizar» del inicio (prueba de punta a punta 15/12/2026: «0 de meses cerrados»). */
class SubtituloPendientesTest {

    @Test
    fun `sin atrasadas ni sin mes solo dice las del mes`() {
        assertEquals("5 por hacer en diciembre", subtituloPendientes(5, "Diciembre", 0, 0))
    }

    @Test
    fun `las atrasadas y las sin mes se dicen solo si hay`() {
        assertEquals("4 por hacer en diciembre · 2 cuando se pueda", subtituloPendientes(4, "Diciembre", 0, 2))
        assertEquals("0 por hacer en marzo · 1 atrasada", subtituloPendientes(0, "Marzo", 1, 0))
        assertEquals("3 por hacer en marzo · 2 atrasadas · 1 cuando se pueda", subtituloPendientes(3, "Marzo", 2, 1))
    }
}
