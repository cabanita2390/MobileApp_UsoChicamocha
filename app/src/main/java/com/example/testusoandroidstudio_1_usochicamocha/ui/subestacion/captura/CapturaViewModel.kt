package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.ui.shared.mensajeParaUsuario
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testusoandroidstudio_1_usochicamocha.data.local.BorradoresCaptura
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ActividadCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EstacionCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionEdicion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.capturaMovil
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.usaIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.usaRepuestos
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.usaCriticos
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.usaEstado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.usaEquipos
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCambiado
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEquiposUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemRef
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.de
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.claveObsFrecuentes
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerItemsIntervenidosUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.LocalSyncCoordinator
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.EditarEjecucionUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.GuardarEjecucionLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerObservacionesFrecuentesUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerActividadesCacheUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerDetalleEjecucionUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerEstacionesCacheUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerCitaLocalUseCase
import com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerPendientesUseCase
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.EstadoCita
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.estadoDeCita
import com.example.testusoandroidstudio_1_usochicamocha.util.ImageUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.min

/**
 * Estado del wizard de captura de una visita de mantenimiento civil (4 pasos:
 * Contexto/Actividad/Resultado/Evidencia). Un solo StateFlow con todos los campos
 * del formulario, mismo patrón que FormViewModel.FormUiState — no hay librería de
 * paginación, el paso actual solo condiciona qué sub-sección se muestra.
 *
 * Modo edición (editar una ejecución ya sincronizada, con motivoEdicion e historial)
 * queda fuera de este ViewModel a propósito — ver M6 en el plan de implementación.
 */
