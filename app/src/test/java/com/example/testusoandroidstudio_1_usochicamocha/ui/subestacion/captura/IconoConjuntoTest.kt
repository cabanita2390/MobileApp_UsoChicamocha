package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.WaterDrop
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ícono de un conjunto: el código elegido en la web, o por el nombre si no hay código. */
class IconoConjuntoTest {

    private fun conjunto(nombre: String, icono: String?) = ItemIntervenido(1L, nombre, "ELECTROMECANICO", "CONJUNTO", icono)

    @Test
    fun `bomba y valvula tienen su icono, elegido en la web o por el nombre`() {
        assertEquals(Icons.Filled.WaterDrop, iconoConjunto(conjunto("Línea 1", "BOMBA")))
        assertEquals(Icons.Filled.Plumbing, iconoConjunto(conjunto("Línea 1", "VALVULA")))
        assertEquals(Icons.Filled.WaterDrop, iconoConjunto(conjunto("Bomba de eje horizontal", null)))
        assertEquals(Icons.Filled.Plumbing, iconoConjunto(conjunto("Válvulas mariposa", null)))
    }

    @Test
    fun `sin codigo ni nombre conocido sale el generico`() {
        assertEquals(Icons.Filled.Power, iconoConjunto(conjunto("Caseta", null)))
        assertEquals(Icons.Filled.Power, iconoConjunto(conjunto("Caseta", "CALAVERA")))
    }
}
