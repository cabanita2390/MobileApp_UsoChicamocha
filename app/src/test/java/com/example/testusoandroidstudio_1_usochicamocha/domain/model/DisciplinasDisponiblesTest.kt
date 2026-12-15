package com.example.testusoandroidstudio_1_usochicamocha.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DisciplinasDisponiblesTest {
    private fun d(codigo: String, nombre: String, orden: Int, captura: Boolean) =
        Disciplina(codigo, nombre, nombre.take(1), orden, captura, Disciplina.CONJUNTOS_NO, false, false, false)

    @Test
    fun `el aviso nombra las disciplinas que se registran, como las sirve el backend`() {
        val civil = d("CIVIL", "Civil", 1, true)
        val electrico = d("ELECTRICO", "Eléctrico", 2, true)
        val em = d("ELECTROMECANICO", "Electromecánico", 3, false)
        assertEquals("Por ahora se registran Civil y Eléctrico.", listOf(em, electrico, civil).textoDisponibles())
        assertEquals("Por ahora se registran Civil, Eléctrico y Electromecánico.",
            listOf(civil, electrico, em.copy(capturaMovil = true)).textoDisponibles())
        assertEquals("Por ahora se registra Civil.", listOf(civil, em).textoDisponibles())
        assertEquals("", listOf(em).textoDisponibles())
    }
}
