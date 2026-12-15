package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura.textoRepuestoCatalogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lo que baja del catálogo de Electromecánico (backend V61) y queda en la caché del teléfono (Room 66). */
class CatalogoElectromecanicoDtoTest {

    private val conjunto = ItemCatalogoDto(
        id = 500L, nombre = "Motor-bomba", disciplina = "ELECTROMECANICO", esPar = true,
        elementos = listOf(
            ElementoDeConjuntoDto(
                601L, "Rodamientos de la bomba",
                repuestos = listOf(
                    RepuestoDto(91L, "6309-2RS", provisional = true),
                    RepuestoDto(90L, "6310 ZZ")
                ),
                destino = "bomba", listaRepuestosId = 7L, listaRepuestosNombre = " Rodamientos de bombas "
            ),
            ElementoDeConjuntoDto(
                604L, "Alineación láser", pasoPropio = true,
                medidas = listOf(MedidaDto(701L, "Horizontal", "NUMERO", unidad = "mm", grupo = " Antes de alinear "))
            ),
            ElementoDeConjuntoDto(605L, "Acople", destino = "OTRA_COSA")
        )
    )

    @Test
    fun `los repuestos por revisar quedan en la cache, al final y marcados`() {
        val cache = conjunto.elementosCache()
        val repuestos = repuestosDeCache(cache[0].repuestosJson)
        assertEquals(listOf(90L, 91L), repuestos.map { it.id })
        assertFalse(repuestos[0].provisional)
        assertTrue(repuestos[1].provisional)
        assertEquals("6309-2RS · Por revisar", textoRepuestoCatalogo(repuestos[1]))
        assertEquals("6310 ZZ", textoRepuestoCatalogo(repuestos[0]))
        assertEquals(7L, cache[0].listaRepuestosId)
        assertEquals("Rodamientos de bombas", cache[0].listaRepuestosNombre)
        // Sin lista no se guarda nombre.
        assertEquals(null, cache[1].listaRepuestosNombre)
    }

    @Test
    fun `destino, paso aparte, grupo de la medida y par llegan normalizados`() {
        val cache = conjunto.elementosCache()
        assertEquals(ElementoDeConjunto.BOMBA, cache[0].destino)
        assertTrue(cache[1].pasoPropio)
        assertEquals("Antes de alinear", medidasDeCache(cache[1].medidasJson).single().grupo)
        // Un destino desconocido (backend más nuevo) cuenta como de los dos.
        assertEquals(null, cache[2].destino)
        assertTrue(conjunto.toEntity("CONJUNTO").esPar)
    }
}