data class CapturaUiState(
    val currentStep: Int = 1,
    val programacionId: Long? = null,
    /**
     * Orden de trabajo (OT-EB) que corrige un hallazgo. Se registra como una cita: estación,
     * actividad y tipo de mantenimiento (correctivo) fijos, y la foto del después es obligatoria.
     */
    val ordenId: Long? = null,
    val orden: com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada? = null,
    // Mes (1-12) en que el cronograma programó esta cita — solo para mostrarlo en la
    // tarjeta "Del cronograma" de PasoCita, no se usa para nada más.
    val mesProgramado: Int? = null,

    // Modo edición (M6) — corrige una ejecución ya sincronizada, requiere red y un
    // motivo de al menos 15 caracteres. Estación/disciplina/programacionId no se tocan.
    val editandoId: Long? = null,
    /** Versión de la visita que se abrió para editar (backend V66; null en backends anteriores). */
    val versionEditando: Int? = null,
    val cargandoEdicion: Boolean = false,
    val motivoEdicion: String = "",
    val errorEdicion: String? = null,
    // MOV-02 (D1): un registro que viene de una cita conserva su actividad — el backend
    // rechaza el cambio. En edición se muestra fija y no se puede pasar a registro libre.
    val actividadBloqueada: Boolean = false,

    // Paso 1 — Contexto
    val fecha: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val estacionId: Long? = null,
    val estacionNombre: String = "",
    val responsableNombre: String = "",
    /** En edición: quien registró originalmente. El responsable no cambia al editar; el usuario en
     *  sesión (responsableNombre) queda solo como quien editó, en el historial. */
    val responsableOriginal: String = "",
    val mesEjecucion: Int = LocalDate.now().monthValue,
    val semanaEjecucion: Int = semanaDeDia(LocalDate.now().dayOfMonth),
    val periodoAjustadoManualmente: Boolean = false,

    // Disciplina del registro. Decide el catálogo de actividades, las observaciones sugeridas y si
    // aparece el paso «¿Qué se intervino?». Una disciplina sin captura móvil (Electromecánico) no se
    // deja elegir: muestra el aviso de "en desarrollo" (ver `onDisciplinaSeleccionada`).
    val disciplinaSeleccionada: String = "CIVIL",
    /** Disciplinas y sus reglas, como las sirve el backend (ver DisciplinasVigentes). */
    val disciplinas: List<Disciplina> = emptyList(),
    val mostrarAlertaDisciplinaEnDesarrollo: Boolean = false,
    /** Qué disciplina no disponible tocó el técnico — para mostrarla por nombre en el diálogo. */
    val disciplinaSeleccionadaPendiente: String? = null,

    // Paso 2 — Actividad
    val tipoActividad: String = "",
    val tipoMantenimiento: String = "",
    /** Observaciones más usadas por tipo de actividad (registros reales, último sync). */
    val obsFrecuentes: Map<String, List<String>> = emptyMap(),
    /** «¿Otro componente crítico?» más escritos, por disciplina (del servidor, último sync). */
    val criticosFrecuentes: Map<String, List<String>> = emptyMap(),
    /** Repuestos escritos con «Otro» en visitas que siguen en la cola de este teléfono, por parte. */
    val repuestosOtroEnCola: Map<String, List<String>> = emptyMap(),
    val modoLibre: Boolean = false,
    val actividadId: Long? = null,
    val actividadNombre: String? = null,
    val descripcionLibre: String = "",

    // Registro libre: si la estación elegida tiene una cita pendiente/vencida del
    // cronograma, se sugiere acá en vez de dejar que el técnico cree un registro
    // huérfano que no resuelve nada en Cronograma/Pendientes.
    val citaSugerida: CitaProgramada? = null,
    val citaSugeridaEstado: EstadoCita? = null,

    // «¿Por qué no se hizo a tiempo?»: la visita queda en una cita VENCIDA (ver `pideMotivoRetraso`).
    /** La cita enlazada estaba vencida (llega por la ruta o al vincular la cita sugerida). */
    val citaVencida: Boolean = false,
    /** Lo elegido: un motivo del catálogo o «Otro motivo» con su texto. */
    val retraso: EleccionRetraso = EleccionRetraso(),
    /** Motivos activos guardados en el teléfono (mant_motivo_retraso_cache), por orden. */
    val motivosRetraso: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso> = emptyList(),
    /** Al editar: el registro trae motivo de retraso (solo entonces aparece el bloque). */
    val retrasoEnEdicion: Boolean = false,
    /** Al editar: nombre del motivo que trae el registro (por si ya no está en el teléfono). */
    val motivoRetrasoNombreEdicion: String? = null,

    // Paso «¿Qué se intervino?»: conjuntos marcados y, dentro de cada uno, sus elementos.
    val conjuntosSeleccionados: Set<Long> = emptySet(),
    val conjuntoOtroActivo: Boolean = false,
    val conjuntoOtro: String = "",
    /** Elementos marcados, cada uno dentro de su conjunto ("Fusibles" del Transformador ≠ de la Subestación). */
    val elementosMarcados: Set<MarcaElemento> = emptySet(),
    /** Texto de los elementos que lo piden ("Estado físico": cómo se encuentra). */
    val detallesElemento: Map<MarcaElemento, String> = emptyMap(),
    /** Conjuntos con "Otro elemento" abierto, y lo escrito en cada uno. */
    val otrosElementosActivos: Set<Long> = emptySet(),
    val otrosElementos: Map<Long, String> = emptyMap(),
    /** Al editar una visita anterior al ajuste: sus elementos sin conjunto, que se conservan tal cual. */
    val elementosSinConjunto: List<ItemRef> = emptyList(),
    val busquedaElemento: String = "",

    // Hoja de vida: en cuál equipo («¿Cuál motor?»), repuestos cambiados y horas del horómetro.
    /** Equipos elegidos en cada conjunto que tiene varios por estación (conjuntoId → equipos). */
    val equiposElegidos: Map<Long, Set<Long>> = emptyMap(),
    /** «¿Cuál línea?» en los conjuntos por par (backend V61): conjunto → líneas elegidas. */
    val lineasElegidas: Map<Long, Set<Long>> = emptyMap(),
    /** «¿En qué trabajaste?» en cada línea con motor y bomba: (conjunto, línea) → MOTOR, BOMBA o AMBOS. */
    val partesLinea: Map<Pair<Long, Long>, String> = emptyMap(),
    /** «¿De cuál es?» del «Otro elemento» en un conjunto por par: conjunto → MOTOR, BOMBA o AMBOS. */
    val otrosDestino: Map<Long, String> = emptyMap(),
    /** Elementos de paso aparte (alineación láser) a los que se respondió «No»; con «Sí» quedan marcados. */
    val pasoPropioNo: Set<MarcaElemento> = emptySet(),
    /** Cómo quedó cada elemento de lo intervenido, marcado o no (backend V61 y V68): BUENO, REGULAR o MALO. */
    val estados: Map<MarcaElemento, String> = emptyMap(),
    /**
     * Al editar: los grupos (conjunto y equipo o línea) que ya traía la visita, y lo que traía calificado. Una visita
     * de antes de V68 solo calificaba lo marcado: en sus grupos no se exige lo demás (misma regla del servidor).
     */
    val gruposVisita: Set<Triple<Long, Long?, Long?>> = emptySet(),
    val calificadosVisita: Set<MarcaElemento> = emptySet(),
    /** Al editar: conjuntos que la visita traía sin ningún elemento. */
    val conjuntosVisitaVacios: Set<Long> = emptySet(),
    /** Cómo quedó el «Otro elemento» de cada conjunto. */
    val estadosOtro: Map<Long, String> = emptyMap(),
    /** «¿Otro componente? Escribe cuál» (P2, backend V61): el crítico que no está entre lo marcado. */
    val criticoOtro: String = "",
    /** Con hallazgo: dónde está el problema (de lo marcado en «¿Qué se intervino?») y qué le encontró. */
    val problemas: Set<MarcaElemento> = emptySet(),
    val detallesProblema: Map<MarcaElemento, String> = emptyMap(),
    /** «¿Cambiaste algún repuesto?»: null = todavía no responde. */
    val cambioRepuestos: Boolean? = null,
    /** Lo marcado en cada parte del paso «Repuestos»: una o varias opciones, cada una con su cantidad. */
    val repuestosElegidos: Map<MarcaElemento, List<EleccionRepuesto>> = emptyMap(),
    /** La parte abierta en «Repuestos» (se ve una a la vez). */
    val parteAbierta: MarcaElemento? = null,
    /** Horas escritas por equipo (texto tal cual) y las que el operario confirmó en «¿Seguro?». */
    val horasEscritas: Map<Long, String> = emptyMap(),
    val horasConfirmadas: Set<Long> = emptySet(),
    /** Medidas escritas en cada elemento marcado (D13): medidaId → texto tal cual (número, SI / NO u opción). */
    val medidasEscritas: Map<MarcaElemento, Map<Long, String>> = emptyMap(),
    /** «¿Se intervino algún componente crítico?» (pregunta 21): viene en No. */
    val componenteCritico: Boolean = false,
    /** Con Sí: cuáles de lo marcado son críticos. */
    val criticos: Set<MarcaElemento> = emptySet(),
    /** Al editar: nombre y unidad de las medidas que trae la visita (para las que el teléfono ya no tiene). */
    val medidasVisita: Map<Long, MedidaDetalle> = emptyMap(),
    /** Al editar: nombre de los elementos que trae la visita (para los que el teléfono ya no tiene). */
    val nombresVisita: Map<Long, String> = emptyMap(),

    // Paso 3 — Resultado
    val resultado: String = "",
    /** Tocó Conforme teniendo ya datos del problema: se le pregunta antes de borrarlos. */
    val confirmarConforme: Boolean = false,
    val observaciones: String = "",

    // Paso 4 — Evidencia
    val fotos: List<Uri> = emptyList(),

    // Catálogos (cache offline)
    val estaciones: List<EstacionCatalogo> = emptyList(),
    val actividades: List<ActividadCatalogo> = emptyList(),
    val itemsIntervenidos: List<ItemIntervenido> = emptyList(),
    val equipos: List<EquipoCatalogo> = emptyList(),
    /**
     * Al editar: los equipos que trae la visita. Uno dado de baja ya no está en el teléfono, y sin esto sus
     * elementos, repuestos y horas se perdían al guardar la edición.
     */
    val equiposVisita: List<EquipoCatalogo> = emptyList(),

    val isSaving: Boolean = false,
    val saveCompleted: Boolean = false,
    /**
     * Uno por captura (viaja en el borrador): si Guardar se repite —doble toque, borrador retomado— el
     * teléfono no lo encola dos veces y el backend lo deduplica.
     */
    val uuidCliente: String = UUID.randomUUID().toString(),
    /** Hay un registro sin terminar guardado en el teléfono para esta misma cita/orden/captura libre. */
    val ofrecerBorrador: Boolean = false,
    /** Estado REAL del envío del registro recién guardado (null en ediciones, que son online). */
    val estadoEnvio: EstadoEnvio? = null
) {
    val esEdicion: Boolean get() = editandoId != null

    /** Hay algo que se perdería al salir: se pide confirmación antes de descartarlo. */
    val tieneDatosCapturados: Boolean
        get() = resultado.isNotBlank() || observaciones.isNotBlank() || fotos.isNotEmpty() ||
            descripcionLibre.isNotBlank()

    /**
     * Modo cita: el registro viene de una cita real del cronograma (`cargarDesdeCita`
     * fijó `programacionId`) y el técnico no pasó por "regístralo como actividad no
     * programada" (`onToggleModoLibre`, que limpia `programacionId`). En este modo el
     * wizard reduce de 4 a 3 pasos y bloquea estación/actividad/disciplina/tipo de
     * mantenimiento — lo único capturable es fecha/mes/semana, tipo de actividad
     * realizada, resultado, observaciones y evidencia. Derivado, no un campo de estado
     * propio: cambia solo como efecto de `programacionId`/`modoLibre`.
     */
    val citaMode: Boolean get() = (programacionId != null || ordenId != null) && !modoLibre

    /** Corrección de un hallazgo con una orden de trabajo (ver `ordenId`). */
    val ordenMode: Boolean get() = ordenId != null

    /**
     * Se pregunta «¿Por qué no se hizo a tiempo?». Visita nueva: enlazada a una cita vencida del cronograma
     * (no una orden de trabajo). Edición: solo si el registro ya traía motivo.
     */
    val pideMotivoRetraso: Boolean
        get() = if (esEdicion) retrasoEnEdicion else citaVencida && citaMode && !ordenMode

    /** Paso donde va el bloque: en la cita (visita nueva) o en Contexto, antes de la fecha (edición). */
    val pasoRetraso: String get() = if (esEdicion) PASO_CONTEXTO else PASO_CITA

    /** Los motivos a ofrecer (sin «Otro motivo», que la pantalla agrega al final). */
    val opcionesMotivoRetraso: List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso>
        get() = opcionesRetraso(motivosRetraso, retraso.motivoId.takeIf { esEdicion }, motivoRetrasoNombreEdicion)

    /** Texto del botón mientras falta el motivo; null = no se pregunta o ya está. */
    val faltaRetraso: String? get() = if (pideMotivoRetraso) faltaMotivoRetraso(retraso) else null

    /** (motivoRetrasoId, motivoRetrasoDetalle) a enviar; ambos null si no se pregunta. */
    val retrasoAEnviar: Pair<Long?, String?>
        get() = if (pideMotivoRetraso) motivoRetrasoAEnviar(retraso) else null to null

    /** Toda visita nueva lleva al menos una foto, también si quedó Conforme (decisión 01/12/2026). Al editar no se tocan fotos. */
    val fotoObligatoria: Boolean get() = !esEdicion

    /** La disciplina tiene el paso «¿Qué se intervino?» (lo dice el backend: conjuntos o elementos). */
    val conIntervenido: Boolean get() = disciplinas.usaIntervenido(disciplinaSeleccionada)

    /**
     * Pasos del wizard, por clave. Cita u orden: Cita → Resultado → Evidencia (3). Registro libre:
     * Contexto → Actividad → Resultado → Evidencia (4). Eléctrico agrega «¿Qué se intervino?» después
     * de la cita o de la actividad.
     */
    val pasos: List<String>
        get() = buildList {
            if (citaMode) add(PASO_CITA) else { add(PASO_CONTEXTO); add(PASO_ACTIVIDAD) }
            if (conIntervenido) add(PASO_INTERVENIDO)
            if (conIntervenido && elementosPasoPropio.isNotEmpty()) add(PASO_PROPIO)
            if (conRepuestos) add(PASO_REPUESTOS)
            add(PASO_RESULTADO)
            add(PASO_EVIDENCIA)
        }

    val nSteps: Int get() = pasos.size

    /** Clave del paso en pantalla. */
    val pasoActual: String get() = pasos.getOrElse(currentStep - 1) { pasos.last() }

    val stepName: String
        get() = when (pasoActual) {
            PASO_CITA -> if (ordenMode) "ORDEN" else "CITA"
            PASO_INTERVENIDO -> "¿QUÉ SE INTERVINO?"
            PASO_REPUESTOS -> "REPUESTOS"
            // El título sale del nombre del elemento (P1): «ALINEACIÓN LÁSER».
            PASO_PROPIO -> elementosPasoPropio.map { it.second.nombre }.distinct().singleOrNull()?.uppercase() ?: "PASO APARTE"
            else -> pasoActual
        }

    /**
     * Qué se dice cuando la disciplina no tiene actividades: si el teléfono tiene actividades de otras disciplinas el
     * catálogo ya se sincronizó y a esta le faltan (QA 2026-12-21); con la caché vacía, que aún no se ha sincronizado.
     */
    val avisoSinActividades: String
        get() = avisoSinActividades(actividades)

    /** Actividades del catálogo de la disciplina elegida. */
    val actividadesDisciplina: List<ActividadCatalogo>
        get() = actividades.filter { it.disciplina == disciplinaSeleccionada }

    val conjuntosDisciplina: List<ItemIntervenido>
        get() = itemsIntervenidos.filter { it.tipo == ItemIntervenido.CONJUNTO && it.disciplina == disciplinaSeleccionada }

    /** Conjuntos marcados, en el orden del catálogo: sus elementos se muestran debajo, por conjunto. */
    val conjuntosMarcados: List<ItemIntervenido>
        get() = conjuntosDisciplina.filter { it.id in conjuntosSeleccionados }

    /** En esta disciplina hay que marcar al menos un conjunto (si no, no se sabe dónde se trabajó). */
    val conjuntoObligatorio: Boolean
        get() = disciplinas.de(disciplinaSeleccionada)?.conjuntos == Disciplina.CONJUNTOS_OBLIGATORIO

    val hayConjunto: Boolean
        get() = conjuntosSeleccionados.isNotEmpty() || (conjuntoOtroActivo && conjuntoOtro.isNotBlank())

    /** La disciplina tiene el paso «Repuestos» con las horas (lo dice el backend). */
    val conRepuestos: Boolean get() = conIntervenido && disciplinas.usaRepuestos(disciplinaSeleccionada)

    /**
     * Los del teléfono más los de la visita que se edita y ya no están en él (dados de baja). Si la visita
     * puso un equipo en un conjunto que la caché del teléfono todavía no le conoce (D10), se le suma.
     */
    val equiposTodos: List<EquipoCatalogo>
        get() = equipos.map { e ->
            val enVisita = equiposVisita.firstOrNull { it.id == e.id }?.conjuntoIds.orEmpty().filterNot { e.estaEn(it) }
            if (enVisita.isEmpty()) e else e.copy(conjuntoIds = (e.conjuntoIds.ifEmpty { listOf(e.conjuntoId) } + enVisita).distinct())
        } + equiposVisita.filter { v -> equipos.none { it.id == v.id } }

    /**
     * Equipos de la estación elegida en un conjunto, en su orden. Un equipo puede estar en conjuntos de varias
     * disciplinas (D10: el Motor 1 en «Motores» de Eléctrico y en «Motor» de Electromecánico).
     */
    fun equiposDe(conjuntoId: Long): List<EquipoCatalogo> =
        equiposTodos.filter { it.estacionId == estacionId && it.estaEn(conjuntoId) }.sortedWith(compareBy({ it.orden }, { it.nombre }))

    /**
     * Equipos de la estación de otra especialidad (no están en ningún conjunto de esta disciplina) que se ofrecen en
     * «¿Cuál …?» para no crear un equipo repetido (QA 2026-12-21), si caben en el conjunto (2026-12-24). Solo en
     * disciplinas con equipos y fuera de un par.
     */
    fun candidatosDe(conjunto: ItemIntervenido): List<EquipoCatalogo> =
        if (conjunto.esPar || !disciplinas.usaEquipos(disciplinaSeleccionada)) emptyList()
        else candidatosParaConjunto(candidatosDeOtraEspecialidad(equipos, estacionId, itemsIntervenidos, disciplinaSeleccionada), conjunto, itemsIntervenidos)

    /** Qué se pregunta en «¿Cuál …?» de un conjunto (ver [preguntaEquipo]); null = no se pregunta. */
    fun preguntaEquipoDe(conjunto: ItemIntervenido): PreguntaEquipo? =
        if (esParConLineas(conjunto)) null else preguntaEquipo(conjunto, equiposDe(conjunto.id), candidatosDe(conjunto))

    /**
     * Hay que decir cuál: el conjunto tiene varios por estación y en esta hay más de uno cargado, o la estación tiene
     * equipos de otra especialidad que pueden ser el mismo (ver [preguntaEquipo]).
     */
    fun preguntaCual(conjunto: ItemIntervenido): Boolean = preguntaEquipoDe(conjunto) != null

    /** La pista de un equipo de otra especialidad en «¿Cuál …?»: «ya está en Electromecánico». */
    fun pistaDe(equipo: EquipoCatalogo): String? = pistaEspecialidad(equipo, itemsIntervenidos, disciplinas)

    /**
     * Las líneas con par de un conjunto por par en la estación elegida (backend V61). Sin ninguna con motor o bomba,
     * en una visita nueva, la línea nueva ([LINEA_PAR_NUEVA]): el servidor crea el motor y la bomba.
     */
    fun lineasDe(conjunto: ItemIntervenido): List<LineaPar> =
        if (!conjunto.esPar) emptyList() else lineasDelConjuntoPar(equiposDe(conjunto.id), conLineaNueva = !esEdicion)

    /** El conjunto por par se marca en la línea nueva: la estación no tiene motor ni bomba (se avisa). */
    fun esLineaNueva(conjunto: ItemIntervenido): Boolean = lineasDe(conjunto).any { it.nueva }

    /** Conjunto por par con alguna línea (cargada o la nueva): se marca por línea. Sin líneas, como un conjunto normal. */
    fun esParConLineas(conjunto: ItemIntervenido): Boolean = lineasDe(conjunto).isNotEmpty()

    /** Hay que decir cuál línea: el conjunto es por par y la estación tiene más de una. */
    fun preguntaLinea(conjunto: ItemIntervenido): Boolean = lineasDe(conjunto).size > 1

    /** Las líneas de un conjunto por par en esta visita: las elegidas o, si no se pregunta, la única. */
    fun lineasEnVisita(conjunto: ItemIntervenido): List<LineaPar> {
        val lineas = lineasDe(conjunto)
        val elegidas = lineasElegidas[conjunto.id].orEmpty()
        return if (lineas.size > 1) lineas.filter { it.id in elegidas } else lineas
    }

    /** Lo respondido en «¿En qué trabajaste?» de una línea; null si falta o si no se pregunta (le falta motor o bomba). */
    fun parteDe(conjuntoId: Long, linea: LineaPar): String? = if (linea.preguntaParte) partesLinea[conjuntoId to linea.id] else null

    /** Líneas con motor y bomba donde falta decir en qué se trabajó: el botón no deja seguir. */
    val lineasSinParte: List<Pair<ItemIntervenido, LineaPar>>
        get() = conjuntosMarcados.flatMap { c ->
            lineasEnVisita(c).filter { it.preguntaParte && parteDe(c.id, it) == null }.map { c to it }
        }

    /**
     * Equipo de un conjunto donde no se pregunta cuál: el único cargado en la estación o, al editar, el
     * que ya traía la visita (uno que nació con la primera visita y aún no llegó al teléfono).
     */
    private fun equipoDelConjunto(conjunto: ItemIntervenido): Long? =
        equiposDe(conjunto.id).singleOrNull()?.id
            ?: (elementosMarcados + calificadosVisita).firstOrNull { it.conjuntoId == conjunto.id && it.equipoId != null }?.equipoId

    /** Conjuntos marcados donde falta decir cuál equipo: el botón no deja seguir. */
    val conjuntosSinElegir: List<ItemIntervenido>
        get() = conjuntosMarcados.filter {
            (preguntaCual(it) && equiposElegidos[it.id].isNullOrEmpty()) ||
                (preguntaLinea(it) && lineasElegidas[it.id].isNullOrEmpty())
        }

    /**
     * La plantilla del equipo de un conjunto donde no se pregunta cuál (backend V74): la del equipo cargado en el
     * teléfono; si la estación todavía no lo tiene (nace con la primera visita, o nació y aún no llegó), el tipo por
     * defecto del conjunto, con el que lo crea el servidor.
     */
    private fun plantillaDelConjunto(conjunto: ItemIntervenido, equipoId: Long?): Plantilla =
        equipoId?.let { id -> equipos.firstOrNull { it.id == id } }?.plantilla() ?: conjunto.plantillaPorDefecto()

    /**
     * Grupos de «¿Qué elementos revisaste?»: uno por cada equipo elegido en los conjuntos con varios, y
     * uno por conjunto en los demás. Lo que se marca va con la llave del grupo (conjunto + equipo).
     * Cada grupo lleva el conjunto con lo que se le pregunta a su equipo o a su línea (tipo de equipo como plantilla,
     * backend V74; ver [paraPlantillas]): de ahí leen los estados, repuestos, medidas, paso propio y lo que falta.
     */
    val gruposElementos: List<GrupoElementos>
        get() = conjuntosMarcados.flatMap { c ->
            val lineas = lineasDe(c)
            if (lineas.isNotEmpty()) {
                // Por par: un grupo por línea (la elegida, o la única). Lo marcado va a la línea, en la parte donde se
                // trabajó; mientras no diga cuál, la línea todavía no muestra elementos.
                lineasEnVisita(c).filter { !it.preguntaParte || parteDe(c.id, it) != null }.map { l ->
                    val parte = parteDe(c.id, l)
                    val solo = l.nombreSolo(parte)?.let { " · $it" }.orEmpty()
                    // Lo del motor y lo de la bomba de la línea. La línea nueva: el servidor crea el motor y la bomba con
                    // los tipos por defecto del conjunto (CatalogoEquipos.crearParPorPrimeraVisita).
                    GrupoElementos(c.paraPlantillas(l.plantillas(c)), null, "${c.nombre} · ${l.nombre}$solo", elegido = lineas.size > 1, subsistemaId = l.subsistemaId, parte = parte,
                        tituloLinea = "${c.nombre} · ${l.nombre}", lineaNueva = l.nueva)
                }
            } else if (preguntaCual(c)) {
                val elegidos = equiposElegidos[c.id].orEmpty()
                val pregunta = preguntaEquipoDe(c)
                val opciones = pregunta?.opciones.orEmpty()
                opciones.filter { it.id in elegidos }.map { GrupoElementos(c.paraPlantillas(listOf(it.plantilla())), it.id, it.nombre, elegido = true) } +
                    // «Otro: no está en la lista»: lo marcado queda sin equipo (el servidor crea uno, como antes, con el
                    // tipo por defecto del conjunto).
                    if (EQUIPO_OTRO in elegidos && pregunta?.conOtro == true)
                        listOf(GrupoElementos(c.paraPlantillas(listOf(c.plantillaPorDefecto())), null, "${c.nombre} · otro equipo", elegido = true))
                    // Al editar una visita de antes de la hoja de vida: lo marcado sin equipo se ve aparte.
                    else listOfNotNull(
                        GrupoElementos(c, null, "${c.nombre} · sin decir cuál")
                            .takeIf { (elementosMarcados + calificadosVisita).any { m -> m.conjuntoId == c.id && m.equipoId == null } }
                    )
            } else {
                val equipoId = equipoDelConjunto(c)
                listOf(GrupoElementos(c.paraPlantillas(listOf(plantillaDelConjunto(c, equipoId))), equipoId, c.nombre))
            }
        }

    /** Lo marcado que sigue valiendo (su conjunto y su equipo siguen elegidos), en el orden de la pantalla. */
    val marcasValidas: List<MarcaElemento>
        get() {
            val grupos = gruposElementos
            val enOrden = grupos.flatMap { g ->
                g.elementos.map { g.marca(it.id) }.filter { it in elementosMarcados }
            }
            val porLlave = grupos.associateBy { it.llave }
            // Las que ya no están en el catálogo del teléfono (al editar) se conservan al final.
            return enOrden + elementosMarcados.filter { porLlave[it.llaveGrupo]?.admite(it.elementoId) == true && it !in enOrden }
        }

    /**
     * Lo que se califica en el paso Resultado (V68): todos los elementos de cada grupo elegido, marcados o no y
     * también los de paso aparte, en el orden de la pantalla; al final de cada grupo, lo que el teléfono ya no tiene
     * en su catálogo pero venía en la visita. Vacío si la disciplina no pide el estado.
     */
    val marcasPorCalificar: List<MarcaElemento>
        get() = if (!conEstado) emptyList() else gruposElementos.flatMap { g ->
            // En un par, lo compartido aunque no se haya trabajado; lo propio del otro equipo no (decisión 2026-12-21).
            val delCatalogo = g.elementosPorCalificar.map { g.marca(it.id) }
            val conocidos = g.conjunto.elementos.map { it.id }.toSet()
            // Lo que el teléfono ya no tiene en su catálogo (al editar) sigue saliendo.
            delCatalogo + (elementosMarcados + estados.keys)
                .filter { it.llaveGrupo == g.llave && it !in delCatalogo && it.elementoId !in conocidos }
        }

    /** Lo que se calificó sin haberlo marcado: viaja con intervenido = false. */
    val soloCalificadas: List<MarcaElemento>
        get() = marcasPorCalificar.filter { it !in elementosMarcados && it in estados }

    /**
     * Lo que falta calificar para poder terminar. Los marcados, siempre. Los demás también, salvo al editar un grupo
     * que la visita ya traía: ahí solo lo que ya estaba calificado.
     */
    val marcasSinEstado: List<MarcaElemento>
        get() {
            val todas = marcasPorCalificar
            val tocados = todas.filter { it in elementosMarcados || it in estados }.map { it.llaveGrupo }.toSet()
            return todas.filter { m ->
                m !in estados && (m in elementosMarcados || when {
                    m.llaveGrupo in gruposVisita -> m in calificadosVisita
                    // El conjunto venía sin elementos: se puede dejar así; si se toca, se califica entero.
                    m.conjuntoId in conjuntosVisitaVacios -> m.llaveGrupo in tocados
                    else -> true
                })
            }
        }

    /** La parte que viaja con una marca: la de su línea; null fuera de un par o si la línea no tiene los dos. */
    private fun parteDeMarca(m: MarcaElemento): String? = gruposElementos.firstOrNull { it.llave == m.llaveGrupo }?.parte

    /** Lo que se trabajó en la visita (sin lo que solo se calificó). */
    val elementosIntervenidos: List<ElementoMarcado> get() = elementosAEnviar.filterNot { it.soloCalificado }

    /**
     * Lo que se envía: lo marcado que sigue valiendo, con su texto, su equipo, si ahí está el problema, si es un
     * componente crítico y sus medidas (normalizadas, sin las vacías); y, donde se pide el estado, lo que solo se
     * calificó (intervenido = false), con su estado y, si quedó Malo, su problema.
     */
    val elementosAEnviar: List<ElementoMarcado>
        get() {
            val conProblema = problemasEfectivos
            val criticosAqui = criticosEfectivos
            val calificadas = soloCalificadas.map { m ->
                val aqui = m in conProblema
                ElementoMarcado(
                    m.conjuntoId, m.elementoId, equipoId = m.equipoId, conHallazgo = aqui,
                    hallazgoDetalle = if (aqui) detallesProblema[m]?.trim()?.takeIf { it.isNotEmpty() } else null,
                    estado = estados[m], subsistemaId = m.subsistemaId, intervenido = false,
                    parte = parteDeMarca(m)
                )
            }
            return marcasValidas.map { m ->
                val aqui = m in conProblema
                ElementoMarcado(
                    m.conjuntoId, m.elementoId, detallesElemento[m]?.trim()?.takeIf { it.isNotEmpty() }, m.equipoId,
                    conHallazgo = aqui, hallazgoDetalle = if (aqui) detallesProblema[m]?.trim()?.takeIf { it.isNotEmpty() } else null,
                    critico = m in criticosAqui,
                    medidas = medidasAEnviar(m),
                    estado = if (conEstado) estados[m] else null,
                    subsistemaId = m.subsistemaId,
                    // Siempre explícito donde se pide el estado: al editar, null conservaría lo que tenía el servidor.
                    intervenido = if (conEstado) true else null,
                    parte = parteDeMarca(m)
                )
            } + calificadas
        }

    /**
     * El elemento marcado como está en el catálogo del teléfono (con sus medidas); null si ya no está. Es la fila que
     * vale para el equipo o la línea de su grupo (backend V74: la del tipo de equipo si la tiene).
     */
    fun elementoDe(marca: MarcaElemento): com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto? =
        gruposElementos.firstOrNull { it.llave == marca.llaveGrupo }?.conjunto?.elementos?.firstOrNull { it.id == marca.elementoId }
            ?: itemsIntervenidos.firstOrNull { it.tipo == ItemIntervenido.CONJUNTO && it.id == marca.conjuntoId }
                ?.filaPara(marca.elementoId, marca.equipoId?.let { id -> equiposTodos.firstOrNull { it.id == id } }?.plantilla())

    /** Las medidas que pide un elemento marcado (D13), en su orden. */
    fun medidasDe(marca: MarcaElemento): List<MedidaCatalogo> = elementoDe(marca)?.medidas.orEmpty()

    /** Lo escrito en una medida de un elemento marcado, validado. */
    fun lecturaMedida(marca: MarcaElemento, medida: MedidaCatalogo): LecturaMedida =
        leerMedida(medida, medidasEscritas[marca]?.get(medida.id))

    /**
     * Las medidas que se envían de un elemento: las de su catálogo que estén bien escritas, normalizadas como el
     * backend. Al editar un elemento que ya no está en el teléfono, lo que traía la visita se manda tal cual.
     */
    fun medidasAEnviar(marca: MarcaElemento): List<MedidaValor> {
        val escritas = medidasEscritas[marca].orEmpty()
        if (escritas.isEmpty()) return emptyList()
        val elemento = elementoDe(marca)
            ?: return escritas.filterValues { it.isNotBlank() }.map { (id, v) -> MedidaValor(id, v.trim()) }
        return elemento.medidas.mapNotNull { m -> (leerMedida(m, escritas[m.id]) as? LecturaMedida.Valida)?.let { MedidaValor(m.id, it.valor) } }
    }

    /**
     * Los elementos que se preguntan en su propio paso (backend V61, P1: «¿Se hizo alineación láser?»), por cada
     * grupo de lo intervenido que los tiene. No salen en «¿Qué elementos revisaste?».
     */
    val elementosPasoPropio: List<Pair<GrupoElementos, com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto>>
        get() = gruposElementos.flatMap { g -> g.elementos.filter { it.pasoPropio }.map { g to it } }

    /** Algún elemento de paso aparte sin responder Sí o No: el botón no deja seguir. */
    val faltaPasoPropio: Boolean
        get() = elementosPasoPropio.any { (g, e) -> g.marca(e.id).let { it !in elementosMarcados && it !in pasoPropioNo } }

    /** Medidas escritas que no cuadran (no es número, no es entero…): el botón no deja seguir hasta corregirlas o borrarlas. Fuera de rango sí deja: solo avisa. */
    val medidasConError: List<Pair<MarcaElemento, MedidaCatalogo>>
        get() = marcasValidas.flatMap { marca ->
            medidasDe(marca).filter { lecturaMedida(marca, it) is LecturaMedida.Invalida }.map { marca to it }
        }

    /** La disciplina pregunta «¿Se intervino algún componente crítico?» (lo dice el backend). */
    val conCriticos: Boolean get() = conIntervenido && disciplinas.usaCriticos(disciplinaSeleccionada)

    /**
     * Los componentes críticos: no depende del resultado (también en Conforme). Con Sí y un solo elemento
     * marcado, es ese; con varios, los que el operario marcó.
     */
    val criticosEfectivos: Set<MarcaElemento>
        get() {
            if (!conCriticos || !componenteCritico) return emptySet()
            return elegidosEntreLoMarcado(marcasValidas, criticos)
        }

    /** El crítico escrito que se envía: solo con Sí; si ya se había escrito antes, con aquel nombre. */
    val criticoOtroAEnviar: String?
        get() = criticoOtro.trim().takeIf { conCriticos && componenteCritico && it.isNotEmpty() }?.let { criticoYaExiste ?: it }

    /** El mismo componente escrito antes con otras tildes, mayúsculas o espacios: se guarda con ese nombre. null = no hay. */
    val criticoYaExiste: String?
        get() {
            val escrito = criticoOtro.trim()
            if (escrito.isEmpty()) return null
            return criticosFrecuentes[disciplinaSeleccionada].orEmpty()
                .firstOrNull { claveNombre(it) == claveNombre(escrito) }?.takeIf { it != escrito }
        }

    /**
     * Hasta 5 componentes críticos escritos antes en la disciplina: los que contienen lo que se va escribiendo
     * (sin tildes ni mayúsculas); el que ya quedó escrito igual no se repite.
     */
    val criticosSugeridos: List<String>
        get() {
            val escrito = sinTildes(criticoOtro)
            return criticosFrecuentes[disciplinaSeleccionada].orEmpty()
                .filter { val t = sinTildes(it); t != escrito && (escrito.isEmpty() || t.contains(escrito)) }
                .take(5)
        }

    /**
     * Con Sí falta decir cuál fue el crítico: con varios elementos marcados, una casilla o el escrito; sin nada
     * marcado, el escrito. Con uno solo queda en ese.
     */
    val faltaCritico: Boolean
        get() = conCriticos && componenteCritico && marcasValidas.size != 1 && criticosEfectivos.isEmpty() && criticoOtroAEnviar == null

    /** La disciplina pide cómo quedó cada elemento: Bueno, Regular o Malo (lo dice el backend, V61). */
    val conEstado: Boolean get() = conIntervenido && disciplinas.usaEstado(disciplinaSeleccionada)

    /** Conjuntos con un «Otro elemento» escrito: también dicen cómo quedó. */
    val otrosConTexto: List<Long>
        get() = otrosElementosActivos.filter { it in conjuntosSeleccionados && !otrosElementos[it].isNullOrBlank() }

    /** Cuántos elementos faltan por calificar, con los «Otro» escritos. */
    val estadosQueFaltan: Int
        get() = if (!conEstado) 0 else marcasSinEstado.size + otrosConTexto.count { it !in estadosOtro }

    /** Es obligatorio (el servidor también lo exige): falta el estado de algún elemento o de un «Otro». */
    val faltaEstado: Boolean get() = estadosQueFaltan > 0

    /**
     * En el paso Resultado lo primero que falta es el estado («Falta: estado de N elementos ↑»): tocar el botón lleva
     * al primero sin calificar (QA 2026-12-21, 3.ª ronda).
     */
    val botonLlevaAlEstado: Boolean get() = resultado.isNotBlank() && !faltaDondeProblema && !faltaQueEncontro && faltaEstado

    /** Hay filas de «¿Cómo quedó?» sin calificar: se ofrece «Marcar todo Bueno». */
    val haySinCalificar: Boolean
        get() = conEstado && (partesPorCalificar.any { it.marca !in estados } || otrosConTexto.any { it !in estadosOtro })

    /** Los que quedaron en Malo, por nombre (para avisar si el resultado es Conforme). */
    val nombresEnMalo: List<String>
        get() = if (!conEstado) emptyList() else
            partesPorCalificar.filter { estados[it.marca] == ESTADO_MALO }.map { it.elementoNombre } +
                otrosConTexto.filter { estadosOtro[it] == ESTADO_MALO }.map { otrosElementos[it].orEmpty().trim() }

    /** Quedó Conforme con algo en Malo: se avisa, no se bloquea. */
    val avisoConformeConMalo: String?
        get() = nombresEnMalo.takeIf { resultado == RESULTADO_CONFORME && it.isNotEmpty() }
            ?.let { "Pusiste ${it.distinct().joinToString(", ")} en Malo. ¿Seguro que quedó Conforme?" }

    /**
     * Las observaciones son obligatorias salvo con Conforme (QA 2026-12-21). Sin resultado todavía también: se marca
     * de entrada, para que no se entere solo por el botón.
     */
    val observacionesObligatorias: Boolean get() = resultado != RESULTADO_CONFORME

    /** Falta escribir las observaciones (con un resultado que las pide). */
    val faltaObservaciones: Boolean get() = observacionesObligatorias && observaciones.isBlank()

    /** Lo que viaja: con Conforme y nada escrito, cadena vacía (el servidor lo acepta solo con Conforme). */
    val observacionesAEnviar: String get() = if (observaciones.isBlank()) "" else observaciones

    /** El resultado reporta algo (no es Conforme): hay que decir dónde. */
    val conProblema: Boolean get() = resultado.isNotBlank() && resultado != RESULTADO_CONFORME

    /**
     * Dónde puede estar el problema: lo marcado y, aunque no se haya marcado, lo que se calificó en Malo.
     */
    val candidatosProblema: List<MarcaElemento>
        get() = marcasValidas + soloCalificadas.filter { estados[it] == ESTADO_MALO }

    /** Ya hay algo del problema señalado o escrito (se perdería al cambiar a Conforme). */
    val hayDatosDelProblema: Boolean
        get() = conProblema && conIntervenido && candidatosProblema.any { it in problemas || !detallesProblema[it].isNullOrBlank() }

    /**
     * Dónde está el problema: lo que el operario señaló entre lo marcado y lo que puso en Malo. Con un solo
     * elemento no se pregunta: el problema queda ahí. En Conforme, en ninguno.
     */
    val problemasEfectivos: Set<MarcaElemento>
        get() {
            if (!conProblema || !conIntervenido) return emptySet()
            return elegidosEntreLoMarcado(candidatosProblema, problemas)
        }

    /** «¿Qué le encontraste?» es obligatorio en cada elemento con problema (el servidor lo sigue aceptando vacío). */
    val faltaQueEncontro: Boolean
        get() = problemasEfectivos.any { detallesProblema[it].isNullOrBlank() }

    /** Con hallazgo y varios elementos donde puede estar, falta señalar al menos uno. */
    val faltaDondeProblema: Boolean
        get() = conProblema && conIntervenido && candidatosProblema.size > 1 && problemasEfectivos.isEmpty()

    /** Lo marcado en «¿Qué se intervino?», con su grupo. */
    val partesMarcadas: List<ParteMarcada> get() = partesDe(marcasValidas)

    /**
     * Las partes del paso «Repuestos»: lo marcado, sin lo de paso propio (la alineación láser tiene su paso con sus
     * medidas). En una línea con motor y bomba cada una lleva el equipo al que va el repuesto; con «Los dos», lo
     * compartido (acoplamiento) sale una sola vez y va al motor (QA 2026-12-21, 3.ª ronda; ver [partesDeLinea]).
     */
    val partesDeRepuestos: List<ParteMarcada>
        get() = partesMarcadas.filter { elementoDe(it.marca)?.pasoPropio != true }.flatMap { p ->
            val linea = p.grupo.parte?.let { _ -> lineasDe(p.grupo.conjunto).firstOrNull { it.id == p.grupo.subsistemaId } }
                ?: return@flatMap listOf(p)
            partesDeLinea(p, linea, elementoDe(p.marca)?.destino)
        } + partesOtroElemento

    /**
     * Una parte de una línea con motor y bomba, por equipo: lo propio de uno, en ese; lo compartido con «Motor» o
     * «Bomba», en ese; lo compartido con «Los dos», una sola vez («X (motor-bomba)») en el motor, y cada repuesto dice
     * en cuál fue con «¿En cuál? Motor · Bomba» (decisión 2026-12-21). Si una visita que se edita trae el mismo repuesto
     * en los dos equipos, el de la bomba queda en su propia fila (ver [repuestosCompartidosAlMotor]).
     */
    private fun partesDeLinea(p: ParteMarcada, linea: LineaPar, destinoElemento: String?): List<ParteMarcada> {
        val compartido = destinoElemento == null || destinoElemento == ElementoDeConjunto.AMBOS
        if (compartido && p.grupo.parte == ElementoDeConjunto.AMBOS) {
            val motor = linea.motor ?: linea.bomba
                ?: return listOf(p)
            // Una sola pieza del motor y la bomba (el acoplamiento): va al motor sin preguntar «¿En cuál?» (QA 4.ª ronda).
            val piezaUnica = elementoDe(p.marca)?.piezaUnica == true
            val opciones = if (linea.completa && !piezaUnica) listOfNotNull(linea.motor, linea.bomba) else emptyList()
            val unica = p.copy(marca = p.marca.copy(equipoId = motor.id), compartidoDelPar = true, opcionesEquipo = opciones)
            val bomba = linea.bomba?.takeIf { it.id != motor.id && repuestosElegidos[p.marca.copy(equipoId = it.id)].orEmpty().isNotEmpty() }
            return listOf(unica) + listOfNotNull(bomba?.let { p.copy(marca = p.marca.copy(equipoId = it.id), equipoNombre = it.nombre) })
        }
        val destino = destinoElemento?.takeIf { it != ElementoDeConjunto.AMBOS } ?: p.grupo.parte
        return linea.equiposDe(destino).map { p.copy(marca = p.marca.copy(equipoId = it.id), equipoNombre = it.nombre) }
    }

    /**
     * Los «Otro elemento» escritos, como partes del paso «Repuestos» (QA 2026-12-21): su marca lleva [ELEMENTO_OTRO]
     * y no tienen catálogo, así que solo se puede «Cambio total» u «Otro». En un par, como lo marcado ([partesDeLinea]).
     */
    val partesOtroElemento: List<ParteMarcada>
        get() {
            val grupos = gruposElementos
            return otrosAEnviar.flatMap { o ->
                val delConjunto = grupos.filter { it.conjunto.id == o.conjuntoId && it.subsistemaId == o.subsistemaId }
                val unico = delConjunto.singleOrNull()
                // Con varios equipos elegidos el «Otro elemento» no dice de cuál es: va sin equipo, con el título del conjunto.
                val grupo = unico ?: delConjunto.firstOrNull()?.let { GrupoElementos(it.conjunto, null, it.conjunto.nombre) }
                    ?: return@flatMap emptyList()
                val base = ParteMarcada(
                    MarcaElemento(o.conjuntoId, ELEMENTO_OTRO, unico?.equipoId, o.subsistemaId), grupo, o.texto, emptyList(),
                    elementoOtro = true
                )
                val linea = grupo.parte?.let { _ -> lineasDe(grupo.conjunto).firstOrNull { it.id == grupo.subsistemaId } }
                    ?: return@flatMap listOf(base)
                partesDeLinea(base, linea, o.destino)
            }
        }

    /** Las filas de «¿Cómo quedó cada elemento?»: todos los elementos de lo elegido. */
    val partesPorCalificar: List<ParteMarcada> get() = deTodaLaLinea(partesDe(marcasPorCalificar))

    /** Las opciones de «¿Dónde está el problema?». */
    val partesConPosibleProblema: List<ParteMarcada> get() = deTodaLaLinea(partesDe(candidatosProblema))

    /** Donde salen elementos del motor y de la bomba, el título es el de la línea aunque se haya trabajado en uno solo. */
    private fun deTodaLaLinea(partes: List<ParteMarcada>): List<ParteMarcada> = partes.map { p ->
        p.grupo.tituloLinea?.let { p.copy(grupo = p.grupo.copy(titulo = it)) } ?: p
    }

    private fun partesDe(marcas: List<MarcaElemento>): List<ParteMarcada> {
        val grupos = gruposElementos.associateBy { it.llave }
        return marcas.mapNotNull { m ->
            val g = grupos[m.llaveGrupo] ?: return@mapNotNull null
            val e = g.conjunto.elementos.firstOrNull { it.id == m.elementoId }
            val nombre = e?.nombre ?: nombresVisita[m.elementoId] ?: "Elemento ${m.elementoId}"
            ParteMarcada(m, g, nombre, e?.repuestos.orEmpty(),
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo(0, nombre, vidaUtilMeses = e?.vidaCompletoMeses, vidaUtilHoras = e?.vidaCompletoHoras),
                listaNombre = e?.listaRepuestosNombre)
        }
    }

    /** Cuántos marcados no se ven en «¿Qué elementos revisaste?» por lo que se está buscando. */
    val marcadosOcultos: Int
        get() {
            if (busquedaElemento.isBlank()) return 0
            val visibles = gruposElementos.associate { g -> g.llave to elementosVisibles(g.conjunto, busquedaElemento).map { it.id }.toSet() }
            return marcasValidas.count { elementoDe(it)?.pasoPropio != true && it.elementoId !in visibles[it.llaveGrupo].orEmpty() }
        }

    /** Los repuestos que se envían (con «Sí» en la pregunta); cada uno en su parte, equipo y cantidad. */
    val repuestosAEnviar: List<RepuestoCambiado>
        get() = if (cambioRepuestos != true) emptyList() else partesDeRepuestos.flatMap { p ->
            // «Los dos» (algo compartido del par): una fila por equipo, cada una con su cantidad.
            repuestosElegidos[p.marca].orEmpty().filter { it.lista }.flatMap { el ->
                p.cantidadesPorEquipo(el).map { (equipo, cantidad) -> Triple(p, el.copy(cantidad = cantidad), equipo) }
            }
        }.map { (p, el, equipo) ->
            val delCatalogo = el.repuestoId?.let { id -> p.repuestos.firstOrNull { it.id == id } }
            val vida = delCatalogo ?: p.completo.takeIf { el.repuestoId == null && el.completo }
            RepuestoCambiado(
                // Lo compartido de un par con «Los dos»: el equipo elegido en «¿En cuál?».
                equipoId = equipo,
                conjuntoId = p.marca.conjuntoId,
                // Un «Otro elemento» no tiene id: va su texto y el servidor lo crea en el conjunto.
                elementoId = p.marca.elementoId.takeIf { !p.elementoOtro },
                elementoOtro = p.elementoNombre.takeIf { p.elementoOtro },
                // Uno que ya no está entre los botones (al editar un «Por revisar») se manda igual: lo valida el servidor.
                repuestoId = el.repuestoId,
                elementoCompleto = el.repuestoId == null && el.completo,
                repuestoOtro = if (el.repuestoId == null && !el.completo) el.otro?.trim() else null,
                cantidad = el.cantidad.coerceIn(1, CANTIDAD_MAXIMA),
                nombre = delCatalogo?.nombre ?: el.nombreConocido
                    ?: if (el.completo) p.elementoNombre else el.otro?.trim().orEmpty(),
                unidad = delCatalogo?.unidad ?: com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo.UNIDAD_POR_DEFECTO,
                proximoCambioFecha = proximoCambioFecha(vida, fecha),
                subsistemaId = p.marca.subsistemaId
            )
        }

    /**
     * Equipos con horómetro que se tocaron en la visita: los elegidos en «¿Cuál?», los de los grupos y
     * los que tienen algo marcado. Solo ellos piden las horas.
     */
    val equiposConHoras: List<EquipoCatalogo>
        get() {
            val todos = equiposTodos
            // En un par, los dos equipos de cada línea elegida; la bomba usa las horas de su motor (D25).
            val ids = gruposElementos.flatMap { g ->
                if (g.subsistemaId != null) lineasDe(g.conjunto).filter { it.id == g.subsistemaId }
                    .flatMap { listOfNotNull(it.motor?.id, it.bomba?.id) }
                else listOfNotNull(g.equipoId)
            }.toSet()
            // Un equipo de otra especialidad elegido en «¿Cuál …?» pide horas si el conjunto donde se eligió las lleva.
            val porConjuntoElegido = gruposElementos.filter { it.conjunto.llevaHoras }.mapNotNull { it.equipoId }.toSet()
            // La línea nueva (la visita crea su motor y su bomba): las horas de su motor, si el conjunto las lleva.
            val deLineasNuevas = gruposElementos.filter { it.lineaNueva && it.conjunto.llevaHoras }
                .map { motorLineaNueva(it.conjunto, estacionId) }
            return (todos.filter { it.id in ids && it.estacionId == estacionId &&
                (it.llevaHoras || it.id in porConjuntoElegido || conjuntosDisciplina.any { c -> it.estaEn(c.id) && c.llevaHoras }) }
                .map { equipoDeHoras(it, todos) } + deLineasNuevas)
                .distinctBy { it.id }
        }

    /**
     * El equipo cuyas horas valen para un grupo: el equipo del grupo (la bomba, su motor) o, en un par, el motor de
     * la línea (sin motor, la bomba). null si el grupo no tiene equipo.
     */
    fun equipoHorasDe(grupo: GrupoElementos): EquipoCatalogo? {
        if (grupo.lineaNueva) return motorLineaNueva(grupo.conjunto, estacionId)
        val todos = equiposTodos
        val base = grupo.equipoId?.let { id -> todos.firstOrNull { it.id == id } }
            ?: grupo.subsistemaId?.let { l -> lineasDe(grupo.conjunto).firstOrNull { it.id == l }?.let { it.motor ?: it.bomba } }
            ?: return null
        return equipoDeHoras(base, todos)
    }

    /** Las horas escritas que valen para una parte marcada (para calcular el próximo cambio por horas). */
    fun horasDe(marca: MarcaElemento): Int? =
        // Un repuesto de un par lleva además su equipo: su grupo es el de la línea.
        gruposElementos.firstOrNull { it.llave == marca.deLaLinea.llaveGrupo }?.let { equipoHorasDe(it) }
            ?.let { horasEscritas[it.id]?.trim()?.toIntOrNull() }

    /**
     * Los equipos que comparten las horas de uno (la bomba de su línea en un par), para decirlo en la pantalla
     * («También son las de Bomba 1»). Solo cuando el equipo entra a la visita por una línea de un conjunto por par;
     * fuera de un par (Eléctrico «Motores») no se dice, salvo que se haya marcado ese otro equipo mismo (la bomba),
     * porque entonces el campo dice «Horas de Motor 1» y hay que explicar por qué.
     */
    fun compartenHoras(equipo: EquipoCatalogo): List<EquipoCatalogo> {
        val todos = equiposTodos
        val otros = todos.filter { it.id != equipo.id && it.estacionId == equipo.estacionId && equipoDeHoras(it, todos).id == equipo.id }
        if (otros.isEmpty()) return otros
        val porLineaDePar = gruposElementos.any { g -> g.subsistemaId != null && g.conjunto.esPar && equipoHorasDe(g)?.id == equipo.id }
        if (porLineaDePar) return otros
        val marcados = gruposElementos.mapNotNull { it.equipoId }.toSet()
        return otros.filter { it.id in marcados }
    }

    /** Las horas escritas (son opcionales) de los equipos que las piden, por equipo (el motor de una línea nueva con su id del teléfono). */
    val horasPorEquipo: Map<Long, Int>
        get() = equiposConHoras.mapNotNull { e -> horasEscritas[e.id]?.trim()?.toIntOrNull()?.let { e.id to it } }.toMap()

    /** Horas que se envían; la del motor de una línea nueva, sin equipo y con su conjunto (ver [lecturaAEnviar]). */
    val lecturasAEnviar: List<LecturaHoras>
        get() = horasPorEquipo.map { (id, horas) -> lecturaAEnviar(id, horas) }

    /**
     * Equipos con unas horas raras (menores que la última lectura, o muy altas para los días que pasaron) que el
     * operario todavía no confirmó con «Sí, está bien». Antes las menores no se aceptaban; ahora se confirman igual
     * (QA 2026-12-21, 3.ª ronda): el servidor las guarda marcadas como sospechosas.
     */
    val horasPorConfirmar: List<EquipoCatalogo>
        get() = equiposConHoras.filter { e ->
            val h = horasEscritas[e.id]?.trim()?.toIntOrNull()
            h != null && e.id !in horasConfirmadas && avisoHoras(h, e, fecha) != null
        }

    /** Con «Sí»: alguna parte con «Otro» sin escribir. */
    val repuestoOtroSinTexto: Boolean
        get() = cambioRepuestos == true && partesDeRepuestos.any { p -> repuestosElegidos[p.marca].orEmpty().any { it.esOtro && it.otro.isNullOrBlank() } }

    /**
     * Los «Otro elemento» escritos. En un conjunto por par van con su destino (Motor, Bomba o Los dos) y uno por
     * cada línea de la visita: el servidor crea el elemento una vez y lo reparte en cada línea.
     */
    val otrosAEnviar: List<ElementoOtro>
        get() {
            val grupos = gruposElementos
            return otrosElementosActivos.filter { it in conjuntosSeleccionados }.flatMap { c ->
                val texto = otrosElementos[c]?.trim()?.takeIf { it.isNotEmpty() } ?: return@flatMap emptyList()
                val lineas = grupos.filter { it.conjunto.id == c && it.esDeLinea }
                val destino = destinoDelOtro(c)
                val estado = if (conEstado) estadosOtro[c] else null
                if (lineas.isEmpty()) listOf(ElementoOtro(c, texto, estado = estado))
                // Uno del motor no va a una línea donde solo se trabajó en la bomba.
                else lineas.filter { !it.soloUnaParte || destino == null || destino == ElementoDeConjunto.AMBOS || destino == it.parte }
                    .map { ElementoOtro(c, texto, estado = estado, destino = destino, subsistemaId = it.subsistemaId, parte = it.parte) }
            }
        }

    /** Hay que preguntar «¿De cuál es?» el «Otro elemento»: en alguna línea se trabajó en los dos. Si no, ya se sabe. */
    fun preguntaDestinoOtro(conjuntoId: Long): Boolean =
        gruposElementos.any { it.conjunto.id == conjuntoId && it.esDeLinea && !it.soloUnaParte }

    /** A qué va el «Otro elemento»: lo respondido o, si solo se trabajó en una parte, esa. */
    private fun destinoDelOtro(conjuntoId: Long): String? =
        if (preguntaDestinoOtro(conjuntoId)) otrosDestino[conjuntoId]
        else gruposElementos.filter { it.conjunto.id == conjuntoId }.mapNotNull { it.parte }.distinct().let {
            if (it.size > 1) ElementoDeConjunto.AMBOS else it.firstOrNull()
        }

    /** Un «Otro elemento» escrito en un conjunto por par sin decir de cuál es: el botón no deja seguir. */
    val otroSinDestino: Boolean
        get() = otrosElementosActivos.any { c ->
            c in conjuntosSeleccionados && !otrosElementos[c].isNullOrBlank() && otrosDestino[c] == null &&
                preguntaDestinoOtro(c)
        }

    /** Elementos marcados en «¿Qué elementos revisaste?» (los "Otro" con texto cuentan): lo que dice el
     * encabezado de esa pregunta y el botón «Continuar · N marcados», sin contar conjuntos ni líneas. */
    val nElementosMarcados: Int
        get() = elementosIntervenidos.size + otrosAEnviar.size

    /** Cuántas cosas lleva marcadas en «¿Qué se intervino?» (los "Otro" con texto cuentan). */
    val totalIntervenido: Int
        get() = conjuntosSeleccionados.size + (if (conjuntoOtroActivo && conjuntoOtro.isNotBlank()) 1 else 0) +
            gruposElementos.count { it.elegido } + elementosIntervenidos.size +
            otrosElementosActivos.count { it in conjuntosSeleccionados && !otrosElementos[it].isNullOrBlank() }

    private val obsHistorial: List<String>?
        get() = obsFrecuentes[claveObsFrecuentes(disciplinaSeleccionada, tipoActividad)]

    /** true si las sugerencias salen de los registros reales; false = lista fija de respaldo. */
    val observacionesDeHistorial: Boolean
        get() = !obsHistorial.isNullOrEmpty()

    /**
     * Top 5: las observaciones más usadas de verdad (las calcula el backend con los registros de la
     * disciplina y quedan en el teléfono para trabajar sin señal). Sin historial todavía, ninguna:
     * no hay frases escritas en la app para una disciplina.
     */
    val observacionesRapidas: List<String>
        get() = obsHistorial.orEmpty().take(5)

    val observacionesRapidasTitulo: String
        get() = if (!observacionesDeHistorial) "SUGERENCIAS" else when (tipoActividad) {
            "MANTENIMIENTO" -> "MÁS USADAS EN MANTENIMIENTO"
            "INSPECCION" -> "MÁS USADAS EN INSPECCIÓN"
            else -> "MÁS USADAS"
        }
}

