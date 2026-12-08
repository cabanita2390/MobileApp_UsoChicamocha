package com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion

import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.SubestacionRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * Refresca en segundo plano el caché de cumplimiento de los 12 meses del año
 * (best-effort: no bloquea la UI, que ya lee de Room vía [ObtenerCumplimientoAnioLocalUseCase]).
 * Se dispara al entrar a Pendientes/Home y también periódicamente desde SyncDataWorker,
 * igual que el catálogo de estaciones/actividades.
 *
 * En enero y febrero también refresca el año anterior ([VentanaVencidas]); si eso falla no
 * invalida el año actual.
 */
class SincronizarCumplimientoAnioUseCase @Inject constructor(
    private val repository: SubestacionRepository
) {
    companion object {
        /** El Home vuelve a bajar los 12 meses solo si la última descarga completa es más vieja que esto. */
        internal const val EDAD_MAXIMA_COMPLETO_MS = 6 * 60 * 60 * 1000L
    }

    /** Fecha de hoy (se reemplaza en tests). */
    internal var hoy: () -> LocalDate = { LocalDate.now() }

    /** Hora actual en epoch ms (se reemplaza en tests). */
    internal var ahora: () -> Long = { System.currentTimeMillis() }

    suspend operator fun invoke(anio: Int): Result<Unit> {
        if (VentanaVencidas.incluyeAnioAnterior(hoy())) repository.sincronizarCumplimientoDelAnio(anio - 1)
        return repository.sincronizarCumplimientoDelAnio(anio)
    }

    /**
     * Para el Home, que se refresca en cada regreso a la pantalla: el mes en curso siempre (1 llamada);
     * los otros 11 solo si la última descarga completa tiene más de 6 horas o nunca se hizo. [forzar]
     * (refresco manual) baja todo.
     */
    suspend fun paraHome(forzar: Boolean = false): Result<Unit> {
        val hoy = hoy()
        val ultima = repository.ultimaDescargaCumplimientoAnio(hoy.year)
        val ahora = ahora()
        // Una marca "del futuro" (reloj del teléfono cambiado) también se trata como vieja.
        val completoViejo = ultima == null || ultima > ahora || ahora - ultima > EDAD_MAXIMA_COMPLETO_MS
        return if (forzar || completoViejo) invoke(hoy.year)
        else repository.sincronizarCumplimientoMes(hoy.year, hoy.monthValue)
    }
}
