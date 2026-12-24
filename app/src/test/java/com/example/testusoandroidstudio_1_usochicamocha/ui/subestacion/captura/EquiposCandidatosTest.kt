package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Disciplina
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** «¿Cuál …?» con los equipos de otra especialidad (QA 2026-12-21): funciones puras. */
class EquiposCandidatosTest {

    private val motores = ItemIntervenido(100L, "Motores", "ELECTRICO", ItemIntervenido.CONJUNTO)
    private val motoresVarios = motores.copy(variosEquipos = true)
    private val parEM = ItemIntervenido(500L, "Motor y bomba", "ELECTROMECANICO", ItemIntervenido.CONJUNTO, variosEquipos = true, esPar = true)
    private val conjuntos = listOf(motores, parEM)
    private val disciplinas = listOf(
        Disciplina("ELECTRICO", "Eléctrico", "E", 2, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false),
        Disciplina("ELECTROMECANICO", "Electromecánico", "M", 3, true, Disciplina.CONJUNTOS_OBLIGATORIO, true, true, false)
    )

    private val motorA1 = EquipoCatalogo(1L, 10L, parEM.id, "Motor A1", conjuntoIds = listOf(parEM.id), subsistemaNombre = "Línea 1")
    private val motorElectrico = EquipoCatalogo(2L, 10L, motores.id, "Motor 2", conjuntoIds = listOf(motores.id))
    private val compartido = EquipoCatalogo(3L, 10L, motores.id, "Motor 3", conjuntoIds = listOf(motores.id, parEM.id))
    private val otraEstacion = motorA1.copy(id = 4L, estacionId = 99L)
    private val deConjuntoDesconocido = EquipoCatalogo(5L, 10L, 777L, "Tablero X", conjuntoIds = listOf(777L))

    private val todos get() = listOf(motores, parEM)

    @Test
    fun `candidatos son los de la misma estacion que no estan en ningun conjunto de la disciplina`() {
        val todos = listOf(motorA1, motorElectrico, compartido, otraEstacion, deConjuntoDesconocido)
        assertEquals(listOf(motorA1), candidatosDeOtraEspecialidad(todos, 10L, conjuntos, "ELECTRICO"))
        assertEquals(listOf(motorElectrico), candidatosDeOtraEspecialidad(todos, 10L, conjuntos, "ELECTROMECANICO"))
        assertTrue(candidatosDeOtraEspecialidad(todos, null, conjuntos, "ELECTRICO").isEmpty())
    }

    @Test
    fun `las bombas y valvulas de una linea no se ofrecen a otra especialidad`() {
        val bomba = EquipoCatalogo(6L, 10L, parEM.id, "Bomba 1", conjuntoIds = listOf(parEM.id), subsistemaId = 11L, rolPar = EquipoCatalogo.ROL_BOMBA)
        val valvula = bomba.copy(id = 7L, nombre = "Válvula 1", rolPar = EquipoCatalogo.ROL_VALVULA)
        val motor = bomba.copy(id = 8L, nombre = "Motor 1", rolPar = EquipoCatalogo.ROL_MOTOR)
        assertEquals(listOf(motorA1.id, motor.id).sorted(),
            candidatosDeOtraEspecialidad(listOf(motorA1, bomba, valvula, motor), 10L, conjuntos, "ELECTRICO").map { it.id }.sorted())
    }

    @Test
    fun `uno por estacion sin equipo en el conjunto pregunta entre los candidatos con Otro`() {
        val p = preguntaEquipo(motores, emptyList(), listOf(motorA1))!!
        assertEquals(listOf(motorA1), p.opciones)
        assertEquals(setOf(motorA1.id), p.candidatos)
        assertTrue(p.conOtro)
        assertEquals(false, p.varios)
        assertEquals("¿Cuál Motores?", tituloCual(motores, p))
    }

    @Test
    fun `uno por estacion con equipo ya en el conjunto o sin candidatos no pregunta`() {
        assertNull(preguntaEquipo(motores, listOf(motorElectrico), listOf(motorA1)))
        assertNull(preguntaEquipo(motores, emptyList(), emptyList()))
    }

    @Test
    fun `varios por estacion suma candidatos y pregunta aunque haya uno solo si es candidato`() {
        assertNull("Uno solo del conjunto: como antes", preguntaEquipo(motoresVarios, listOf(motorElectrico), emptyList()))
        val soloCandidato = preguntaEquipo(motoresVarios, emptyList(), listOf(motorA1))!!
        assertEquals(listOf(motorA1), soloCandidato.opciones)
        assertTrue(soloCandidato.conOtro && soloCandidato.varios)
        val mezcla = preguntaEquipo(motoresVarios, listOf(motorElectrico), listOf(motorA1))!!
        assertEquals(listOf(motorElectrico, motorA1), mezcla.opciones)
        assertEquals(setOf(motorA1.id), mezcla.candidatos)
        val sinCandidatos = preguntaEquipo(motoresVarios, listOf(motorElectrico, compartido), emptyList())!!
        assertEquals(false, sinCandidatos.conOtro)
    }

