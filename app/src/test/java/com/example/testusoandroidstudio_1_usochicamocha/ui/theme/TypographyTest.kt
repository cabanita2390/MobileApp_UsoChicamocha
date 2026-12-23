package com.example.testusoandroidstudio_1_usochicamocha.ui.theme

import androidx.compose.ui.text.lerp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * La etiqueta de los campos de texto (OutlinedTextField) se anima entre bodyLarge y bodySmall con lerp. Si los
 * interlineados quedan en unidades distintas (em y sp) la app se cae al abrir el login (2026-12-23).
 */
class TypographyTest {

    @Test
    fun `la etiqueta de un campo se puede animar entre bodyLarge y bodySmall`() {
        val medio = lerp(Typography.bodyLarge, Typography.bodySmall, 0.5f)
        assertEquals(Typography.bodyLarge.lineHeight.type, medio.lineHeight.type)
        lerp(Typography.bodySmall, Typography.bodyLarge, 0.25f)
    }

    @Test
    fun `a su tamano de letra el interlineado es el de Material`() {
        assertEquals(24f, Typography.bodyLarge.lineHeight.value * Typography.bodyLarge.fontSize.value, 0.01f)
        assertEquals(16f, Typography.bodySmall.lineHeight.value * Typography.bodySmall.fontSize.value, 0.01f)
    }
}
