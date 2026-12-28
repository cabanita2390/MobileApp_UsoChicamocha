package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.ElementoDeConjuntoDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EquipoDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.ItemCatalogoDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.MedidaDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.elementosCache
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El tipo de equipo como plantilla (backend V74): lo que se le pregunta a cada equipo en un conjunto sale de las
 * su tipo, sin los componentes que no tiene, o de lo propio del conjunto si no tiene tipo (igual que CatalogoElementos.paraEquipo).
 */
class PlantillaCapturaTest {

    // Conjunto «Motores»: «Bornera» propia; «Rodamientos» propia y también del tipo 3 (componente 31); «Ventilador»
    // solo del tipo 3 (componente 32); «Devanado» solo del tipo 4 (componente 41).
    private val bornera = ElementoDeConjunto(1L, "Bornera")
    private val rodPropio = ElementoDeConjunto(2L, "Rodamientos", medidas = emptyList())
    private val tempTipo3 = MedidaCatalogo(id = 90L, nombre = "Temperatura", tipo = MedidaCatalogo.NUMERO)
    private val rodTipo3 = ElementoDeConjunto(2L, "Rodamientos", medidas = listOf(tempTipo3), tipoEquipoId = 3L, tipoComponenteId = 31L)
    private val ventTipo3 = ElementoDeConjunto(5L, "Ventilador", tipoEquipoId = 3L, tipoComponenteId = 32L)
    private val devTipo4 = ElementoDeConjunto(6L, "Devanado", tipoEquipoId = 4L, tipoComponenteId = 41L)
    private val filas = listOf(bornera, rodPropio, rodTipo3, ventTipo3, devTipo4)

    // ---- La regla ----

    @Test
    fun `un equipo sin tipo ve solo lo propio del conjunto`() {
        assertEquals(listOf(bornera, rodPropio), filasParaEquipo(filas, Plantilla(null)))
        assertEquals(listOf(bornera, rodPropio), filasParaEquipo(filas, null))
    }

    @Test
    fun `un equipo con tipo ve solo lo de su tipo, no lo del conjunto`() {
        assertEquals(listOf(rodTipo3, ventTipo3), filasParaEquipo(filas, Plantilla(3L)))
        assertEquals(listOf(devTipo4), filasParaEquipo(filas, Plantilla(4L)))
        // Un tipo sin nada en este conjunto (solo es de otra disciplina): lo del conjunto.
        assertEquals(listOf(bornera, rodPropio), filasParaEquipo(filas, Plantilla(99L)))
    }

    @Test
    fun `un componente quitado no se pregunta y no hace volver el del conjunto`() {
        assertEquals(listOf(rodTipo3), filasParaEquipo(filas, Plantilla(3L, setOf(32L))))
        assertEquals(listOf(ventTipo3), filasParaEquipo(filas, Plantilla(3L, setOf(31L))))
        assertTrue(filasParaEquipo(filas, Plantilla(3L, setOf(31L, 32L))).isEmpty())
    }

    @Test
    fun `lo de paso propio y la pieza unica del conjunto se siguen preguntando a un equipo con tipo`() {
        val alineacion = ElementoDeConjunto(8L, "Alineación láser", pasoPropio = true)
        val acoplamiento = ElementoDeConjunto(9L, "Acoplamiento", piezaUnica = true)
        assertEquals(listOf(rodTipo3, ventTipo3, alineacion, acoplamiento), filasParaEquipo(filas + alineacion + acoplamiento, Plantilla(3L)))
    }

