package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import org.junit.Assert.assertEquals
import org.junit.Test

/** «Elegir entre lo marcado»: la regla que comparten problema, crítico y estado. */
class LoMarcadoTest {

    private val a = MarcaElemento(1L, 10L)
    private val b = MarcaElemento(1L, 11L)
    private val c = MarcaElemento(2L, 20L, equipoId = 5L)

    @Test
    fun `con un solo elemento marcado es ese, aunque no se haya elegido`() {
        assertEquals(setOf(a), elegidosEntreLoMarcado(listOf(a), emptySet()))
        assertEquals(setOf(a), elegidosEntreLoMarcado(listOf(a), setOf(b)))
    }

    @Test
    fun `con varios cuenta lo elegido que sigue marcado`() {
        assertEquals(emptySet<MarcaElemento>(), elegidosEntreLoMarcado(listOf(a, b), emptySet()))
        // c se desmarcó en «¿Qué se intervino?»: deja de contar.
        assertEquals(setOf(b), elegidosEntreLoMarcado(listOf(a, b), setOf(b, c)))
    }

    @Test
    fun `alternar marca y quita`() {
        assertEquals(setOf(a, b), setOf(a).alternar(b))
        assertEquals(setOf(a), setOf(a, b).alternar(b))
    }
}
