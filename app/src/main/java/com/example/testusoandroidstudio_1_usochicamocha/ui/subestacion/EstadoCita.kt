package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionTono
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionTonos
import java.time.LocalDate
import java.time.YearMonth

/**
 * Estado visual de una cita del cronograma, derivado en el cliente (el backend solo
 * expone `cumple`/`ejecutado`) — mismo cálculo que usaba el mock del diseño:
 * cumple → EJECUTADA (sin importar el mes: una cita futura ya registrada, por ejemplo
 * desde "Registrar algo que no está en el cronograma" o adelantando trabajo de campo,
 * cuenta como ejecutada); si no cumple, mes futuro → PROGRAMADA; mes actual → PENDIENTE;
 * mes pasado → VENCIDA. Compartido entre Cronograma y Pendientes para no duplicar la
 * regla. `cumple` se revisa antes que el mes — antes lo hacía después, así que una cita
 * de mes futuro ya registrada se seguía mostrando como "Programada / Sin registrar".
 */
enum class EstadoCita {
    PENDIENTE, VENCIDA, EJECUTADA, PROGRAMADA,
    /**
     * Cita sin mes (backend V62): se hace cuando se pueda hasta el 31/12 de su año. Nunca vence ni pide motivo de
     * retraso, y no cuenta en el avance del mes ni en las vencidas.
     */
    CUANDO_SE_PUEDA
}

data class CitaUi(val cita: CitaProgramada, val estado: EstadoCita)

fun estadoDeCita(cita: CitaProgramada, hoy: LocalDate = LocalDate.now()): EstadoCita {
    val mes = cita.mes ?: return if (cita.cumple) EstadoCita.EJECUTADA else EstadoCita.CUANDO_SE_PUEDA
    val citaYearMonth = YearMonth.of(cita.anio, mes)
    val actual = YearMonth.of(hoy.year, hoy.monthValue)
    return when {
        cita.cumple -> EstadoCita.EJECUTADA
        citaYearMonth > actual -> EstadoCita.PROGRAMADA
        citaYearMonth == actual -> EstadoCita.PENDIENTE
        else -> EstadoCita.VENCIDA
    }
}

/**
 * Tono semántico por estado — igual al `tone`/`qTone` del mock: PENDIENTE es morado
 * (mismo acento que el resto de la UI "activa"), no ámbar. Ámbar en el mock se
 * reserva para avisos/notas, no para el estado de una cita.
 */
fun tonoDeEstado(estado: EstadoCita): SubestacionTono = when (estado) {
    EstadoCita.EJECUTADA -> SubestacionTonos.Ejecutada
    EstadoCita.PENDIENTE -> SubestacionTonos.Pendiente
    EstadoCita.VENCIDA -> SubestacionTonos.Vencida
    EstadoCita.PROGRAMADA -> SubestacionTonos.Programada
    EstadoCita.CUANDO_SE_PUEDA -> SubestacionTonos.Programada
}

fun colorDeEstado(estado: EstadoCita): Color = tonoDeEstado(estado).accent

/** Nombre visible de una disciplina, como lo sirve el backend (CIVIL → Civil); el código si no la conoce. */
fun nombreDisciplina(codigo: String): String =
    com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes.actual.firstOrNull { it.codigo == codigo }?.nombre ?: codigo

/** Cita de una disciplina que todavía no se registra desde el móvil: solo se consulta. */
fun mensajeCapturaEnDesarrollo(disciplina: String): String =
    "La captura de ${nombreDisciplina(disciplina)} aún está en desarrollo. Por ahora esta cita solo se puede consultar; " +
        "el registro se hace cuando la app lo habilite."

/** Cita registrada en este equipo que el servidor rechazó: sigue sin cumplir, el motivo está en la Cola. */
const val MENSAJE_NO_ENVIADA = "No se pudo enviar · revisa la cola"

/** Cita registrada en este equipo que todavía no llega al servidor: no hay detalle que abrir. */
const val MENSAJE_EN_COLA = "Este registro está guardado en el equipo y se enviará al haber señal. El detalle se podrá ver cuando se sincronice."

fun etiquetaDeEstado(estado: EstadoCita): String = when (estado) {
    EstadoCita.EJECUTADA -> "Ejecutada"
    EstadoCita.PENDIENTE -> "Pendiente"
    EstadoCita.VENCIDA -> "Vencida"
    EstadoCita.PROGRAMADA -> "Programada"
    EstadoCita.CUANDO_SE_PUEDA -> "Cuando se pueda"
}

/** Título de la sección de las citas sin mes (backend V62). */
const val TITULO_CUANDO_SE_PUEDA = "Cuando se pueda · año en curso"

/** En el Cronograma dice el año que se está viendo: «Cuando se pueda · 2026». */
fun tituloCuandoSePueda(anio: Int): String = "Cuando se pueda · $anio"