    @Test
    fun `en un par lo del conjunto se reparte sin repetir lo que trae el tipo`() {
        val rodamientos = ElementoDeConjunto(610L, "Rodamientos", destino = ElementoDeConjunto.AMBOS)
        val empaque = ElementoDeConjunto(611L, "Empaque", destino = ElementoDeConjunto.AMBOS)
        val sello = ElementoDeConjunto(612L, "Sello mecánico", destino = ElementoDeConjunto.BOMBA)
        val deLinea = listOf(rodamientos, empaque, sello, rodMotorTipo)
        val motor = Plantilla(3L, rol = ElementoDeConjunto.MOTOR)
        val bomba = Plantilla(null, rol = ElementoDeConjunto.BOMBA)
        assertEquals(listOf(empaque, rodMotorTipo), filasParaEquipo(deLinea, motor, esPar = true))
        assertEquals(listOf(rodamientos, empaque, sello), filasParaEquipo(deLinea, bomba, esPar = true))
        // En la línea «Rodamientos» queda solo para la bomba: el tipo del motor ya trae los suyos.
        assertEquals(
            listOf(rodamientos.copy(nombre = "Rodamientos de la bomba", destino = ElementoDeConjunto.BOMBA), empaque, sello, rodMotorTipo),
            filasParaEquipos(deLinea, listOf(motor, bomba), esPar = true)
        )
    }

    @Test
    fun `en una linea se une lo del motor y lo de la bomba sin repetir y en el orden del conjunto`() {
        val union = filasParaEquipos(filas, listOf(Plantilla(4L), Plantilla(3L)))
        assertEquals(listOf(rodTipo3, ventTipo3, devTipo4), union)
        // «Rodamientos»: propia para el que no tiene tipo y del tipo para el otro: queda la del tipo, en su lugar.
        assertEquals(listOf(bornera, rodTipo3, ventTipo3), filasParaEquipos(filas, listOf(Plantilla(null), Plantilla(3L))))
    }

    @Test
    fun `sin filas de tipos el conjunto queda igual`() {
        val c = ItemIntervenido(7L, "Motores", "ELECTRICO", ItemIntervenido.CONJUNTO, elementos = listOf(bornera, rodPropio))
        assertEquals(c, c.paraPlantillas(listOf(Plantilla(3L))))
    }

    @Test
    fun `buscar una fila suelta prefiere la del tipo del equipo, luego la propia, luego cualquiera`() {
        val c = ItemIntervenido(7L, "Motores", "ELECTRICO", ItemIntervenido.CONJUNTO, elementos = listOf(bornera, rodPropio), filas = filas)
        assertEquals(rodTipo3, c.filaPara(2L, Plantilla(3L)))
        assertEquals(rodPropio, c.filaPara(2L, Plantilla(4L)))
        assertEquals(rodPropio, c.filaPara(2L))
        assertEquals(devTipo4, c.filaPara(6L))
        assertNull(c.filaPara(99L))
        assertTrue(c.tieneElemento(6L))
        assertFalse(c.tieneElemento(99L))
    }

    // ---- En la captura ----

    private val el = Disciplina(
        "ELECTRICO", "Eléctrico", "E", 2, true, Disciplina.CONJUNTOS_OBLIGATORIO,
        usaElementos = true, usaEquipos = true, usaControles = false, usaRepuestos = true, usaCriticos = false, usaEstado = true
    )

    private fun motores(varios: Boolean, tipoPorDefecto: Long? = null) = ItemIntervenido(
        id = 7L, nombre = "Motores", disciplina = "ELECTRICO", tipo = ItemIntervenido.CONJUNTO,
        elementos = listOf(bornera, rodPropio), filas = filas, variosEquipos = varios, tipoEquipoId = tipoPorDefecto
    )

    private fun motor(id: Long, tipo: Long?, quitados: Set<Long> = emptySet()) = EquipoCatalogo(
        id = id, estacionId = 10L, conjuntoId = 7L, nombre = "Motor $id", orden = id.toInt(), conjuntoIds = listOf(7L),
        tipoEquipoId = tipo, componentesQuitados = quitados
    )

    private fun estado(conjunto: ItemIntervenido, equipos: List<EquipoCatalogo>) = CapturaUiState(
        estacionId = 10L,
        disciplinaSeleccionada = "ELECTRICO",
        disciplinas = listOf(el),
        itemsIntervenidos = listOf(conjunto),
        equipos = equipos,
        conjuntosSeleccionados = setOf(7L)
    )

