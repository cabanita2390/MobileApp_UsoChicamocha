package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ActividadCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import org.junit.Assert.assertEquals
import org.junit.Test

/** La disciplina con que arranca una «Actividad no programada» (QA 2026-12-21, 4.ª ronda). */
class DisciplinaNoProgramadaTest {

    private val disciplinas = listOf(
        Disciplina("CIVIL", "Civil", "C", 1, true, Disciplina.CONJUNTOS_NO, false, false, false),
        Disciplina("ELECTRICO", "Eléctrico", "E", 2, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, false, false),
        Disciplina("ELECTROMECANICO", "Electromecánico", "M", 3, false, Disciplina.CONJUNTOS_OBLIGATORIO, true, false, false)
    )
    private val actividades = listOf(
        ActividadCatalogo(1L, "Inspección eléctrica", "ELECTRICO"),
        ActividadCatalogo(2L, "Motor-bomba", "ELECTROMECANICO")
    )

    @Test
    fun `la ultima disciplina con actividades queda elegida`() {
        assertEquals("ELECTRICO", disciplinaInicialNoProgramada("ELECTRICO", actividades, disciplinas))
    }

    @Test
    fun `sin actividades, sin captura movil o sin ultima no queda ninguna`() {
        assertEquals("", disciplinaInicialNoProgramada("CIVIL", actividades, disciplinas))
        assertEquals("", disciplinaInicialNoProgramada("ELECTROMECANICO", actividades, disciplinas))
        assertEquals("", disciplinaInicialNoProgramada(null, actividades, disciplinas))
        assertEquals("", disciplinaInicialNoProgramada("HIDRAULICO", actividades, disciplinas))
    }
}
