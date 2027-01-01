package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ColoresDisciplinaTest {

    private fun disciplina(codigo: String, orden: Int) =
        Disciplina(codigo, codigo, codigo.take(1), orden, true, Disciplina.CONJUNTOS_NO, false, false, false)

    @After
    fun limpiar() = DisciplinasVigentes.actualizar(emptyList())

    @Test
    fun el_color_sale_del_orden_del_backend_y_no_del_codigo() {
        DisciplinasVigentes.actualizar(listOf(disciplina("ELECTROMECANICO", 3), disciplina("CIVIL", 1), disciplina("ELECTRICO", 2)))
        val civil = coloresDisciplina("CIVIL")
        val electrico = coloresDisciplina("ELECTRICO")
        val electromecanico = coloresDisciplina("ELECTROMECANICO")
        assertEquals(SubestacionColors.ChipBg, civil.fondo)
        assertEquals(SubestacionColors.Amber, electrico.texto)
        assertNotEquals(electrico, electromecanico)
        assertNotEquals(civil, electromecanico)
    }

    @Test
    fun una_disciplina_que_no_conoce_va_en_gris() {
        DisciplinasVigentes.actualizar(listOf(disciplina("CIVIL", 1)))
        assertEquals(coloresDisciplina("CIVIL"), coloresDisciplina("MECANICO"))
        assertEquals(-1, indiceColorDisciplina("MECANICO", listOf("CIVIL")))
    }
}