    @Test
    fun `un conjunto de un solo equipo pregunta lo de la plantilla de ese equipo`() {
        val s = estado(motores(varios = false), listOf(motor(31L, 3L, setOf(32L))))
        val g = s.gruposElementos.single()
        assertEquals(31L, g.equipoId)
        assertEquals(listOf(2L), g.elementos.map { it.id })
        assertEquals("las medidas son las de la fila del tipo", listOf(tempTipo3), s.medidasDe(g.marca(2L)))
        // El estado se pide de todo lo que se le pregunta a ese equipo.
        assertEquals(listOf(g.marca(2L)), s.marcasPorCalificar)
    }

    @Test
    fun `con varios equipos cada grupo pregunta lo de su equipo`() {
        val s = estado(motores(varios = true), listOf(motor(31L, 3L), motor(32L, 4L), motor(33L, null)))
            .copy(equiposElegidos = mapOf(7L to setOf(31L, 32L, 33L)))
        val porEquipo = s.gruposElementos.associate { it.equipoId to it.elementos.map { e -> e.id } }
        assertEquals(listOf(2L, 5L), porEquipo[31L])
        assertEquals(listOf(6L), porEquipo[32L])
        assertEquals(listOf(1L, 2L), porEquipo[33L])
    }

    @Test
    fun `sin equipo en la estacion, lo del tipo por defecto del conjunto, con el que nace el equipo`() {
        val g = estado(motores(varios = false, tipoPorDefecto = 4L), emptyList()).gruposElementos.single()
        assertNull(g.equipoId)
        assertEquals(listOf(6L), g.elementos.map { it.id })
        // Sin tipo por defecto, lo propio.
        assertEquals(listOf(1L, 2L), estado(motores(varios = false), emptyList()).gruposElementos.single().elementos.map { it.id })
    }

    @Test
    fun `lo marcado de un elemento del tipo se envia con su equipo como siempre`() {
        val s0 = estado(motores(varios = false), listOf(motor(31L, 3L)))
        val g = s0.gruposElementos.single()
        val s = s0.copy(elementosMarcados = setOf(g.marca(5L)), estados = mapOf(g.marca(2L) to "BUENO", g.marca(5L) to "MALO"))
        val enviado = s.elementosAEnviar.first { it.intervenido == true }
        assertEquals(7L, enviado.conjuntoId)
        assertEquals(5L, enviado.elementoId)
        assertEquals(31L, enviado.equipoId)
        assertTrue(s.marcasSinEstado.isEmpty())
    }

    // ---- Par motor-bomba ----

    private val rodMotorTipo = ElementoDeConjunto(601L, "Rodamientos del motor", destino = ElementoDeConjunto.MOTOR, tipoEquipoId = 3L, tipoComponenteId = 31L)
    private val selloBombaTipo = ElementoDeConjunto(602L, "Sello mecánico de la bomba", destino = ElementoDeConjunto.BOMBA, tipoEquipoId = 8L, tipoComponenteId = 81L)
    private val acople = ElementoDeConjunto(603L, "Acople")
    private val par = ItemIntervenido(
        id = 500L, nombre = "Motor-bomba", disciplina = "ELECTRICO", tipo = ItemIntervenido.CONJUNTO,
        elementos = listOf(acople), filas = listOf(rodMotorTipo, selloBombaTipo, acople),
        variosEquipos = true, llevaHoras = true, esPar = true
    )

    private fun deLinea(id: Long, rol: String, tipo: Long?) = EquipoCatalogo(
        id = id, estacionId = 10L, conjuntoId = 500L, nombre = "$rol $id", orden = id.toInt(), conjuntoIds = listOf(500L),
        subsistemaId = 11L, subsistemaNombre = "Línea 1", rolPar = rol, tipoEquipoId = tipo
    )

    private fun estadoPar(parte: String, equipos: List<EquipoCatalogo> = listOf(deLinea(1L, EquipoCatalogo.ROL_MOTOR, 3L), deLinea(2L, EquipoCatalogo.ROL_BOMBA, 8L))) =
        estado(par, equipos).copy(conjuntosSeleccionados = setOf(500L), partesLinea = mapOf((500L to 11L) to parte))

