package com.example.testusoandroidstudio_1_usochicamocha.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.repository.SubestacionRepositoryImpl
import com.example.testusoandroidstudio_1_usochicamocha.data.repository.marcarRegistrosLocales
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

/**
 * Un rechazo permanente del servidor (4xx) dejaba la visita reintentándose para siempre y la Cola no
 * decía por qué. Ahora queda rechazada con el motivo; 5xx, 401, 408 y 429 se siguen reintentando.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RechazoServidorTest {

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

    private fun cita() = CitaProgramada(
        programacionId = 84, anio = 2026, mes = 12, estacionId = 13, estacionNombre = "Holanda",
        estacionTipo = "BOMBEO", actividadId = 5, actividadNombre = "Inspección", ejecutado = 0, cumple = false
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

    private fun apiQueResponde(codigo: Int, cuerpo: String): ApiService = mockk<ApiService>().also { api ->
        coEvery { api.registrarEjecucionSubestacion(any()) } returns
            Response.error(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
    }

    private suspend fun enviar(api: ApiService) =
        repositorio(api).syncEjecucion(ejecucionDao.getByUuid(uuid)!!.toDomain())

    @Test
    fun `un 400 deja el registro rechazado con el motivo del servidor y ya no se reintenta solo`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())
        val api = apiQueResponde(400, """{"timestamp":"2026-12-05T10:00:00","status":400,"error":"Bad Request","message":"La actividad ya no está activa","path":"/api/v1/substation/ejecuciones"}""")

        assertTrue(enviar(api).isFailure)

        val fila = ejecucionDao.getByUuid(uuid)!!
        assertTrue(fila.rechazado)
        assertEquals("La actividad ya no está activa", fila.errorServidor)
        assertFalse(fila.isSyncing)
        assertTrue(ejecucionDao.getPendingFlow().first().isEmpty())
        // Sigue en la Cola para que el técnico vea por qué.
        val enCola = ejecucionDao.getColaFlow().first().single().entity.toDomain()
        assertTrue(enCola.rechazado)
        assertEquals("La actividad ya no está activa", enCola.errorServidor)
        // Un segundo intento (otro worker) no lo vuelve a mandar.
        assertTrue(enviar(api).isSuccess)
        coVerify(exactly = 1) { api.registrarEjecucionSubestacion(any()) }
    }

    @Test
    fun `un 4xx sin motivo legible usa el texto generico con el codigo`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())

        enviar(apiQueResponde(404, ""))

        assertEquals("El servidor rechazó el registro (código 404)", ejecucionDao.getByUuid(uuid)!!.errorServidor)
    }

    @Test
    fun `un 500 sigue pendiente y se reintenta`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())

        assertTrue(enviar(apiQueResponde(500, """{"error":"Error interno"}""")).isFailure)

        val fila = ejecucionDao.getByUuid(uuid)!!
        assertFalse(fila.rechazado)
        assertNull(fila.errorServidor)
        assertTrue(fila.syncFallido)
        assertEquals(uuid, ejecucionDao.getPendingFlow().first().single().uuidCliente)
    }

    @Test
    fun `401, 408 y 429 no son rechazos permanentes`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())
        for (codigo in listOf(401, 408, 429)) {
            enviar(apiQueResponde(codigo, """{"error":"espera"}"""))
            assertFalse("código $codigo", ejecucionDao.getByUuid(uuid)!!.rechazado)
        }
        assertEquals(uuid, ejecucionDao.getPendingFlow().first().single().uuidCliente)
    }

    @Test
    fun `reintentar lo devuelve a la cola de envio`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())
        enviar(apiQueResponde(400, """{"error":"La orden fue anulada"}"""))
        assertEquals("La orden fue anulada", ejecucionDao.getByUuid(uuid)!!.errorServidor)

        repositorio(mockk()).reintentarRechazado(uuid)

        val fila = ejecucionDao.getByUuid(uuid)!!
        assertFalse(fila.rechazado)
        assertNull(fila.errorServidor)
        assertEquals(uuid, ejecucionDao.getPendingFlow().first().single().uuidCliente)
    }

    @Test
    fun `descartar es borrado logico - no se envia, no sale en la Cola y la orden vuelve`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion(ordenId = 7))
        enviar(apiQueResponde(400, """{"error":"La orden fue anulada"}"""))

        repositorio(mockk()).descartarEjecucion(uuid)

        val fila = ejecucionDao.getByUuid(uuid)!! // sigue en la tabla
        assertTrue(fila.descartado)
        assertTrue(ejecucionDao.getPendingFlow().first().isEmpty())
        assertTrue(ejecucionDao.getColaFlow().first().isEmpty())
        assertTrue(ejecucionDao.ordenesEnCola().isEmpty())
        assertEquals(0, ejecucionDao.acquireLock(uuid))
    }

    @Test
    fun `una cita con su registro rechazado no queda cumplida y avisa, descartado ni avisa`() = runTest {
        ejecucionDao.insertEjecucion(ejecucion())
        enviar(apiQueResponde(400, """{"error":"No"}"""))

        val conRechazo = marcarRegistrosLocales(listOf(cita()), ejecucionDao.getConCita()).single()
        assertFalse(conRechazo.cumple)
        assertTrue(conRechazo.noEnviada)

        ejecucionDao.descartar(uuid)
        val sinNada = marcarRegistrosLocales(listOf(cita()), ejecucionDao.getConCita()).single()
        assertFalse(sinNada.cumple)
        assertFalse(sinNada.noEnviada)
    }

    @Test
    fun `guardar dos veces el mismo uuidCliente deja un solo registro en el equipo`() = runTest {
        val repo = repositorio(mockk())
        val registro = ejecucion().toDomain()

        repo.saveEjecucionLocally(registro, emptyList())
        repo.saveEjecucionLocally(registro, emptyList())

        assertEquals(1, ejecucionDao.getPendingFlow().first().size)
    }
}
