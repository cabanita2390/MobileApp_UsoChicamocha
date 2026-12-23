package com.example.testusoandroidstudio_1_usochicamocha.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        // Proporcional al tamaño (a 16 sp sigue dando 24 sp): fijo en 24 sp, todo texto de 11–13 sp lo heredaba y se
        // veía con renglones muy separados (prueba en un Poco X7 Pro 2026-12-23).
        lineHeight = 1.5.em,
        letterSpacing = 0.5.sp
    )
)
