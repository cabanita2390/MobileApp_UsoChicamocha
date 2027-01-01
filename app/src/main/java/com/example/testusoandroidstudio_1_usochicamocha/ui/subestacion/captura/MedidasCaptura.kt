package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MedidaCatalogo
import java.math.BigDecimal

/*
 * Medidas de los elementos (D13, backend V59): lo que se mide al marcar un elemento (alineación láser,
 * cordón…). Qué se mide, en qué unidad, con qué rango y qué opciones lo define Configuración en la web;
 * aquí solo se valida y se normaliza igual que el backend (CatalogoMedidas.normalizar). Todas opcionales:
 * vacío es «no se midió». Funciones puras, para probarlas sin la pantalla.
 */

/**
 * Lo escrito en una medida: vacío (no se midió), un valor listo para enviar, o lo que no cuadra. Un número fuera
 * del rango es válido con [Valida.aviso]: se envía y se guarda igual, el rango solo avisa (QA 2026-12-17).
 */
sealed class LecturaMedida {
    object Vacia : LecturaMedida()
    data class Valida(val valor: String, val aviso: String? = null) : LecturaMedida()
    data class Invalida(val aviso: String) : LecturaMedida()
}

/** Largo máximo de lo que se escribe en una medida numérica (el backend guarda hasta 50). */
internal const val LARGO_MAXIMO_MEDIDA = 12

/**
 * Lo que deja escribir el campo numérico: dígitos, una coma o un punto y el signo menos al principio
 * (la desalineación admite negativos). El teclado en español pone coma: vale igual que el punto.
 */
internal fun limpiarNumeroMedida(texto: String): String {
    val sb = StringBuilder()
    var separador = false
    texto.forEach { c ->
        when {
            c.isDigit() -> sb.append(c)
            (c == ',' || c == '.') && !separador -> { sb.append(c); separador = true }
            c == '-' && sb.isEmpty() -> sb.append(c)
        }
    }
    return sb.toString().take(LARGO_MAXIMO_MEDIDA)
}

/** Botón «±»: pone o quita el menos de lo escrito (vacío sigue vacío). El teclado numérico no siempre trae el «-». */
internal fun cambiarSigno(valor: String): String = when {
    valor.isBlank() -> valor
    valor.startsWith("-") -> valor.drop(1)
    else -> "-$valor"
}

/** Qué hacer según la opción elegida (para las que dejan algo pendiente en Resultado); null si no hay nada que decir. */
internal fun ayudaDeOpcion(opcion: String): String? = when {
    claveNombre(opcion).startsWith("aceptable con observacion") -> "La observación se escribe en el paso Resultado, en Observaciones."
    fueraDeTolerancia(opcion) -> "Quedó fuera de tolerancia: en Resultado revisa si de verdad quedó Conforme."
    else -> null
}

/** La opción que empieza con «Fuera de tolerancia» (la misma regla del servidor en la hoja de vida). */
internal fun fueraDeTolerancia(opcion: String): Boolean = claveNombre(opcion).startsWith("fuera de tolerancia")

/** «12.5», «-0.12», «3»: sin ceros de más ni notación científica (como el backend). */
internal fun textoNumero(n: BigDecimal): String {
    val s = n.stripTrailingZeros().toPlainString()
    return if (s == "-0") "0" else s
}

/** «-10 a 10 mm», «hasta 500 cm», «desde 1». */
internal fun textoRango(m: MedidaCatalogo): String? {
    val u = m.unidad?.let { " $it" }.orEmpty()
    return when {
        m.minimo != null && m.maximo != null -> "${textoNumero(m.minimo)} a ${textoNumero(m.maximo)}$u"
        m.maximo != null -> "hasta ${textoNumero(m.maximo)}$u"
        m.minimo != null -> "desde ${textoNumero(m.minimo)}$u"
        else -> null
    }
}

/**
 * Valida y normaliza lo escrito, con las mismas reglas del backend: número (acepta coma), entero si lo pide
 * (fuera del rango vale, con aviso); Sí / No; o una de las opciones (sin importar mayúsculas). El aviso es para el operario.
 */
internal fun leerMedida(m: MedidaCatalogo, escrito: String?): LecturaMedida {
    val v = escrito?.trim().orEmpty()
    if (v.isEmpty()) return LecturaMedida.Vacia
    return when (m.tipo) {
        MedidaCatalogo.NUMERO -> {
            val n = runCatching { BigDecimal(v.replace(',', '.')) }.getOrNull()
                ?: return LecturaMedida.Invalida("Escribe solo el número")
            when {
                m.entero && n.stripTrailingZeros().scale() > 0 -> LecturaMedida.Invalida("Debe ser un número entero, sin decimales")
                (m.minimo != null && n < m.minimo) || (m.maximo != null && n > m.maximo) ->
                    LecturaMedida.Valida(
                        textoNumero(n),
                        aviso = "Fuera del rango (${textoRango(m) ?: "—"})." +
                            (if (m.unidad != null) " ¿Lo escribiste en otra unidad?" else "") +
                            " Si está bien, se guarda igual."
                    )
                else -> LecturaMedida.Valida(textoNumero(n))
            }
        }
        MedidaCatalogo.SI_NO -> when (sinTildes(v)) {
            "si", "true", "1" -> LecturaMedida.Valida(MedidaCatalogo.SI)
            "no", "false", "0" -> LecturaMedida.Valida(MedidaCatalogo.NO)
            else -> LecturaMedida.Invalida("Es Sí o No")
        }
        MedidaCatalogo.OPCION -> m.opciones.firstOrNull { sinTildes(it) == sinTildes(v) }
            ?.let { LecturaMedida.Valida(it) } ?: LecturaMedida.Invalida("Elige una de las opciones")
        else -> LecturaMedida.Invalida("Tipo de medida desconocido")
    }
}

/** Un número válido pero fuera del rango de la medida: la misma regla del aviso ámbar al escribirla. */
internal fun fueraDeRango(m: MedidaCatalogo, valor: String): Boolean =
    (leerMedida(m, valor) as? LecturaMedida.Valida)?.aviso != null

/** El valor como se lee: «Sí» / «No» en vez de SI / NO; el número con su unidad («0.12 mm»). */
internal fun valorLegible(valor: String, unidad: String?): String = when (valor) {
    MedidaCatalogo.SI -> "Sí"
    MedidaCatalogo.NO -> "No"
    else -> if (!unidad.isNullOrBlank() && valor.replace(',', '.').toBigDecimalOrNull() != null) "$valor $unidad" else valor
}

/** «Desalineación horizontal inicial 0.12 mm». */
internal fun textoMedida(nombre: String, unidad: String?, valor: String): String = "$nombre ${valorLegible(valor, unidad)}"
