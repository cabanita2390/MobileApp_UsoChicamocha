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
    ),
    // La etiqueta de un OutlinedTextField se anima de bodyLarge a bodySmall (lerp): las dos tienen que tener el
    // interlineado en la misma unidad, o Compose se cae con «Cannot perform operation for Em and Sp» (pasó en el login,
    // 2026-12-23). Igual que el de Material (12 sp / 16 sp), pero proporcional.
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = (4f / 3f).em,
        letterSpacing = 0.4.sp
    )
)
