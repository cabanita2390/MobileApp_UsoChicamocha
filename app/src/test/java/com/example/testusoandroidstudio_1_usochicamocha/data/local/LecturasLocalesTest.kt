package com.example.testusoandroidstudio_1_usochicamocha.data.local

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.LecturasDeVisita
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.conLecturasLocales
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.lecturasAJson
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura.avisoHoras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * QA 2026-12-21, 3.ª ronda: una lectura de 1.200 h se aceptaba sin aviso aunque una visita guardada en el teléfono ya
 * tenía 1.240 h. La caché de equipos solo trae la última lectura del servidor (último sync); ahora también cuentan las
 * visitas guardadas aquí.
 */
class LecturasLocalesTest {

    private val motor = EquipoCatalogo(1L, 10L, 500L, "Motor 1", llevaHoras = true, subsistemaId = 11L, rolPar = EquipoCatalogo.ROL_MOTOR)
    private val bomba = EquipoCatalogo(2L, 10L, 500L, "Bomba 1", subsistemaId = 11L, rolPar = EquipoCatalogo.ROL_BOMBA)

    private fun visita(fecha: String, vararg l: Pair<Long, Int>) =
        LecturasDeVisita(fecha, lecturasAJson(l.map { LecturaHoras(it.first, it.second) }))

    @Test
    fun `una visita guardada en el telefono da la ultima lectura si el servidor no la tiene`() {
        val equipos = conLecturasLocales(listOf(motor, bomba), listOf(visita("2026-12-20", 1L to 1240)))
        assertEquals(1240, equipos[0].ultimaLecturaHoras)
        assertEquals("2026-12-20", equipos[0].ultimaLecturaFecha)
        // La bomba usa las horas de su motor, como las sirve el servidor.
        assertEquals(1240, equipos[1].ultimaLecturaHoras)
        assertEquals(
            "Es menor que la última lectura (1.240 h del 20/12): ¿seguro?",
            avisoHoras(1200, equipos[0], "2026-12-21")
        )
    }

    @Test
    fun `gana la mas reciente entre el servidor y el telefono`() {
        val conServidor = motor.copy(ultimaLecturaHoras = 1300, ultimaLecturaFecha = "2026-12-21")
        assertEquals(1300, conLecturasLocales(listOf(conServidor), listOf(visita("2026-12-20", 1L to 1240)))[0].ultimaLecturaHoras)
        assertEquals(1350, conLecturasLocales(listOf(conServidor), listOf(visita("2026-12-21", 1L to 1350)))[0].ultimaLecturaHoras)
        assertEquals(1300, conLecturasLocales(listOf(conServidor), listOf(visita("2026-12-21", 1L to 1200)))[0].ultimaLecturaHoras)
        // Varias en cola: la de fecha más nueva.
        val dos = conLecturasLocales(listOf(motor), listOf(visita("2026-12-19", 1L to 1500), visita("2026-12-20", 1L to 1240)))
        assertEquals(1240, dos[0].ultimaLecturaHoras)
        // Sin visitas, igual.
        assertEquals(listOf(motor), conLecturasLocales(listOf(motor), emptyList()))
        assertNull(conLecturasLocales(listOf(motor), listOf(visita("2026-12-20", 9L to 5)))[0].ultimaLecturaHoras)
    }

    @Test
    fun `sin fecha de la lectura anterior el aviso no la nombra`() {
        assertEquals(
            "Es menor que la última lectura (1.240 h): ¿seguro?",
            avisoHoras(1200, motor.copy(ultimaLecturaHoras = 1240), "2026-12-21")
        )
    }
}