    @Test
    fun `una linea pregunta lo propio mas lo del tipo del motor y lo del tipo de la bomba`() {
        val g = estadoPar(ElementoDeConjunto.AMBOS).gruposElementos.single()
        assertEquals(listOf(601L, 602L, 603L), g.elementos.map { it.id })
        // Solo la bomba: lo del motor no se marca ni se califica.
        val soloBomba = estadoPar(ElementoDeConjunto.BOMBA).gruposElementos.single()
        assertEquals(listOf(602L, 603L), soloBomba.elementos.map { it.id })
        assertEquals(listOf(602L, 603L), soloBomba.elementosPorCalificar.map { it.id })
    }

    @Test
    fun `al cambiar a Bomba se quita lo marcado del tipo del motor`() {
        val s0 = estadoPar(ElementoDeConjunto.AMBOS)
        val g = s0.gruposElementos.single()
        val s = s0.copy(elementosMarcados = setOf(g.marca(601L), g.marca(602L)), estados = mapOf(g.marca(601L) to "BUENO"))
        val n = conParteDeLinea(s, 500L, 11L, ElementoDeConjunto.BOMBA)
        assertEquals(setOf(g.marca(602L)), n.elementosMarcados)
        assertTrue(n.estados.isEmpty())
    }

    @Test
    fun `la linea nueva pregunta lo de los tipos por defecto del motor y de la bomba del conjunto`() {
        fun nueva(c: ItemIntervenido, parte: String) = estado(c, emptyList())
            .copy(conjuntosSeleccionados = setOf(500L), partesLinea = mapOf((500L to LINEA_NUEVA) to parte))
        // Sin tipos por defecto: solo lo propio.
        assertEquals(listOf(603L), nueva(par, ElementoDeConjunto.AMBOS).gruposElementos.single().elementos.map { it.id })
        // Con los dos: lo del tipo del motor (3), lo del de la bomba (8) y lo propio; con «Bomba», lo de la bomba.
        val conTipos = par.copy(tipoEquipoId = 3L, tipoEquipoBombaId = 8L)
        assertEquals(listOf(601L, 602L, 603L), nueva(conTipos, ElementoDeConjunto.AMBOS).gruposElementos.single().elementos.map { it.id })
        assertEquals(listOf(602L, 603L), nueva(conTipos, ElementoDeConjunto.BOMBA).gruposElementos.single().elementos.map { it.id })
        // Solo el del motor.
        assertEquals(listOf(601L, 603L), nueva(par.copy(tipoEquipoId = 3L), ElementoDeConjunto.AMBOS).gruposElementos.single().elementos.map { it.id })
    }

    // ---- Del servidor a la caché ----

    @Test
    fun `el catalogo guarda cada fila con su tipo, 0 las propias, y el conjunto su tipo por defecto`() {
        val dto = ItemCatalogoDto(
            id = 7L, nombre = "Motores", disciplina = "ELECTRICO", tipoEquipoId = 4L,
            elementos = listOf(
                ElementoDeConjuntoDto(2L, "Rodamientos"),
                ElementoDeConjuntoDto(2L, "Rodamientos", tipoEquipoId = 3L, tipoComponenteId = 31L,
                    medidas = listOf(MedidaDto(90L, "Temperatura", "NUMERO")))
            )
        )
        val cache = dto.elementosCache()
        assertEquals(listOf(0L, 3L), cache.map { it.tipoEquipoId })
        assertEquals(listOf(null, 31L), cache.map { it.tipoComponenteId })
        assertEquals(listOf(0, 1), cache.map { it.orden })
        assertEquals(4L, dto.toEntity(ItemIntervenido.CONJUNTO).tipoEquipoId)
        val parDto = dto.copy(esPar = true, tipoEquipoId = 3L, tipoEquipoBombaId = 8L).toEntity(ItemIntervenido.CONJUNTO).toDomain()
        assertEquals(3L, parDto.tipoEquipoId)
        assertEquals(8L, parDto.tipoEquipoBombaId)
    }

