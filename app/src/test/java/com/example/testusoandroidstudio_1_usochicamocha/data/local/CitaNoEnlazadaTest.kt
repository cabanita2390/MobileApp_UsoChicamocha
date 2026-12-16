package com.example.testusoandroidstudio_1_usochicamocha.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EjecucionResponseDto
import com.example.testusoandroidstudio_1_usochicamocha.data.repository.AVISO_CITA_NO_ENLAZADA
import com.example.testusoandroidstudio_1_usochicamocha.data.repository.SubestacionRepositoryImpl
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

/**
 * Auditoría S-04: dos operarios registran la misma cita sin señal. El servidor guarda la segunda visita
 * pero sin la cita (una cita = una visita) y antes nadie se lo decía al técnico. Ahora la Cola lo avisa.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class CitaNoEnlazadaTest {

    private lateinit var db: AppDatabase
    private lateinit var ejecucionDao: EjecucionDao

    private val uuid = "4f1c2a8e-6b0d-4c55-9a51-1d2e3f4a5b6c"

    private fun ejecucion(programacionId: Long? = 84, ordenId: Long? = null) = EjecucionEntity(
        uuidCliente = uuid,
        fecha = "2026-12-05",
        mesEjecucion = 12,
        semanaEjecucion = 1,
        estacionId = 13,
        estacionNombre = "Holanda",
        tipoMantenimiento = "PREVENTIVO",
        tipoActividad = "INSPECCION",
        actividadId = 5,
        programacionId = programacionId,
        esProgramada = programacionId != null,
        ordenId = ordenId,
        resultado = "CONFORME",
        observaciones = "Sin novedad"
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        ejecucionDao = db.ejecucionDao()
    }

    @After
    fun tearDown() = db.close()

    private fun repositorio(api: ApiService) = SubestacionRepositoryImpl(
        ApplicationProvider.getApplicationContext(), ejecucionDao, db.estacionCacheDao(), db.actividadCacheDao(),
        db.imageDao(), api, db.cumplimientoCacheDao(), db.ejecucionDetalleCacheDao(), db.ejecucionNoProgramadaCacheDao(),
        db.ordenAsignadaCacheDao(), mockk(relaxed = true), db.itemIntervenidoCacheDao(), db.disciplinaCacheDao(),
        db.conjuntoElementoCacheDao(), db.equipoCacheDao(), db.motivoRetrasoCacheDao()
    )

    /** Respuesta 200 del servidor con la cita que quedó enlazada (null = guardada sin cita). */
    private fun apiQueGuarda(programacionGuardada: Long?): ApiService = mockk<ApiService>().also { api ->
        val json = """{"id":501,"fecha":"2026-12-05","mesEjecucion":12,"semanaEjecucion":1,"estacionId":13,
            "estacionNombre":"Holanda","disciplina":"CIVIL","tipoMantenimiento":"PREVENTIVO","tipoActividad":"INSPECCION",
            "esProgramada":${programacionGuardada != null},"resultado":"CONFORME","observaciones":"Sin novedad",
            "responsable":"Operario","uuidCliente":"$uuid","evidencias":[],"evidenciaPendiente":false,"ediciones":[],
            "programacionId":${programacionGuardada ?: "null"}}"""
        coEvery { api.registrarEjecucionSubestacion(any()) } returns
            Response.success(com.google.gson.Gson().fromJson(json, EjecucionResponseDto::class.java))
    }

    private suspend fun enviar(api: ApiService) =
        repositorio(api).syncEjecucion(ejecucionDao.getByUuid(uuid)!!.toDomain())

    @Test
    fun `cita ya registrada por otro - se envia, queda en la Cola con el aviso hasta Entendido`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())

        assertTrue(enviar(apiQueGuarda(programacionGuardada = null)).isSuccess)

        val fila = ejecucionDao.getByUuid(uuid)!!
        assertTrue(fila.isSynced)
        assertEquals(AVISO_CITA_NO_ENLAZADA, fila.avisoCita)
        assertTrue("ya no se reenvía", ejecucionDao.getPendingFlow().first().isEmpty())
        val enCola = ejecucionDao.getColaFlow().first().single().entity.toDomain()
        assertEquals(AVISO_CITA_NO_ENLAZADA, enCola.avisoCita)

        repositorio(mockk()).quitarAvisoCita(uuid)

        assertTrue(ejecucionDao.getColaFlow().first().isEmpty())
        assertNull(ejecucionDao.getByUuid(uuid)!!.avisoCita)
    }

    @Test
    fun `cita enlazada - sin aviso y sale de la Cola`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())

        assertTrue(enviar(apiQueGuarda(programacionGuardada = 84)).isSuccess)

        assertNull(ejecucionDao.getByUuid(uuid)!!.avisoCita)
        assertTrue(ejecucionDao.getColaFlow().first().isEmpty())
    }

    @Test
    fun `visita libre u orden de trabajo - nunca avisa`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion(programacionId = null))
        enviar(apiQueGuarda(programacionGuardada = null))
        assertNull(ejecucionDao.getByUuid(uuid)!!.avisoCita)

        ejecucionDao.insertEjecucion(ejecucion(programacionId = 84, ordenId = 7).copy(isSynced = false))
        enviar(apiQueGuarda(programacionGuardada = null))
        assertNull(ejecucionDao.getByUuid(uuid)!!.avisoCita)
    }
}
