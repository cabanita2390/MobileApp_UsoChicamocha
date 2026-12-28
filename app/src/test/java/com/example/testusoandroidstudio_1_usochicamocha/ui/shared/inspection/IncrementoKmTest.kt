package com.example.testusoandroidstudio_1_usochicamocha.ui.shared.inspection

import org.junit.Assert.assertEquals
import org.junit.Test

class IncrementoKmTest {
    @Test
    fun `sin lectura previa el primer kilometraje no es un salto`() {
        assertEquals(0, incrementoKm(55_000, 0))
    }

    @Test
    fun `con lectura previa cuenta lo recorrido y un valor menor queda negativo`() {
        assertEquals(150, incrementoKm(55_150, 55_000))
        assertEquals(-10, incrementoKm(54_990, 55_000))
    }
}
