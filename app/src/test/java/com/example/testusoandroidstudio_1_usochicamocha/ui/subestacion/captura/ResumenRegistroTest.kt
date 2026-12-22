package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Textos del «Resumen del registro» y del aviso de horas (revisión E2E 2026-12-21). */
class ResumenRegistroTest {

    @Test
    fun `el destino no se repite si el nombre ya dice el equipo`() {
        assertEquals("Motor eléctrico", nombreConDestino("Motor eléctrico", ElementoDeConjunto.MOTOR))
        assertEquals("Bomba", nombreConDestino("Bomba", ElementoDeConjunto.BOMBA))
        assertEquals("MOTOR principal", nombreConDestino("MOTOR principal", ElementoDeConjunto.MOTOR))
        assertEquals("Rodamientos del motor", nombreConDestino("Rodamientos del motor", ElementoDeConjunto.MOTOR))
        assertEquals("Acople de la bomba", nombreConDestino("Acople", ElementoDeConjunto.BOMBA))
        assertEquals("Acople del motor", nombreConDestino("Acople", ElementoDeConjunto.MOTOR))
        // «Motorreductor» no es la palabra «motor».
        assertEquals("Motorreductor del motor", nombreConDestino("Motorreductor", ElementoDeConjunto.MOTOR))
        assertEquals("Acople", nombreConDestino("Acople", ElementoDeConjunto.AMBOS))
        assertEquals("Acople", nombreConDestino("Acople", null))
    }

    @Test
    fun `una medida fuera de rango se reconoce con la misma regla del aviso`() {
        val m = MedidaCatalogo(1L, "Desalineación", MedidaCatalogo.NUMERO, "mm", BigDecimal("-0.5"), BigDecimal("0.5"))
        assertTrue(fueraDeRango(m, "0.8"))
        assertTrue(fueraDeRango(m, "-1"))
        assertFalse(fueraDeRango(m, "0.2"))
        assertFalse("No es número: no es «fuera de rango»", fueraDeRango(m, "abc"))
        assertFalse(fueraDeRango(MedidaCatalogo(2L, "Pata coja", MedidaCatalogo.SI_NO), MedidaCatalogo.SI))
    }

    @Test
    fun `el repuesto escrito a mano dice por revisar`() {
        val escrito = RepuestoCambiado(conjuntoId = 1L, elementoId = 2L, repuestoOtro = "Correa B-42", nombre = "Correa B-42")
        assertEquals("Correa B-42 · 1 unidad · por revisar", textoRepuesto(escrito))
        val catalogo = RepuestoCambiado(conjuntoId = 1L, elementoId = 2L, repuestoId = 9L, nombre = "Terminal de ojo", cantidad = 2)
        assertEquals("Terminal de ojo · 2 unidades", textoRepuesto(catalogo))
        val total = RepuestoCambiado(conjuntoId = 1L, elementoId = 2L, elementoCompleto = true, nombre = "Borneras")
        assertEquals("Cambio total · 1 unidad", textoRepuesto(total))
    }

    private fun motor(fecha: String) = EquipoCatalogo(
        id = 1L, estacionId = 10L, conjuntoId = 5L, nombre = "Motor 1", llevaHoras = true, orden = 1,
        ultimaLecturaHoras = 1000, ultimaLecturaFecha = fecha
    )

    @Test
    fun `el aviso de horas dice el mismo dia, 1 dia o N dias`() {
        assertEquals(
            "Son 50 horas más que la vez pasada y fue el mismo día. ¿Seguro?",
            avisoHoras(1050, motor("2026-12-21"), "2026-12-21")
        )
        assertNull("El mismo día caben 24 horas", avisoHoras(1024, motor("2026-12-21"), "2026-12-21"))
        assertEquals(
            "Son 50 horas más que la vez pasada y solo pasó 1 día. ¿Seguro?",
            avisoHoras(1050, motor("2026-12-20"), "2026-12-21")
        )
        assertEquals(
            "Son 100 horas más que la vez pasada y solo pasaron 3 días. ¿Seguro?",
            avisoHoras(1100, motor("2026-12-18T10:00:00"), "2026-12-21")
        )
        assertNull("Lectura anterior posterior a la visita: no se cuentan días", avisoHoras(1100, motor("2026-12-25"), "2026-12-21"))
    }
}
