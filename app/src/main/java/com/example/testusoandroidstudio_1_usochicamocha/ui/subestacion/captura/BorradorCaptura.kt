package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import android.net.Uri
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoMarcado
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemRef
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaValor
import com.google.gson.Gson

/**
 * Lo que el técnico lleva capturado en el formulario. Se guarda en el SavedStateHandle del
 * ViewModel, que Android conserva aunque mate el proceso con la app en segundo plano (cámara,
 * llamada, batería baja): antes, al volver, el formulario arrancaba de cero y se perdían el
 * resultado, las observaciones y las fotos elegidas. La rotación ya lo conservaba (ViewModel).
 *
 * Los catálogos y la sugerencia de cita no se guardan: se vuelven a cargar solos.
 */
internal data class BorradorCaptura(
    val currentStep: Int,
    val programacionId: Long?,
    /** Gson deja null en borradores de versiones anteriores (sin órdenes de trabajo). */
    val ordenId: Long?,
    val mesProgramado: Int?,
    val fecha: String,
    val estacionId: Long?,
    val estacionNombre: String,
    val mesEjecucion: Int,
    val semanaEjecucion: Int,
    val periodoAjustadoManualmente: Boolean,
    val tipoActividad: String,
    val tipoMantenimiento: String,
    val modoLibre: Boolean,
    val actividadId: Long?,
    val actividadNombre: String?,
    val descripcionLibre: String,
    val resultado: String,
    val observaciones: String,
    val fotos: List<String>,
    // Nulos en borradores de versiones anteriores (sin Eléctrico): Gson no usa los valores por defecto.
    val disciplina: String? = null,
    val conjuntos: List<Long>? = null,
    val conjuntoOtro: String? = null,
    // Elementos por conjunto (los borradores anteriores traían "elementos" sin conjunto: se ignoran).
    val marcas: List<ElementoMarcado>? = null,
    /** "Otro elemento" abierto por conjunto, con lo escrito (puede estar vacío). */
    val otros: List<ElementoOtro>? = null,
    val sinConjunto: List<ItemRef>? = null,
    // Hoja de vida (nulos en borradores anteriores): equipos elegidos, repuestos y horas.
    val equipos: List<EquiposElegidos>? = null,
    val cambioRepuestos: Boolean? = null,
    val repuestos: List<RepuestoBorrador>? = null,
    val horas: List<HorasBorrador>? = null,
    /**
     * Electromecánico (nulo en borradores anteriores): la respuesta a «¿Se intervino algún componente crítico?».
     * Cuáles son críticos y lo escrito en las medidas (tal cual, aunque no cuadre) van dentro de [marcas].
     */
    val componenteCritico: Boolean? = null,
    /** El uuidCliente de la captura (nulo en borradores anteriores: se queda el del formulario). */
    val uuidCliente: String? = null,
    /** La cita enlazada estaba vencida y lo elegido en «¿Por qué no se hizo a tiempo?» (nulos en borradores anteriores). */
    val citaVencida: Boolean? = null,
    val retrasoMotivoId: Long? = null,
    val retrasoOtro: Boolean? = null,
    val retrasoTexto: String? = null,
    /** Electromecánico (nulos en borradores anteriores): líneas elegidas en los conjuntos por par. */
    val lineas: List<EquiposElegidos>? = null,
    /** Elementos de paso aparte respondidos con «No» (nulo en borradores anteriores). */
    val pasoPropioNo: List<MarcaElemento>? = null,
    /** «¿Otro componente?» escrito (nulo en borradores anteriores). */
    val criticoOtro: String? = null,
    /** «¿En qué trabajaste?» de cada línea con motor y bomba (nulo en borradores anteriores: se vuelve a preguntar). */
    val partes: List<ParteDeLinea>? = null
) {
    /** Tiene algo que valga la pena retomar (Gson deja null los textos que falten, por eso el `as String?`). */
    val tieneAlgo: Boolean
        get() = currentStep > 1 || !(resultado as String?).isNullOrBlank() || !(observaciones as String?).isNullOrBlank() ||
            !(fotos as List<String>?).isNullOrEmpty() || !(descripcionLibre as String?).isNullOrBlank()

    data class ParteDeLinea(val conjuntoId: Long, val lineaId: Long, val parte: String)

    data class EquiposElegidos(val conjuntoId: Long, val equipoIds: List<Long>)

    data class RepuestoBorrador(
        val conjuntoId: Long,
        val elementoId: Long,
        val equipoId: Long?,
        val repuestoId: Long?,
        val completo: Boolean,
        val otro: String?,
        val cantidad: Int,
        /** Conjunto por par: la línea (nulo en borradores anteriores). */
        val subsistemaId: Long? = null,
        /** «¿En cuál? Motor · Bomba» de algo compartido (nulo = el de la parte, o borrador anterior). */
        val enEquipoId: Long? = null,
        /** «¿En cuál?» = «Los dos» (nulo en borradores anteriores = no). */
        val enAmbos: Boolean? = null,
        /** Con «Los dos», cuántos en la bomba (nulo en borradores anteriores = los mismos del motor). */
        val cantidadBomba: Int? = null
    )

    data class HorasBorrador(val equipoId: Long, val texto: String, val confirmada: Boolean)

    fun aplicarA(s: CapturaUiState): CapturaUiState = s.copy(
        currentStep = currentStep,
        programacionId = programacionId,
        ordenId = ordenId,
        mesProgramado = mesProgramado,
        fecha = fecha,
        estacionId = estacionId,
        estacionNombre = estacionNombre,
        mesEjecucion = mesEjecucion,
        semanaEjecucion = semanaEjecucion,
        periodoAjustadoManualmente = periodoAjustadoManualmente,
        tipoActividad = tipoActividad,
        tipoMantenimiento = tipoMantenimiento,
        modoLibre = modoLibre,
        actividadId = actividadId,
        actividadNombre = actividadNombre,
        descripcionLibre = descripcionLibre,
        resultado = resultado,
        observaciones = observaciones,
        fotos = fotos.map(Uri::parse),
        disciplinaSeleccionada = disciplina ?: "CIVIL",
        conjuntosSeleccionados = conjuntos.orEmpty().toSet(),
        conjuntoOtroActivo = conjuntoOtro != null,
        conjuntoOtro = conjuntoOtro ?: "",
        // Los que solo se calificaron vienen con intervenido = false: recuperan su estado, pero no quedan marcados.
        elementosMarcados = marcas.orEmpty().filterNot { it.soloCalificado }.map { it.marca() }.toSet(),
        detallesElemento = marcas.orEmpty().mapNotNull { m -> m.detalle?.let { m.marca() to it } }.toMap(),
        problemas = marcas.orEmpty().filter { it.conHallazgo }.map { it.marca() }.toSet(),
        estados = marcas.orEmpty().mapNotNull { m -> m.estado?.let { m.marca() to it } }.toMap(),
        estadosOtro = otros.orEmpty().mapNotNull { o -> o.estado?.let { o.conjuntoId to it } }.toMap(),
        detallesProblema = marcas.orEmpty().mapNotNull { m -> m.hallazgoDetalle?.let { m.marca() to it } }.toMap(),
        otrosElementosActivos = otros.orEmpty().map { it.conjuntoId }.toSet(),
        otrosElementos = otros.orEmpty().associate { it.conjuntoId to it.texto },
        otrosDestino = otros.orEmpty().mapNotNull { o -> o.destino?.let { o.conjuntoId to it } }.toMap(),
        lineasElegidas = lineas.orEmpty().associate { it.conjuntoId to it.equipoIds.toSet() },
        partesLinea = partes.orEmpty().associate { (it.conjuntoId to it.lineaId) to it.parte },
        pasoPropioNo = pasoPropioNo.orEmpty().toSet(),
        criticoOtro = criticoOtro.orEmpty(),
        elementosSinConjunto = sinConjunto.orEmpty(),
        equiposElegidos = equipos.orEmpty().associate { it.conjuntoId to it.equipoIds.toSet() },
        cambioRepuestos = cambioRepuestos,
        // Una fila por opción marcada: una parte puede tener varias.
        repuestosElegidos = repuestos.orEmpty().groupBy(
            { MarcaElemento(it.conjuntoId, it.elementoId, it.equipoId, it.subsistemaId) },
            {
                val cantidad = it.cantidad.coerceIn(1, CANTIDAD_MAXIMA)
                EleccionRepuesto(it.repuestoId, it.completo, it.otro, cantidad, equipoId = it.enEquipoId, ambos = it.enAmbos == true,
                    cantidadBomba = it.cantidadBomba?.coerceIn(1, CANTIDAD_MAXIMA) ?: cantidad)
            }
        ).mapValues { (_, l) -> l.distinctBy { it.clave } },
        horasEscritas = horas.orEmpty().associate { it.equipoId to it.texto },
        horasConfirmadas = horas.orEmpty().filter { it.confirmada }.map { it.equipoId }.toSet(),
        componenteCritico = componenteCritico == true,
        uuidCliente = uuidCliente ?: s.uuidCliente,
        // Borrador anterior (sin el dato): se queda lo que dijo la ruta de la cita.
        citaVencida = citaVencida ?: s.citaVencida,
        retraso = EleccionRetraso(motivoId = retrasoMotivoId, otro = retrasoOtro == true, texto = retrasoTexto ?: ""),
        criticos = marcas.orEmpty().filter { it.critico }.map { it.marca() }.toSet(),
        // Gson deja null "medidas" en borradores anteriores aunque el tipo diga que no.
        medidasEscritas = marcas.orEmpty().mapNotNull { m ->
            (m.medidas as List<MedidaValor?>?).orEmpty().filterNotNull()
                .filter { (it.valor as String?) != null }
                .takeIf { it.isNotEmpty() }
                ?.let { l -> m.marca() to l.associate { it.medidaId to it.valor } }
        }.toMap()
    )

    fun aJson(): String = gson.toJson(this)

    companion object {
        const val KEY = "borrador_captura"
        private val gson = Gson()

        fun de(s: CapturaUiState) = BorradorCaptura(
            currentStep = s.currentStep,
            programacionId = s.programacionId,
            ordenId = s.ordenId,
            mesProgramado = s.mesProgramado,
            fecha = s.fecha,
            estacionId = s.estacionId,
            estacionNombre = s.estacionNombre,
            mesEjecucion = s.mesEjecucion,
            semanaEjecucion = s.semanaEjecucion,
            periodoAjustadoManualmente = s.periodoAjustadoManualmente,
            tipoActividad = s.tipoActividad,
            tipoMantenimiento = s.tipoMantenimiento,
            modoLibre = s.modoLibre,
            actividadId = s.actividadId,
            actividadNombre = s.actividadNombre,
            descripcionLibre = s.descripcionLibre,
            resultado = s.resultado,
            observaciones = s.observaciones,
            fotos = s.fotos.map(Uri::toString),
            disciplina = s.disciplinaSeleccionada,
            conjuntos = s.conjuntosSeleccionados.toList(),
            conjuntoOtro = s.conjuntoOtro.takeIf { s.conjuntoOtroActivo },
            marcas = s.elementosMarcados.map {
                ElementoMarcado(it.conjuntoId, it.elementoId, s.detallesElemento[it], it.equipoId,
                    conHallazgo = it in s.problemas, hallazgoDetalle = s.detallesProblema[it],
                    critico = it in s.criticos,
                    medidas = s.medidasEscritas[it].orEmpty().map { (id, v) -> MedidaValor(id, v) },
                    estado = s.estados[it],
                    subsistemaId = it.subsistemaId)
            } + s.estados.filterKeys { it !in s.elementosMarcados }.map { (m, estado) ->
                ElementoMarcado(m.conjuntoId, m.elementoId, equipoId = m.equipoId,
                    conHallazgo = m in s.problemas, hallazgoDetalle = s.detallesProblema[m],
                    estado = estado, subsistemaId = m.subsistemaId, intervenido = false)
            },
            otros = s.otrosElementosActivos.map {
                ElementoOtro(it, s.otrosElementos[it] ?: "", estado = s.estadosOtro[it], destino = s.otrosDestino[it])
            },
            sinConjunto = s.elementosSinConjunto,
            equipos = s.equiposElegidos.map { (c, ids) -> EquiposElegidos(c, ids.toList()) },
            cambioRepuestos = s.cambioRepuestos,
            repuestos = s.repuestosElegidos.flatMap { (m, opciones) ->
                opciones.map { el ->
                    RepuestoBorrador(m.conjuntoId, m.elementoId, m.equipoId, el.repuestoId, el.completo, el.otro, el.cantidad, m.subsistemaId,
                        el.equipoId, el.ambos.takeIf { it }, el.cantidadBomba.takeIf { el.ambos })
                }
            },
            horas = s.horasEscritas.map { (id, texto) -> HorasBorrador(id, texto, id in s.horasConfirmadas) },
            componenteCritico = s.componenteCritico,
            uuidCliente = s.uuidCliente,
            citaVencida = s.citaVencida,
            retrasoMotivoId = s.retraso.motivoId,
            retrasoOtro = s.retraso.otro,
            retrasoTexto = s.retraso.texto,
            lineas = s.lineasElegidas.map { (c, ids) -> EquiposElegidos(c, ids.toList()) },
            pasoPropioNo = s.pasoPropioNo.toList(),
            criticoOtro = s.criticoOtro,
            partes = s.partesLinea.map { (k, parte) -> ParteDeLinea(k.first, k.second, parte) }
        )

        fun desdeJson(json: String?): BorradorCaptura? =
            json?.let { runCatching { gson.fromJson(it, BorradorCaptura::class.java) }.getOrNull() }
    }
}
