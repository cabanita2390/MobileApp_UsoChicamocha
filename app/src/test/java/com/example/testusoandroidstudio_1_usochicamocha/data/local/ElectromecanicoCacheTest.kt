package com.example.testusoandroidstudio_1_usochicamocha.data.local

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.marcasAJson
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.marcasDeJson
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.DisciplinaDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EjecucionResponseDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.ElementoDeConjuntoDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EquipoDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.ItemCatalogoDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.ItemRefDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.MedidaDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.MedidaValorResponseDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.elementosCache
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.medidasDeCache
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Electromecánico (backend V59, Room 62) sin Room ni Android: lo que llega del backend se guarda bien en la
 * caché, y lo encolado o cacheado por una versión anterior se sigue leyendo y enviando igual.
 */
class ElectromecanicoCacheTest {

    @Test
    fun `una visita encolada antes de Room 62 se lee sin medidas ni critico y se envia como antes`() {
        val marca = marcasDeJson("[{\"conjuntoId\":8,\"elementoId\":31,\"equipoId\":5}]").single()
        assertEquals(ElementoMarcado(8L, 31L, null, 5L), marca)
        assertTrue(marca.medidas.isEmpty())
        val dto = marca.toDto()
        assertNull("Sin crítico no se manda el campo", dto.critico)
        assertNull("Sin medidas no se manda el campo", dto.medidas)
    }

    @Test
    fun `lo que solo se califico viaja en la cola y un JSON viejo cuenta como intervenido`() {
        val vieja = marcasDeJson("[{\"conjuntoId\":8,\"elementoId\":31,\"estado\":\"BUENO\"}]").single()
        assertFalse(vieja.soloCalificado)
        assertNull(vieja.toDto().intervenido)

        val marcas = listOf(
            ElementoMarcado(8L, 31L, estado = "BUENO", intervenido = true),
            ElementoMarcado(8L, 32L, estado = "MALO", intervenido = false)
        )
        assertEquals(marcas, marcasDeJson(marcasAJson(marcas)))
        assertEquals(listOf(true, false), marcas.map { it.toDto().intervenido })
    }

    @Test
    fun `la valvula de una linea queda en la cache con su lugar`() {
        val base = EquipoDto(1L, 10L, 103L, "Válvula 1", subsistemaId = 11L, rolPar = "valvula")
        assertEquals("VALVULA", base.toEntity().toDomain().rolPar)
        assertFalse(base.toEntity().toDomain().esDelPar)
        assertNull(base.copy(rolPar = "OTRA_COSA").toEntity().rolPar)
    }

    @Test
    fun `la cola guarda el critico y las medidas de cada elemento`() {
        val marcas = listOf(
            ElementoMarcado(201L, 401L, null, 31L, critico = true, medidas = listOf(MedidaValor(41L, "0.12"), MedidaValor(42L, "SI"))),
            ElementoMarcado(201L, 402L, null, 31L, medidas = listOf(MedidaValor(43L, " ")))
        )
        val leidas = marcasDeJson(marcasAJson(marcas))
        assertEquals(marcas, leidas)
        assertEquals(listOf(true, null), leidas.map { it.toDto().critico })
        assertEquals(listOf("0.12", "SI"), leidas.first().toDto().medidas?.map { it.valor })
        assertNull("Una medida vacía no se manda", leidas.last().toDto().medidas)
    }

    @Test
    fun `las medidas de un elemento pasan por la cache sin las que el telefono no sabe mostrar`() {
        val conjunto = ItemCatalogoDto(
            id = 201L, nombre = "Motor", disciplina = "ELECTROMECANICO",
            elementos = listOf(
                ElementoDeConjuntoDto(
                    id = 401L, nombre = "Alineación láser",
                    medidas = listOf(
                        MedidaDto(41L, "Desalineación horizontal inicial", "NUMERO", "mm", BigDecimal("-10"), BigDecimal("10.5"), false, null),
                        MedidaDto(42L, "Pata coja", "SI_NO"),
                        MedidaDto(43L, "Resultado", "OPCION", opciones = listOf("Dentro de tolerancia", " ", "Fuera de tolerancia")),
                        MedidaDto(44L, "Opción sin opciones", "OPCION", opciones = emptyList()),
                        MedidaDto(45L, "De una versión futura", "FOTO")
                    )
                ),
                ElementoDeConjuntoDto(id = 402L, nombre = "Rodamientos")
            )
        )
        val cache = conjunto.elementosCache()
        assertEquals("", cache.last().medidasJson)
        val medidas = medidasDeCache(cache.first().medidasJson)
        assertEquals(listOf(41L, 42L, 43L), medidas.map { it.id })
        assertEquals(BigDecimal("-10"), medidas[0].minimo)
        assertEquals(BigDecimal("10.5"), medidas[0].maximo)
        assertEquals("mm", medidas[0].unidad)
        assertEquals(MedidaCatalogo.SI_NO, medidas[1].tipo)
        assertTrue(medidas[1].opciones.isEmpty())
        assertEquals(listOf("Dentro de tolerancia", "Fuera de tolerancia"), medidas[2].opciones)
        assertTrue(medidasDeCache("").isEmpty())
        assertTrue(medidasDeCache("{roto").isEmpty())
    }

