package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Texto de varias líneas que no parte una palabra por la mitad («Conjunto Motor-Bom / ba» en un mosaico de un
 * tercio de pantalla, Poco X7 Pro 2026-12-23): si alguna palabra no cabe en su línea, la letra se achica de a poco
 * hasta [tamanoMinimo]; si ni así cabe, se deja como esté. No se dibuja hasta encontrar el tamaño, para que no se
 * vea saltar.
 */
@Composable
fun TextoSinPartir(
    texto: String,
    color: Color,
    fontWeight: FontWeight,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = 3,
    tamanoMinimo: TextUnit = 9.sp
) {
    var tamano by remember(texto, fontSize) { mutableStateOf(fontSize) }
    var listo by remember(texto, fontSize) { mutableStateOf(false) }
    Text(
        texto,
        color = color,
        fontWeight = fontWeight,
        fontSize = tamano,
        lineHeight = 1.2.em,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.drawWithContent { if (listo) drawContent() },
        onTextLayout = { r ->
            if ((r.hasVisualOverflow || parteUnaPalabra(texto, r)) && tamano.value > tamanoMinimo.value) {
                tamano = maxOf(tamano.value * 0.92f, tamanoMinimo.value).sp
            } else {
                listo = true
            }
        }
    )
}

/** Alguna línea termina a mitad de palabra: letra o número a los dos lados del corte. */
internal fun parteUnaPalabra(texto: String, r: TextLayoutResult): Boolean =
    (0 until r.lineCount - 1).any { i -> cortaPalabra(texto, r.getLineEnd(i)) }

/** El corte en [fin] (primer carácter de la línea siguiente) cae dentro de una palabra. */
internal fun cortaPalabra(texto: String, fin: Int): Boolean =
    fin in 1 until texto.length && texto[fin - 1].isLetterOrDigit() && texto[fin].isLetterOrDigit()
