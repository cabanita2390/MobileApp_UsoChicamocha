package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

/** Auditoría H-13: el número de motor llegaba siempre nulo y se mostraban textos inventados («Default …»). */
class MachineDtoTest {

    @Test
    fun `lee numEngine tal como lo envia el backend (MachineResponse)`() {
        val dto = Gson().fromJson(
            """{"id":7,"name":"Retro","belongsTo":"Distrito","model":"416E","brand":"CAT","numEngine":"MTR-991",""" +
                """"numInterIdentification":"RE-02","horometroActual":1500}""",
            MachineDto::class.java
        )
        val maquina = dto.toEntity().toDomain()
        assertEquals("MTR-991", maquina.engineNumber)
        assertEquals("Retro - 416E - RE-02", maquina.etiqueta)
    }

    @Test
    fun `sin datos no inventa valores`() {
        val maquina = Gson().fromJson("""{"id":8,"name":"Motoniveladora"}""", MachineDto::class.java).toEntity().toDomain()
        assertEquals("", maquina.engineNumber)
        assertEquals("", maquina.model)
        assertEquals("Motoniveladora", maquina.etiqueta)
    }
}
