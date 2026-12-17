package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoOtro
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        conjuntosSeleccionados = setOf(500L)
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
    fun `sin lineas armadas el conjunto de par se marca como uno normal`() {
        val sueltos = listOf(motor1.copy(rolPar = null, subsistemaId = null), bomba1.copy(rolPar = null, subsistemaId = null))
        val s = estado(sueltos)
        assertFalse(s.esParConLineas(par))
        assertTrue(s.preguntaCual(par))
    }

    @Test
    fun `lo marcado en dos lineas se envia una vez por linea y el repuesto lleva su linea`() {
        val enLinea1 = MarcaElemento(500L, 601L, subsistemaId = 11L)
        val enLinea2 = MarcaElemento(500L, 601L, subsistemaId = 12L)
        val s = estado().copy(
            lineasElegidas = mapOf(500L to setOf(11L, 12L)),
            elementosMarcados = setOf(enLinea1, enLinea2),
            cambioRepuestos = true,
            repuestosElegidos = mapOf(enLinea2 to listOf(EleccionRepuesto(completo = true)))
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
            listOf(ElementoOtro(500L, "Brida", destino = ElementoDeConjunto.BOMBA, subsistemaId = 11L)),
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
        val completo = conM2.copy(estadosOtro = mapOf(500L to ESTADO_BUENO))
        assertFalse(completo.faltaEstado)
        assertEquals(listOf(ESTADO_BUENO, ESTADO_REGULAR), completo.elementosAEnviar.map { it.estado })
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