    @Test
    fun `el par no cambia`() {
        assertNull(preguntaEquipo(parEM, listOf(motorA1), listOf(motorElectrico)))
        val dos = preguntaEquipo(parEM, listOf(motorA1, compartido), listOf(motorElectrico))!!
        assertEquals(listOf(motorA1, compartido), dos.opciones)
        assertTrue(dos.candidatos.isEmpty())
    }

    @Test
    fun `la pista dice la especialidad del equipo`() {
        assertEquals("ya está en Electromecánico", pistaEspecialidad(motorA1, conjuntos, disciplinas))
        // Con tipo solo se ofrece donde su tipo aplica: es el mismo motor, sin pista.
        assertNull(pistaEspecialidad(motorA1.copy(tipoEquipoId = 7L), conjuntos, disciplinas))
        assertNull(pistaEspecialidad(deConjuntoDesconocido, conjuntos, disciplinas))
    }
    @Test
    fun `un candidato con tipo solo sale si su tipo aplica al conjunto`() {
        val motorConTipo = motorA1.copy(tipoEquipoId = 3L)
        val valvula = EquipoCatalogo(9L, 10L, parEM.id, "Válvula mariposa", conjuntoIds = listOf(parEM.id), tipoEquipoId = 5L)
        val sinTipo = motorA1.copy(id = 10L, nombre = "Motor viejo")
        val candidatos = listOf(motorConTipo, valvula, sinTipo)
        // «Motores» ya tiene filas del tipo 3 (sus motores lo usan): sale el motor; la válvula (tipo 5) no.
        val conFilas = motores.copy(filas = listOf(ElementoDeConjunto(1L, "Rodamientos", tipoEquipoId = 3L), ElementoDeConjunto(2L, "Bornera")))
        assertEquals(listOf(motorConTipo, sinTipo), candidatosParaConjunto(candidatos, conFilas, todos))
        // Un conjunto nuevo, sin filas de tipos: solo los que no tienen tipo (como antes).
        assertEquals(listOf(sinTipo), candidatosParaConjunto(candidatos, motores, todos))
        // El tipo por defecto del conjunto también cuenta.
        assertEquals(listOf(valvula, sinTipo), candidatosParaConjunto(candidatos, motores.copy(tipoEquipoId = 5L), todos))
    }

    /** Holanda, 2026-12-24: en «Válvulas» salían el Transformador y los gabinetes de Eléctrico, que no tienen tipo. */
    @Test
    fun `un candidato sin tipo solo sale si es de la misma clase que el conjunto`() {
        val transformadores = motores.copy(id = 70L, nombre = "Transformador", icono = "TRANSFORMADOR")
        val valvulas = motores.copy(id = 71L, nombre = "Válvulas", disciplina = "ELECTROMECANICO", icono = "VALVULA")
        val otros = listOf(transformadores, valvulas, motores)
        val transformador = EquipoCatalogo(11L, 10L, 70L, "Transformador", conjuntoIds = listOf(70L))
        val motorViejo = EquipoCatalogo(12L, 10L, motores.id, "Motor eléctrico 1", conjuntoIds = listOf(motores.id))
        val porPapel = EquipoCatalogo(13L, 10L, parEM.id, "WEG 200", conjuntoIds = listOf(parEM.id), rolPar = EquipoCatalogo.ROL_MOTOR)
        val candidatos = listOf(transformador, motorViejo, porPapel)
        assertEquals(emptyList<EquipoCatalogo>(), candidatosParaConjunto(candidatos, valvulas, otros))
        assertEquals(listOf(motorViejo, porPapel), candidatosParaConjunto(candidatos, motores, otros))
        // Mismo ícono en otra especialidad: puede ser la misma máquina.
        val transformadorEM = transformadores.copy(id = 72L, nombre = "Trafo", disciplina = "ELECTROMECANICO")
        assertEquals(listOf(transformador), candidatosParaConjunto(candidatos, transformadorEM, otros + transformadorEM))
    }

    @Test
    fun `un conjunto nuevo sin candidatos que apliquen no pregunta cual`() {
        val valvula = EquipoCatalogo(9L, 10L, parEM.id, "Válvula mariposa", conjuntoIds = listOf(parEM.id), tipoEquipoId = 5L)
        assertNull(preguntaEquipo(motores, emptyList(), candidatosParaConjunto(listOf(valvula), motores, todos)))
    }
}