const val PASO_CITA = "CITA"
const val PASO_CONTEXTO = "CONTEXTO"
const val PASO_ACTIVIDAD = "ACTIVIDAD"
const val PASO_INTERVENIDO = "INTERVENIDO"
const val PASO_REPUESTOS = "REPUESTOS"

/**
 * El aviso de una disciplina sin actividades en el teléfono. Sin marca de última sincronización, la señal es la caché:
 * si hay actividades de otras disciplinas, el catálogo ya llegó y a esta todavía no le crearon ninguna.
 */
/**
 * La disciplina con que arranca una «Actividad no programada» (QA 2026-12-21, 4.ª ronda): la de la última que se
 * guardó en este teléfono, si todavía se registra desde el móvil y tiene actividades; si no, ninguna ("": el técnico
 * la elige). Antes arrancaba en Civil, que no tiene actividades.
 */
internal fun disciplinaInicialNoProgramada(
    ultima: String?,
    actividades: List<ActividadCatalogo>,
    disciplinas: List<Disciplina>
): String = ultima?.takeIf { d -> disciplinas.capturaMovil(d) && actividades.any { it.disciplina == d } } ?: ""

internal fun avisoSinActividades(actividades: List<ActividadCatalogo>): String =
    if (actividades.isEmpty()) "El catálogo de actividades aún no se ha sincronizado."
    else "Esta disciplina todavía no tiene actividades. Pídele al administrador que las cree en Configuración."

