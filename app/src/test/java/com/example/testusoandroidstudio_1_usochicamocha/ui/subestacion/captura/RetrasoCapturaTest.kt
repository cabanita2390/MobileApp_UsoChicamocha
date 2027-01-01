package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetrasoCapturaTest {

    private val repuestos = MotivoRetraso(1L, "Faltaron repuestos o materiales", 1)
    private val clima = MotivoRetraso(2L, "Clima", 2)

    @Test
    fun `sin opcion pide elegir por que se retraso`() {
        assertEquals("Elige por qué se retrasó", faltaMotivoRetraso(EleccionRetraso()))
    }

    @Test
    fun `otro motivo sin texto o solo espacios pide escribirlo`() {
        assertEquals("Escribe el motivo", faltaMotivoRetraso(EleccionRetraso(otro = true)))
        assertEquals("Escribe el motivo", faltaMotivoRetraso(EleccionRetraso(otro = true, texto = "   ")))
    }

    @Test
    fun `un motivo del catalogo o otro con texto deja continuar`() {
        assertNull(faltaMotivoRetraso(EleccionRetraso(motivoId = 1L)))
        assertNull(faltaMotivoRetraso(EleccionRetraso(otro = true, texto = "Paro de transporte")))
    }

    @Test
    fun `del catalogo viaja el id sin detalle y otro viaja el texto sin id`() {
        assertEquals(1L to null, motivoRetrasoAEnviar(EleccionRetraso(motivoId = 1L, texto = "texto viejo")))
        assertEquals(null to "Paro de transporte", motivoRetrasoAEnviar(EleccionRetraso(otro = true, texto = "  Paro de transporte ")))
        assertEquals(null to null, motivoRetrasoAEnviar(EleccionRetraso()))
    }

    @Test
    fun `el texto de otro no pasa de 300`() {
        val largo = "a".repeat(400)
        assertEquals(LARGO_MAXIMO_RETRASO, motivoRetrasoAEnviar(EleccionRetraso(otro = true, texto = largo)).second!!.length)
    }

    @Test
    fun `aviso con el mes programado en minuscula o fecha pasada si no se conoce`() {
        assertEquals("Era para octubre y se está registrando en diciembre.", avisoRetraso(10, 12))
        assertEquals("Su fecha ya pasó.", avisoRetraso(null, 12))
    }

    @Test
    fun `opciones por orden y el motivo del registro que ya no esta en el telefono se conserva`() {
        assertEquals(listOf(repuestos, clima), opcionesRetraso(listOf(clima, repuestos), null, null))
        val conViejo = opcionesRetraso(listOf(clima, repuestos), 9L, "Motivo retirado")
        assertEquals(listOf(1L, 2L, 9L), conViejo.map { it.id })
        assertEquals(listOf(1L, 2L), opcionesRetraso(listOf(clima, repuestos), 2L, "Clima").map { it.id })
    }

    @Test
    fun `texto del resumen es el nombre del motivo o lo escrito en otro`() {
        assertEquals("Clima", textoRetraso(EleccionRetraso(motivoId = 2L), listOf(repuestos, clima)))
        assertEquals("Paro", textoRetraso(EleccionRetraso(otro = true, texto = " Paro "), listOf(repuestos)))
        assertNull(textoRetraso(EleccionRetraso(), listOf(repuestos)))
    }
}
