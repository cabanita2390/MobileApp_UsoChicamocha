package com.example.testusoandroidstudio_1_usochicamocha.domain.model

import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.DondeProblemaDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.dondeProblemaACache
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.dondeProblemaDeCache
import org.junit.Assert.assertEquals
import org.junit.Test

class ProblemaOrdenTest {

    @Test
    fun `linea completa - conjunto, equipo, elemento y detalle`() {
        assertEquals(
            "Motores › Motor 1 › Rodamiento: Suena al arrancar",
            ProblemaOrden("Motores", "Motor 1", "Rodamiento", "Suena al arrancar").linea()
        )
    }

    @Test
    fun `sin equipo se omite`() {
        assertEquals("Tablero › Breaker: Caliente", ProblemaOrden("Tablero", null, "Breaker", "Caliente").linea())
    }

    @Test
    fun `equipo igual al conjunto se omite`() {
        assertEquals("Transformador › Aceite", ProblemaOrden("Transformador", "Transformador", "Aceite", null).linea())
    }

    @Test
    fun `sin detalle no lleva dos puntos`() {
        assertEquals("Motores › Motor 2 › Sello", ProblemaOrden("Motores", "Motor 2", "Sello", "  ").linea())
    }

    @Test
    fun `sin conjunto (visita vieja) queda el equipo y el elemento`() {
        assertEquals("Bomba 1 › Empaque: Gotea", ProblemaOrden(null, "Bomba 1", "Empaque", "Gotea").linea())
    }

    @Test
    fun `cache - ida y vuelta y vacios`() {
        val json = dondeProblemaACache(
            listOf(
                DondeProblemaDto("Rodamiento", "Motores", "Motor 1", "Suena"),
                DondeProblemaDto(null, "Motores", null, "sin nombre: se descarta")
            )
        )
        assertEquals(listOf(ProblemaOrden("Motores", "Motor 1", "Rodamiento", "Suena")), dondeProblemaDeCache(json))
        assertEquals("", dondeProblemaACache(null))
        assertEquals("", dondeProblemaACache(emptyList()))
        assertEquals(emptyList<ProblemaOrden>(), dondeProblemaDeCache(""))
        assertEquals(emptyList<ProblemaOrden>(), dondeProblemaDeCache("{dañado"))
    }

    @Test
    fun `dto - campo ausente (backend viejo) queda null y el que llega se lee`() {
        val gson = com.google.gson.Gson()
        val viejo = gson.fromJson(
            """{"orden":{"id":1},"evidenciasHallazgo":[],"motivoDevolucion":null}""",
            com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.OrdenAsignadaDto::class.java
        )
        assertEquals("", dondeProblemaACache(viejo.dondeProblema))
        val nuevo = gson.fromJson(
            """{"orden":{"id":1},"dondeProblema":[{"id":31,"nombre":"Breaker","conjuntoId":8,"conjuntoNombre":"Tablero",""" +
                """"equipoId":null,"equipoNombre":null,"conHallazgo":true,"hallazgoDetalle":"Caliente","critico":false,"medidas":[]}]}""",
            com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.OrdenAsignadaDto::class.java
        )
        assertEquals(
            listOf("Tablero › Breaker: Caliente"),
            dondeProblemaDeCache(dondeProblemaACache(nuevo.dondeProblema)).map { it.linea() }
        )
        // Los ids viajan a la caché: con ellos la corrección de la orden empieza con eso marcado.
        val leido = dondeProblemaDeCache(dondeProblemaACache(nuevo.dondeProblema)).single()
        assertEquals(31L, leido.elementoId)
        assertEquals(8L, leido.conjuntoId)
        assertEquals(null, leido.equipoId)
    }
}