/** Elige cómo quedó un elemento (marcado o no): Malo lo marca en «¿Dónde está el problema?»; al dejar de ser Malo se desmarca. */
internal fun conEstadoElegido(s: CapturaUiState, marca: MarcaElemento, estado: String): CapturaUiState {
    val antes = s.estados[marca]
    val problemas = when {
        estado == ESTADO_MALO -> s.problemas + marca
        antes == ESTADO_MALO -> s.problemas - marca
        else -> s.problemas
    }
    return s.copy(estados = s.estados + (marca to estado), problemas = problemas)
}

/**
 * «Marcar todo Bueno»: Bueno en lo que todavía no tiene estado (también los «Otro elemento»); lo ya calificado no se
 * toca (QA 2026-12-21, 3.ª ronda). Bueno no marca ningún problema.
 */
internal fun conTodoBueno(s: CapturaUiState): CapturaUiState {
    if (!s.conEstado) return s
    val faltan = s.partesPorCalificar.map { it.marca }.filter { it !in s.estados }
    val otros = s.otrosConTexto.filter { it !in s.estadosOtro }
    return s.copy(
        estados = s.estados + faltan.associateWith { ESTADO_BUENO },
        estadosOtro = s.estadosOtro + otros.associateWith { ESTADO_BUENO }
    )
}

/**
 * Cambia el resultado. A Conforme con datos del problema, primero se pregunta: aceptar los borra ([conformeConfirmado]).
 */
internal fun conResultado(s: CapturaUiState, resultado: String): CapturaUiState =
    if (resultado == RESULTADO_CONFORME && s.hayDatosDelProblema) s.copy(confirmarConforme = true)
    else s.copy(resultado = resultado, confirmarConforme = false)

/**
 * «Sí, cambiar»: queda Conforme sin dónde está el problema ni lo que se escribió, y los que estaban en Malo se
 * vuelven a elegir (en Conforme no deberían estar en Malo).
 */
internal fun conformeConfirmado(s: CapturaUiState): CapturaUiState = s.copy(
    resultado = RESULTADO_CONFORME, confirmarConforme = false,
    problemas = emptySet(), detallesProblema = emptyMap(),
    estados = s.estados.filterValues { it != ESTADO_MALO },
    estadosOtro = s.estadosOtro.filterValues { it != ESTADO_MALO }
)

/** Quita el estado y el problema de lo que deja de estar en la visita (su conjunto, equipo o línea ya no se eligió). */
internal fun sinCalificar(s: CapturaUiState, quitar: (MarcaElemento) -> Boolean): CapturaUiState = s.copy(
    estados = s.estados.filterKeys { !quitar(it) },
    problemas = s.problemas.filterNot(quitar).toSet(),
    detallesProblema = s.detallesProblema.filterKeys { !quitar(it) },
    pasoPropioNo = s.pasoPropioNo.filterNot(quitar).toSet()
)

const val RESULTADO_CONFORME = "CONFORME"

/** Cómo quedó un elemento (backend V61), en el orden de la pantalla. */
const val ESTADO_BUENO = "BUENO"
const val ESTADO_REGULAR = "REGULAR"
const val ESTADO_MALO = "MALO"
internal val ESTADOS_ELEMENTO = listOf(ESTADO_BUENO to "Bueno", ESTADO_REGULAR to "Regular", ESTADO_MALO to "Malo")
/** Paso de los elementos que se preguntan aparte (alineación láser), después de «¿Qué se intervino?». */
const val PASO_PROPIO = "PROPIO"

/** El elementoId de la marca de un «Otro elemento» en el paso «Repuestos» (no tiene id: va su texto). */
const val ELEMENTO_OTRO = -1L

/**
 * Un elemento marcado dentro de un conjunto y, si tiene, de un equipo (la llave de lo marcado, su texto
 * y su repuesto). Las "Borneras" del Motor 1 ≠ las del Motor 3.
 */
data class MarcaElemento(
    val conjuntoId: Long,
    val elementoId: Long,
    val equipoId: Long? = null,
    /** Conjunto por par (backend V61): la línea elegida; el servidor reparte al motor y a la bomba. */
    val subsistemaId: Long? = null
) {
    /** A qué grupo de «¿Qué elementos revisaste?» pertenece. */
    val llaveGrupo: Triple<Long, Long?, Long?> get() = Triple(conjuntoId, equipoId, subsistemaId)

    /** El elemento al que pertenece un repuesto: en un par, la marca de la línea (el repuesto lleva además su equipo). */
    val deLaLinea: MarcaElemento get() = if (subsistemaId != null && equipoId != null) copy(equipoId = null) else this
}

/** La llave de lo marcado que viaja en la cola o en el borrador. */
internal fun com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado.marca(): MarcaElemento =
    MarcaElemento(conjuntoId, elementoId, equipoId, subsistemaId)
const val PASO_RESULTADO = "RESULTADO"
const val PASO_EVIDENCIA = "EVIDENCIA"

/** min(4, ceil(díaDelMes / 7)) — misma fórmula que usa el diseño ya validado con el backend. */
private fun semanaDeDia(dia: Int): Int = min(4, ceil(dia / 7.0).toInt())

private fun mesDeFecha(fechaIso: String): Int =
    runCatching { LocalDate.parse(fechaIso).monthValue }.getOrDefault(LocalDate.now().monthValue)

private fun semanaDeFecha(fechaIso: String): Int =
    runCatching { semanaDeDia(LocalDate.parse(fechaIso).dayOfMonth) }.getOrDefault(1)