    @Test
    fun `el equipo guarda su tipo y los componentes que no tiene`() {
        val e = EquipoDto(id = 31L, estacionId = 10L, conjuntoId = 7L, nombre = "Motor 1", tipoEquipoId = 3L, componentesQuitados = listOf(32L, 31L))
            .toEntity()
        assertEquals("31,32", e.componentesQuitados)
        val d = e.toDomain()
        assertEquals(3L, d.tipoEquipoId)
        assertEquals(setOf(31L, 32L), d.componentesQuitados)
        // Un backend anterior no manda nada: sin tipo y sin quitados.
        val viejo = EquipoDto(id = 31L, estacionId = 10L, conjuntoId = 7L, nombre = "Motor 1").toEntity().toDomain()
        assertNull(viejo.tipoEquipoId)
        assertTrue(viejo.componentesQuitados.isEmpty())
    }

    // ---- Piezas solo de un equipo (backend V78) ----

    private val varMotor1 = ElementoDeConjunto(7L, "Variador", tipoComponenteId = 501L, equipoId = 31L)
    private val varMotor2 = ElementoDeConjunto(7L, "Variador", tipoComponenteId = 502L, equipoId = 32L)

    @Test
    fun `la pieza de un equipo solo la ve el y no cambia de donde sale lo demas`() {
        val todas = filas + varMotor1 + varMotor2
        assertEquals(listOf(rodTipo3, ventTipo3, varMotor1), filasParaEquipo(todas, Plantilla(3L, equipoId = 31L)))
        assertEquals(listOf(rodTipo3, ventTipo3), filasParaEquipo(todas, Plantilla(3L, equipoId = 33L)))
        assertEquals("sin tipo: lo del conjunto más lo suyo", listOf(bornera, rodPropio, varMotor2), filasParaEquipo(todas, Plantilla(null, equipoId = 32L)))
        assertEquals("sin equipo no sale ninguna", listOf(bornera, rodPropio), filasParaEquipo(todas, null))
    }

    @Test
    fun `si el tipo o el conjunto traen una con el mismo nombre queda la del equipo`() {
        val ventSuyo = ElementoDeConjunto(5L, "Ventilador", equipoId = 31L)
        val borneraSuya = ElementoDeConjunto(1L, "Bornera", equipoId = 31L)
        assertEquals(listOf(rodTipo3, ventSuyo), filasParaEquipo(filas + ventSuyo, Plantilla(3L, equipoId = 31L)))
        assertEquals(listOf(rodPropio, borneraSuya), filasParaEquipo(filas + borneraSuya, Plantilla(null, equipoId = 31L)))
    }

    @Test
    fun `en una linea la pieza del motor sale una vez con su destino`() {
        val encoder = ElementoDeConjunto(620L, "Encoder del motor", destino = ElementoDeConjunto.MOTOR, equipoId = 31L)
        val r = filasParaEquipos(listOf(rodMotorTipo, encoder), listOf(Plantilla(3L, rol = ElementoDeConjunto.MOTOR, equipoId = 31L),
            Plantilla(null, rol = ElementoDeConjunto.BOMBA, equipoId = 41L)), esPar = true)
        assertEquals(listOf(rodMotorTipo, encoder), r)
    }

    @Test
    fun `al buscar un elemento vale la fila de su equipo y nunca la de otro`() {
        val conjunto = ItemIntervenido(id = 7L, nombre = "Motores", tipo = ItemIntervenido.CONJUNTO, disciplina = "ELECTRICO", elementos = listOf(bornera, rodPropio),
            filas = filas + varMotor1 + varMotor2)
        assertEquals(varMotor2, conjunto.filaPara(7L, Plantilla(3L, equipoId = 32L)))
        assertNull(conjunto.filaPara(7L, Plantilla(3L, equipoId = 33L)))
        assertEquals(7L, conjunto.filaPara(7L)?.id)
    }

    @Test
    fun `la pieza llega del servidor a la cache con su equipo`() {
        val dto = ItemCatalogoDto(id = 7L, nombre = "Motores", disciplina = "ELECTRICO", elementos = listOf(
            ElementoDeConjuntoDto(id = 7L, nombre = "Variador", tipoComponenteId = 501L, equipoId = 31L), ElementoDeConjuntoDto(id = 1L, nombre = "Bornera")))
        assertEquals(listOf(31L, 0L), dto.elementosCache().map { it.equipoId })
    }
}
