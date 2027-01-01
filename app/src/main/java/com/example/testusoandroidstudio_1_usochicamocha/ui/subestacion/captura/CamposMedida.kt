package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.TextoSinPartir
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
                MedidaCatalogo.OPCION -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Tres opciones van en una sola fila; con otra cantidad, de a dos.
                    Opciones(m.nombre, m.opciones.map { it to it }, escrito, columnas = if (m.opciones.size == 3) 3 else 2) {
                        viewModel.onMedidaOpcion(marca, m.id, it)
                    }
                    ayudaDeOpcion(escrito)?.let { AyudaOpcion(it, alerta = fueraDeTolerancia(escrito)) }
                }
            }
        }
    }
}

/** Lo que hay que tener en cuenta con la opción elegida. */
@Composable
private fun AyudaOpcion(texto: String, alerta: Boolean) {
    val forma = RoundedCornerShape(12.dp)
    Text(
        texto, color = if (alerta) SubestacionColors.Red else SubestacionColors.TextSecondary,
        fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp,
        modifier = Modifier.fillMaxWidth().clip(forma)
            .background(if (alerta) SubestacionColors.RedBg else SubestacionColors.PurpleTint)
            .border(1.5.dp, if (alerta) SubestacionColors.RedBorder else SubestacionColors.PurpleBorder, forma)
            .padding(12.dp, 9.dp)
    )
}

/** Número con su unidad. Con negativos permitidos lleva al lado el botón «±»: el teclado numérico no siempre trae el «-». */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CampoNumero(m: MedidaCatalogo, valor: String, lectura: LecturaMedida, onChange: (String) -> Unit) {
    val error = (lectura as? LecturaMedida.Invalida)?.aviso
    // Fuera del rango: se guarda igual, solo avisa (ámbar, no rojo).
    val advertencia = (lectura as? LecturaMedida.Valida)?.aviso
    val aviso = error ?: advertencia
    val colorAviso = if (error != null) SubestacionColors.Red else SubestacionColors.Amber
    val admiteNegativos = m.minimo == null || m.minimo.signum() < 0
    // Con «±» el cursor va al final: si no, quedaría antes del último dígito y lo que se siga escribiendo cambiaría la medida.
    var campo by remember { mutableStateOf(TextFieldValue(valor, TextRange(valor.length))) }
    // «Siguiente» del teclado pasa a la próxima casilla y la deja a la vista: el teclado tapaba las de «Después de
    // alinear» (QA 2026-12-21, 3.ª ronda). Se espera a que el teclado termine de abrir para no quedar debajo.
    val focusManager = LocalFocusManager.current
    val alaVista = remember { BringIntoViewRequester() }
    // Mientras tenga el foco se vuelve a traer a la vista cada vez que el teclado cambia de alto (QA 2026-12-21, 4.ª
    // ronda): con un retraso fijo, en teléfonos lentos el teclado terminaba de abrir después y tapaba la casilla
    // (pasaba en el paso de la alineación, donde las casillas de «Después de alinear» quedan al final).
    var enfocado by remember { mutableStateOf(false) }
    val altoTeclado = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(enfocado, altoTeclado) {
        if (enfocado) {
            delay(if (altoTeclado == 0) 350 else 80)
            alaVista.bringIntoView()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(m.nombre, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        // El rango va aquí y no en el placeholder: «Ej. dentro de -10 a 10 mm» se partía en dos líneas y dejaba la
        // unidad en medio de la casilla (prueba en un Poco X7 Pro 2026-12-23).
        textoRango(m)?.let { rango ->
            Text("Rango: $rango", color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = campo.copy(text = valor),
                onValueChange = {
                    campo = it
                    if (it.text != valor) onChange(it.text)
                },
                placeholder = { Text("Número", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                suffix = m.unidad?.let { u -> { Text(u, color = SubestacionColors.TextTertiary, maxLines = 1) } },
                isError = error != null,
                supportingText = aviso?.let { a -> { Text(a, color = colorAviso, fontWeight = FontWeight.SemiBold) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = when {
                        m.entero -> KeyboardType.Number
                        else -> KeyboardType.Decimal
                    },
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = {
                    // La última casilla: cierra el teclado.
                    if (!focusManager.moveFocus(FocusDirection.Down)) focusManager.clearFocus()
                }),
                shape = SubestacionShapes.Input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (advertencia != null) SubestacionColors.Amber else SubestacionColors.Purple,
                    unfocusedBorderColor = if (advertencia != null) SubestacionColors.Amber else SubestacionColors.PurpleBorder,
                    errorBorderColor = SubestacionColors.Red
                ),
                modifier = Modifier.weight(1f)
                    .bringIntoViewRequester(alaVista)
                    .onFocusChanged { f -> enfocado = f.isFocused }
            )
            if (admiteNegativos) {
                Box(
                    Modifier.size(56.dp).clip(SubestacionShapes.Input).background(SubestacionColors.PurpleSurface)
                        .clickable(onClickLabel = "Cambiar el signo") {
                            val nuevo = cambiarSigno(valor)
                            campo = TextFieldValue(nuevo, TextRange(nuevo.length))
                            onChange(nuevo)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("±", color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }
            }
        }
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
                            .padding(horizontal = if (columnas > 2) 4.dp else 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextoSinPartir(
                            texto, color = if (on) Color.White else SubestacionColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold, fontSize = if (columnas > 2) 12.sp else 13.sp, textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