@HiltViewModel
class CapturaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val guardarEjecucionLocalUseCase: GuardarEjecucionLocalUseCase,
    private val obtenerEstacionesCacheUseCase: ObtenerEstacionesCacheUseCase,
    private val obtenerActividadesCacheUseCase: ObtenerActividadesCacheUseCase,
    private val obtenerDetalleEjecucionUseCase: ObtenerDetalleEjecucionUseCase,
    private val editarEjecucionUseCase: EditarEjecucionUseCase,
    private val obtenerPendientesUseCase: ObtenerPendientesUseCase,
    private val obtenerCitaLocalUseCase: ObtenerCitaLocalUseCase,
    private val localSyncCoordinator: LocalSyncCoordinator,
    private val tokenManager: com.example.testusoandroidstudio_1_usochicamocha.data.local.TokenManager,
    private val obtenerObservacionesFrecuentesUseCase: ObtenerObservacionesFrecuentesUseCase,
    private val obtenerOrdenAsignadaUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerOrdenAsignadaUseCase,
    private val obtenerItemsIntervenidosUseCase: ObtenerItemsIntervenidosUseCase,
    private val obtenerEquiposUseCase: ObtenerEquiposUseCase,
    private val obtenerMotivosRetrasoUseCase: com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion.ObtenerMotivosRetrasoUseCase,
    private val borradoresCaptura: BorradoresCaptura,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private var envioJob: Job? = null

    /** Archivo del borrador en disco de esta captura ("cita_84", "orden_7", "libre"); null = edición o todavía sin contexto. */
    private var claveBorrador: String? = null
    /** Ya se miró si había un borrador en disco: antes de eso no se escribe (pisaría el que estaba). */
    private var borradorRevisado = false
    /** Ya está en la cola: volver a esta pantalla (p. ej. desde la Cola) no abre ni escribe otro borrador suyo. */
    private var capturaGuardada = false
    /** El borrador encontrado en disco, mientras el técnico decide si lo continúa. */
    private var borradorEnDisco: BorradorCaptura? = null
    private var ultimoPasoPersistido = -1
    /** Las escrituras del borrador en disco van en fila, en el orden en que se pidieron. */
    private var escrituraBorrador: Job? = null

    private val _uiState = MutableStateFlow(CapturaUiState())
    val uiState = _uiState.asStateFlow()

    /** true si el formulario se rearmó desde un borrador tras la muerte del proceso (ver BorradorCaptura). */
    private val borradorRestaurado: Boolean =
        BorradorCaptura.desdeJson(savedStateHandle[BorradorCaptura.KEY])
            ?.also { b -> _uiState.update { b.aplicarA(it) } } != null

    /** Citas pendientes/vencidas cacheadas para sugerir en modo libre — se pide una
     * sola vez por instancia del ViewModel, no en cada tap de estación. */
    private var citasPendientesCache: List<Pair<CitaProgramada, EstadoCita>>? = null

    init {
        viewModelScope.launch {
            DisciplinasVigentes.flujo.collect { lista -> _uiState.update { it.copy(disciplinas = lista) } }
        }
        viewModelScope.launch {
            _uiState.collect { s ->
                when {
                    s.esEdicion -> Unit // la edición se recarga del servidor
                    s.saveCompleted -> savedStateHandle.remove<String>(BorradorCaptura.KEY)
                    else -> savedStateHandle[BorradorCaptura.KEY] = BorradorCaptura.de(s).aJson()
                }
                // En disco se guarda al cambiar de paso (y al salir de la app, ver persistirBorrador).
                if (s.currentStep != ultimoPasoPersistido) {
                    ultimoPasoPersistido = s.currentStep
                    persistirBorrador()
                }
            }
        }
        viewModelScope.launch {
            tokenManager.getNombreVisible().collect { nombre ->
                _uiState.update { it.copy(responsableNombre = nombre ?: "") }
            }
        }
        viewModelScope.launch {
            obtenerEstacionesCacheUseCase().collect { lista ->
                _uiState.update { s ->
                    // Si cargarDesdeCita() ya fijó estacionId pero el catálogo local
                    // todavía no había llegado, resuelve el nombre ahora que llegó.
                    val nombre = if (s.estacionNombre.isBlank() && s.estacionId != null) {
                        lista.find { it.id == s.estacionId }?.nombre ?: s.estacionNombre
                    } else s.estacionNombre
                    s.copy(estaciones = lista, estacionNombre = nombre)
                }
            }
        }
        viewModelScope.launch {
            obtenerObservacionesFrecuentesUseCase().collect { mapa ->
                _uiState.update { it.copy(obsFrecuentes = mapa) }
            }
        }
        viewModelScope.launch {
            obtenerObservacionesFrecuentesUseCase.criticos().collect { mapa ->
                _uiState.update { it.copy(criticosFrecuentes = mapa) }
            }
        }
        viewModelScope.launch {
            obtenerObservacionesFrecuentesUseCase.repuestosEnCola().collect { mapa ->
                _uiState.update { it.copy(repuestosOtroEnCola = mapa) }
            }
        }
        viewModelScope.launch {
            obtenerActividadesCacheUseCase().collect { lista ->
                _uiState.update { s ->
                    val delCatalogo = s.actividadId?.let { id -> lista.find { it.id == id } }
                    val nombre = if (s.actividadNombre.isNullOrBlank() && delCatalogo != null) delCatalogo.nombre else s.actividadNombre
                    // Una cita que se abrió antes de que llegara el catálogo toma ahora la disciplina de su actividad.
                    val disciplina = if (s.programacionId != null && !s.esEdicion && delCatalogo != null) delCatalogo.disciplina
                        else s.disciplinaSeleccionada
                    s.copy(actividades = lista, actividadNombre = nombre, disciplinaSeleccionada = disciplina)
                }
            }
        }
        viewModelScope.launch {
            obtenerItemsIntervenidosUseCase().collect { lista ->
                _uiState.update { it.copy(itemsIntervenidos = lista) }
            }
        }
        viewModelScope.launch {
            obtenerEquiposUseCase().collect { lista ->
                _uiState.update { it.copy(equipos = lista) }
            }
        }
        viewModelScope.launch {
            obtenerMotivosRetrasoUseCase().collect { lista ->
                _uiState.update { it.copy(motivosRetraso = lista) }
            }
        }
        // Asegura que el catálogo llegue pronto en el primer uso del módulo; si no hay
        // señal, WorkManager lo deja encolado (constraint NetworkType.CONNECTED) y no
        // rompe nada — el wizard sigue usable con lo que ya haya en cache.
        viewModelScope.launch {
            localSyncCoordinator.coordinateSync(
                LocalSyncCoordinator.SyncTrigger.ManualSync(LocalSyncCoordinator.SyncType.SUBSTATION_CATALOG)
            )
        }
    }

    /**
     * Precarga desde una cita del cronograma (M5: Cronograma/Pendientes ya tienen en
     * memoria estación+actividad+si está vencida, así que las pasan resueltas por la
     * ruta de navegación en vez de forzar al wizard a re-consultarlas). Replica
     * `openCita()` del diseño: tipoActividad = INSPECCION si el nombre de la
     * actividad empieza con "Inspecci", si no MANTENIMIENTO; tipoMantenimiento =
     * siempre PREVENTIVO: una cita del cronograma es preventiva aunque se haga tarde
     * (decisión 2026-12-21; antes una vencida salía CORRECTIVO). Ambos son solo la
     * sugerencia inicial: el técnico puede cambiarlos en PasoCita (el backend acepta
     * cualquier tipo en un registro de cita).
     */
    fun cargarDesdeCita(
        programacionId: Long,
        estacionId: Long,
        actividadId: Long,
        esInspeccion: Boolean,
        vencida: Boolean,
        mesProgramado: Int = -1
    ) {
        if (programacionId <= 0L) return
        revisarBorradorEnDisco("cita_$programacionId")
        // Tras la muerte del proceso la pantalla vuelve a pedir la cita: no pisar el borrador.
        if (borradorRestaurado && _uiState.value.programacionId == programacionId) return
        val nombreEstacion = _uiState.value.estaciones.find { it.id == estacionId }?.nombre
        val actividadCatalogo = _uiState.value.actividades.find { it.id == actividadId }
        val nombreActividad = actividadCatalogo?.nombre
        _uiState.update {
            it.copy(
                programacionId = programacionId,
                disciplinaSeleccionada = actividadCatalogo?.disciplina ?: it.disciplinaSeleccionada,
                estacionId = if (estacionId > 0L) estacionId else it.estacionId,
                estacionNombre = nombreEstacion ?: it.estacionNombre,
                actividadId = if (actividadId > 0L) actividadId else it.actividadId,
                actividadNombre = nombreActividad ?: it.actividadNombre,
                modoLibre = false,
                tipoActividad = if (esInspeccion) "INSPECCION" else "MANTENIMIENTO",
                tipoMantenimiento = tipoMantenimientoDeCita(),
                mesProgramado = if (mesProgramado in 1..12) mesProgramado else null,
                citaVencida = vencida,
                // Otra cita: lo elegido para la anterior no aplica.
                retraso = if (it.programacionId == programacionId) it.retraso else EleccionRetraso()
            )
        }
        // Una actividad con "captura desde el móvil" deshabilitada no viene en el catálogo,
        // pero sus citas ya publicadas siguen apareciendo: el nombre (y la disciplina) salen de la propia cita.
        if (nombreActividad == null) {
            viewModelScope.launch {
                val cita = obtenerCitaLocalUseCase(programacionId) ?: return@launch
                _uiState.update {
                    if (it.programacionId != programacionId || !it.actividadNombre.isNullOrBlank()) it
                    else it.copy(
                        actividadNombre = cita.actividadNombre,
                        estacionNombre = it.estacionNombre.ifBlank { cita.estacionNombre },
                        disciplinaSeleccionada = cita.disciplina
                    )
                }
            }
        }
    }

    /**
     * Modo edición (M6): carga una ejecución ya sincronizada para corregirla. Estación,
     * disciplina, programacionId y uuidCliente NO se editan (el backend tampoco lo
     * permite — EjecucionEditRequest no los trae).
     */
    /**
     * Abre la captura para ejecutar una orden de trabajo (lista "Prioritarias" del Home): la orden
     * fija la estación, la actividad y el tipo de mantenimiento (correctivo). Sin programacionId:
     * la corrección de un hallazgo no es una cita del cronograma.
     */
    fun cargarDesdeOrden(ordenId: Long) {
        if (ordenId <= 0L) return
        revisarBorradorEnDisco("orden_$ordenId")
        viewModelScope.launch {
            val orden = obtenerOrdenAsignadaUseCase(ordenId)
            // Tras la muerte del proceso el borrador ya trae todo: solo se vuelve a mostrar la orden.
            if (borradorRestaurado && _uiState.value.ordenId == ordenId) {
                _uiState.update { it.copy(orden = orden ?: it.orden) }
                return@launch
            }
            if (orden == null) return@launch
            // Lo que se corrige es lo que la visita de origen señaló como problema: queda ya marcado (conjunto,
            // equipo y elemento); el operario puede quitarlo o marcar más.
            val conjuntosCatalogo = obtenerItemsIntervenidosUseCase().first()
            val equiposCatalogo = obtenerEquiposUseCase().first()
            val marcas = marcasDelProblema(orden.dondeProblema, conjuntosCatalogo, equiposCatalogo)
            _uiState.update {
                it.copy(
                    conjuntosSeleccionados = marcas.map { m -> m.conjuntoId }.toSet(),
                    elementosMarcados = marcas.toSet(),
                    equiposElegidos = marcas.filter { m -> m.equipoId != null }
                        .groupBy({ m -> m.conjuntoId }, { m -> m.equipoId!! }).mapValues { e -> e.value.toSet() },
                    lineasElegidas = marcas.filter { m -> m.subsistemaId != null }
                        .groupBy({ m -> m.conjuntoId }, { m -> m.subsistemaId!! }).mapValues { e -> e.value.toSet() },
                    // El problema se señaló en el motor o en la bomba: esa es la parte, y se puede cambiar.
                    partesLinea = partesDeLasFilas(
                        orden.dondeProblema.mapNotNull { p -> p.conjuntoId?.let { c -> p.elementoId?.let { e -> FilaDePar(c, e, p.equipoId) } } },
                        conjuntosCatalogo, equiposCatalogo
                    ),
                    ordenId = orden.id,
                    orden = orden,
                    programacionId = null,
                    estacionId = orden.estacionId,
                    estacionNombre = orden.estacionNombre,
                    actividadId = orden.actividadId,
                    actividadNombre = orden.actividadNombre,
                    disciplinaSeleccionada = orden.disciplina,
                    modoLibre = false,
                    tipoActividad = "MANTENIMIENTO",
                    tipoMantenimiento = "CORRECTIVO",
                    citaVencida = false
                )
            }
        }
    }

    fun cargarParaEditar(ejecucionId: Long) {
        if (_uiState.value.editandoId == ejecucionId) return
        _uiState.update { it.copy(editandoId = ejecucionId, cargandoEdicion = true, errorEdicion = null) }
        viewModelScope.launch {
            // Catálogo y equipos del teléfono: en un conjunto por par, lo marcado vuelve a su línea.
            val conjuntosCatalogo = obtenerItemsIntervenidosUseCase().first()
            val equiposCatalogo = obtenerEquiposUseCase().first()
            val mk = { c: Long, e: Long, eq: Long? -> marcaDeVisita(c, e, eq, conjuntosCatalogo, equiposCatalogo) }
            obtenerDetalleEjecucionUseCase(ejecucionId)
                .onSuccess { d ->
                    val conMarca = d.elementos.mapNotNull { e -> e.conjuntoId?.let { mk(it, e.id, e.equipoId) to e } }
                    val marcas = conMarca.map { it.first }
                    val filasMarcadas = d.elementos.mapNotNull { e -> e.conjuntoId?.let { c -> FilaDePar(c, e.id, e.equipoId, e.intervenido) } }
                    // Lo que solo se calificó (V68) trae su estado, pero no queda marcado. Si en un par una fila se
                    // trabajó y la otra no, cuenta como marcado.
                    val intervenidas = conMarca.filter { it.second.intervenido }.map { it.first }.toSet()
                    val soloCalificadas = marcas.filter { it !in intervenidas }.toSet()
                    val dePasoPropio = conjuntosCatalogo.flatMap { c -> c.todasLasFilas.filter { it.pasoPropio }.map { c.id to it.id } }.toSet()
                    _uiState.update {
                        it.copy(
                            cargandoEdicion = false,
                            versionEditando = d.version,
                            responsableOriginal = d.responsable,
                            fecha = d.fecha,
                            estacionId = d.estacionId,
                            estacionNombre = d.estacionNombre,
                            mesEjecucion = d.mesEjecucion,
                            semanaEjecucion = d.semanaEjecucion,
                            // Solo "ajustado a mano" si de verdad no coincide con la fecha; si
                            // coincide, cambiar la fecha al editar vuelve a recalcular mes/semana.
                            periodoAjustadoManualmente = d.mesEjecucion != mesDeFecha(d.fecha) ||
                                d.semanaEjecucion != semanaDeFecha(d.fecha),
                            tipoActividad = d.tipoActividad,
                            tipoMantenimiento = d.tipoMantenimiento,
                            modoLibre = d.actividadId == null,
                            // Cita del cronograma u orden de trabajo: el backend no deja cambiar la actividad.
                            actividadBloqueada = (d.esProgramada || d.deOrden) && d.actividadId != null,
                            actividadId = d.actividadId,
                            actividadNombre = d.actividadNombre,
                            descripcionLibre = d.descripcionLibre ?: "",
                            resultado = d.resultado,
                            observaciones = d.observaciones,
                            disciplinaSeleccionada = d.disciplina,
                            conjuntosSeleccionados = d.conjuntos.map { c -> c.id }.toSet(),
                            conjuntoOtroActivo = !d.conjuntoOtro.isNullOrBlank(),
                            conjuntoOtro = d.conjuntoOtro ?: "",
                            elementosMarcados = intervenidas,
                            gruposVisita = marcas.map { m -> m.llaveGrupo }.toSet(),
                            calificadosVisita = conMarca.filter { (_, e) -> e.estado != null }.map { (m, _) -> m }.toSet(),
                            conjuntosVisitaVacios = d.conjuntos.map { c -> c.id }.toSet() - marcas.map { m -> m.conjuntoId }.toSet(),
                            // Uno de paso aparte que solo se calificó: se respondió «No».
                            pasoPropioNo = soloCalificadas.filter { m -> (m.conjuntoId to m.elementoId) in dePasoPropio }.toSet(),
                            nombresVisita = d.elementos.associate { e -> e.id to e.nombre },
                            problemas = d.elementos.filter { it.conHallazgo }
                                .mapNotNull { e -> e.conjuntoId?.let { mk(it, e.id, e.equipoId) } }.toSet(),
                            detallesProblema = d.elementos.filter { it.conHallazgo }
                                .mapNotNull { e -> e.conjuntoId?.let { c -> e.hallazgoDetalle?.let { mk(c, e.id, e.equipoId) to it } } }
                                .toMap(),
                            detallesElemento = d.elementos
                                .mapNotNull { e -> e.conjuntoId?.let { c -> e.detalle?.let { mk(c, e.id, e.equipoId) to it } } }
                                .toMap(),
                            elementosSinConjunto = d.elementos.filter { e -> e.conjuntoId == null },
                            // Hoja de vida: los equipos de lo marcado quedan elegidos; los repuestos y horas, como quedaron.
                            equiposElegidos = marcas.filter { it.equipoId != null }
                                .groupBy({ it.conjuntoId }, { it.equipoId!! }).mapValues { it.value.toSet() },
                            lineasElegidas = marcas.filter { it.subsistemaId != null }
                                .groupBy({ it.conjuntoId }, { it.subsistemaId!! }).mapValues { it.value.toSet() },
                            // En qué se trabajó: los equipos con algo trabajado, un repuesto o un elemento compartido.
                            partesLinea = partesDeLasFilas(filasMarcadas + d.repuestos.mapNotNull { r -> r.conjuntoId?.let { c -> FilaDePar(c, r.elementoId, r.equipoId) } },
                                conjuntosCatalogo, equiposCatalogo),
                            estados = d.elementos.mapNotNull { e -> e.conjuntoId?.let { c -> e.estado?.let { mk(c, e.id, e.equipoId) to it } } }.toMap(),
                            criticoOtro = d.criticoOtro.orEmpty(),
                            cambioRepuestos = d.repuestos.isNotEmpty(),
                            repuestosElegidos = d.repuestos.filter { it.conjuntoId != null }.groupBy({ r ->
                                marcaDeRepuesto(r.conjuntoId!!, r.elementoId, r.equipoId, conjuntosCatalogo, equiposCatalogo) }) { r -> EleccionRepuesto(
                                    repuestoId = r.repuestoId,
                                    completo = r.elementoCompleto,
                                    // Sin repuesto ni «completo» (no debería pasar): se muestra como «Otro» con su nombre.
                                    otro = r.repuestoNombre.takeIf { r.repuestoId == null && !r.elementoCompleto },
                                    cantidad = r.cantidad.toInt().coerceIn(1, CANTIDAD_MAXIMA),
                                    nombreConocido = r.repuestoNombre
                                )
                            }.mapValues { (_, l) -> l.distinctBy { it.clave } },
                            horasEscritas = d.lecturasHoras.associate { it.equipoId to it.horas.toString() },
                            // Electromecánico: componentes críticos y medidas, como quedaron en el servidor.
                            componenteCritico = d.elementos.any { it.critico && it.conjuntoId != null } || !d.criticoOtro.isNullOrBlank(),
                            criticos = d.elementos.filter { it.critico }
                                .mapNotNull { e -> e.conjuntoId?.let { mk(it, e.id, e.equipoId) } }.toSet(),
                            medidasEscritas = d.elementos.filter { it.medidas.isNotEmpty() }
                                .mapNotNull { e -> e.conjuntoId?.let { c -> mk(c, e.id, e.equipoId) to e.medidas.associate { m -> m.medidaId to m.valor } } }
                                .toMap(),
                            medidasVisita = d.elementos.flatMap { it.medidas }.associateBy { it.medidaId },
                            equiposVisita = equiposDeLaVisita(d),
                            horasConfirmadas = d.lecturasHoras.map { it.equipoId }.toSet(),
                            // Motivo del retraso: el bloque solo aparece si el registro ya lo traía.
                            retrasoEnEdicion = d.textoMotivoRetraso != null,
                            retraso = when {
                                d.motivoRetrasoId != null -> EleccionRetraso(motivoId = d.motivoRetrasoId)
                                !d.motivoRetrasoDetalle.isNullOrBlank() -> EleccionRetraso(otro = true, texto = d.motivoRetrasoDetalle)
                                else -> EleccionRetraso()
                            },
                            motivoRetrasoNombreEdicion = d.motivoRetraso
                        ).let(::repuestosCompartidosAlMotor)
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(cargandoEdicion = false, errorEdicion = mensajeParaUsuario(e, "No se pudo cargar el registro para editar."))
                    }
                }
        }
    }

    /**
     * Entrada desde "Actividad no programada" (Home) / "+ Registrar algo que no está
     * en el cronograma" (Cronograma). No precarga nada del formulario — solo deja
     * listo en memoria el catálogo de citas pendientes/vencidas para que, si el
     * técnico termina eligiendo del catálogo una actividad que coincide con una cita
     * real, se detecte sola (ver `actualizarCitaSugeridaPorActividad`).
     */
    fun iniciarLibre() {
        // No forzamos modoLibre ni los tipos acá: una estación puede tener 10-20
        // actividades del catálogo, así que adivinar por estación sola no sirve. Se
        // deja que el técnico elija normalmente en el paso 2 — si la actividad que
        // elige del catálogo coincide con una cita pendiente/vencida de esa estación
        // (comparación exacta estación+actividad, ver `onActividadSeleccionada`), se
        // detecta sola; si usa texto libre, por definición no es del catálogo y no
        // hay nada que comparar.
        revisarBorradorEnDisco("libre")
        viewModelScope.launch { cargarPendientesParaSugerencia() }
        // Una sola vez (al rotar la pantalla se vuelve a llamar); tras la muerte del proceso ya volvió con su disciplina.
        if (!borradorRestaurado && !disciplinaPreelegida) {
            disciplinaPreelegida = true
            preelegirDisciplinaNoProgramada()
        }
    }

    private var disciplinaPreelegida = false

    /**
     * Arranca sin disciplina y, en cuanto hay actividades en el teléfono, pone la de la última no programada si aún
     * tiene actividades ([disciplinaInicialNoProgramada]). Si el técnico ya eligió una, o retomó un borrador, no se toca.
     */
    private fun preelegirDisciplinaNoProgramada() {
        _uiState.update { if (it.programacionId == null && it.ordenId == null && !it.esEdicion) it.copy(disciplinaSeleccionada = "") else it }
        viewModelScope.launch {
            val ultima = runCatching { tokenManager.getUltimaDisciplinaNoProgramada().first() }.getOrNull() ?: return@launch
            val s = _uiState.first { it.actividades.isNotEmpty() && it.disciplinas.isNotEmpty() }
            val inicial = disciplinaInicialNoProgramada(ultima, s.actividades, s.disciplinas)
            if (inicial.isNotEmpty()) _uiState.update { if (it.disciplinaSeleccionada.isEmpty()) it.copy(disciplinaSeleccionada = inicial) else it }
        }
    }

    // ---- Borrador en disco: no perder lo capturado si se cierra la app o se apaga el teléfono ----

    /**
     * Fija el archivo del borrador de esta captura y mira si quedó uno sin terminar: si lo hay, la pantalla
     * pregunta «¿Continuar?». Tras la muerte del proceso el formulario ya volvió del SavedStateHandle: no se pregunta.
     */
    private fun revisarBorradorEnDisco(clave: String) {
        if (capturaGuardada || claveBorrador != null || _uiState.value.esEdicion) return
        claveBorrador = clave
        if (borradorRestaurado) {
            borradorRevisado = true
            return
        }
        viewModelScope.launch {
            val guardado = BorradorCaptura.desdeJson(borradoresCaptura.leer(clave))?.takeIf { it.tieneAlgo }
            if (guardado != null && claveBorrador == clave) {
                borradorEnDisco = guardado
                _uiState.update { it.copy(ofrecerBorrador = true) }
            }
            borradorRevisado = true
        }
    }

    /** «Continuar»: el formulario vuelve como lo dejó (las fotos que ya no estén en el teléfono se quitan). */
    fun continuarBorrador() {
        val guardado = borradorEnDisco
        borradorEnDisco = null
        _uiState.update { s ->
            val n = guardado?.aplicarA(s) ?: s
            n.copy(ofrecerBorrador = false, fotos = n.fotos.filter(::fotoSigueEnElEquipo))
        }
    }

    /** «Empezar de nuevo»: se borra el borrador guardado y sigue el formulario vacío. */
    fun empezarDeNuevo() {
        borradorEnDisco = null
        _uiState.update { it.copy(ofrecerBorrador = false) }
        claveBorrador?.let { c -> enFilaDeBorrador { borradoresCaptura.borrar(c) } }
    }

    /** El técnico salió sin guardar (lo confirmó, o no había nada): no queda borrador. */
    fun descartarBorrador() {
        borradorEnDisco = null
        val clave = claveBorrador ?: return
        claveBorrador = null
        enFilaDeBorrador { borradoresCaptura.borrar(clave) }
    }

    /** Guarda en disco lo que lleva (al cambiar de paso y cuando la app pasa a segundo plano). */
    fun persistirBorrador() {
        val clave = claveBorrador ?: return
        val s = _uiState.value
        if (!borradorRevisado || s.ofrecerBorrador || s.esEdicion || s.isSaving || s.saveCompleted) return
        val borrador = BorradorCaptura.de(s)
        enFilaDeBorrador {
            if (borrador.tieneAlgo) borradoresCaptura.guardar(clave, borrador.aJson()) else borradoresCaptura.borrar(clave)
        }
    }

    private fun enFilaDeBorrador(accion: suspend () -> Unit) {
        val anterior = escrituraBorrador
        escrituraBorrador = viewModelScope.launch {
            anterior?.join()
            accion()
        }
    }

    private fun fotoSigueEnElEquipo(uri: Uri): Boolean =
        uri.scheme != "file" || uri.path?.let { java.io.File(it).exists() } == true

    /**
     * Trae (una sola vez por instancia del ViewModel) las citas pendientes/vencidas
     * del año en curso, para poder detectar cuando la actividad elegida del catálogo
     * en realidad ya estaba en el cronograma de esa estación — si no, ese registro
     * queda huérfano (no resuelve la cita) y la estación se sigue viendo como vencida.
     * `suspend` (no lanza su propia corrutina) para que los llamadores puedan esperar
     * a que `citasPendientesCache` quede listo antes de comparar contra él.
     */
    private suspend fun cargarPendientesParaSugerencia() {
        if (citasPendientesCache != null) return
        val hoy = LocalDate.now()
        obtenerPendientesUseCase(hoy.year, hoy.monthValue)
            .onSuccess { citas ->
                citasPendientesCache = citas
                    .map { it to estadoDeCita(it, hoy) }
                    .filter { it.second == EstadoCita.PENDIENTE || it.second == EstadoCita.VENCIDA }
            }
            .onFailure { citasPendientesCache = emptyList() }
    }

    /** INSPECCION/MANTENIMIENTO que le correspondería a una cita según el nombre de su
     * actividad — misma regla que `cargarDesdeCita`, para no duplicar el criterio. */
    private fun tipoActividadDeCita(actividadNombre: String): String =
        if (actividadNombre.startsWith("Inspecci", ignoreCase = true)) "INSPECCION" else "MANTENIMIENTO"

    /** Tipo de mantenimiento que le corresponde a una cita del cronograma: siempre
     * PREVENTIVO, esté a tiempo o vencida — misma regla que `cargarDesdeCita`. */
    private fun tipoMantenimientoDeCita(): String = "PREVENTIVO"

    /**
     * Coincidencia validada desde 4 puntos — no basta con estación+actividad, porque
     * la misma actividad puede tener varias citas en distintos meses (trimestral,
     * anual): también debe coincidir el mes/año que el técnico ya puso en el paso 1,
     * y el tipo de actividad / tipo de mantenimiento que ya eligió arriba en este
     * mismo paso deben ser justo los que esa cita implica. Si algo de eso varía, no
     * es la misma actividad — no se sugiere nada (tal como se decidió: "si varía es
     * otro tipo de actividad").
     */
    private fun actualizarCitaSugeridaPorActividad() {
        val s = _uiState.value
        val estacionId = s.estacionId
        val actividadId = s.actividadId
        if (estacionId == null || actividadId == null || s.esEdicion) {
            _uiState.update { it.copy(citaSugerida = null, citaSugeridaEstado = null) }
            return
        }
        val anioFecha = runCatching { LocalDate.parse(s.fecha).year }.getOrDefault(LocalDate.now().year)
        val match = citasPendientesCache?.firstOrNull { (cita, _) ->
            cita.estacionId == estacionId &&
                cita.actividadId == actividadId &&
                cita.mes == s.mesEjecucion &&
                cita.anio == anioFecha &&
                tipoActividadDeCita(cita.actividadNombre) == s.tipoActividad &&
                tipoMantenimientoDeCita() == s.tipoMantenimiento
        }
        _uiState.update { it.copy(citaSugerida = match?.first, citaSugeridaEstado = match?.second) }
    }

    /** El técnico confirma que el registro libre es en realidad la cita sugerida —
     * lo convierte en un registro normal ligado a esa cita, igual que si hubiera
     * entrado desde Cronograma. */
    fun vincularCitaSugerida() {
        val cita = _uiState.value.citaSugerida ?: return
        val vencida = _uiState.value.citaSugeridaEstado == EstadoCita.VENCIDA
        cargarDesdeCita(
            programacionId = cita.programacionId,
            estacionId = cita.estacionId,
            actividadId = cita.actividadId,
            esInspeccion = cita.actividadNombre.startsWith("Inspecci", ignoreCase = true),
            vencida = vencida,
            mesProgramado = cita.mes ?: -1
        )
        // Vencida: el registro pasa a modo cita y vuelve al paso de la cita, donde se pregunta por qué se retrasó.
        _uiState.update {
            it.copy(citaSugerida = null, citaSugeridaEstado = null, currentStep = if (vencida) 1 else it.currentStep)
        }
    }

    // ---- «¿Por qué no se hizo a tiempo?» ----

    fun onMotivoRetrasoElegido(id: Long) {
        _uiState.update { it.copy(retraso = it.retraso.copy(motivoId = id, otro = false)) }
    }

    fun onMotivoRetrasoOtro() {
        _uiState.update { it.copy(retraso = it.retraso.copy(motivoId = null, otro = true)) }
    }

    fun onMotivoRetrasoTexto(texto: String) {
        _uiState.update { it.copy(retraso = it.retraso.copy(texto = texto.take(LARGO_MAXIMO_RETRASO))) }
    }

    /** El técnico confirma que es aparte de esa cita — no se vuelve a sugerir para
     * esta estación mientras siga seleccionada. */
    fun descartarCitaSugerida() {
        _uiState.update { it.copy(citaSugerida = null, citaSugeridaEstado = null) }
    }

    fun onMotivoEdicionChange(texto: String) {
        _uiState.update { it.copy(motivoEdicion = texto.take(LARGO_MAXIMO_TEXTO)) }
    }

    fun onFechaChange(fecha: String) {
        _uiState.update {
            it.copy(
                fecha = fecha,
                mesEjecucion = if (!it.periodoAjustadoManualmente) mesDeFecha(fecha) else it.mesEjecucion,
                semanaEjecucion = if (!it.periodoAjustadoManualmente) semanaDeFecha(fecha) else it.semanaEjecucion
            )
        }
        actualizarCitaSugeridaPorActividad()
    }

    fun onEstacionSeleccionada(estacion: EstacionCatalogo) {
        // La edición no envía la estación (EjecucionEditRequestDto no la tiene): cambiarla
        // se perdería sin aviso, así que en edición queda fija.
        if (_uiState.value.esEdicion) return
        // Cambiar de estación invalida cualquier coincidencia previa — se vuelve a
        // calcular cuando el técnico elija una actividad de esta nueva estación.
        _uiState.update {
            val otra = it.estacionId != estacion.id
            it.copy(
                estacionId = estacion.id, estacionNombre = estacion.nombre, citaSugerida = null, citaSugeridaEstado = null,
                // Los equipos son de cada estación: lo marcado en otra ya no vale.
                elementosMarcados = if (otra) emptySet() else it.elementosMarcados,
                detallesElemento = if (otra) emptyMap() else it.detallesElemento,
                equiposElegidos = if (otra) emptyMap() else it.equiposElegidos,
                repuestosElegidos = if (otra) emptyMap() else it.repuestosElegidos,
                parteAbierta = if (otra) null else it.parteAbierta,
                horasEscritas = if (otra) emptyMap() else it.horasEscritas,
                horasConfirmadas = if (otra) emptySet() else it.horasConfirmadas,
                medidasEscritas = if (otra) emptyMap() else it.medidasEscritas,
                criticos = if (otra) emptySet() else it.criticos
            ).let { s -> if (otra) sinCalificar(s) { true } else s }
        }
        viewModelScope.launch { cargarPendientesParaSugerencia() }
    }

    /**
     * Selector de disciplina del paso Contexto. Cambiarla cambia el catálogo de actividades y lo
     * que se marca en «¿Qué se intervino?», así que lo elegido de la otra disciplina se limpia. Una
     * disciplina sin captura móvil (Electromecánico) no se deja elegir: solo muestra el aviso.
     */
    fun onDisciplinaSeleccionada(disciplina: String) {
        if (!DisciplinasVigentes.actual.capturaMovil(disciplina)) {
            _uiState.update { it.copy(mostrarAlertaDisciplinaEnDesarrollo = true, disciplinaSeleccionadaPendiente = disciplina) }
            return
        }
        _uiState.update {
            if (it.disciplinaSeleccionada == disciplina) {
                it.copy(mostrarAlertaDisciplinaEnDesarrollo = false, disciplinaSeleccionadaPendiente = null)
            } else {
                it.copy(
                    disciplinaSeleccionada = disciplina,
                    mostrarAlertaDisciplinaEnDesarrollo = false,
                    disciplinaSeleccionadaPendiente = null,
                    actividadId = null,
                    actividadNombre = null,
                    citaSugerida = null,
                    citaSugeridaEstado = null,
                    conjuntosSeleccionados = emptySet(),
                    conjuntoOtroActivo = false,
                    conjuntoOtro = "",
                    elementosMarcados = emptySet(),
                    detallesElemento = emptyMap(),
                    otrosElementosActivos = emptySet(),
                    otrosElementos = emptyMap(),
                    busquedaElemento = "",
                    equiposElegidos = emptyMap(),
                    cambioRepuestos = null,
                    repuestosElegidos = emptyMap(),
                    parteAbierta = null,
                    horasEscritas = emptyMap(),
                    horasConfirmadas = emptySet(),
                    medidasEscritas = emptyMap(),
                    componenteCritico = false,
                    criticos = emptySet(),
                    estadosOtro = emptyMap()
                ).let { s -> sinCalificar(s) { true } }
            }
        }
    }

    /** Cierra el aviso de "disciplina en desarrollo": la disciplina elegida no cambia. */
    fun onAlertaDisciplinaEnDesarrolloCerrada() {
        _uiState.update { it.copy(mostrarAlertaDisciplinaEnDesarrollo = false, disciplinaSeleccionadaPendiente = null) }
    }

    // ---- «¿Qué se intervino?» (Eléctrico) ----

    /** Desmarcar un conjunto se lleva lo que se marcó adentro (si no, se enviaría algo que ya no se ve). */
    fun onConjuntoToggle(id: Long) {
        _uiState.update { s ->
            if (id in s.conjuntosSeleccionados) {
                s.copy(
                    conjuntosSeleccionados = s.conjuntosSeleccionados - id,
                    elementosMarcados = s.elementosMarcados.filterNot { it.conjuntoId == id }.toSet(),
                    detallesElemento = s.detallesElemento.filterKeys { it.conjuntoId != id },
                    otrosElementosActivos = s.otrosElementosActivos - id,
                    otrosElementos = s.otrosElementos - id,
                    equiposElegidos = s.equiposElegidos - id,
                    lineasElegidas = s.lineasElegidas - id,
                    partesLinea = s.partesLinea.filterKeys { it.first != id },
                    otrosDestino = s.otrosDestino - id,
                    repuestosElegidos = s.repuestosElegidos.filterKeys { it.conjuntoId != id },
                    parteAbierta = s.parteAbierta?.takeIf { it.conjuntoId != id },
                    medidasEscritas = s.medidasEscritas.filterKeys { it.conjuntoId != id },
                    criticos = s.criticos.filterNot { it.conjuntoId == id }.toSet(),
                    estadosOtro = s.estadosOtro - id
                ).let { n -> sinCalificar(n) { it.conjuntoId == id } }
            } else {
                s.copy(conjuntosSeleccionados = s.conjuntosSeleccionados + id)
            }
        }
    }

    /**
     * «¿Cuál motor?»: marca o quita un equipo del conjunto ([EQUIPO_OTRO] = «Otro: no está en la lista»). Al quitarlo
     * se va lo marcado en él. En un conjunto de uno por estación se elige uno solo: elegir otro quita el anterior.
     */
    fun onEquipoToggle(conjuntoId: Long, equipoId: Long) {
        _uiState.update { s ->
            val actuales = s.equiposElegidos[conjuntoId].orEmpty()
            val unoSolo = s.itemsIntervenidos.firstOrNull { it.id == conjuntoId && it.tipo == ItemIntervenido.CONJUNTO }?.variosEquipos == false
            if (equipoId in actuales) quitarEquipo(s, conjuntoId, equipoId)
            else {
                val sinLosOtros = if (unoSolo) actuales.fold(s) { acc, otro -> quitarEquipo(acc, conjuntoId, otro) } else s
                val ahora = sinLosOtros.equiposElegidos[conjuntoId].orEmpty()
                sinLosOtros.copy(equiposElegidos = sinLosOtros.equiposElegidos + (conjuntoId to (ahora + equipoId)))
            }
        }
    }

    /** Quita un equipo elegido en un conjunto y lo marcado en él ([EQUIPO_OTRO]: lo marcado sin equipo). */
    private fun quitarEquipo(s: CapturaUiState, conjuntoId: Long, equipoId: Long): CapturaUiState {
        val actuales = s.equiposElegidos[conjuntoId].orEmpty()
        val delEquipo = equipoId.takeIf { it != EQUIPO_OTRO }
        val deEse = { m: MarcaElemento -> m.conjuntoId == conjuntoId && m.equipoId == delEquipo }
        // D10: el mismo equipo puede seguir elegido en otro conjunto; entonces sus horas se quedan.
        val sigueEnOtro = delEquipo == null || (s.equiposElegidos - conjuntoId).values.any { equipoId in it }
        return s.copy(
            equiposElegidos = s.equiposElegidos + (conjuntoId to (actuales - equipoId)),
            elementosMarcados = s.elementosMarcados.filterNot(deEse).toSet(),
            detallesElemento = s.detallesElemento.filterKeys { !deEse(it) },
            repuestosElegidos = s.repuestosElegidos.filterKeys { !deEse(it) },
            parteAbierta = s.parteAbierta?.takeIf { !deEse(it) },
            horasEscritas = if (sigueEnOtro) s.horasEscritas else s.horasEscritas - equipoId,
            horasConfirmadas = if (sigueEnOtro) s.horasConfirmadas else s.horasConfirmadas - equipoId,
            medidasEscritas = s.medidasEscritas.filterKeys { !deEse(it) },
            criticos = s.criticos.filterNot(deEse).toSet()
        ).let { n -> sinCalificar(n, deEse) }
    }

    /**
     * «¿Se hizo alineación láser?»: con Sí el elemento queda marcado y pide sus medidas; con No se quita lo que
     * tuviera (medidas, repuestos, crítico).
     */
    fun onPasoPropio(marca: MarcaElemento, si: Boolean) {
        _uiState.update { s ->
            if (si) {
                s.copy(elementosMarcados = s.elementosMarcados + marca, pasoPropioNo = s.pasoPropioNo - marca)
            } else {
                s.copy(
                    elementosMarcados = s.elementosMarcados - marca,
                    pasoPropioNo = s.pasoPropioNo + marca,
                    detallesElemento = s.detallesElemento - marca,
                    repuestosElegidos = s.repuestosElegidos.filterKeys { it.deLaLinea != marca },
                    parteAbierta = s.parteAbierta?.takeIf { it.deLaLinea != marca },
                    medidasEscritas = s.medidasEscritas - marca,
                    criticos = s.criticos - marca,
                    // En Malo sigue siendo un problema aunque no se haya trabajado en él.
                    problemas = if (s.estados[marca] == ESTADO_MALO) s.problemas else s.problemas - marca
                )
            }
        }
    }

    /** «¿Cuál línea?» de un conjunto por par: marca o quita una línea. Al quitarla se va lo marcado en ella. */
    fun onLineaToggle(conjuntoId: Long, lineaId: Long) {
        _uiState.update { s ->
            val actuales = s.lineasElegidas[conjuntoId].orEmpty()
            if (lineaId in actuales) {
                val deEsa = { m: MarcaElemento -> m.conjuntoId == conjuntoId && m.subsistemaId == lineaId }
                s.copy(
                    lineasElegidas = s.lineasElegidas + (conjuntoId to (actuales - lineaId)),
                    partesLinea = s.partesLinea - (conjuntoId to lineaId),
                    elementosMarcados = s.elementosMarcados.filterNot(deEsa).toSet(),
                    detallesElemento = s.detallesElemento.filterKeys { !deEsa(it) },
                    repuestosElegidos = s.repuestosElegidos.filterKeys { !deEsa(it) },
                    parteAbierta = s.parteAbierta?.takeIf { !deEsa(it) },
                    medidasEscritas = s.medidasEscritas.filterKeys { !deEsa(it) },
                    criticos = s.criticos.filterNot(deEsa).toSet()
                ).let { n -> sinCalificar(n, deEsa) }
            } else {
                s.copy(lineasElegidas = s.lineasElegidas + (conjuntoId to (actuales + lineaId)))
            }
        }
    }

    /** «¿En qué trabajaste?» de una línea: el motor, la bomba o los dos. */
    fun onParteLinea(conjuntoId: Long, lineaId: Long, parte: String) {
        _uiState.update { conParteDeLinea(it, conjuntoId, lineaId, parte) }
    }

    fun onElementoToggle(conjuntoId: Long, elementoId: Long, equipoId: Long? = null, subsistemaId: Long? = null) {
        val marca = MarcaElemento(conjuntoId, elementoId, equipoId, subsistemaId)
        _uiState.update { s ->
            if (marca in s.elementosMarcados) {
                s.copy(
                    elementosMarcados = s.elementosMarcados - marca,
                    detallesElemento = s.detallesElemento - marca,
                    repuestosElegidos = s.repuestosElegidos.filterKeys { it.deLaLinea != marca },
                    parteAbierta = s.parteAbierta?.takeIf { it.deLaLinea != marca },
                    medidasEscritas = s.medidasEscritas - marca,
                    criticos = s.criticos - marca
                )
            } else {
                s.copy(elementosMarcados = s.elementosMarcados + marca)
            }
        }
    }

    fun onDetalleElementoChange(conjuntoId: Long, elementoId: Long, texto: String, equipoId: Long? = null, subsistemaId: Long? = null) {
        _uiState.update {
            it.copy(detallesElemento = it.detallesElemento + (MarcaElemento(conjuntoId, elementoId, equipoId, subsistemaId) to texto.take(LARGO_MAXIMO_DETALLE)))
        }
    }

    // ---- Medidas de los elementos (D13) ----

    /** Campo numérico de una medida: solo número (acepta coma). Vacío = no se midió. */
    fun onMedidaChange(marca: MarcaElemento, medidaId: Long, texto: String) {
        val medida = _uiState.value.medidasDe(marca).firstOrNull { it.id == medidaId }
        val limpio = if (medida?.tipo == MedidaCatalogo.NUMERO) limpiarNumeroMedida(texto) else texto.take(LARGO_MAXIMO_OTRO)
        ponerMedida(marca, medidaId, limpio)
    }

    /** Sí / No u opción: tocar la elegida la quita (queda sin medir). */
    fun onMedidaOpcion(marca: MarcaElemento, medidaId: Long, valor: String) {
        val actual = _uiState.value.medidasEscritas[marca]?.get(medidaId)
        ponerMedida(marca, medidaId, if (actual == valor) "" else valor)
    }

    private fun ponerMedida(marca: MarcaElemento, medidaId: Long, valor: String) {
        _uiState.update { s ->
            val delElemento = s.medidasEscritas[marca].orEmpty().let { if (valor.isEmpty()) it - medidaId else it + (medidaId to valor) }
            s.copy(medidasEscritas = if (delElemento.isEmpty()) s.medidasEscritas - marca else s.medidasEscritas + (marca to delElemento))
        }
    }

    // ---- Paso «Repuestos» ----

    /** «¿Cambiaste algún repuesto?». Con «Sí» se abre la primera parte para no buscarla. */
    fun onCambioRepuestos(cambio: Boolean) {
        _uiState.update { s ->
            s.copy(
                cambioRepuestos = cambio,
                parteAbierta = if (cambio && s.parteAbierta == null && s.repuestosElegidos.isEmpty()) s.partesDeRepuestos.firstOrNull()?.marca else s.parteAbierta
            )
        }
    }

    /** Abre o cierra una parte (se ve una a la vez). */
    fun onParteToggle(marca: MarcaElemento) {
        _uiState.update { it.copy(parteAbierta = if (it.parteAbierta == marca) null else marca) }
    }

    // En cada parte se pueden marcar varias opciones (como casillas): un repuesto del catálogo,
    // «Se cambió completo» y «Otro», cada una con su cantidad. Tocar una marcada la quita.

    /** «¿En cuál? Motor · Bomba» de un repuesto de algo compartido de un par ([clave] de [EleccionRepuesto]). */
    fun onRepuestoEquipo(marca: MarcaElemento, clave: String, equipoId: Long) {
        opciones(marca) { l -> l.map { if (it.clave == clave) it.copy(equipoId = equipoId, ambos = false, cantidadBomba = it.cantidad) else it } }
    }

    /** «¿En cuál?» = «Los dos»: el mismo repuesto en el motor y en la bomba; la bomba arranca con la misma cantidad. */
    fun onRepuestoEnLosDos(marca: MarcaElemento, clave: String) {
        opciones(marca) { l -> l.map { if (it.clave == clave) it.copy(equipoId = null, ambos = true, cantidadBomba = it.cantidad) else it } }
    }

    /** Marca o quita un repuesto del catálogo. */
    fun onRepuestoElegido(marca: MarcaElemento, repuestoId: Long) = alternar(marca, EleccionRepuesto(repuestoId = repuestoId))

    /** Marca o quita «Se cambió completo» (el repuesto es el elemento mismo). */
    fun onElementoCompleto(marca: MarcaElemento) = alternar(marca, EleccionRepuesto(completo = true))

    /** Marca o quita «Otro (escribirlo)»: abre el campo; lo escrito queda «Por revisar» en Configuración. */
    fun onRepuestoOtro(marca: MarcaElemento) = alternar(marca, EleccionRepuesto(otro = ""))

    fun onRepuestoOtroTexto(marca: MarcaElemento, texto: String) {
        opciones(marca) { l ->
            val otro = l.firstOrNull { it.esOtro } ?: EleccionRepuesto(otro = "")
            l.filterNot { it.esOtro } + otro.copy(otro = texto.take(LARGO_MAXIMO_OTRO))
        }
    }

    /** «¿Cuántos?» de una opción ([clave] de [EleccionRepuesto]): − y +, entre 1 y [CANTIDAD_MAXIMA]. Con «Los dos», la del motor. */
    fun onCantidadRepuesto(marca: MarcaElemento, clave: String, delta: Int) {
        opciones(marca) { l ->
            l.map {
                if (it.clave != clave) it
                else (it.cantidad + delta).coerceIn(1, CANTIDAD_MAXIMA).let { n -> it.copy(cantidad = n, cantidadBomba = if (it.ambos) it.cantidadBomba else n) }
            }
        }
    }

    /** Con «Los dos»: «En la bomba» − y +, entre 1 y [CANTIDAD_MAXIMA]. */
    fun onCantidadRepuestoBomba(marca: MarcaElemento, clave: String, delta: Int) {
        opciones(marca) { l -> l.map { if (it.clave == clave) it.copy(cantidadBomba = (it.cantidadBomba + delta).coerceIn(1, CANTIDAD_MAXIMA)) else it } }
    }

    private fun alternar(marca: MarcaElemento, opcion: EleccionRepuesto) {
        opciones(marca) { l -> if (l.any { it.clave == opcion.clave }) l.filterNot { it.clave == opcion.clave } else l + opcion }
    }

    private fun opciones(marca: MarcaElemento, cambio: (List<EleccionRepuesto>) -> List<EleccionRepuesto>) {
        _uiState.update { s ->
            val nuevas = cambio(s.repuestosElegidos[marca].orEmpty())
            s.copy(repuestosElegidos = if (nuevas.isEmpty()) s.repuestosElegidos - marca else s.repuestosElegidos + (marca to nuevas))
        }
    }

    /** Horas del horómetro: solo números. Al cambiarlas hay que volver a confirmar si no cuadran. */
    fun onHorasChange(equipoId: Long, texto: String) {
        val limpio = texto.filter { it.isDigit() }.take(LARGO_MAXIMO_HORAS)
        _uiState.update { it.copy(horasEscritas = it.horasEscritas + (equipoId to limpio), horasConfirmadas = it.horasConfirmadas - equipoId) }
    }

    /** «Sí, está bien»: las horas raras quedan como el operario las escribió. */
    fun onHorasConfirmadas(equipoId: Long) {
        _uiState.update { it.copy(horasConfirmadas = it.horasConfirmadas + equipoId) }
    }

    /** Apagar "Otro" borra lo escrito: si no, se enviaría un texto que ya no se ve. */
    fun onConjuntoOtroToggle() {
        _uiState.update { it.copy(conjuntoOtroActivo = !it.conjuntoOtroActivo, conjuntoOtro = if (it.conjuntoOtroActivo) "" else it.conjuntoOtro) }
    }

    fun onConjuntoOtroChange(texto: String) {
        _uiState.update { it.copy(conjuntoOtro = texto.take(LARGO_MAXIMO_OTRO)) }
    }

    /** "Otro elemento" dentro de un conjunto; apagarlo borra lo escrito. */
    fun onElementoOtroToggle(conjuntoId: Long) {
        _uiState.update { s ->
            if (conjuntoId in s.otrosElementosActivos) {
                s.copy(
                    otrosElementosActivos = s.otrosElementosActivos - conjuntoId,
                    otrosElementos = s.otrosElementos - conjuntoId,
                    otrosDestino = s.otrosDestino - conjuntoId,
                    estadosOtro = s.estadosOtro - conjuntoId,
                    // Y los repuestos que tuviera en «Repuestos» (si no, volverían al abrirlo otra vez).
                    repuestosElegidos = s.repuestosElegidos.filterKeys { !(it.conjuntoId == conjuntoId && it.elementoId == ELEMENTO_OTRO) },
                    parteAbierta = s.parteAbierta?.takeIf { !(it.conjuntoId == conjuntoId && it.elementoId == ELEMENTO_OTRO) }
                )
            } else {
                s.copy(otrosElementosActivos = s.otrosElementosActivos + conjuntoId)
            }
        }
    }

    fun onElementoOtroChange(conjuntoId: Long, texto: String) {
        _uiState.update { it.copy(otrosElementos = it.otrosElementos + (conjuntoId to texto.take(LARGO_MAXIMO_OTRO))) }
    }

    /** «¿De cuál es?» del «Otro elemento» en un conjunto por par: MOTOR, BOMBA o AMBOS. */
    fun onOtroDestino(conjuntoId: Long, destino: String) {
        _uiState.update { it.copy(otrosDestino = it.otrosDestino + (conjuntoId to destino)) }
    }

    fun onBusquedaElementoChange(texto: String) {
        _uiState.update { it.copy(busquedaElemento = texto) }
    }

    fun onMesManualChange(mes: Int) {
        _uiState.update { it.copy(mesEjecucion = mes, periodoAjustadoManualmente = true) }
        actualizarCitaSugeridaPorActividad()
    }

    fun onSemanaManualChange(semana: Int) {
        _uiState.update { it.copy(semanaEjecucion = semana, periodoAjustadoManualmente = true) }
    }

    fun onRestablecerPeriodoAuto() {
        _uiState.update {
            it.copy(
                periodoAjustadoManualmente = false,
                mesEjecucion = mesDeFecha(it.fecha),
                semanaEjecucion = semanaDeFecha(it.fecha)
            )
        }
        actualizarCitaSugeridaPorActividad()
    }

    fun onTipoActividadChange(tipo: String) {
        _uiState.update { it.copy(tipoActividad = tipo) }
        actualizarCitaSugeridaPorActividad()
    }

    fun onTipoMantenimientoChange(tipo: String) {
        _uiState.update { it.copy(tipoMantenimiento = tipo) }
        actualizarCitaSugeridaPorActividad()
    }

    /**
     * Activa/desactiva modo libre. Es también la única forma de salir del modo cita
     * ("regístralo como actividad no programada" en la tarjeta bloqueada del paso 1):
     * al ACTIVAR modo libre (`activandoLibre`), se limpia `programacionId` — si no,
     * el registro se seguiría enviando ligado a la cita original y esta quedaría
     * marcada "cumplida" sin serlo de verdad (mismo bug de fondo que `onActividadSeleccionada`
     * ya resuelve al cambiar de actividad dentro de una cita — este era el otro hueco
     * pendiente: cambiar a modo libre sin pasar por un cambio de actividad primero).
     * Al desactivar modo libre no hay `programacionId` que restaurar (ese flujo vuelve
     * al catálogo dentro de un registro ya libre, no reconecta con una cita).
     */
    fun onToggleModoLibre() {
        if (_uiState.value.actividadBloqueada) return
        _uiState.update {
            val activandoLibre = !it.modoLibre
            it.copy(
                modoLibre = activandoLibre,
                actividadId = null,
                actividadNombre = null,
                descripcionLibre = if (it.modoLibre) "" else it.descripcionLibre,
                programacionId = if (activandoLibre) null else it.programacionId,
                // Texto libre por definición no es del catálogo — no hay nada que
                // comparar contra el cronograma.
                citaSugerida = null,
                citaSugeridaEstado = null
            )
        }
    }

    /**
     * Si el registro venía prellenado de una cita del cronograma (`programacionId` no
     * nulo, ver `cargarDesdeCita`) y el técnico elige una actividad DISTINTA a la de
     * esa cita, hay que desvincular (`programacionId = null`) — si no, el registro se
     * seguiría enviando ligado a la cita vieja y esta quedaría marcada "cumplida" sin
     * serlo de verdad (bug reportado en campo: se cambió de actividad a mitad de la
     * captura y la cita original del cronograma quedó falsamente resuelta).
     *
     * Tras desvincular, se reutiliza el mismo mecanismo de "modo libre" para revisar
     * si existe una cita real que sí corresponda a la nueva actividad+estación+mes+año
     * — si la hay, se ofrece confirmarla (`citaSugerida`, igual que en modo libre); si
     * no, el registro queda como actividad no programada, que es el comportamiento
     * correcto.
     *
     * No aplica si es la misma actividad que ya tenía la cita (no hay nada que
     * desvincular) ni en la primera selección sin `programacionId` previo (flujo
     * normal). El flujo de edición (`cargarParaEditar`) nunca fija `programacionId`
     * en este ViewModel — por diseño esa pantalla no permite tocarlo — así que esta
     * función es un no-op para ese campo cuando se llama durante una edición.
     */
    fun onActividadSeleccionada(actividad: ActividadCatalogo) {
        val previo = _uiState.value
        if (previo.actividadBloqueada) return
        val cambioDeActividadConCitaVinculada =
            previo.programacionId != null && previo.actividadId != actividad.id
        _uiState.update {
            it.copy(
                actividadId = actividad.id,
                actividadNombre = actividad.nombre,
                programacionId = if (cambioDeActividadConCitaVinculada) null else it.programacionId
            )
        }
        viewModelScope.launch {
            cargarPendientesParaSugerencia()
            actualizarCitaSugeridaPorActividad()
        }
    }

    fun onDescripcionLibreChange(texto: String) {
        _uiState.update { it.copy(descripcionLibre = texto.take(LARGO_MAXIMO_TEXTO)) }
    }

    fun onResultadoChange(resultado: String) {
        _uiState.update { conResultado(it, resultado) }
    }

    /** «Sí, cambiar» / «No, dejarlo» de «Si cambias a Conforme se borra dónde está el problema…». */
    fun onConfirmarConforme(cambiar: Boolean) {
        _uiState.update { if (cambiar) conformeConfirmado(it) else it.copy(confirmarConforme = false) }
    }

    /** Vuelve a un paso anterior por su clave («Márcala en el paso 2»). */
    fun irAPasoAnterior(paso: String) {
        _uiState.update { s ->
            val n = s.pasos.indexOf(paso) + 1
            if (n in 1 until s.currentStep) s.copy(currentStep = n) else s
        }
    }

    /**
     * Cómo quedó un elemento (Bueno, Regular o Malo). Malo lo marca en «¿Dónde está el problema?» (D18, P3); al
     * dejar de ser Malo se desmarca.
     */
    fun onEstado(marca: MarcaElemento, estado: String) {
        _uiState.update { conEstadoElegido(it, marca, estado) }
    }

    /** «Marcar todo Bueno» en «¿Cómo quedó?»: solo lo que falta. */
    fun onMarcarTodoBueno() {
        _uiState.update { conTodoBueno(it) }
    }

    /** Cómo quedó el «Otro elemento» de un conjunto. */
    fun onEstadoOtro(conjuntoId: Long, estado: String) {
        _uiState.update { it.copy(estadosOtro = it.estadosOtro + (conjuntoId to estado)) }
    }

    /** «¿Dónde está el problema?»: marca o quita uno de los que se ofrecen. */
    fun onProblemaToggle(marca: MarcaElemento) {
        _uiState.update { s -> s.copy(problemas = s.problemas.alternar(marca)) }
    }

    /** «¿Se intervino algún componente crítico?» (Sí / No). */
    fun onComponenteCritico(si: Boolean) {
        _uiState.update { it.copy(componenteCritico = si) }
    }

    fun onCriticoOtroChange(texto: String) {
        _uiState.update { it.copy(criticoOtro = texto.take(LARGO_MAXIMO_OTRO)) }
    }

    /** Con Sí y varios elementos: marca o quita uno como crítico. */
    fun onCriticoToggle(marca: MarcaElemento) {
        _uiState.update { s -> s.copy(criticos = s.criticos.alternar(marca)) }
    }

    /** «¿Qué le encontraste?» (obligatorio) del elemento con problema. */
    fun onProblemaDetalle(marca: MarcaElemento, texto: String) {
        _uiState.update { s -> s.copy(detallesProblema = s.detallesProblema + (marca to texto.take(LARGO_MAXIMO_TEXTO))) }
    }

    fun onObservacionesChange(texto: String) {
        _uiState.update { it.copy(observaciones = texto.take(LARGO_MAXIMO_TEXTO)) }
    }

    fun onObservacionRapidaClick(frase: String) {
        _uiState.update { current ->
            val actual = current.observaciones
            val nueva = if (actual.contains(frase)) {
                actual.replace(frase, "").replace(Regex("^\\.\\s*"), "").trim()
            } else if (actual.isBlank()) {
                frase
            } else {
                actual.trimEnd().trimEnd('.') + ". " + frase
            }
            current.copy(observaciones = nueva.take(LARGO_MAXIMO_TEXTO))
        }
    }

    fun onFotoSeleccionada(uri: Uri) {
        viewModelScope.launch {
            val comprimida = ImageUtils.compressAndSaveImage(context, uri) ?: return@launch
            _uiState.update { it.copy(fotos = it.fotos + comprimida) }
        }
    }

    fun onFotoRemovida(uri: Uri) {
        _uiState.update { it.copy(fotos = it.fotos.filter { f -> f != uri }) }
    }

    /**
     * Reglas idénticas a `valid(step)` del diseño ya ajustado con el backend (sin
     * "Otro"), ramificadas por `citaMode` igual que el mockup: en modo cita el wizard
     * tiene 3 pasos (Cita/Resultado/Evidencia) y no se valida estación/actividad/tipo
     * de mantenimiento — esos ya vienen fijos de la cita, no se digitan. En modo libre
     * (como hoy) son 4 pasos (Contexto/Actividad/Resultado/Evidencia). En modo edición,
     * el último paso exige el motivo (≥15 caracteres) en vez de la foto — no se editan
     * fotos, ver decisión en el plan de implementación. (`esEdicion` nunca coincide con
     * `citaMode`: `cargarParaEditar` no fija `programacionId` en este ViewModel, así
     * que una edición siempre cae en la rama de 4 pasos de abajo.)
     */
    fun esPasoValido(step: Int): Boolean {
        val s = _uiState.value
        return when (s.pasos.getOrNull(step - 1)) {
            PASO_CITA -> s.fecha.isNotBlank() && s.tipoActividad.isNotBlank() && s.faltaRetraso == null
            // Al editar, el motivo del retraso va en este paso (en una visita nueva sin cita no se pregunta).
            PASO_CONTEXTO -> s.estacionId != null && s.fecha.isNotBlank() && s.faltaRetraso == null && s.disciplinaSeleccionada.isNotBlank()
            PASO_ACTIVIDAD -> s.tipoActividad.isNotBlank() && s.tipoMantenimiento.isNotBlank() &&
                (if (s.modoLibre) s.descripcionLibre.trim().length > 3 else s.actividadId != null)
            // El conjunto es obligatorio donde la disciplina lo pide; los elementos, siempre opcionales.
            PASO_INTERVENIDO -> (!s.conjuntoObligatorio || s.hayConjunto) && s.conjuntosSinElegir.isEmpty() && s.lineasSinParte.isEmpty() &&
                s.medidasConError.none { s.elementoDe(it.first)?.pasoPropio != true } && !s.otroSinDestino
            PASO_PROPIO -> !s.faltaPasoPropio && s.medidasConError.isEmpty()
            PASO_REPUESTOS -> s.cambioRepuestos != null &&
                (s.cambioRepuestos == false || (s.repuestosAEnviar.isNotEmpty() && !s.repuestoOtroSinTexto)) &&
                s.horasPorConfirmar.isEmpty()
            PASO_RESULTADO -> s.resultado.isNotBlank() && !s.faltaObservaciones && !s.faltaDondeProblema && !s.faltaQueEncontro && !s.faltaCritico &&
                !s.faltaEstado
            PASO_EVIDENCIA -> if (s.esEdicion) s.motivoEdicion.trim().length >= 15
                else (!s.fotoObligatoria || s.fotos.isNotEmpty())
            else -> true
        }
    }

    fun onSiguiente() {
        val s = _uiState.value
        // Un segundo toque mientras guarda (o ya guardado) no hace nada: antes lanzaba otro guardado.
        if (s.isSaving || s.saveCompleted) return
        if (!esPasoValido(s.currentStep)) return
        // Falta el motivo del retraso en un paso anterior (p. ej. borrador viejo): se vuelve allá.
        val pasoDelRetraso = s.pasos.indexOf(s.pasoRetraso) + 1
        if (s.faltaRetraso != null && pasoDelRetraso in 1 until s.currentStep) {
            _uiState.update { it.copy(currentStep = pasoDelRetraso) }
            return
        }
        if (s.currentStep < s.nSteps) {
            _uiState.update { it.copy(currentStep = it.currentStep + 1) }
        } else if (s.esEdicion) {
            guardarEdicion()
        } else {
            guardar()
        }
    }

    fun onAnterior(): Boolean {
        val s = _uiState.value
        if (s.currentStep > 1) {
            _uiState.update { it.copy(currentStep = it.currentStep - 1) }
            return true
        }
        return false
    }

    /**
     * Pasa a "guardando" solo si no lo estaba, en un único cambio atómico del estado: dos llamadas seguidas
     * (doble toque en el mismo frame) no pueden lanzar dos guardados.
     */
    private fun empezarGuardado(cambio: (CapturaUiState) -> CapturaUiState = { it }): Boolean {
        while (true) {
            val actual = _uiState.value
            if (actual.isSaving || actual.saveCompleted) return false
            if (_uiState.compareAndSet(actual, cambio(actual).copy(isSaving = true))) return true
        }
    }

    private fun guardar() {
        val s = _uiState.value
        if (!esPasoValido(s.nSteps) || s.estacionId == null || s.faltaRetraso != null) return

        if (!empezarGuardado()) return
        viewModelScope.launch {
            val (motivoRetrasoId, motivoRetrasoDetalle) = s.retrasoAEnviar
            val ejecucion = Ejecucion(
                uuidCliente = s.uuidCliente,
                fecha = s.fecha,
                mesEjecucion = s.mesEjecucion,
                semanaEjecucion = s.semanaEjecucion,
                estacionId = s.estacionId,
                estacionNombre = s.estacionNombre,
                tipoMantenimiento = s.tipoMantenimiento,
                tipoActividad = s.tipoActividad,
                actividadId = if (s.modoLibre) null else s.actividadId,
                actividadNombre = if (s.modoLibre) null else s.actividadNombre,
                programacionId = s.programacionId,
                esProgramada = s.programacionId != null,
                ordenId = s.ordenId,
                motivoNoCatalogado = if (s.modoLibre) "NO_PROGRAMADO" else null,
                resultado = s.resultado,
                observaciones = s.observacionesAEnviar,
                descripcionLibre = if (s.modoLibre) s.descripcionLibre.trim() else null,
                disciplina = s.disciplinaSeleccionada,
                conjuntoIds = if (s.conIntervenido) s.conjuntosSeleccionados.toList() else emptyList(),
                conjuntoOtro = s.conjuntoOtro.trim().takeIf { s.conIntervenido && s.conjuntoOtroActivo && it.isNotEmpty() },
                elementosMarcados = if (s.conIntervenido) s.elementosAEnviar else emptyList(),
                elementosOtros = if (s.conIntervenido) s.otrosAEnviar else emptyList(),
                repuestos = if (s.conRepuestos) s.repuestosAEnviar else emptyList(),
                lecturasHoras = if (s.conRepuestos) s.lecturasAEnviar else emptyList(),
                motivoRetrasoId = motivoRetrasoId,
                motivoRetrasoDetalle = motivoRetrasoDetalle,
                criticoOtro = if (s.conIntervenido) s.criticoOtroAEnviar else null
            )
            guardarEjecucionLocalUseCase(ejecucion, s.fotos.map { it.toString() })
            // La próxima «Actividad no programada» arranca con esta disciplina.
            if (s.programacionId == null && s.ordenId == null) {
                runCatching { tokenManager.saveUltimaDisciplinaNoProgramada(s.disciplinaSeleccionada) }
            }
            // Ya está en la cola: el borrador en disco sobra (y no se vuelve a escribir).
            capturaGuardada = true
            claveBorrador?.let { c -> enFilaDeBorrador { borradoresCaptura.borrar(c) } }
            claveBorrador = null
            observarEnvio(ejecucion.uuidCliente)
            localSyncCoordinator.coordinateSync(
                LocalSyncCoordinator.SyncTrigger.SubstationSaved("captura")
            )
            _uiState.update { it.copy(isSaving = false, saveCompleted = true) }
        }
    }

    /**
     * La confirmación dice lo que de verdad pasó con el envío, no si el teléfono tiene red:
     * antes, con el backend caído, decía "se envió correctamente" y el registro seguía en cola.
     */
    private fun observarEnvio(uuidCliente: String) {
        envioJob?.cancel()
        envioJob = viewModelScope.launch {
            guardarEjecucionLocalUseCase.observarEnvio(uuidCliente).collect { local ->
                _uiState.update { it.copy(estadoEnvio = estadoEnvioDe(local)) }
            }
        }
    }

    fun onConfirmacionMostrada() {
        envioJob?.cancel()
        _uiState.update { it.copy(saveCompleted = false, estadoEnvio = null) }
    }

    private fun guardarEdicion() {
        val s = _uiState.value
        val id = s.editandoId ?: return
        if (!esPasoValido(s.nSteps) || s.faltaRetraso != null) return

        if (!empezarGuardado { it.copy(errorEdicion = null) }) return
        viewModelScope.launch {
            // Sin motivo en el registro el bloque no aparece y se envían ambos null (no cambia).
            val (motivoRetrasoId, motivoRetrasoDetalle) = s.retrasoAEnviar
            val edicion = EjecucionEdicion(
                fecha = s.fecha,
                mesEjecucion = s.mesEjecucion,
                semanaEjecucion = s.semanaEjecucion,
                tipoMantenimiento = s.tipoMantenimiento,
                tipoActividad = s.tipoActividad,
                actividadId = if (s.modoLibre) null else s.actividadId,
                motivoNoCatalogado = if (s.modoLibre) "NO_PROGRAMADO" else null,
                resultado = s.resultado,
                observaciones = s.observacionesAEnviar,
                descripcionLibre = if (s.modoLibre) s.descripcionLibre.trim() else null,
                motivoEdicion = s.motivoEdicion.trim(),
                // Eléctrico envía siempre lo marcado ("" o lista vacía = se quitó); Civil no lo envía.
                conjuntoIds = if (s.conIntervenido) s.conjuntosSeleccionados.toList() else null,
                // Los elementos "sin conjunto" de una visita vieja se conservan; el "Otro" suelto viejo no se toca (null).
                elementoIds = if (s.conIntervenido) s.elementosSinConjunto.map { it.id } else null,
                conjuntoOtro = if (s.conIntervenido) (if (s.conjuntoOtroActivo) s.conjuntoOtro.trim() else "") else null,
                elementosMarcados = if (s.conIntervenido) s.elementosAEnviar else null,
                elementosOtros = if (s.conIntervenido) s.otrosAEnviar else null,
                // Con el paso «Repuestos» se mandan siempre (vacíos = se quitan); sin él, null = no se tocan.
                repuestos = if (s.conRepuestos) s.repuestosAEnviar else null,
                lecturasHoras = if (s.conRepuestos) s.lecturasAEnviar else null,
                motivoRetrasoId = motivoRetrasoId,
                motivoRetrasoDetalle = motivoRetrasoDetalle,
                // Con la pregunta de críticos se envía siempre ("" = se quita); sin ella, null = no cambia.
                criticoOtro = if (s.conCriticos) s.criticoOtroAEnviar.orEmpty() else null,
                version = s.versionEditando
            )
            editarEjecucionUseCase(id, edicion)
                .onSuccess { _uiState.update { it.copy(isSaving = false, saveCompleted = true) } }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSaving = false, errorEdicion = mensajeParaUsuario(e, "No se pudo guardar la edición."))
                    }
                }
        }
    }
}