/** «1 pendiente, 1 hecha»: cómo van las citas sin mes, para leerlo sin abrir el grupo. */
fun resumenCuandoSePueda(estados: List<EstadoCita>): String {
    val hechas = estados.count { it == EstadoCita.EJECUTADA }
    val pendientes = estados.size - hechas
    return listOfNotNull(
        "$pendientes ${if (pendientes == 1) "pendiente" else "pendientes"}".takeIf { pendientes > 0 },
        "$hechas ${if (hechas == 1) "hecha" else "hechas"}".takeIf { hechas > 0 }
    ).joinToString(", ")
}

/** «Ejecutada el 03/09» si se sabe la fecha de la visita; si no, el mes de la cita (el cronograma no trae la fecha). */
fun textoEjecutada(cita: CitaProgramada): String =
    cita.fechaEjecucion?.let { f -> runCatching { LocalDate.parse(f.take(10)).format(DD_MM) }.getOrNull() }?.let { "Ejecutada el $it" }
        ?: "Ejecutada en ${cita.mes?.let { nombreMes(it).lowercase() } ?: "el año"}"

private val DD_MM = java.time.format.DateTimeFormatter.ofPattern("dd/MM")

/** Lo que se ve de una cita en su tarjeta: el mes, o hasta cuándo si es sin mes. */
fun periodoDeCita(cita: CitaProgramada): String =
    cita.mes?.let { listOfNotNull("$it/${cita.anio}", semanaDeCita(cita)).joinToString(" · ") } ?: "Hasta el 31/12/${cita.anio}"

/** «Semana 2 (8 al 14)»: en qué semana de su mes está programada; null si no tiene semana. La cuarta llega a fin de mes. */
fun semanaDeCita(cita: CitaProgramada): String? {
    val mes = cita.mes ?: return null
    val semana = cita.semana?.takeIf { it in 1..4 } ?: return null
    val desde = (semana - 1) * 7 + 1
    val hasta = if (semana == 4) YearMonth.of(cita.anio, mes).lengthOfMonth() else desde + 6
    return "Semana $semana ($desde al $hasta)"
}

/** Las citas de un mes que van en la misma semana; [titulo] null = no hay que mostrarlo. */
data class SemanaGrupo(val semana: Int?, val titulo: String?, val citas: List<CitaUi>)

/**
 * Las citas de un mes por semana, de la última a la primera (igual que los meses), y al final las que no tienen semana.
 * Si ninguna la tiene es un solo grupo sin título.
 */
fun porSemana(citas: List<CitaUi>): List<SemanaGrupo> {
    val grupos = citas.groupBy { c -> c.cita.semana?.takeIf { semanaDeCita(c.cita) != null } }
    return grupos.entries.sortedByDescending { it.key ?: 0 }.map { (semana, delGrupo) ->
        SemanaGrupo(semana, (semanaDeCita(delGrupo.first().cita) ?: "Sin semana").takeIf { grupos.keys != setOf(null) }, delGrupo)
    }
}

/** Subtítulo de una semana dentro del mes. */
@Composable
fun TituloSemana(titulo: String) {
    Text(
        titulo,
        color = SubestacionColors.Purple,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.5.sp,
        modifier = Modifier.padding(top = 6.dp)
    )
}

// Etiquetas en español de los códigos que expone el backend — compartidas entre
// Detalle y el resumen del wizard de Captura para no duplicar el mapeo.
val L_ACT = mapOf("INSPECCION" to "Inspección", "MANTENIMIENTO" to "Mantenimiento", "NO_PROGRAMADO" to "No programado", "OTRO" to "Otro")
val L_MANT = mapOf("PREVENTIVO" to "Preventivo", "CORRECTIVO" to "Correctivo", "PREDICTIVO" to "Predictivo", "NO_PROGRAMADO" to "No programado")
val L_RES = mapOf("CONFORME" to "Conforme", "CON_HALLAZGOS" to "Con hallazgos", "REQUIERE_INTERVENCION" to "Requiere intervención")
val L_MOT = mapOf("NO_PROGRAMADO" to "No programado", "OTRO" to "Otro")
val L_FREC = mapOf(
    "MENSUAL" to "Mensual", "BIMESTRAL" to "Bimestral", "TRIMESTRAL" to "Trimestral",
    "SEMESTRAL" to "Semestral", "ANUAL" to "Anual"
)

/** Frecuencia base de la estación en español; un código desconocido se muestra tal cual. */
fun frecuenciaLabel(codigo: String?): String = codigo?.let { L_FREC[it] ?: it } ?: ""

private val NOMBRES_MES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

fun nombreMes(mes: Int): String = NOMBRES_MES.getOrElse(mes - 1) { "Mes $mes" }
