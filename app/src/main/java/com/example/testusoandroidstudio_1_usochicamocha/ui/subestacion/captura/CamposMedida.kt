package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes

/**
 * Las medidas de un elemento marcado (D13), debajo de él en «¿Qué elementos revisaste?»: número con su
 * unidad, Sí / No u opciones. Todas opcionales; un número que no cuadra se pone en rojo y el botón no deja
 * seguir hasta corregirlo o borrarlo.
 */
@Composable
internal fun CamposMedidas(
    titulo: String,
    marca: MarcaElemento,
    medidas: List<MedidaCatalogo>,
    uiState: CapturaUiState,
    viewModel: CapturaViewModel
) {
    val forma = RoundedCornerShape(13.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Color.White)
            .border(1.5.dp, SubestacionColors.PurpleBorderLight, forma)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "$titulo · medidas opcionales",
            color = SubestacionColors.TextSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp
        )
        medidas.forEachIndexed { i, m ->
            // Grupo («Antes de alinear», backend V61): su título va antes de la primera medida del grupo.
            if (m.grupo != null && m.grupo != medidas.getOrNull(i - 1)?.grupo) {
                Text(
                    m.grupo, color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                    modifier = Modifier.padding(top = if (i == 0) 0.dp else 4.dp)
                )
            }
            val escrito = uiState.medidasEscritas[marca]?.get(m.id).orEmpty()
            when (m.tipo) {
                MedidaCatalogo.NUMERO -> CampoNumero(m, escrito, uiState.lecturaMedida(marca, m)) { viewModel.onMedidaChange(marca, m.id, it) }
                MedidaCatalogo.SI_NO -> Opciones(
                    m.nombre, listOf(MedidaCatalogo.SI to "Sí", MedidaCatalogo.NO to "No"), escrito, columnas = 2
                ) { viewModel.onMedidaOpcion(marca, m.id, it) }
                MedidaCatalogo.OPCION -> Opciones(m.nombre, m.opciones.map { it to it }, escrito, columnas = 2) {
                    viewModel.onMedidaOpcion(marca, m.id, it)
                }
            }
        }
    }
}

/** Número con su unidad. Con negativos permitidos se usa el teclado completo: el numérico no siempre trae el «-». */
@Composable
private fun CampoNumero(m: MedidaCatalogo, valor: String, lectura: LecturaMedida, onChange: (String) -> Unit) {
    val error = (lectura as? LecturaMedida.Invalida)?.aviso
    // Fuera del rango: se guarda igual, solo avisa (ámbar, no rojo).
    val advertencia = (lectura as? LecturaMedida.Valida)?.aviso
    val aviso = error ?: advertencia
    val colorAviso = if (error != null) SubestacionColors.Red else SubestacionColors.Amber
    val admiteNegativos = m.minimo == null || m.minimo.signum() < 0
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(m.nombre, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        OutlinedTextField(
            value = valor,
            onValueChange = onChange,
            placeholder = { Text(textoRango(m)?.let { "Ej. dentro de $it" } ?: "Escribe el número") },
            suffix = m.unidad?.let { u -> { Text(u, color = SubestacionColors.TextTertiary) } },
            isError = error != null,
            supportingText = aviso?.let { a -> { Text(a, color = colorAviso, fontWeight = FontWeight.SemiBold) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = when {
                    admiteNegativos -> KeyboardType.Text
                    m.entero -> KeyboardType.Number
                    else -> KeyboardType.Decimal
                }
            ),
            shape = SubestacionShapes.Input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (advertencia != null) SubestacionColors.Amber else SubestacionColors.Purple,
                unfocusedBorderColor = if (advertencia != null) SubestacionColors.Amber else SubestacionColors.PurpleBorder,
                errorBorderColor = SubestacionColors.Red
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Sí / No u opciones como botones: una sola; tocar la elegida la quita. */
@Composable
private fun Opciones(titulo: String, opciones: List<Pair<String, String>>, elegido: String, columnas: Int, onClick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        opciones.chunked(columnas).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { (valor, texto) ->
                    val on = valor == elegido
                    val forma = RoundedCornerShape(12.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(forma)
                            .background(if (on) SubestacionColors.Purple else Color.White)
                            .border(2.dp, if (on) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
                            .clickable { onClick(valor) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            texto, color = if (on) Color.White else SubestacionColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
