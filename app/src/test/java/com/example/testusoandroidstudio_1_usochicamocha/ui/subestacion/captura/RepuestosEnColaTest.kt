package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosAJson
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosOtroEnCola
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo
import org.junit.Assert.assertEquals
import org.junit.Test

/** «Otro» repuesto escrito en este teléfono sin señal: se sugiere en la misma parte mientras sigue en cola. */
class RepuestosEnColaTest {

    @Test
    fun `de la cola sale lo escrito con Otro, por parte y sin repetir`() {
        val visita1 = repuestosAJson(listOf(
            RepuestoCambiado(conjuntoId = 5L, elementoId = 50L, repuestoOtro = " Terminal de ojo 2/0 "),
            RepuestoCambiado(conjuntoId = 5L, elementoId = 50L, repuestoId = 9L),
            RepuestoCambiado(conjuntoId = 5L, elementoId = 51L, repuestoOtro = "Sello")
        ))
        val visita2 = repuestosAJson(listOf(
            RepuestoCambiado(conjuntoId = 5L, elementoId = 50L, repuestoOtro = "terminal de ojo 2/0"),
            RepuestoCambiado(conjuntoId = 5L, elementoId = 50L, repuestoOtro = "  ")
        ))
        assertEquals(
            mapOf("5:50" to listOf("Terminal de ojo 2/0"), "5:51" to listOf("Sello")),
            repuestosOtroEnCola(listOf(visita1, visita2, "no es json"))
        )
    }

    @Test
    fun `se sugiere en la misma parte, filtrado por lo escrito y sin lo que ya es boton`() {
        val conjunto = ItemIntervenido(5L, "Motor", "ELECTROMECANICO", ItemIntervenido.CONJUNTO)
        val grupo = GrupoElementos(conjunto, equipoId = 1L, titulo = "Motor 1")
        val parte = ParteMarcada(grupo.marca(50L), grupo, "Bornera", listOf(RepuestoCatalogo(9L, "Tornillo de bornera")))
        val enCola = mapOf("5:50" to listOf("Terminal de ojo 2/0", "Tornillo de bornera", "Terminal 4/0"), "5:51" to listOf("Sello"))

        assertEquals(listOf("Terminal de ojo 2/0", "Terminal 4/0"), sugerenciasRepuestoOtro(enCola, parte, ""))
        assertEquals(listOf("Terminal 4/0"), sugerenciasRepuestoOtro(enCola, parte, "4/0"))
        // Ya escrito igual: no se ofrece otra vez.
        assertEquals(emptyList<String>(), sugerenciasRepuestoOtro(enCola, parte, "terminal de ojo 2/0"))
    }
}
