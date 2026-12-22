package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.detalle

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemRef
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaDetalle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** El detalle de una visita en el teléfono dice lo mismo que la web: estado, crítico y medidas por grupo. */
class EtiquetaElementoTest {

    @Test
    fun `un elemento de Electromecanico lleva estado, critico y medidas por grupo`() {
        val e = ItemRef(
            401L, "Alineación láser", conjuntoId = 201L, conHallazgo = true, hallazgoDetalle = "desalineado",
            critico = true, estado = "MALO",
            medidas = listOf(
                MedidaDetalle(41L, "Horizontal", "mm", "0.42", "Antes de alinear"),
                MedidaDetalle(42L, "Vertical", "mm", "0.1", "Antes de alinear"),
                MedidaDetalle(43L, "Pata coja", null, "SI")
            )
        )
        assertEquals(
            "Alineación láser (problema: desalineado) · Malo · crítico — " +
                "Antes de alinear: Horizontal 0.42 mm; Vertical 0.1 mm · Pata coja Sí",
            etiquetaElemento(e)
        )
    }

    @Test
    fun `lo que solo se califico va aparte y lo que quedo en Malo se distingue`() {
        val c = ItemRef(500L, "Motor-bomba")
        fun e(id: Long, nombre: String, estado: String, intervenido: Boolean) =
            ItemRef(id, nombre, conjuntoId = 500L, equipoId = 1L, equipoNombre = "Motor 1", estado = estado, intervenido = intervenido)
        val bueno = e(2L, "Ejes", "BUENO", false)
        val malo = e(3L, "Base", "MALO", false).copy(conHallazgo = true, hallazgoDetalle = "fisura")
        assertEquals(
            listOf(
                FilaIntervenido("Motor 1", "Acople · Bueno"),
                FilaIntervenido("Solo revisados", "Ejes: Bueno"),
                FilaIntervenido("Solo revisados, en Malo", "Base: Malo (problema: fisura)", alerta = true)
            ),
            filasDeConjunto(c, listOf(e(1L, "Acople", "BUENO", true), bueno, malo))
        )
        assertEquals(FilaIntervenido("Motor 1", "No se marcó trabajo"), filasDeConjunto(c, listOf(bueno)).first())
        assertEquals(listOf(FilaIntervenido("Motor-bomba", "Sin elementos marcados")), filasDeConjunto(c, emptyList()))
    }

    @Test
    fun `una visita vieja sale como antes`() {
        assertEquals("Breaker: sulfatado", etiquetaElemento(ItemRef(1L, "Breaker", detalle = "sulfatado")))
        assertNull(textoMedidasDetalle(emptyList()))
    }
}
