package com.example.testusoandroidstudio_1_usochicamocha.data.local

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionNoProgramadaCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EjecucionResponseDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toNoProgramadaCacheEntity
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * «Realizadas» mostraba «CIVIL» en las actividades no programadas de Eléctrico: la caché no guardaba la
 * disciplina (prueba de punta a punta con el emulador, 01/12/2026). Room 61 la guarda.
 */
class EjecucionNoProgramadaCacheTest {

    private val respuesta = """
        {"id": 5, "fecha": "2026-12-01", "mesEjecucion": 12, "semanaEjecucion": 1, "estacionId": 5,
         "estacionNombre": "San Rafael", "disciplina": "ELECTRICO", "tipoMantenimiento": "PREVENTIVO",
         "tipoActividad": "MANTENIMIENTO", "actividadId": 5, "actividadNombre": "Mantenimiento de motores y transformador",
         "esProgramada": false, "resultado": "CONFORME", "observaciones": "Rodamiento cambiado", "uuidCliente": "u-1"}
    """.trimIndent()

    @Test
    fun `una no programada de Electrico queda como Electrico en la cache y en Realizadas`() {
        val dto = Gson().fromJson(respuesta, EjecucionResponseDto::class.java)
        val cache = dto.toNoProgramadaCacheEntity()
        assertEquals("ELECTRICO", cache.disciplina)
        val cita = cache.toDomain()
        assertEquals("ELECTRICO", cita.disciplina)
        assertEquals(false, cita.esProgramada)
        assertEquals(5L, cita.ejecucionId)
    }

    @Test
    fun `una fila de antes de Room 61 no se hace pasar por Civil`() {
        val vieja = EjecucionNoProgramadaCacheEntity(ejecucionId = 9, anio = 2026, mes = 11, estacionId = 1,
            estacionNombre = "Ayalas", actividadNombre = "Inspección")
        assertEquals("", vieja.toDomain().disciplina)
    }
}
