package com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion

import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.SubestacionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

/** El Home se refresca en cada regreso: el mes en curso siempre, el año completo cada 6 horas. */
class CumplimientoHomeTest {

    private val repo = mockk<SubestacionRepository>(relaxed = true)
    private val ahora = 1_800_000_000_000L
    private val horas = 60 * 60 * 1000L

    private fun useCase() = SincronizarCumplimientoAnioUseCase(repo).apply {
        hoy = { LocalDate.of(2027, 6, 10) }
        ahora = { this@CumplimientoHomeTest.ahora }
    }

    @Test
    fun `nunca se bajo el anio completo - baja los 12 meses`() = runTest {
        coEvery { repo.ultimaDescargaCumplimientoAnio(2027) } returns null

        useCase().paraHome()

        coVerify(exactly = 1) { repo.sincronizarCumplimientoDelAnio(2027) }
        coVerify(exactly = 0) { repo.sincronizarCumplimientoMes(any(), any()) }
    }

    @Test
    fun `descarga completa reciente - solo el mes en curso`() = runTest {
        coEvery { repo.ultimaDescargaCumplimientoAnio(2027) } returns ahora - 2 * horas

        useCase().paraHome()

        coVerify(exactly = 1) { repo.sincronizarCumplimientoMes(2027, 6) }
        coVerify(exactly = 0) { repo.sincronizarCumplimientoDelAnio(any()) }
    }

    @Test
    fun `descarga completa de hace mas de 6 horas - baja los 12 meses`() = runTest {
        coEvery { repo.ultimaDescargaCumplimientoAnio(2027) } returns ahora - 7 * horas

        useCase().paraHome()

        coVerify(exactly = 1) { repo.sincronizarCumplimientoDelAnio(2027) }
    }

    @Test
    fun `refresco manual - baja los 12 meses aunque sea reciente`() = runTest {
        coEvery { repo.ultimaDescargaCumplimientoAnio(2027) } returns ahora - 1 * horas

        useCase().paraHome(forzar = true)

        coVerify(exactly = 1) { repo.sincronizarCumplimientoDelAnio(2027) }
        coVerify(exactly = 0) { repo.sincronizarCumplimientoMes(any(), any()) }
    }
}
