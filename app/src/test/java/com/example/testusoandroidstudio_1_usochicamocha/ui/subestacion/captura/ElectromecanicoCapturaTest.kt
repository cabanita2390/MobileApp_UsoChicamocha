package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.elementosCache
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La captura de Electromecánico (backend V61, Room 66) sobre el estado del formulario, sin la pantalla:
 * el par motor-bomba por línea y el «Otro elemento» de un par.
 */
class ElectromecanicoCapturaTest {

    private val em = Disciplina(
        "ELECTROMECANICO", "Electromecánico", "M", 3, true, Disciplina.CONJUNTOS_OBLIGATORIO,
        usaElementos = true, usaEquipos = true, usaControles = false, usaRepuestos = true, usaCriticos = true, usaEstado = true
    )

    private val par = ItemIntervenido(
        id = 500L, nombre = "Motor-bomba", disciplina = "ELECTROMECANICO", tipo = ItemIntervenido.CONJUNTO,
        elementos = listOf(
            ElementoDeConjunto(601L, "Rodamientos del motor", destino = ElementoDeConjunto.MOTOR),
            ElementoDeConjunto(602L, "Rodamientos de la bomba", destino = ElementoDeConjunto.BOMBA),
            ElementoDeConjunto(603L, "Acople")
        ),
        variosEquipos = true, llevaHoras = true, esPar = true
    )

    private fun equipo(id: Long, nombre: String, linea: Long, rol: String, orden: Int) = EquipoCatalogo(
        id = id, estacionId = 10L, conjuntoId = 500L, nombre = nombre, llevaHoras = rol == EquipoCatalogo.ROL_MOTOR,
        orden = orden, conjuntoIds = listOf(500L), subsistemaId = linea, subsistemaNombre = "Línea ${linea - 10}", rolPar = rol
    )

    private val motor1 = equipo(1L, "Motor 1", 11L, EquipoCatalogo.ROL_MOTOR, 1)
    private val bomba1 = equipo(2L, "Bomba 1", 11L, EquipoCatalogo.ROL_BOMBA, 2)
    private val motor2 = equipo(3L, "Motor 2", 12L, EquipoCatalogo.ROL_MOTOR, 3)
    private val bomba2 = equipo(4L, "Bomba 2", 12L, EquipoCatalogo.ROL_BOMBA, 4)

    private fun estado(equipos: List<EquipoCatalogo> = listOf(motor1, bomba1, motor2, bomba2)) = CapturaUiState(
        estacionId = 10L,
        disciplinaSeleccionada = "ELECTROMECANICO",
        disciplinas = listOf(em),
        itemsIntervenidos = listOf(par),
        equipos = equipos,
        conjuntosSeleccionados = setOf(500L),
        // Los casos de siempre: se trabajó en el motor y en la bomba.
        partesLinea = mapOf((500L to 11L) to ElementoDeConjunto.AMBOS, (500L to 12L) to ElementoDeConjunto.AMBOS)
    )

    // ---- Par motor-bomba: se elige la línea ----

    @Test
    fun `las lineas del par salen de los equipos con papel y linea, con su motor y su bomba`() {
        val lineas = lineasDelPar(listOf(motor1, bomba1, motor2, bomba2))
        assertEquals(listOf(11L, 12L), lineas.map { it.id })
        assertEquals("Línea 1", lineas[0].nombre)
        assertEquals("Motor 1 + Bomba 1", lineas[0].equipos)
        // Un equipo suelto (sin papel) no arma línea.
        assertTrue(lineasDelPar(listOf(motor1.copy(rolPar = null))).isEmpty())
    }

    @Test
    fun `con dos lineas pregunta cual linea y no cual equipo, y no deja seguir sin elegir`() {
        val s = estado()
        assertTrue(s.preguntaLinea(par))
        assertFalse(s.preguntaCual(par))
        assertEquals(listOf(par), s.conjuntosSinElegir)
        assertTrue(s.gruposElementos.isEmpty())

        val elegida = s.copy(lineasElegidas = mapOf(500L to setOf(12L)))
        assertTrue(elegida.conjuntosSinElegir.isEmpty())
        val g = elegida.gruposElementos.single()
        assertEquals(12L, g.subsistemaId)
        assertEquals(null, g.equipoId)
        assertEquals("Motor-bomba · Línea 2", g.titulo)
    }

    @Test
    fun `con una sola linea no pregunta y lo marcado va con esa linea`() {
        val s = estado(listOf(motor1, bomba1)).copy(elementosMarcados = setOf(MarcaElemento(500L, 603L, subsistemaId = 11L)))
        assertFalse(s.preguntaLinea(par))
        assertTrue(s.conjuntosSinElegir.isEmpty())
        val enviado = s.elementosAEnviar.single()
        assertEquals(11L, enviado.subsistemaId)
        assertEquals(null, enviado.equipoId)
    }

    @Test
    fun `sin lineas con motor o bomba, al editar, el conjunto de par se marca como uno normal`() {
        val sueltos = listOf(motor1.copy(rolPar = null, subsistemaId = null), bomba1.copy(rolPar = null, subsistemaId = null))
        val s = estado(sueltos).copy(editandoId = 9L)
        assertFalse(s.esParConLineas(par))
        assertTrue(s.preguntaCual(par))
        // En una visita nueva no: va a la línea nueva (ver los casos de «Línea nueva»).
        assertTrue(estado(sueltos).esLineaNueva(par))
    }

    // ---- Línea nueva: la estación no tiene motor ni bomba en el conjunto (QA 2026-12-21) ----

    private fun sinEquipos(parte: String? = null) = estado(emptyList()).copy(
        partesLinea = parte?.let { mapOf((500L to LINEA_NUEVA) to it) }.orEmpty()
    )

    @Test
    fun `sin motor ni bomba sale la linea nueva y no deja seguir sin decir en que se trabajo`() {
        val s = sinEquipos()
        assertTrue(s.esParConLineas(par))
        assertTrue(s.esLineaNueva(par))
        assertFalse(s.preguntaLinea(par))
        assertFalse(s.preguntaCual(par))
        assertEquals(listOf(LINEA_NUEVA), s.lineasSinParte.map { it.second.id })
        assertTrue(s.gruposElementos.isEmpty())
        // El servidor usa la primera línea libre de la estación (o una nueva): el aviso no promete «una línea nueva».
        assertTrue(AVISO_LINEA_NUEVA.contains("se crean «Motor» y «Bomba» en la primera línea libre de la estación (o en una nueva)"))

        val dicho = conParteDeLinea(s, 500L, LINEA_NUEVA, ElementoDeConjunto.AMBOS)
        assertTrue(dicho.lineasSinParte.isEmpty())
        val g = dicho.gruposElementos.single()
        assertEquals("Motor-bomba · Línea nueva", g.titulo)
        assertEquals(null, g.subsistemaId)
        assertEquals(null, g.equipoId)
        assertTrue(g.esDeLinea)
        assertEquals(listOf(601L, 602L, 603L), g.elementos.map { it.id })
    }

    @Test
    fun `en la linea nueva lo marcado viaja sin linea ni equipo, con la parte`() {
        val acopleNuevo = MarcaElemento(500L, 603L)
        val s = sinEquipos(ElementoDeConjunto.BOMBA).copy(
            elementosMarcados = setOf(acopleNuevo),
            estados = mapOf(acopleNuevo to ESTADO_BUENO, MarcaElemento(500L, 602L) to ESTADO_REGULAR),
            cambioRepuestos = true,
            repuestosElegidos = mapOf(acopleNuevo to listOf(EleccionRepuesto(completo = true))),
            otrosElementosActivos = setOf(500L), otrosElementos = mapOf(500L to "Sello"), estadosOtro = mapOf(500L to ESTADO_BUENO)
        )
        assertEquals("Motor-bomba · Línea nueva · Bomba", s.gruposElementos.single().titulo)
        // Solo la bomba: no salen los del motor, ni para marcar ni para calificar.
        assertEquals(listOf(602L, 603L), s.gruposElementos.single().elementos.map { it.id })
        assertEquals(listOf(602L, 603L), s.marcasPorCalificar.map { it.elementoId })
        assertFalse(s.faltaEstado)
        val enviados = s.elementosAEnviar
        assertEquals(listOf(603L to true, 602L to false), enviados.map { it.elementoId to it.intervenido })
        assertTrue(enviados.all { it.subsistemaId == null && it.equipoId == null && it.parte == ElementoDeConjunto.BOMBA })
        assertEquals(null, enviados.first().toDto().subsistemaId)
        val repuesto = s.repuestosAEnviar.single()
        assertEquals(null, repuesto.subsistemaId)
        assertEquals(null, repuesto.equipoId)
        // El «Otro elemento» también va a la línea nueva, de la parte trabajada.
        val otro = s.otrosAEnviar.single()
        assertEquals(null, otro.subsistemaId)
        assertEquals(ElementoDeConjunto.BOMBA, otro.parte)
        assertEquals(ElementoDeConjunto.BOMBA, otro.destino)
        // Pide las horas del motor que se crea (el conjunto las lleva), pero sin escribirlas no viaja nada.
        assertEquals(listOf(idMotorLineaNueva(500L)), s.equiposConHoras.map { it.id })
        assertTrue(s.lecturasAEnviar.isEmpty())
    }

