package com.example.testusoandroidstudio_1_usochicamocha.data.repository

import android.util.Log
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DocumentoVehiculoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoVehiculoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.DocumentoVehiculoResponse
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/**
 * La sincronización general guarda el día de vencimiento, no solo el mes: sin señal la inspección se
 * evalúa con esta caché y un documento vigente hasta el 13 no puede salir vencido desde el 2.
 */
class VencimientosVehiculoCacheTest {

    private val vehiculoDao = mockk<VehiculoDao>(relaxed = true)
    private val documentoDao = mockk<DocumentoVehiculoDao>(relaxed = true)
    private val api = mockk<ApiService>()
    private val repo = VehiculoInspectionRepositoryImpl(
        mockk(relaxed = true), vehiculoDao, documentoDao, api, mockk(relaxed = true)
    )

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
    }

    @After
    fun tearDown() = unmockkAll()

    @Test
    fun `la cache de documentos guarda la fecha completa`() = runTest {
        every { vehiculoDao.getAllVehicles() } returns
            flowOf(listOf(VehiculoEntity(2, "ABC123", "Toyota", "CAMIONETA", 50_000)))
        coEvery { api.getDocumentosVehiculo(2) } returns Response.success(
            DocumentoVehiculoResponse(
                2, "2027-01-13", "Vigente", null, "2027-07-20", "Vigente", null, null, "2027-09-01", "Vigente", null
            )
        )
        val guardados = slot<List<DocumentoVehiculoEntity>>()
        coEvery { documentoDao.refreshForPlaca("ABC123", capture(guardados)) } just Runs

        assertTrue(repo.syncAllVehiclesDocuments().isSuccess)

        assertEquals(
            mapOf("SOAT" to "2027-01-13", "TECNO" to "2027-07-20", "EXTINTOR" to "2027-09-01"),
            guardados.captured.associate { it.tipoDocumento to it.vigencia }
        )
    }
}
