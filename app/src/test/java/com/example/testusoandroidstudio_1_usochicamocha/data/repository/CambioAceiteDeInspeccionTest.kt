package com.example.testusoandroidstudio_1_usochicamocha.data.repository

import android.util.Log
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DocumentoVehiculoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoInspectionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoOilChangeDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoInspectionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoOilChangeEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.request.VehicleOilChangeRequest
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.VehiculoInspectionResponse
import io.mockk.*
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * El cambio de aceite que viene dentro de una inspección de vehículo ya no se pierde si su envío falla:
 * pasa a la cola de cambios de aceite con un UUID fijo (el backend no lo duplica si ya había llegado).
 */
class CambioAceiteDeInspeccionTest {

    private val inspeccionDao = mockk<VehiculoInspectionDao>(relaxed = true)
    private val oilDao = mockk<VehiculoOilChangeDao>(relaxed = true)
    private val api = mockk<ApiService>()
    private val repo = VehiculoInspectionRepositoryImpl(
        inspeccionDao, mockk<VehiculoDao>(relaxed = true), mockk<DocumentoVehiculoDao>(relaxed = true), api, oilDao
    )

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        coEvery { inspeccionDao.isInspectionAlreadySynced(any()) } returns false
        coEvery { inspeccionDao.acquireInspectionLock(any()) } returns 1
        coEvery { api.submitVehiculoInspection(any()) } returns Response.success(VehiculoInspectionResponse(10L, "ok"))
    }

    @After
    fun tearDown() = unmockkAll()

    private fun inspeccion() = VehiculoInspectionEntity(
        UUID = "insp-1", timestamp = 1_700_000_000_000L, placaVehiculo = "ABC123", marca = "Toyota",
        tipoVehiculo = "CAMIONETA", kilometrajeReportado = 50_000, responsableInspeccion = "op",
        aprobadoRuta = true, observacionesFinales = "", nivelAceite = "B", nivelRefrigerante = "B",
        nivelFrenos = "B", estadoLlantas = "B", lucesGeneral = "B", estadoVisual = "B", limpiezaGeneral = "B",
        checkSoat = "B", checkTecno = "B", checkLicencia = "B", checkExtintor = "B", vigenciaExtintor = "",
        fechaVencSoat = "", fechaVencTecno = "", fechaVencLicencia = "",
        registrarCambioAceite = true, oilType = "motor", oilBrandId = 3L, oilIntervalKm = 5000, oilQuantity = 4.5,
        tieneBotiquin = true, tieneSeñalizacion = true, tieneLineasEmergencia = true, tieneLlantaRepuesto = true,
        tieneGatoHidraulico = true, saludFisica = true, saludMental = true, sobrio = true, medicamentos = false,
        conscienteResponsabilidad = true, condicionParaConducir = true
    )

    @Test
    fun `si el cambio de aceite se envia bien no queda nada en la cola`() = runTest {
        val enviado = slot<VehicleOilChangeRequest>()
        coEvery { api.registerVehicleOilChange(capture(enviado)) } returns Response.success(Unit)

        assertTrue(repo.syncInspection(inspeccion()).isSuccess)

        assertEquals(uuidCambioAceiteDe("insp-1"), enviado.captured.uuidCliente)
        assertFalse("hora local, sin Z", enviado.captured.dateStamp.endsWith("Z"))
        coVerify(exactly = 0) { oilDao.insert(any()) }
    }

    @Test
    fun `sin señal el cambio de aceite pasa a la cola con el mismo uuid`() = runTest {
        coEvery { api.registerVehicleOilChange(any()) } throws IOException("sin red")
        val guardado = slot<VehiculoOilChangeEntity>()
        coEvery { oilDao.insert(capture(guardado)) } returns 1L

        assertTrue(repo.syncInspection(inspeccion()).isSuccess)

        with(guardado.captured) {
            assertEquals("ABC123", placa)
            assertEquals(uuidCambioAceiteDe("insp-1"), uuidCliente)
            assertEquals(4.5, quantity!!, 0.0)
            assertEquals(50_000, kmAtChange)
            assertFalse(rechazado)
        }
    }

    @Test
    fun `un 400 lo deja en la cola como rechazado con el motivo`() = runTest {
        coEvery { api.registerVehicleOilChange(any()) } returns
            Response.error(400, """{"message":"Marca de aceite inactiva"}""".toResponseBody())
        val guardado = slot<VehiculoOilChangeEntity>()
        coEvery { oilDao.insert(capture(guardado)) } returns 1L

        repo.syncInspection(inspeccion())

        assertTrue(guardado.captured.rechazado)
        assertEquals("Marca de aceite inactiva", guardado.captured.errorServidor)
    }

    @Test
    fun `el uuid del cambio es siempre el mismo para la misma inspeccion`() {
        assertEquals(uuidCambioAceiteDe("x"), uuidCambioAceiteDe("x"))
        assertTrue(uuidCambioAceiteDe("x") != uuidCambioAceiteDe("y"))
        assertEquals(36, uuidCambioAceiteDe("x").length)
    }
}