/**
 * Los equipos que nombra una visita (en lo marcado, los repuestos y las horas), para editarla aunque alguno
 * ya no esté en el teléfono. Lleva horas si la visita tenía una lectura suya.
 */
internal fun equiposDeLaVisita(d: com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionDetalle): List<EquipoCatalogo> {
    // D10: un equipo puede aparecer en varios conjuntos de la visita; se guardan todos.
    val conjuntosDe = mutableMapOf<Long, LinkedHashSet<Long>>()
    val nombreDe = mutableMapOf<Long, String>()
    d.elementos.forEach { e -> e.equipoId?.let { id -> e.conjuntoId?.let { conjuntosDe.getOrPut(id) { LinkedHashSet() } += it }; e.equipoNombre?.let { nombreDe[id] = it } } }
    d.repuestos.forEach { r -> r.equipoId?.let { id -> r.conjuntoId?.let { conjuntosDe.getOrPut(id) { LinkedHashSet() } += it }; r.equipoNombre?.let { nombreDe.putIfAbsent(id, it) } } }
    val conHoras = d.lecturasHoras.map { it.equipoId }.toSet()
    d.lecturasHoras.forEach { nombreDe.putIfAbsent(it.equipoId, it.equipoNombre) }
    // Sin conjunto conocido (solo tenía horas) no se puede ubicar en un grupo: se deja fuera.
    return conjuntosDe.map { (id, conjuntos) ->
        EquipoCatalogo(id = id, estacionId = d.estacionId, conjuntoId = conjuntos.first(), nombre = nombreDe[id] ?: "Equipo $id",
            llevaHoras = id in conHoras, orden = Int.MAX_VALUE, conjuntoIds = conjuntos.toList())
    }
}

enum class EstadoEnvio { EN_EQUIPO, ENVIANDO, ENVIADO, NO_ENVIADO }

internal fun estadoEnvioDe(local: Ejecucion?): EstadoEnvio = when {
    local == null -> EstadoEnvio.EN_EQUIPO
    local.isSynced -> EstadoEnvio.ENVIADO
    local.isSyncing -> EstadoEnvio.ENVIANDO
    local.syncFallido -> EstadoEnvio.NO_ENVIADO
    else -> EstadoEnvio.EN_EQUIPO
}

/**
 * El formulario muestra "x/500" pero antes no cortaba: el texto podía ser de cualquier largo.
 * El backend acepta hasta 2000 por los registros que ya estén encolados.
 */
internal const val LARGO_MAXIMO_TEXTO = 500

/** Textos de "Otro" en «¿Qué se intervino?»: la columna del backend es de 200. */
internal const val LARGO_MAXIMO_OTRO = 200

/** Tope del texto de un elemento que lo pide (columna VARCHAR(500) del backend). */
internal const val LARGO_MAXIMO_DETALLE = 500
