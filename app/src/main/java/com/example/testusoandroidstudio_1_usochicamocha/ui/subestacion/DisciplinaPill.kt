package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion

import androidx.compose.runtime.Composable
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.EstadoPill
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.coloresDisciplina

/**
 * Píldora con la disciplina de una cita, para distinguirlas cuando se ven varias. El color sale de su
 * lugar en la lista del backend (ver [coloresDisciplina]), no de su código.
 */
@Composable
fun DisciplinaPill(codigo: String) {
    val c = coloresDisciplina(codigo)
    EstadoPill(nombreDisciplina(codigo), c.fondo, c.texto)
}