    // ---- Horas en la visita que crea la línea (QA 2026-12-21, 4.ª ronda) ----

    @Test
    fun `en la linea nueva se piden las horas del motor que se crea y viajan sin equipo con el conjunto`() {
        val acopleNuevo = MarcaElemento(500L, 603L)
        val porHoras = par.copy(elementos = par.elementos.map {
            if (it.id == 603L) it.copy(repuestos = listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo(88L, "Estrella", vidaUtilHoras = 2000))) else it
        })
        val s = sinEquipos(ElementoDeConjunto.AMBOS).copy(
            itemsIntervenidos = listOf(porHoras), elementosMarcados = setOf(acopleNuevo), cambioRepuestos = true,
            repuestosElegidos = mapOf(acopleNuevo to listOf(EleccionRepuesto(repuestoId = 88L)))
        )
        val motor = s.equiposConHoras.single()
        assertTrue(esMotorLineaNueva(motor.id))
        assertEquals("Horas del horómetro · Motor de la línea nueva", etiquetaHoras(motor))
        assertEquals(motor, s.equipoHorasDe(s.gruposElementos.single()))
        // Sin horas, el repuesto por horas pide escribirlas arriba; con horas, ya dice cuándo toca.
        val parte = s.partesDeRepuestos.single()
        val eleccion = s.repuestosElegidos.values.single().single()
        assertTrue(textoProximoCambio(eleccion, parte.repuestoDe(eleccion), s.fecha, s.horasDe(parte.marca)).contains("Escribe arriba"))
        val conHoras = s.copy(horasEscritas = mapOf(motor.id to "1500"))
        assertEquals(1500, conHoras.horasDe(parte.marca))
        assertEquals("Próximo cambio: cuando el horómetro marque 3.500 horas (cada 2.000).",
            textoProximoCambio(eleccion, parte.repuestoDe(eleccion), s.fecha, conHoras.horasDe(parte.marca)))
        // Viaja sin equipo y con el conjunto por par.
        val lectura = conHoras.lecturasAEnviar.single()
        assertEquals(com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(null, 1500, 500L), lectura)
        val dto = lectura.toDto()
        assertEquals(null, dto.equipoId)
        assertEquals(500L, dto.conjuntoId)
        assertEquals(1500, dto.horas)
        // Sin lectura anterior no hay nada que confirmar; el resumen las muestra en el grupo.
        assertTrue(conHoras.horasPorConfirmar.isEmpty())
        assertEquals("1.500 h", resumenPorEquipo(conHoras).single().horas)
        // El borrador conserva lo escrito.
        assertEquals(conHoras.horasEscritas, ida(conHoras).horasEscritas)
    }

    @Test
    fun `en la linea nueva de un conjunto sin horas no se piden`() {
        val s = sinEquipos(ElementoDeConjunto.MOTOR).copy(itemsIntervenidos = listOf(par.copy(llevaHoras = false)))
        assertTrue(s.equiposConHoras.isEmpty())
    }

    @Test
    fun `la lectura de un equipo cargado viaja sin conjunto`() {
        val dto = com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(1L, 900, 500L).toDto()
        assertEquals(1L, dto.equipoId)
        assertEquals(null, dto.conjuntoId)
        assertEquals(com.example.testusoandroidstudio_1_usochicamocha.domain.model.LecturaHoras(1L, 900), lecturaAEnviar(1L, 900))
        assertFalse(esMotorLineaNueva(1L))
    }

    @Test
    fun `en la linea nueva con los dos se pregunta de cual es el otro elemento y el borrador conserva la parte`() {
        val s = sinEquipos(ElementoDeConjunto.AMBOS).copy(otrosElementosActivos = setOf(500L), otrosElementos = mapOf(500L to "Sello"))
        assertTrue(s.preguntaDestinoOtro(500L))
        assertTrue(s.otroSinDestino)
        assertEquals(listOf(601L, 602L, 603L), s.marcasPorCalificar.map { it.elementoId })
        assertEquals(s.partesLinea, ida(s).partesLinea)
    }

    @Test
    fun `una linea con un solo equipo del par no es la linea nueva`() {
        val s = estado(listOf(motor1)).copy(partesLinea = emptyMap())
        assertFalse(s.esLineaNueva(par))
        assertTrue(s.lineasSinParte.isEmpty())
        // Lo marcado en una línea cargada sigue yendo con su subsistema.
        assertEquals(11L, s.gruposElementos.single().subsistemaId)
    }

    @Test
    fun `lo marcado en dos lineas se envia una vez por linea y el repuesto lleva su linea`() {
        val enLinea1 = MarcaElemento(500L, 601L, subsistemaId = 11L)
        val enLinea2 = MarcaElemento(500L, 601L, subsistemaId = 12L)
        val s = estado().copy(
            lineasElegidas = mapOf(500L to setOf(11L, 12L)),
            elementosMarcados = setOf(enLinea1, enLinea2),
            cambioRepuestos = true,
            repuestosElegidos = mapOf(enLinea2.copy(equipoId = 3L) to listOf(EleccionRepuesto(completo = true)))
        )
        assertEquals(listOf(11L, 12L), s.elementosAEnviar.map { it.subsistemaId })
        assertEquals(12L, s.repuestosAEnviar.single().subsistemaId)
    }

    @Test
    fun `quitar una linea quita lo marcado en ella`() {
        val s = estado().copy(
            lineasElegidas = mapOf(500L to setOf(11L)),
            elementosMarcados = setOf(MarcaElemento(500L, 603L, subsistemaId = 11L))
        )
        // La marca de una línea que ya no está elegida deja de valer.
        assertTrue(s.copy(lineasElegidas = mapOf(500L to setOf(12L))).elementosAEnviar.isEmpty())
    }

    // ---- «Otro elemento» en un par: ¿De cuál es? ----

    @Test
    fun `el otro elemento de un par pide de cual es y viaja con destino y linea`() {
        val s = estado().copy(
            lineasElegidas = mapOf(500L to setOf(11L)),
            otrosElementosActivos = setOf(500L),
            otrosElementos = mapOf(500L to "Brida")
        )
        assertTrue(s.otroSinDestino)
        val conDestino = s.copy(otrosDestino = mapOf(500L to ElementoDeConjunto.BOMBA))
        assertFalse(conDestino.otroSinDestino)
        assertEquals(
            listOf(ElementoOtro(500L, "Brida", destino = ElementoDeConjunto.BOMBA, subsistemaId = 11L, parte = ElementoDeConjunto.AMBOS)),
            conDestino.otrosAEnviar
        )
    }

    @Test
    fun `el borrador conserva las lineas, la linea de lo marcado y el destino del otro`() {
        val marca = MarcaElemento(500L, 603L, subsistemaId = 12L)
        val s = estado().copy(
            lineasElegidas = mapOf(500L to setOf(12L)),
            elementosMarcados = setOf(marca),
            otrosElementosActivos = setOf(500L),
            otrosElementos = mapOf(500L to "Brida"),
            otrosDestino = mapOf(500L to ElementoDeConjunto.AMBOS)
        )
        val vuelta = BorradorCaptura.desdeJson(BorradorCaptura.de(s).aJson())!!.aplicarA(CapturaUiState())
        assertEquals(mapOf(500L to setOf(12L)), vuelta.lineasElegidas)
        assertEquals(setOf(marca), vuelta.elementosMarcados)
        assertEquals(mapOf(500L to ElementoDeConjunto.AMBOS), vuelta.otrosDestino)
    }

    // ---- Horas compartidas del par (D25) ----

    @Test
    fun `la bomba usa las horas de su motor y sin motor las suyas`() {
        val todos = listOf(motor1, bomba1, motor2, bomba2)
        assertEquals(motor1, equipoDeHoras(bomba1, todos))
        assertEquals(motor2, equipoDeHoras(motor2, todos))
        assertEquals(bomba1, equipoDeHoras(bomba1, listOf(bomba1)))
    }

    @Test
    fun `las horas se piden una vez por linea, en el motor, y valen para el proximo cambio`() {
        val marca = MarcaElemento(500L, 602L, subsistemaId = 12L)
        val s = estado().copy(
            lineasElegidas = mapOf(500L to setOf(11L, 12L)),
            elementosMarcados = setOf(marca),
            horasEscritas = mapOf(3L to "1500")
        )
        assertEquals(listOf(1L, 3L), s.equiposConHoras.map { it.id })
        assertEquals(1500, s.horasDe(marca))
        assertEquals(listOf(bomba2), s.compartenHoras(motor2))
        assertEquals(listOf(3L), s.lecturasAEnviar.map { it.equipoId })
    }

    @Test
    fun `fuera de un par no se dice que las horas tambien son de la bomba`() {
        // Eléctrico «Motores»: no es por par, pero el Motor 1 es el mismo de la línea 1 (D10).
        val motores = ItemIntervenido(700L, "Motores", "ELECTROMECANICO", ItemIntervenido.CONJUNTO, variosEquipos = true, llevaHoras = true)
        val m1 = motor1.copy(conjuntoIds = listOf(500L, 700L))
        val m2 = motor2.copy(conjuntoIds = listOf(500L, 700L))
        val s = estado(listOf(m1, bomba1, m2, bomba2)).copy(
            itemsIntervenidos = listOf(par, motores),
            conjuntosSeleccionados = setOf(700L),
            equiposElegidos = mapOf(700L to setOf(1L))
        )
        assertEquals(listOf(1L), s.equiposConHoras.map { it.id })
        assertEquals(emptyList<EquipoCatalogo>(), s.compartenHoras(m1))

        // En el par sí: la bomba de la línea usa esas horas.
        val enPar = estado(listOf(m1, bomba1, m2, bomba2)).copy(
            itemsIntervenidos = listOf(par, motores),
            lineasElegidas = mapOf(500L to setOf(11L))
        )
        assertEquals(listOf(bomba1), enPar.compartenHoras(m1))
    }

    // ---- Paso aparte: alineación láser ----

    private val alineacion = ElementoDeConjunto(
        604L, "Alineación láser", pasoPropio = true,
        medidas = listOf(
            com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
                701L, "Horizontal", com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.NUMERO,
                unidad = "mm", grupo = "Antes de alinear"
            )
        )
    )

    private fun conAlineacion() = estado(listOf(motor1, bomba1)).copy(
        itemsIntervenidos = listOf(par.copy(elementos = par.elementos + alineacion))
    )

    @Test
    fun `la alineacion es un paso aparte despues de lo intervenido y no deja seguir sin responder`() {
        val s = conAlineacion()
        val i = s.pasos.indexOf(PASO_INTERVENIDO)
        assertEquals(PASO_PROPIO, s.pasos[i + 1])
        assertTrue(s.faltaPasoPropio)
        assertEquals("ALINEACIÓN LÁSER", s.copy(currentStep = i + 2).stepName)
        // No sale entre los elementos de «¿Qué elementos revisaste?».
        assertFalse(elementosVisibles(s.itemsIntervenidos.single(), "").any { it.pasoPropio })

        val marca = MarcaElemento(500L, 604L, subsistemaId = 11L)
        assertFalse(s.copy(pasoPropioNo = setOf(marca)).faltaPasoPropio)
        val conSi = s.copy(elementosMarcados = setOf(marca), medidasEscritas = mapOf(marca to mapOf(701L to "0,42")))
        assertFalse(conSi.faltaPasoPropio)
        assertEquals("0.42", conSi.elementosAEnviar.single().medidas.single().valor)
    }

    @Test
    fun `sin el elemento en lo marcado no hay paso aparte`() {
        assertFalse(estado(listOf(motor1, bomba1)).pasos.contains(PASO_PROPIO))
    }

    @Test
    fun `el cordon valida la longitud total de 0 a 120 cm y los anillos enteros`() {
        val longitud = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
            801L, "Longitud de cordón instalada", com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.NUMERO,
            unidad = "cm", minimo = java.math.BigDecimal.ZERO, maximo = java.math.BigDecimal(120)
        )
        val anillos = com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo(
            802L, "Número de anillos instalados", com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo.NUMERO,
            minimo = java.math.BigDecimal.ONE, maximo = java.math.BigDecimal(20), entero = true
        )
        assertTrue(leerMedida(longitud, "111") is LecturaMedida.Valida)
        assertEquals(
            "Fuera del rango (0 a 120 cm). ¿Lo escribiste en otra unidad? Si está bien, se guarda igual.",
            (leerMedida(longitud, "121") as LecturaMedida.Valida).aviso
        )
        assertEquals(null, (leerMedida(longitud, "111") as LecturaMedida.Valida).aviso)
        assertTrue(leerMedida(anillos, "5") is LecturaMedida.Valida)
        assertTrue(leerMedida(anillos, "5,5") is LecturaMedida.Invalida)
    }

    // ---- Estado de los elementos (D18) ----

    @Test
    fun `el estado es obligatorio en todo lo marcado y en el otro elemento, y viaja con cada uno`() {
        val m1 = MarcaElemento(500L, 601L, subsistemaId = 11L)
        val m2 = MarcaElemento(500L, 603L, subsistemaId = 11L)
        val s = estado(listOf(motor1, bomba1)).copy(
            elementosMarcados = setOf(m1, m2),
            otrosElementosActivos = setOf(500L), otrosElementos = mapOf(500L to "Brida"),
            otrosDestino = mapOf(500L to ElementoDeConjunto.MOTOR),
            estados = mapOf(m1 to ESTADO_BUENO)
        )
        assertTrue(s.faltaEstado)
        val conM2 = s.copy(estados = s.estados + (m2 to ESTADO_REGULAR))
        assertTrue(conM2.faltaEstado) // falta el del «Otro»
        // Falta también el que no se marcó (V68).
        val conOtro = conM2.copy(estadosOtro = mapOf(500L to ESTADO_BUENO))
        assertEquals(1, conOtro.estadosQueFaltan)
        val completo = conOtro.copy(estados = conOtro.estados + (MarcaElemento(500L, 602L, subsistemaId = 11L) to ESTADO_BUENO))
        assertFalse(completo.faltaEstado)
        assertEquals(listOf(ESTADO_BUENO, ESTADO_REGULAR), completo.elementosIntervenidos.map { it.estado })
        assertEquals(ESTADO_BUENO, completo.otrosAEnviar.single().estado)
    }

    @Test
    fun `malo marca ese elemento como el problema y al cambiarlo se desmarca`() {
        val m1 = MarcaElemento(500L, 601L, subsistemaId = 11L)
        val m2 = MarcaElemento(500L, 603L, subsistemaId = 11L)
        val base = estado(listOf(motor1, bomba1)).copy(elementosMarcados = setOf(m1, m2), resultado = "CON_HALLAZGOS")
        val malo = conEstadoElegido(conEstadoElegido(base, m1, ESTADO_MALO), m2, ESTADO_BUENO)
        assertEquals(setOf(m1), malo.problemasEfectivos)
        assertFalse(malo.faltaDondeProblema)
        val yaNo = conEstadoElegido(malo, m1, ESTADO_REGULAR)
        assertTrue(yaNo.problemasEfectivos.isEmpty())
    }

    @Test
    fun `en una disciplina sin estado no se pide ni se envia`() {
        val m1 = MarcaElemento(500L, 603L, subsistemaId = 11L)
        val s = estado(listOf(motor1, bomba1)).copy(
            disciplinas = listOf(em.copy(usaEstado = false)), elementosMarcados = setOf(m1), estados = mapOf(m1 to ESTADO_MALO)
        )
        assertFalse(s.faltaEstado)
        assertEquals(null, s.elementosAEnviar.single().estado)
        // Sin estado no hay «solo calificado»: el campo no se manda.
        assertEquals(null, s.elementosAEnviar.single().intervenido)
    }

    @Test
    fun `el borrador conserva el estado de lo marcado y del otro`() {
        val m1 = MarcaElemento(500L, 603L, subsistemaId = 11L)
        val s = estado(listOf(motor1, bomba1)).copy(
            elementosMarcados = setOf(m1), estados = mapOf(m1 to ESTADO_MALO),
            otrosElementosActivos = setOf(500L), otrosElementos = mapOf(500L to "Brida"), estadosOtro = mapOf(500L to ESTADO_REGULAR)
        )
        val vuelta = BorradorCaptura.desdeJson(BorradorCaptura.de(s).aJson())!!.aplicarA(CapturaUiState())
        assertEquals(mapOf(m1 to ESTADO_MALO), vuelta.estados)
        assertEquals(mapOf(500L to ESTADO_REGULAR), vuelta.estadosOtro)
    }

    // ---- Estado en todos los elementos (V68) ----

    private val rodMotor = MarcaElemento(500L, 601L, subsistemaId = 11L)
    private val rodBomba = MarcaElemento(500L, 602L, subsistemaId = 11L)
    private val acople = MarcaElemento(500L, 603L, subsistemaId = 11L)
    private val laser = MarcaElemento(500L, 604L, subsistemaId = 11L)
    private fun ida(s: CapturaUiState) = BorradorCaptura.desdeJson(BorradorCaptura.de(s).aJson())!!.aplicarA(CapturaUiState())

    @Test
    fun `se exige el estado de todos los elementos del grupo, marcados o no, menos la alineacion`() {
        // QA 2026-12-21, 3.ª ronda: la alineación (paso propio) ya tiene su paso con medidas; no se califica.
        val s = conAlineacion().copy(elementosMarcados = setOf(acople), pasoPropioNo = setOf(laser))
        assertEquals(listOf(rodMotor, rodBomba, acople), s.partesPorCalificar.map { it.marca })
        assertEquals(3, s.estadosQueFaltan)
        val todo = s.copy(estados = listOf(rodMotor, rodBomba, acople).associateWith { ESTADO_BUENO })
        assertFalse(todo.faltaEstado)
        // Hecha (Sí), tampoco se pide ni viaja con estado.
        val hecha = todo.copy(elementosMarcados = setOf(acople, laser), pasoPropioNo = emptySet())
        assertFalse(hecha.faltaEstado)
        assertNull(hecha.elementosAEnviar.first { it.elementoId == laser.elementoId }.estado)
    }

    @Test
    fun `en un par se califica una vez por linea elegida`() {
        val s = estado().copy(lineasElegidas = mapOf(500L to setOf(11L, 12L)))
        assertEquals(6, s.estadosQueFaltan)
        assertEquals(3, s.copy(lineasElegidas = mapOf(500L to setOf(12L))).estadosQueFaltan)
    }

    @Test
    fun `lo que solo se califico viaja con intervenido false y no cuenta como marcado`() {
        val s = estado(listOf(motor1, bomba1)).copy(
            elementosMarcados = setOf(acople), componenteCritico = true,
            estados = mapOf(acople to ESTADO_BUENO, rodMotor to ESTADO_REGULAR, rodBomba to ESTADO_BUENO)
        )
        assertEquals(listOf(603L to true, 601L to false, 602L to false), s.elementosAEnviar.map { it.elementoId to it.intervenido })
        assertEquals(listOf(603L), s.elementosIntervenidos.map { it.elementoId })
        assertEquals(listOf(acople), s.partesMarcadas.map { it.marca })
        assertEquals(setOf(acople), s.criticosEfectivos)
        assertEquals(2, s.totalIntervenido) // el conjunto y el acople
        val r = resumenPorEquipo(s).single()
        assertEquals(listOf("Acople"), r.lineas.map { it.nombre })
        assertEquals("Solo revisados: Rodamientos del motor: Regular, Rodamientos de la bomba: Bueno", r.textoRevisados)
    }

    @Test
    fun `uno sin marcar en Malo es un problema y exige decir que se le encontro`() {
        val base = estado(listOf(motor1, bomba1)).copy(elementosMarcados = setOf(acople), resultado = "CON_HALLAZGOS")
        // Solo lo marcado: el problema queda ahí, como siempre.
        assertEquals(setOf(acople), base.problemasEfectivos)
        val malo = conEstadoElegido(conEstadoElegido(base, acople, ESTADO_BUENO), rodBomba, ESTADO_MALO)
        assertEquals(setOf(rodBomba), malo.problemasEfectivos)
        assertTrue(malo.faltaQueEncontro)
        val dicho = malo.copy(detallesProblema = mapOf(rodBomba to "Suena"))
        assertFalse(dicho.faltaQueEncontro)
        val enviado = dicho.elementosAEnviar.single { it.elementoId == 602L }
        assertEquals(false, enviado.intervenido)
        assertTrue(enviado.conHallazgo)
        assertEquals("Suena", enviado.hallazgoDetalle)
        // Deja de ser Malo: deja de ser problema y ya no se ofrece.
        assertFalse(rodBomba in conEstadoElegido(dicho, rodBomba, ESTADO_REGULAR).candidatosProblema)
        // Conforme: nunca hay problema.
        assertFalse(dicho.copy(resultado = "CONFORME").elementosAEnviar.any { it.conHallazgo })
    }

    @Test
    fun `el borrador conserva lo calificado sin marcar`() {
        val s = estado(listOf(motor1, bomba1)).copy(
            elementosMarcados = setOf(acople), estados = mapOf(acople to ESTADO_BUENO, rodBomba to ESTADO_MALO),
            problemas = setOf(rodBomba), detallesProblema = mapOf(rodBomba to "Suena")
        )
        val vuelta = ida(s)
        assertEquals(setOf(acople), vuelta.elementosMarcados)
        assertEquals(s.estados, vuelta.estados)
        assertEquals(s.problemas, vuelta.problemas)
        assertEquals(s.detallesProblema, vuelta.detallesProblema)
    }

    @Test
    fun `al editar, un grupo que ya estaba solo exige lo que ya traia calificado`() {
        val vieja = estado().copy(
            editandoId = 9L, lineasElegidas = mapOf(500L to setOf(11L)), elementosMarcados = setOf(acople),
            estados = mapOf(acople to ESTADO_BUENO), gruposVisita = setOf(acople.llaveGrupo), calificadosVisita = setOf(acople)
        )
        assertFalse(vieja.faltaEstado)
        // Lo marcado ahora, siempre.
        assertEquals(listOf(rodMotor), vieja.copy(elementosMarcados = setOf(acople, rodMotor)).marcasSinEstado)
        // Desmarcar no pierde el estado: se manda como solo calificado.
        assertEquals(listOf(false), vieja.copy(elementosMarcados = emptySet()).elementosAEnviar.map { it.intervenido })
        // Una línea nueva se califica entera.
        assertEquals(3, vieja.copy(lineasElegidas = mapOf(500L to setOf(11L, 12L))).estadosQueFaltan)
        // Lo que ya venía calificado sin marcar se sigue exigiendo.
        assertEquals(listOf(rodBomba), vieja.copy(calificadosVisita = setOf(acople, rodBomba)).marcasSinEstado)
        // Un conjunto que venía sin elementos se puede dejar así, pero si se toca se califica entero.
        val vacio = vieja.copy(elementosMarcados = emptySet(), estados = emptyMap(), gruposVisita = emptySet(), calificadosVisita = emptySet(), conjuntosVisitaVacios = setOf(500L))
        assertFalse(vacio.faltaEstado)
        assertEquals(2, vacio.copy(estados = mapOf(acople to ESTADO_BUENO)).estadosQueFaltan)
    }

    // ---- «¿En qué trabajaste?»: motor, bomba o los dos ----

    private val soloBomba get() = conParteDeLinea(conAlineacion(), 500L, 11L, ElementoDeConjunto.BOMBA)

    @Test
    fun `con motor y bomba en la linea hay que decir en que se trabajo, tambien con una sola linea`() {
        val s = estado(listOf(motor1, bomba1)).copy(partesLinea = emptyMap())
        assertEquals(listOf(11L), s.lineasSinParte.map { it.second.id })
        assertTrue(s.gruposElementos.isEmpty())
        assertTrue(conParteDeLinea(s, 500L, 11L, ElementoDeConjunto.MOTOR).lineasSinParte.isEmpty())
        // A la línea le falta la bomba: no hay nada que preguntar y vale todo, como siempre.
        val sinBomba = estado(listOf(motor1)).copy(partesLinea = emptyMap())
        assertTrue(sinBomba.lineasSinParte.isEmpty())
        assertEquals(3, sinBomba.estadosQueFaltan)
        assertEquals(null, sinBomba.copy(elementosMarcados = setOf(acople)).elementosAEnviar.single().parte)
        // Dos líneas: se pregunta por cada una de las elegidas.
        val dos = estado().copy(partesLinea = emptyMap(), lineasElegidas = mapOf(500L to setOf(12L)))
        assertEquals(listOf(12L), dos.lineasSinParte.map { it.second.id })
    }

    @Test
    fun `con solo la bomba se marca y se califica lo suyo y lo compartido, no lo del motor`() {
        val s = soloBomba
        assertEquals("Motor-bomba · Línea 1 · Bomba 1", s.gruposElementos.single().titulo)
        assertEquals(listOf(602L, 603L), s.gruposElementos.single().elementos.map { it.id })
        // Decisión 2026-12-21: lo propio del motor no se pide; lo compartido sí (la alineación no: tiene su paso).
        assertEquals(listOf(rodBomba, acople), s.partesPorCalificar.map { it.marca })
        assertEquals("Motor-bomba · Línea 1", s.partesPorCalificar.first().grupo.titulo)
        assertFalse(s.pasos.contains(PASO_PROPIO))
        assertFalse(s.faltaPasoPropio)
        val lista = s.copy(elementosMarcados = setOf(acople), estados = mapOf(acople to ESTADO_BUENO, rodBomba to ESTADO_REGULAR))
        assertFalse("La alineación no se califica", lista.faltaEstado)
        val todo = lista
        assertEquals(listOf(603L to true, 602L to false), todo.elementosAEnviar.map { it.elementoId to it.intervenido })
        // Un estado viejo de lo del motor (borrador) no se manda.
        assertEquals(listOf(603L, 602L), todo.copy(estados = todo.estados + (rodMotor to ESTADO_BUENO)).elementosAEnviar.map { it.elementoId })
        val revisados = resumenPorEquipo(todo).single().textoRevisados!!
        assertTrue(revisados.contains("Rodamientos de la bomba: Regular"))
        assertFalse(revisados.contains("Rodamientos del motor"))
        assertEquals(listOf("BOMBA", "BOMBA"), lista.elementosAEnviar.map { it.parte })
        assertEquals("BOMBA", lista.elementosAEnviar.first().toDto().parte)
        // Las horas siguen siendo las del motor de la línea.
        assertEquals(listOf(1L), lista.equiposConHoras.map { it.id })
        val motor = conParteDeLinea(conAlineacion(), 500L, 11L, ElementoDeConjunto.MOTOR)
        assertEquals(listOf(601L, 603L), motor.gruposElementos.single().elementos.map { it.id })
        assertEquals(listOf(601L, 603L), motor.marcasPorCalificar.map { it.elementoId })
        // Con los dos, todo (menos la alineación, que tiene su paso).
        assertEquals(listOf(601L, 602L, 603L), conAlineacion().marcasPorCalificar.map { it.elementoId })
    }

    @Test
    fun `cambiar la respuesta quita lo de la otra parte y conserva lo que sirve`() {
        val antes = conAlineacion().copy(
            elementosMarcados = setOf(rodMotor, acople, laser), pasoPropioNo = emptySet(),
            estados = mapOf(rodMotor to ESTADO_REGULAR, rodBomba to ESTADO_BUENO, acople to ESTADO_MALO, laser to ESTADO_MALO),
            problemas = setOf(rodMotor, acople, laser), criticos = setOf(rodMotor), medidasEscritas = mapOf(laser to mapOf(701L to "1")),
            cambioRepuestos = true,
            repuestosElegidos = listOf(rodMotor.copy(equipoId = 1L), acople.copy(equipoId = 1L), acople.copy(equipoId = 2L))
                .associateWith { listOf(EleccionRepuesto(completo = true)) }
        )
        val s = conParteDeLinea(antes, 500L, 11L, ElementoDeConjunto.BOMBA)
        assertEquals(setOf(acople), s.elementosMarcados)
        assertEquals("Lo del motor ya no se califica; lo demás se queda", antes.estados - rodMotor, s.estados)
        assertEquals("En Malo sigue siendo un problema", setOf(acople, laser), s.problemas)
        assertTrue(s.criticos.isEmpty() && s.medidasEscritas.isEmpty())
        assertEquals(setOf(acople.copy(equipoId = 2L)), s.repuestosElegidos.keys)
    }

    @Test
    fun `un elemento suelto con el mismo id del conjunto no se confunde con el`() {
        // La lista del teléfono mezcla conjuntos y elementos: cada tabla tiene su propia numeración.
        val suelto = ItemIntervenido(id = 500L, nombre = "Borneras", disciplina = "ELECTRICO", tipo = "ELEMENTO")
        val items = listOf(suelto, par.copy(elementos = par.elementos + alineacion))
        val delRepuesto = acople.copy(equipoId = 2L)
        val s = conAlineacion().copy(
            itemsIntervenidos = items, elementosMarcados = setOf(acople, rodMotor),
            repuestosElegidos = mapOf(delRepuesto to listOf(EleccionRepuesto(completo = true)))
        )
        val bomba = conParteDeLinea(s, 500L, 11L, ElementoDeConjunto.BOMBA)
        assertEquals(setOf(acople), bomba.elementosMarcados)
        assertEquals(setOf(delRepuesto), bomba.repuestosElegidos.keys)
        assertEquals(setOf(delRepuesto), conParteDeLinea(bomba, 500L, 11L, ElementoDeConjunto.AMBOS).repuestosElegidos.keys)
        assertEquals(mapOf((500L to 11L) to "AMBOS"), partesDeLasFilas(listOf(FilaDePar(500L, 604L, 2L)), items, listOf(motor1, bomba1)))
        assertEquals(listOf(acople), marcasDelProblema(
            listOf(com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProblemaOrden(null, null, "Acople", null, conjuntoId = 500L, elementoId = 603L, equipoId = 2L)),
            items, listOf(motor1, bomba1)
        ))
    }

    @Test
    fun `un repuesto va al equipo donde se trabajo y con los dos hay que decir cual`() {
        val completo = listOf(EleccionRepuesto(completo = true))
        val bomba = soloBomba.copy(
            elementosMarcados = setOf(acople), cambioRepuestos = true, horasEscritas = mapOf(1L to "900"),
            repuestosElegidos = mapOf(acople.copy(equipoId = 2L) to completo)
        )
        assertEquals(listOf(acople.copy(equipoId = 2L)), bomba.partesDeRepuestos.map { it.marca })
        assertEquals(2L, bomba.repuestosAEnviar.single().equipoId)
        assertEquals(900, bomba.horasDe(acople.copy(equipoId = 2L)))

        // Con los dos, lo compartido sale una vez y el repuesto dice en cuál fue («¿En cuál?»).
        val losDos = conAlineacion().copy(
            elementosMarcados = setOf(rodMotor, acople), cambioRepuestos = true,
            repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(completo = true, equipoId = 2L)))
        )
        assertEquals(listOf("Motor 1", null), losDos.partesDeRepuestos.map { it.equipoNombre })
        assertEquals(listOf(2L), losDos.repuestosAEnviar.map { it.equipoId })
        assertEquals(listOf("Cambio total · 1 unidad · Bomba 1"), resumenPorEquipo(losDos).single().lineas.first { it.nombre == "Acople" }.repuestos)
    }

    @Test
    fun `con los dos lo compartido sale una vez y cada repuesto dice en cual equipo, sin la alineacion`() {
        val s = conAlineacion().copy(elementosMarcados = setOf(rodBomba, acople, laser), cambioRepuestos = true)
        val partes = s.partesDeRepuestos
        // La alineación no sale (tiene su paso) y el acople sale una sola vez, con Motor y Bomba para elegir.
        assertEquals(listOf(rodBomba.copy(equipoId = 2L), acople.copy(equipoId = 1L)), partes.map { it.marca })
        assertEquals(listOf("Rodamientos de la bomba", "Acople (motor-bomba)"), partes.map { it.nombreVisible })
        assertEquals(listOf(emptyList(), listOf(1L, 2L)), partes.map { p -> p.opcionesEquipo.map { it.id } })
        // Sin elegir: el motor (preelegido).
        val enMotor = s.copy(repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(completo = true))))
        assertEquals(listOf(1L), enMotor.repuestosAEnviar.map { it.equipoId })
        assertEquals(listOf("Cambio total · 1 unidad · Motor 1"), resumenPorEquipo(enMotor).single().lineas.first { it.nombre == "Acople" }.repuestos)
        // «¿En cuál?» Bomba.
        val enBomba = enMotor.copy(repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(completo = true, equipoId = 2L))))
        assertEquals(listOf(2L), enBomba.repuestosAEnviar.map { it.equipoId })
        // Un equipo que no es de la línea no vale: va al motor.
        val ajeno = enMotor.copy(repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(completo = true, equipoId = 99L))))
        assertEquals(listOf(1L), ajeno.repuestosAEnviar.map { it.equipoId })
        // El borrador guarda lo elegido.
        assertEquals(enBomba.repuestosElegidos, ida(enBomba).repuestosElegidos)
    }

    // ---- «¿En cuál?» = «Los dos» ----

    private fun conAcople(vararg opciones: EleccionRepuesto) = conAlineacion().copy(
        elementosMarcados = setOf(acople), cambioRepuestos = true,
        repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to opciones.toList())
    )

    @Test
    fun `los dos manda una fila por equipo, cada una con su cantidad`() {
        val s = conAcople(EleccionRepuesto(completo = true, cantidad = 2, ambos = true))
        assertEquals(listOf(1L to 2, 2L to 2), s.repuestosAEnviar.map { it.equipoId to it.cantidad })
        assertTrue(s.repuestosAEnviar.all { it.elementoCompleto && it.elementoId == 603L && it.subsistemaId == 11L })
        assertEquals(listOf(1L, 2L), s.repuestosAEnviar.map { it.toDto().equipoId })
        // Distintas: 2 en el motor y 1 en la bomba.
        val distintas = conAcople(EleccionRepuesto(completo = true, cantidad = 2, ambos = true, cantidadBomba = 1))
        assertEquals(listOf(1L to 2, 2L to 1), distintas.repuestosAEnviar.map { it.equipoId to it.cantidad })
        assertEquals(listOf(java.math.BigDecimal(2), java.math.BigDecimal(1)), distintas.repuestosAEnviar.map { it.toDto().cantidad })
    }

    @Test
    fun `motor o bomba solos mandan una fila`() {
        assertEquals(listOf(1L), conAcople(EleccionRepuesto(repuestoId = 77L)).repuestosAEnviar.map { it.equipoId })
        assertEquals(listOf(2L), conAcople(EleccionRepuesto(repuestoId = 77L, equipoId = 2L)).repuestosAEnviar.map { it.equipoId })
        // «Los dos» donde no se pregunta (solo la bomba): una fila, la de la parte.
        val bomba = soloBomba.copy(
            elementosMarcados = setOf(acople), cambioRepuestos = true,
            repuestosElegidos = mapOf(acople.copy(equipoId = 2L) to listOf(EleccionRepuesto(completo = true, ambos = true)))
        )
        assertEquals(listOf(2L), bomba.repuestosAEnviar.map { it.equipoId })
    }

    @Test
    fun `al editar el mismo repuesto en motor y bomba queda en los dos, cada uno con su cantidad`() {
        fun visita(motor: List<EleccionRepuesto>, bomba: List<EleccionRepuesto>) = conAlineacion().copy(
            elementosMarcados = setOf(acople), cambioRepuestos = true,
            repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to motor, acople.copy(equipoId = 2L) to bomba)
        )
        val iguales = repuestosCompartidosAlMotor(visita(
            listOf(EleccionRepuesto(repuestoId = 77L, cantidad = 2), EleccionRepuesto(otro = "Brida 4\"")),
            listOf(EleccionRepuesto(repuestoId = 77L, cantidad = 2), EleccionRepuesto(otro = "brida 4\""))
        ))
        assertEquals(
            mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(repuestoId = 77L, cantidad = 2, ambos = true), EleccionRepuesto(otro = "Brida 4\"", ambos = true))),
            iguales.repuestosElegidos
        )
        assertEquals(listOf(1L, 2L, 1L, 2L), iguales.repuestosAEnviar.map { it.equipoId })
        // Cantidades distintas: también se juntan en «Los dos», cada equipo con la suya (QA 4.ª ronda).
        val distintas = visita(listOf(EleccionRepuesto(completo = true, cantidad = 1)), listOf(EleccionRepuesto(completo = true, cantidad = 3)))
        val n = repuestosCompartidosAlMotor(distintas)
        assertEquals(mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(completo = true, cantidad = 1, ambos = true, cantidadBomba = 3))), n.repuestosElegidos)
        assertEquals(listOf(1L to 1, 2L to 3), n.repuestosAEnviar.map { it.equipoId to it.cantidad })
        // Otro escrito distinto: tampoco.
        val otros = visita(listOf(EleccionRepuesto(otro = "Brida")), listOf(EleccionRepuesto(otro = "Sello")))
        assertEquals(otros.repuestosElegidos, repuestosCompartidosAlMotor(otros).repuestosElegidos)
    }

    @Test
    fun `el borrador guarda los dos y uno viejo sin el campo carga igual`() {
        val s = conAcople(EleccionRepuesto(completo = true, cantidad = 2, ambos = true))
        assertEquals(s.repuestosElegidos, ida(s).repuestosElegidos)
        // La cantidad de la bomba también; un borrador sin ella usa la del motor.
        val distintas = conAcople(EleccionRepuesto(completo = true, cantidad = 2, ambos = true, cantidadBomba = 5))
        assertEquals(distintas.repuestosElegidos, ida(distintas).repuestosElegidos)
        val sinBomba = BorradorCaptura.de(distintas).aJson().replace(Regex(",?\\s*\"cantidadBomba\"\\s*:\\s*\\d+"), "")
        assertFalse(sinBomba.contains("cantidadBomba"))
        assertEquals(listOf(EleccionRepuesto(completo = true, cantidad = 2, ambos = true, cantidadBomba = 2)),
            BorradorCaptura.desdeJson(sinBomba)!!.aplicarA(CapturaUiState()).repuestosElegidos.values.single())
        // Borrador anterior: sin enAmbos (ni enEquipoId).
        val json = BorradorCaptura.de(conAcople(EleccionRepuesto(completo = true, equipoId = 2L))).aJson()
            .replace(Regex(",?\\s*\"enAmbos\"\\s*:\\s*(true|false|null)"), "")
        assertFalse(json.contains("enAmbos"))
        val viejo = BorradorCaptura.desdeJson(json)!!.aplicarA(CapturaUiState())
        assertEquals(mapOf(acople.copy(equipoId = 1L) to listOf(EleccionRepuesto(completo = true, equipoId = 2L))), viejo.repuestosElegidos)
        val sinNada = BorradorCaptura.desdeJson(json.replace(Regex(",?\\s*\"enEquipoId\"\\s*:\\s*\\d+"), ""))!!.aplicarA(CapturaUiState())
        assertEquals(listOf(EleccionRepuesto(completo = true)), sinNada.repuestosElegidos.values.single())
    }

    @Test
    fun `el resumen de los dos dice la cantidad de cada uno y el total`() {
        val s = conAcople(EleccionRepuesto(completo = true, cantidad = 2, ambos = true))
        assertEquals(
            listOf("Cambio total · 2 unidades en cada uno (4 en total)"),
            resumenPorEquipo(s).single().lineas.first { it.nombre == "Acople" }.repuestos
        )
        val distintas = conAcople(EleccionRepuesto(completo = true, cantidad = 2, ambos = true, cantidadBomba = 1))
        assertEquals(
            listOf("Cambio total · 2 unidades en el motor y 1 en la bomba (3 en total)"),
            resumenPorEquipo(distintas).single().lineas.first { it.nombre == "Acople" }.repuestos
        )
        // El encabezado de la parte en «Repuestos» dice lo mismo.
        val parte = distintas.partesDeRepuestos.single()
        assertEquals("Cambio total · 2 unidades en el motor y 1 en la bomba (3 en total)",
            resumenEleccion(parte, distintas.repuestosElegidos.values.single().single()))
        assertEquals("2 unidades en cada uno (4 en total)", textoCantidadEnLosDos(2, 2, "unidad"))
        assertEquals("1 unidad en cada uno (2 en total)", textoCantidadEnLosDos(1, 1, "unidad"))
        assertEquals("2 unidades en el motor y 1 en la bomba (3 en total)", textoCantidadEnLosDos(2, 1, "unidad"))
        assertEquals("3 metro en cada uno (6 en total)", textoCantidadEnLosDos(3, 3, "metro"))
    }

    // ---- Pieza única del par (el acoplamiento): no se pregunta «¿En cuál?» (QA 2026-12-21, 4.ª ronda) ----

    private fun conPiezaUnica(parte: String, vararg opciones: EleccionRepuesto): CapturaUiState {
        val items = listOf(par.copy(elementos = par.elementos.map { if (it.id == 603L) it.copy(piezaUnica = true) else it } + alineacion))
        val base = conParteDeLinea(conAlineacion().copy(itemsIntervenidos = items), 500L, 11L, parte)
        val equipo = if (parte == ElementoDeConjunto.BOMBA) 2L else 1L
        return base.copy(elementosMarcados = setOf(acople), cambioRepuestos = true, repuestosElegidos = mapOf(acople.copy(equipoId = equipo) to opciones.toList()))
    }

    @Test
    fun `una pieza unica con los dos sale una vez, sin en cual, y va al motor`() {
        val s = conPiezaUnica(ElementoDeConjunto.AMBOS, EleccionRepuesto(completo = true, equipoId = 2L, ambos = true))
        val parte = s.partesDeRepuestos.single()
        assertEquals("Acople (motor-bomba)", parte.nombreVisible)
        assertTrue(parte.opcionesEquipo.isEmpty())
        // Aunque el borrador traiga una «Bomba» o «Los dos» de antes, va al motor.
        assertEquals(listOf(1L to 1), s.repuestosAEnviar.map { it.equipoId to it.cantidad })
        assertEquals(listOf("Cambio total · 1 unidad"), resumenPorEquipo(s).single().lineas.first { it.nombre == "Acople" }.repuestos)
    }

    @Test
    fun `una pieza unica con bomba va a la bomba`() {
        val s = conPiezaUnica(ElementoDeConjunto.BOMBA, EleccionRepuesto(completo = true))
        assertTrue(s.partesDeRepuestos.single().opcionesEquipo.isEmpty())
        assertEquals(listOf(2L), s.repuestosAEnviar.map { it.equipoId })
    }

    @Test
    fun `al editar una pieza unica guardada en la bomba no se junta con el motor`() {
        val s = conPiezaUnica(ElementoDeConjunto.AMBOS, EleccionRepuesto(completo = true))
            .let { it.copy(repuestosElegidos = it.repuestosElegidos + (acople.copy(equipoId = 2L) to listOf(EleccionRepuesto(completo = true)))) }
        val n = repuestosCompartidosAlMotor(s)
        assertEquals(s.repuestosElegidos, n.repuestosElegidos)
        assertEquals(listOf(1L, 2L), n.repuestosAEnviar.map { it.equipoId })
    }

    @Test
    fun `la pieza unica llega del servidor y uno viejo sin el campo no lo es`() {
        val gson = com.google.gson.Gson()
        val conjunto = gson.fromJson(
            "{\"id\":500,\"nombre\":\"Motor-bomba\",\"disciplina\":\"ELECTROMECANICO\",\"elementos\":[" +
                "{\"id\":603,\"nombre\":\"Acople\",\"piezaUnica\":true},{\"id\":601,\"nombre\":\"Rodamientos\"}]}",
            com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.ItemCatalogoDto::class.java
        )
        assertEquals(listOf(true, false), conjunto.elementosCache().map { it.piezaUnica })
    }

    @Test
    fun `con una sola parte o una linea con un solo equipo no se pregunta en cual`() {
        val bomba = soloBomba.copy(elementosMarcados = setOf(acople), cambioRepuestos = true)
        assertTrue(bomba.partesDeRepuestos.single().opcionesEquipo.isEmpty())
        val sinBomba = estado(listOf(motor1)).copy(elementosMarcados = setOf(acople), cambioRepuestos = true)
        assertTrue(sinBomba.partesDeRepuestos.all { it.opcionesEquipo.isEmpty() })
    }

    @Test
    fun `al editar un repuesto de lo compartido guardado en la bomba sale con Bomba elegida`() {
        val completo = EleccionRepuesto(completo = true)
        val s = conAlineacion().copy(
            elementosMarcados = setOf(acople), cambioRepuestos = true,
            repuestosElegidos = mapOf(acople.copy(equipoId = 2L) to listOf(completo, EleccionRepuesto(repuestoId = 77L)))
        )
        val n = repuestosCompartidosAlMotor(s)
        assertEquals(mapOf(acople.copy(equipoId = 1L) to listOf(completo.copy(equipoId = 2L), EleccionRepuesto(repuestoId = 77L, equipoId = 2L))), n.repuestosElegidos)
        assertEquals(1, n.partesDeRepuestos.size)
        assertEquals(listOf(2L, 2L), n.repuestosAEnviar.map { it.equipoId })
        // El mismo repuesto con la misma cantidad en los dos equipos: queda uno solo con «Los dos».
        val dos = s.copy(repuestosElegidos = mapOf(acople.copy(equipoId = 1L) to listOf(completo), acople.copy(equipoId = 2L) to listOf(completo)))
        val n2 = repuestosCompartidosAlMotor(dos)
        assertEquals(mapOf(acople.copy(equipoId = 1L) to listOf(completo.copy(ambos = true))), n2.repuestosElegidos)
        assertEquals(listOf(1L, 2L), n2.repuestosAEnviar.map { it.equipoId })
        // Con «Bomba» como parte no se mueve nada.
        val soloB = conParteDeLinea(s, 500L, 11L, ElementoDeConjunto.BOMBA)
        assertEquals(soloB.repuestosElegidos, repuestosCompartidosAlMotor(soloB).repuestosElegidos)
    }

    @Test
    fun `marcar todo bueno llena solo lo que falta`() {
        val s = conAlineacion().copy(
            elementosMarcados = setOf(acople), estados = mapOf(rodBomba to ESTADO_MALO), problemas = setOf(rodBomba),
            otrosElementosActivos = setOf(500L), otrosElementos = mapOf(500L to "Brida")
        )
        assertTrue(s.haySinCalificar)
        val lleno = conTodoBueno(s)
        assertEquals(mapOf(rodBomba to ESTADO_MALO, rodMotor to ESTADO_BUENO, acople to ESTADO_BUENO), lleno.estados)
        assertEquals(mapOf(500L to ESTADO_BUENO), lleno.estadosOtro)
        assertEquals(setOf(rodBomba), lleno.problemas)
        assertFalse(lleno.faltaEstado)
        assertFalse(lleno.haySinCalificar)
        // Elegir otra vez la misma opción no la quita.
        assertEquals(ESTADO_MALO, conEstadoElegido(lleno, rodBomba, ESTADO_MALO).estados[rodBomba])
    }

    @Test
    fun `el boton lleva al estado solo cuando es lo primero que falta`() {
        val s = conAlineacion().copy(elementosMarcados = setOf(acople), pasoPropioNo = setOf(laser))
        assertFalse("Sin resultado, falta el resultado", s.botonLlevaAlEstado)
        assertTrue(s.copy(resultado = RESULTADO_CONFORME).botonLlevaAlEstado)
        assertFalse(conTodoBueno(s.copy(resultado = RESULTADO_CONFORME)).botonLlevaAlEstado)
    }

    @Test
    fun `el otro elemento de una sola parte no pregunta de cual es`() {
        val s = soloBomba.copy(otrosElementosActivos = setOf(500L), otrosElementos = mapOf(500L to "Brida"))
        assertFalse(s.otroSinDestino)
        assertEquals(listOf(ElementoOtro(500L, "Brida", destino = "BOMBA", subsistemaId = 11L, parte = "BOMBA")), s.otrosAEnviar)
        // Línea 1 solo la bomba y línea 2 los dos: uno del motor va solo a la 2.
        val mixto = conParteDeLinea(estado(), 500L, 11L, ElementoDeConjunto.BOMBA).copy(
            lineasElegidas = mapOf(500L to setOf(11L, 12L)), otrosElementosActivos = setOf(500L),
            otrosElementos = mapOf(500L to "Brida"), otrosDestino = mapOf(500L to ElementoDeConjunto.MOTOR)
        )
        assertEquals(listOf(12L), mixto.otrosAEnviar.map { it.subsistemaId })
    }

    @Test
    fun `el borrador conserva en que se trabajo y uno anterior lo vuelve a preguntar`() {
        val s = soloBomba.copy(elementosMarcados = setOf(acople))
        assertEquals(s.partesLinea, ida(s).partesLinea)
        assertEquals(setOf(acople), ida(s).elementosMarcados)
        assertTrue(BorradorCaptura.de(s).copy(partes = null).aplicarA(CapturaUiState()).partesLinea.isEmpty())
    }

    @Test
    fun `al editar, la parte sale de los equipos que tienen algo`() {
        val todos = listOf(motor1, bomba1, motor2, bomba2)
        val conjuntos = listOf(par.copy(elementos = par.elementos + alineacion))
        fun partes(vararg f: FilaDePar) = partesDeLasFilas(f.toList(), conjuntos, todos)
        assertEquals(mapOf((500L to 11L) to "BOMBA"), partes(FilaDePar(500L, 603L, 2L), FilaDePar(500L, 602L, 2L)))
        assertEquals(mapOf((500L to 11L) to "AMBOS", (500L to 12L) to "MOTOR"),
            partes(FilaDePar(500L, 603L, 1L), FilaDePar(500L, 603L, 2L), FilaDePar(500L, 601L, 3L)))
        assertEquals(mapOf((500L to 11L) to "AMBOS"), partes(FilaDePar(500L, 604L, 2L)))
        // Solo la bomba: lo del motor y la alineación quedaron solo calificados.
        assertEquals(mapOf((500L to 11L) to "BOMBA"),
            partes(FilaDePar(500L, 602L, 2L), FilaDePar(500L, 601L, 1L, false), FilaDePar(500L, 603L, 2L, false), FilaDePar(500L, 604L, 2L, false)))
        assertTrue(partes(FilaDePar(500L, 603L, null)).isEmpty())
        assertEquals(acople.copy(equipoId = 2L), marcaDeRepuesto(500L, 603L, 2L, conjuntos, todos))
        assertEquals(acople, marcaDeRepuesto(500L, 603L, 1L, conjuntos, listOf(motor1)))
    }

    // ---- Cambiar a Conforme ----

    @Test
    fun `cambiar a Conforme con datos del problema pregunta, y al aceptar los borra con los Malo`() {
        val base = estado(listOf(motor1, bomba1)).copy(elementosMarcados = setOf(acople, rodMotor), resultado = "CON_HALLAZGOS")
        // Sin datos todavía: cambia de una.
        assertEquals("CONFORME", conResultado(base, "CONFORME").resultado)

        val conDatos = conEstadoElegido(conEstadoElegido(base, acople, ESTADO_MALO), rodMotor, ESTADO_BUENO)
            .copy(detallesProblema = mapOf(acople to "Suelto"), estadosOtro = mapOf(500L to ESTADO_MALO))
        val pregunta = conResultado(conDatos, "CONFORME")
        assertTrue(pregunta.confirmarConforme)
        assertEquals("CON_HALLAZGOS", pregunta.resultado)
        assertEquals(conDatos.estados, pregunta.estados)

        val si = conformeConfirmado(pregunta)
        assertEquals("CONFORME", si.resultado)
        assertFalse(si.confirmarConforme)
        assertTrue(si.problemas.isEmpty() && si.detallesProblema.isEmpty() && si.estadosOtro.isEmpty())
        assertEquals(mapOf(rodMotor to ESTADO_BUENO), si.estados)
        assertEquals("REQUIERE_INTERVENCION", conResultado(conDatos, "REQUIERE_INTERVENCION").resultado)
    }

    @Test
    fun `Conforme con algo en Malo avisa y no bloquea`() {
        val s = estado(listOf(motor1, bomba1)).copy(
            elementosMarcados = setOf(acople), resultado = "CONFORME",
            estados = mapOf(acople to ESTADO_BUENO, rodMotor to ESTADO_BUENO, rodBomba to ESTADO_MALO)
        )
        assertEquals("Pusiste Rodamientos de la bomba en Malo. ¿Seguro que quedó Conforme?", s.avisoConformeConMalo)
        assertFalse(s.faltaEstado)
        assertEquals(null, s.copy(resultado = "CON_HALLAZGOS").avisoConformeConMalo)
    }

    // ---- Válvula de la línea (V68) ----

    @Test
    fun `una valvula puede estar en la linea pero no forma par`() {
        val valvula = equipo(7L, "Válvula 1", 11L, EquipoCatalogo.ROL_VALVULA, 0)
        val sola = equipo(8L, "Válvula 3", 13L, EquipoCatalogo.ROL_VALVULA, 9)
        val lineas = lineasDelPar(listOf(valvula, motor1, bomba1, sola))
        assertEquals(listOf(11L), lineas.map { it.id })
        assertEquals("Motor 1 + Bomba 1", lineas.single().equipos)
        assertEquals(MarcaElemento(500L, 603L, 7L), marcaDeVisita(500L, 603L, 7L, listOf(par), listOf(valvula, motor1)))
        // Usa sus propias horas, no las del motor.
        assertEquals(valvula, equipoDeHoras(valvula, listOf(valvula, motor1)))
    }

    // ---- Detalles de los pasos ----

    @Test
    fun `cuenta los marcados que la busqueda esconde`() {
        val s = estado(listOf(motor1, bomba1)).copy(elementosMarcados = setOf(acople, rodMotor))
        assertEquals(0, s.marcadosOcultos)
        assertEquals(1, s.copy(busquedaElemento = "acople").marcadosOcultos)
        assertEquals(2, s.copy(busquedaElemento = "nada").marcadosOcultos)
    }

    @Test
    fun `pistas, signo y ayuda de las opciones`() {
        val repuesto = com.example.testusoandroidstudio_1_usochicamocha.domain.model.RepuestoCatalogo(1L, "6311-ZZ")
        val conRep = ElementoDeConjunto(601L, "Rodamientos", repuestos = listOf(repuesto))
        assertEquals("Si se cambian, va en Repuestos", pistasElemento(conRep, marcado = false, conRepuestos = true))
        assertEquals(null, pistasElemento(conRep, marcado = true, conRepuestos = false))
        assertEquals(null, pistasElemento(alineacion, marcado = false, conRepuestos = true))
        assertEquals("Medidas abajo ↓", pistasElemento(alineacion, marcado = true, conRepuestos = true))

        assertEquals("-0,42", cambiarSigno("0,42"))
        assertEquals("0,42", cambiarSigno("-0,42"))
        assertEquals("", cambiarSigno(""))
        assertEquals("La observación se escribe en el paso Resultado, en Observaciones.", ayudaDeOpcion("Aceptable con observación"))
        assertTrue(ayudaDeOpcion("Fuera de tolerancia")!!.startsWith("Quedó fuera de tolerancia"))
        assertEquals(null, ayudaDeOpcion("Dentro de tolerancia"))

        val parte = ParteMarcada(rodMotor, GrupoElementos(par, null, "Línea 1", subsistemaId = 11L), "Rodamientos", listOf(repuesto))
        assertEquals("Ya está en la lista como «6311-ZZ»: se usa esa, no se crea otra.", avisoRepuestoOtro(parte, " 6311 zz")!!.texto)
        assertEquals(false, avisoRepuestoOtro(parte, "6312 ZZ")!!.yaEsta)
        assertEquals(null, avisoRepuestoOtro(parte, " "))
    }

    @Test
    fun `un critico escrito que ya existe se guarda con el nombre que tenia`() {
        val s = estado(listOf(motor1, bomba1)).copy(
            componenteCritico = true, criticosFrecuentes = mapOf("ELECTROMECANICO" to listOf("Válvula de pie")), criticoOtro = "valvula  DE pie"
        )
        assertEquals("Válvula de pie", s.criticoYaExiste)
        assertEquals("Válvula de pie", s.criticoOtroAEnviar)
        assertEquals(null, s.copy(criticoOtro = "Válvula de pie").criticoYaExiste)
        assertEquals("Brida", s.copy(criticoOtro = "Brida").criticoOtroAEnviar)
    }

    // ---- Crítico escrito (P2) ----

    @Test
    fun `el critico escrito basta con varios marcados, se exige sin nada marcado y solo viaja con Si`() {
        val m1 = MarcaElemento(500L, 601L, subsistemaId = 11L)
        val m2 = MarcaElemento(500L, 603L, subsistemaId = 11L)
        val varios = estado(listOf(motor1, bomba1)).copy(elementosMarcados = setOf(m1, m2), componenteCritico = true)
        assertTrue(varios.faltaCritico)
        val escrito = varios.copy(criticoOtro = "  Válvula de pie ")
        assertFalse(escrito.faltaCritico)
        assertEquals("Válvula de pie", escrito.criticoOtroAEnviar)
        assertEquals(null, escrito.copy(componenteCritico = false).criticoOtroAEnviar)

        val nada = estado(listOf(motor1, bomba1)).copy(componenteCritico = true)
        assertTrue(nada.faltaCritico)
        assertFalse(nada.copy(criticoOtro = "Brida").faltaCritico)

        val vuelta = BorradorCaptura.desdeJson(BorradorCaptura.de(escrito).aJson())!!.aplicarA(CapturaUiState())
        assertEquals("  Válvula de pie ", vuelta.criticoOtro)
    }

    // ---- Crítico escrito: sugerencias de lo escrito antes ----

    @Test
    fun `las sugerencias del critico escrito son las de la disciplina y se filtran con lo que se escribe`() {
        val frecuentes = mapOf(
            "ELECTROMECANICO" to listOf("Válvula de pie", "Brida de succión", "Base del motor", "Válvula cheque", "Acople", "Sello mecánico"),
            "ELECTRICO" to listOf("Breaker")
        )
        val s = estado().copy(criticosFrecuentes = frecuentes)
        // Sin escribir: las cinco primeras de la disciplina, nunca las de otra.
        assertEquals(listOf("Válvula de pie", "Brida de succión", "Base del motor", "Válvula cheque", "Acople"), s.criticosSugeridos)
        // Escribiendo, sin tildes ni mayúsculas.
        assertEquals(listOf("Válvula de pie", "Válvula cheque"), s.copy(criticoOtro = "valvula").criticosSugeridos)
        // Lo que ya quedó escrito igual no se vuelve a ofrecer.
        assertEquals(emptyList<String>(), s.copy(criticoOtro = "válvula de pie").criticosSugeridos)
        // Sin sync todavía: nada.
        assertEquals(emptyList<String>(), estado().criticosSugeridos)
    }
}

