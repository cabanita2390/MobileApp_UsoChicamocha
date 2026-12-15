package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProblemaOrden
import org.junit.Assert.assertEquals
import org.junit.Test

/** La corrección de una orden empieza con lo que la visita de origen señaló como problema ya marcado. */
class MarcasDelProblemaTest {

    private val motores = ItemIntervenido(
        id = 6L, nombre = "Motores", disciplina = "ELECTRICO", tipo = "CONJUNTO", variosEquipos = true,
        elementos = listOf(ElementoDeConjunto(20L, "Borneras de potencia"), ElementoDeConjunto(21L, "Rodamientos"))
    )
    private val motor1 = EquipoCatalogo(id = 1L, estacionId = 1L, conjuntoId = 6L, nombre = "Motor 1")

    private fun problema(elementoId: Long?, conjuntoId: Long? = 6L, equipoId: Long? = 1L) = ProblemaOrden(
        conjunto = "Motores", equipo = "Motor 1", elemento = "Rodamientos", detalle = "Ruido",
        elementoId = elementoId, conjuntoId = conjuntoId, equipoId = equipoId
    )

    @Test
    fun `el elemento señalado queda marcado en su conjunto y su equipo`() {
        assertEquals(listOf(MarcaElemento(6L, 21L, 1L)),
            marcasDelProblema(listOf(problema(21L), problema(21L)), listOf(motores), listOf(motor1)))
    }

    @Test
    fun `sin ids o con algo que ya no esta en el telefono no marca nada`() {
        assertEquals(emptyList<MarcaElemento>(), marcasDelProblema(listOf(problema(null)), listOf(motores), listOf(motor1)))
        assertEquals(emptyList<MarcaElemento>(), marcasDelProblema(listOf(problema(21L, conjuntoId = 99L)), listOf(motores), listOf(motor1)))
        assertEquals(emptyList<MarcaElemento>(), marcasDelProblema(listOf(problema(77L)), listOf(motores), listOf(motor1)))
    }
}