    @Test
    fun `los conjuntos y el subsistema de un equipo se guardan y uno de un backend anterior queda en su conjunto`() {
        val compartido = EquipoDto(31L, 10L, 103L, "Motor eléctrico 1", conjuntoIds = listOf(103L, 201L), subsistemaId = 1L, subsistemaNombre = " Subsistema 1 ")
            .toEntity()
        assertEquals("103,201", compartido.conjuntoIds)
        val dominio = compartido.toDomain()
        assertTrue(dominio.estaEn(201L))
        assertEquals("Motor eléctrico 1 · Subsistema 1", dominio.nombreConSubsistema)

        val viejo = EquipoDto(32L, 10L, 103L, "Transformador").toEntity()
        assertEquals("103", viejo.conjuntoIds)
        assertNull(viejo.subsistemaNombre)
        assertTrue(viejo.toDomain().estaEn(103L))
        assertFalse(viejo.toDomain().estaEn(201L))
    }

    @Test
    fun `la disciplina trae si pregunta por componentes criticos`() {
        val con = DisciplinaDto("ELECTROMECANICO", "Electromecánico", "M", 3, true, "OBLIGATORIO", true, true, false, true, usaCriticos = true)
        assertTrue(con.toEntity()!!.toDomain().usaCriticos)
        val anterior = con.copy(usaCriticos = null)
        assertFalse(anterior.toEntity()!!.toDomain().usaCriticos)
    }

    @Test
    fun `el detalle de la visita trae el critico y las medidas de cada elemento`() {
        val base = EjecucionResponseDto(
            id = 9L, fecha = "2026-12-03", mesEjecucion = 12, semanaEjecucion = 1, estacionId = 10L, estacionNombre = "Duitama",
            disciplina = "ELECTROMECANICO", tipoMantenimiento = "PREVENTIVO", tipoActividad = "MANTENIMIENTO", actividadId = 22L,
            actividadNombre = "Mantenimiento", esProgramada = true, motivoNoCatalogado = null, resultado = "CONFORME",
            observaciones = "Bien", descripcionLibre = null, responsable = "op", uuidCliente = "u-9", evidencias = emptyList(),
            evidenciaPendiente = false, ediciones = emptyList(),
            elementos = listOf(
                ItemRefDto(401L, "Alineación láser", conjuntoId = 201L, equipoId = 31L, critico = true, medidas = listOf(
                    MedidaValorResponseDto(41L, "Desalineación horizontal inicial", "mm", "0.12"),
                    MedidaValorResponseDto(42L, "Pata coja", null, "SI"),
                    MedidaValorResponseDto(null, "Rota", null, "1")
                )),
                // Como queda un detalle cacheado antes de V59: sin los campos nuevos.
                ItemRefDto(402L, "Rodamientos", conjuntoId = 201L, equipoId = 31L)
            )
        )
        val d = base.toDomain()
        assertTrue(d.elementos.first().critico)
        assertEquals(
            listOf(MedidaDetalle(41L, "Desalineación horizontal inicial", "mm", "0.12"), MedidaDetalle(42L, "Pata coja", null, "SI")),
            d.elementos.first().medidas
        )
        assertFalse(d.elementos.last().critico)
        assertTrue(d.elementos.last().medidas.isEmpty())

        // Al confirmar una visita en la cola local se conserva lo medido.
        val local = base.toEntity(localId = 1).toDomain().elementosMarcados
        assertEquals(listOf(MedidaValor(41L, "0.12"), MedidaValor(42L, "SI")), local.first().medidas)
        assertEquals(listOf(true, false), local.map { it.critico })
    }

    @Test
    fun `el detalle trae el grupo de cada medida, el estado y el critico escrito`() {
        val base = EjecucionResponseDto(
            id = 10L, fecha = "2026-12-03", mesEjecucion = 12, semanaEjecucion = 1, estacionId = 10L, estacionNombre = "Duitama",
            disciplina = "ELECTROMECANICO", tipoMantenimiento = "PREVENTIVO", tipoActividad = "MANTENIMIENTO", actividadId = 22L,
            actividadNombre = "Mantenimiento", esProgramada = true, motivoNoCatalogado = null, resultado = "CONFORME",
            observaciones = "Bien", descripcionLibre = null, responsable = "op", uuidCliente = "u-10", evidencias = emptyList(),
            evidenciaPendiente = false, ediciones = emptyList(), criticoOtro = "Base del motor",
            elementos = listOf(
                ItemRefDto(401L, "Alineación láser", conjuntoId = 201L, equipoId = 31L, estado = "malo", medidas = listOf(
                    MedidaValorResponseDto(41L, "Horizontal", "mm", "0.42", grupo = "Antes de alinear"),
                    MedidaValorResponseDto(42L, "Pata coja", null, "SI", grupo = " ")
                ))
            )
        )
        val d = base.toDomain()
        assertEquals("Base del motor", d.criticoOtro)
        assertEquals("MALO", d.elementos.single().estado)
        // Un backend anterior a V68 no dice si se intervino: sí.
        assertTrue(d.elementos.single().intervenido)
        val calificado = base.copy(elementos = base.elementos!!.map { it.copy(intervenido = false) })
        assertFalse(calificado.toDomain().elementos.single().intervenido)
        assertTrue(calificado.toEntity(localId = 1).toDomain().elementosMarcados.single().soloCalificado)
        // Un grupo en blanco cuenta como sin grupo.
        assertEquals(listOf("Antes de alinear", null), d.elementos.single().medidas.map { it.grupo })
    }
}
