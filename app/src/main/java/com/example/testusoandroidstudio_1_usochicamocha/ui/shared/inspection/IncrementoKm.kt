package com.example.testusoandroidstudio_1_usochicamocha.ui.shared.inspection

/**
 * Kilómetros recorridos desde la última lectura registrada. Sin lectura previa (vehículo creado con
 * km 0) no hay contra qué comparar: 0. Antes se comparaba con 0 y el primer kilometraje real (p. ej.
 * 55.000) se tomaba como un salto excesivo que no dejaba guardar la inspección.
 */
fun incrementoKm(km: Int, kmRegistrado: Int): Int = if (kmRegistrado > 0) km - kmRegistrado else 0
