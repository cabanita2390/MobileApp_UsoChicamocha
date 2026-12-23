package com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.captura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.ColoresDisciplina
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionColors
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.TextoSinPartir
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.coloresDisciplina
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionShapes
import com.example.testusoandroidstudio_1_usochicamocha.ui.subestacion.theme.SubestacionType
import java.text.Normalizer


/**
 * Ícono de un conjunto: el código que se eligió en Configuración (web), con los mismos dibujos de
 * Material que muestra el selector. Si todavía no llegó del servidor (caché anterior), se deduce por
 * el nombre; si no, el genérico.
 */
internal fun iconoConjunto(conjunto: ItemIntervenido): ImageVector = when (conjunto.icono) {
    "SUBESTACION" -> Icons.Filled.ElectricalServices
    "GABINETE" -> Icons.Filled.Dns
    "RED_MT" -> Icons.Filled.Cable
    "GENERADOR" -> Icons.Filled.Bolt
    "ILUMINACION" -> Icons.Filled.Lightbulb
    "MOTOR" -> Icons.Filled.Settings
    "TRANSFORMADOR" -> Icons.Filled.ElectricBolt
    "POSTE" -> Icons.Filled.CellTower
    "SENSOR" -> Icons.Filled.Sensors
    "CONTROL" -> Icons.Filled.Tune
    "ENERGIA" -> Icons.Filled.Power
    "BOMBA" -> Icons.Filled.WaterDrop
    "VALVULA" -> Icons.Filled.Plumbing
    else -> iconoPorNombre(conjunto.nombre)
}

private fun iconoPorNombre(nombre: String): ImageVector = when (val n = sinTildes(nombre)) {
    "subestacion" -> Icons.Filled.ElectricalServices
    "gabinetes de control" -> Icons.Filled.Dns
    "red de media tension" -> Icons.Filled.Cable
    "generador var" -> Icons.Filled.Bolt
    "iluminacion" -> Icons.Filled.Lightbulb
    "motores" -> Icons.Filled.Settings
    "transformador" -> Icons.Filled.ElectricBolt
    "postes" -> Icons.Filled.CellTower
    // Conjunto sin ícono elegido en la web: por lo que dice el nombre (los mismos de BOMBA y VALVULA).
    else -> when {
        "bomba" in n -> Icons.Filled.WaterDrop
        "valvula" in n -> Icons.Filled.Plumbing
        "motor" in n -> Icons.Filled.Settings
        else -> Icons.Filled.Power
    }
}

internal fun sinTildes(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase().trim()

/** El nombre para comparar sin tildes, mayúsculas ni espacios de más, como mant_clave_nombre del servidor. */
internal fun claveNombre(texto: String): String = sinTildes(texto).replace(Regex("\\s+"), " ")

/** Lo que se dice bajo un elemento: dónde va el cambio de sus repuestos y, si está marcado, dónde van sus medidas. */
internal fun pistasElemento(e: ElementoDeConjunto, marcado: Boolean, conRepuestos: Boolean): String? = listOfNotNull(
    "Si se cambian, va en Repuestos".takeIf { conRepuestos && e.repuestos.isNotEmpty() },
    "Medidas abajo ↓".takeIf { marcado && e.medidas.isNotEmpty() }
).takeIf { it.isNotEmpty() }?.joinToString(" · ")

/**
 * Elementos de un conjunto que coinciden con la búsqueda (todos si no se busca nada). Los de paso aparte
 * (alineación láser) no salen aquí: se preguntan en su propio paso.
 */
internal fun elementosVisibles(conjunto: ItemIntervenido, busqueda: String): List<ElementoDeConjunto> =
    elementosVisibles(conjunto.elementos, busqueda)

internal fun elementosVisibles(elementos: List<ElementoDeConjunto>, busqueda: String): List<ElementoDeConjunto> {
    val q = sinTildes(busqueda)
    val aqui = elementos.filterNot { it.pasoPropio }
    return if (q.isEmpty()) aqui else aqui.filter { sinTildes(it.nombre).contains(q) }
}

/**
 * Paso «¿Qué se intervino?» (preguntas 9 y 11 del formulario). Primero los conjuntos en mosaicos con
 * ícono; después, los elementos que tiene adentro cada conjunto marcado: con uno solo, su lista; con
 * varios, separados bajo el nombre de cada conjunto, para saber de cuál es cada elemento. El conjunto
 * es obligatorio donde la disciplina lo pide; los elementos, siempre opcionales.
 */
@Composable
internal fun PasoIntervenido(uiState: CapturaUiState, viewModel: CapturaViewModel) {
    val conjuntos = uiState.conjuntosDisciplina
    val marcados = uiState.conjuntosMarcados
    val nConjuntos = uiState.conjuntosSeleccionados.size + if (uiState.conjuntoOtroActivo && uiState.conjuntoOtro.isNotBlank()) 1 else 0
    val nElementos = uiState.nElementosMarcados
    // Lo que se le pregunta a cada equipo o línea elegida (tipo de equipo como plantilla, backend V74).
    val totalElementos = uiState.gruposElementos.sumOf { g -> g.elementos.count { !it.pasoPropio } }

    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            EncabezadoPregunta(
                1, "¿En qué conjunto trabajaste?",
                if (uiState.conjuntoObligatorio) "Puedes marcar varios · obligatorio" else "Puedes marcar varios · opcional",
                nConjuntos, obligatorio = uiState.conjuntoObligatorio
            )
        }
        if (conjuntos.isEmpty()) {
            item { SubestacionType.Hint("Los conjuntos aún no se han sincronizado. Puedes escribirlo en «Otro».", color = SubestacionColors.Red) }
        }
        // Mosaicos de 3 columnas: los conjuntos y "Otro" al final.
        val celdas = conjuntos.map { c -> Triple(c.nombre, iconoConjunto(c), c.id) } + Triple("Otro", Icons.Filled.Add, -1L)
        celdas.chunked(3).forEach { fila ->
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { (nombre, icono, id) ->
                        val esOtro = id == -1L
                        val on = if (esOtro) uiState.conjuntoOtroActivo else id in uiState.conjuntosSeleccionados
                        MosaicoConjunto(nombre, icono, on, esOtro, coloresDisciplina(uiState.disciplinaSeleccionada), Modifier.weight(1f)) {
                            if (esOtro) viewModel.onConjuntoOtroToggle() else viewModel.onConjuntoToggle(id)
                        }
                    }
                    repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (uiState.conjuntoOtroActivo) {
            item {
                CampoOtro("¿Qué otro conjunto?", uiState.conjuntoOtro, "Ej. Tablero de bombas auxiliares", viewModel::onConjuntoOtroChange)
            }
        }
        // «¿Cuál motor?»: bajo los mosaicos, por cada conjunto marcado con varios equipos en la estación.
        // También ofrece los equipos que la estación ya tiene en otra especialidad, para no crear uno repetido.
        marcados.forEach { conjunto ->
            val pregunta = uiState.preguntaEquipoDe(conjunto) ?: return@forEach
            val equipos = pregunta.opciones
            val elegidos = uiState.equiposElegidos[conjunto.id].orEmpty()
            val estacion = uiState.estacionNombre.ifBlank { "La estación" }
            item(key = "cual_${conjunto.id}") {
                PreguntaCual(
                    titulo = tituloCual(conjunto, pregunta),
                    ayuda = when {
                        !pregunta.varios -> "$estacion ya lo tiene en otra especialidad · elige uno"
                        pregunta.candidatos.isNotEmpty() -> "Incluye los de otra especialidad · puedes marcar varios"
                        else -> "$estacion tiene ${equipos.size} · puedes marcar varios"
                    },
                    falta = elegidos.isEmpty()
                )
            }
            // (id, nombre, debajo): los equipos y, si hay de otra especialidad, «Otro: no está en la lista».
            val opciones = equipos.map { e ->
                val pista = if (e.id in pregunta.candidatos) uiState.pistaDe(e) else null
                Triple(e.id, e.nombre, listOfNotNull(e.subsistemaNombre, pista).joinToString(" · ").ifBlank { null })
            } + listOfNotNull(Triple(EQUIPO_OTRO, TEXTO_EQUIPO_OTRO, null).takeIf { pregunta.conOtro })
            opciones.chunked(3).forEachIndexed { i, fila ->
                item(key = "cual_${conjunto.id}_$i") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fila.forEach { (id, nombre, debajo) ->
                            ChipEquipo(nombre, debajo, id in elegidos, Modifier.weight(1f)) { viewModel.onEquipoToggle(conjunto.id, id) }
                        }
                        repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Qué va en un conjunto por par: la gente duda si solo tocó la bomba o solo el motor.
        marcados.filter { uiState.esParConLineas(it) }.forEach { conjunto ->
            item(key = "ayuda_par_${conjunto.id}") {
                SubestacionType.Hint(
                    "${conjunto.nombre}: el motor y la bomba acoplados, en la misma línea. Si solo trabajaste en uno de los dos, dilo abajo."
                )
            }
        }

        // La estación no tiene motor ni bomba en este conjunto: se dice que la visita los crea (QA 2026-12-21).
        marcados.filter { uiState.esLineaNueva(it) }.forEach { conjunto ->
            item(key = "linea_nueva_${conjunto.id}") {
                val forma = RoundedCornerShape(12.dp)
                Text(
                    AVISO_LINEA_NUEVA, color = SubestacionColors.Amber, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp,
                    modifier = Modifier.fillMaxWidth().clip(forma).background(SubestacionColors.AmberBg)
                        .border(1.5.dp, SubestacionColors.AmberBorder, forma).padding(12.dp)
                )
            }
        }

        // «¿Cuál línea?»: en los conjuntos por par con más de una línea (backend V61). El motor y la bomba van juntos.
        marcados.filter { uiState.preguntaLinea(it) }.forEach { conjunto ->
            val lineas = uiState.lineasDe(conjunto)
            val elegidas = uiState.lineasElegidas[conjunto.id].orEmpty()
            item(key = "linea_${conjunto.id}") {
                PreguntaCual(
                    titulo = "¿Cuál línea? · ${conjunto.nombre}",
                    ayuda = "${uiState.estacionNombre.ifBlank { "La estación" }} tiene ${lineas.size} · puedes marcar varias",
                    falta = elegidas.isEmpty()
                )
            }
            // De a dos: «Motor 1 + Bomba 1» no cabe bien en un tercio de la pantalla.
            lineas.chunked(2).forEachIndexed { i, fila ->
                item(key = "linea_${conjunto.id}_$i") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fila.forEach { l ->
                            // Primero los equipos, que es lo que el operario reconoce; debajo, la línea.
                            ChipEquipo(l.equipos.ifBlank { l.nombre }, l.nombre.takeIf { l.equipos.isNotBlank() }, l.id in elegidas, Modifier.weight(1f)) {
                                viewModel.onLineaToggle(conjunto.id, l.id)
                            }
                        }
                        repeat(2 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // «¿En qué trabajaste?»: en cada línea con motor y bomba. Lo demás de la visita depende de esta respuesta.
        marcados.forEach { conjunto ->
            val lineas = uiState.lineasEnVisita(conjunto)
            lineas.filter { it.preguntaParte }.forEach { l ->
                item(key = "parte_${conjunto.id}_${l.id}") {
                    val elegida = uiState.parteDe(conjunto.id, l)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreguntaCual(
                            if (uiState.preguntaLinea(conjunto)) "¿En qué trabajaste? · ${l.nombre}" else "¿En qué trabajaste?",
                            "Marcas solo lo de esa parte", falta = elegida == null
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DESTINOS_OTRO.forEach { (valor, texto) ->
                                ChipEquipo(texto, null, elegida == valor, Modifier.weight(1f)) { viewModel.onParteLinea(conjunto.id, l.id, valor) }
                            }
                        }
                    }
                }
            }
        }

        item { Box(Modifier.fillMaxWidth().height(1.dp).background(SubestacionColors.PurpleBorderLight)) }

        item {
            EncabezadoPregunta(2, "¿Qué elementos revisaste?", "Inspeccionados o intervenidos · opcional", nElementos, obligatorio = false)
        }
        if (marcados.isEmpty()) {
            item { SubestacionType.Hint("Marca primero un conjunto: aquí aparecen los elementos que tiene adentro.") }
        }
        // Con muchos elementos, un buscador que filtra dentro de los conjuntos marcados.
        if (totalElementos > 8) {
            item {
                OutlinedTextField(
                    value = uiState.busquedaElemento,
                    onValueChange = viewModel::onBusquedaElementoChange,
                    placeholder = { Text("Buscar elemento…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SubestacionColors.TextTertiary) },
                    singleLine = true,
                    shape = SubestacionShapes.Input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SubestacionColors.Purple,
                        unfocusedBorderColor = SubestacionColors.PurpleBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        val ocultos = uiState.marcadosOcultos
        if (ocultos > 0) {
            item(key = "marcados_ocultos") {
                AvisoConEnlace(
                    if (ocultos == 1) "1 marcado no se ve por la búsqueda" else "$ocultos marcados no se ven por la búsqueda",
                    "Ver todos"
                ) { viewModel.onBusquedaElementoChange("") }
            }
        }
        val grupos = uiState.gruposElementos
        marcados.forEach { conjunto ->
            val gruposDelConjunto = grupos.filter { it.conjunto.id == conjunto.id }
            if (gruposDelConjunto.isEmpty()) {
                // Con varios equipos y ninguno elegido todavía: sus elementos aparecen al elegir.
                item(key = "elige_${conjunto.id}") {
                    SubestacionType.Hint(
                        if (uiState.lineasEnVisita(conjunto).isNotEmpty()) "Di arriba en qué trabajaste (motor, bomba o los dos): aquí aparecen sus elementos."
                        else if (uiState.preguntaLinea(conjunto)) "Elige arriba la línea de ${conjunto.nombre}: aquí aparecen sus elementos."
                        else "${faltaCual(conjunto, uiState.preguntaEquipoDe(conjunto)).replaceFirst("Elige", "Elige arriba")}: aquí aparecen sus elementos."
                    )
                }
            }
            gruposDelConjunto.forEach { g ->
                val llave = "${conjunto.id}_${g.equipoId ?: 0}_${g.subsistemaId ?: 0}"
                val visibles = elementosVisibles(g.elementos, uiState.busquedaElemento)
                // Cada grupo con su título si hay más de uno o si es un equipo elegido: así no se confunden.
                if (grupos.size > 1 || g.elegido || g.soloUnaParte) {
                    item(key = "titulo_$llave") { TituloConjunto(conjunto, g.titulo) }
                }
                if (g.elementos.none { !it.pasoPropio }) {
                    item(key = "vacio_$llave") { SubestacionType.Hint("Este conjunto no tiene elementos en la lista. Usa «Otro elemento».") }
                } else if (visibles.isEmpty()) {
                    item(key = "nada_$llave") { SubestacionType.Hint("Ningún elemento de ${g.titulo} coincide.") }
                }
                visibles.chunked(2).forEachIndexed { i, fila ->
                    item(key = "fila_${llave}_$i") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            fila.forEach { e ->
                                val on = g.marca(e.id) in uiState.elementosMarcados
                                CasillaElemento(e.nombre, on, pistasElemento(e, on, uiState.conRepuestos), Modifier.weight(1f)) { viewModel.onElementoToggle(conjunto.id, e.id, g.equipoId, g.subsistemaId) }
                            }
                            if (fila.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                // Los marcados que piden texto: cómo se encuentra (opcional).
                g.elementos.filter { !it.pasoPropio && it.pideDetalle && g.marca(it.id) in uiState.elementosMarcados }.forEach { e ->
                    item(key = "detalle_${llave}_${e.id}") {
                        CampoOtro(
                            if (g.elegido) "${e.nombre} de ${g.titulo} · ¿cómo se encuentra?" else "${e.nombre} · ¿cómo se encuentra?",
                            uiState.detallesElemento[g.marca(e.id)] ?: "",
                            "Ej. Con óxido en la tapa",
                            { viewModel.onDetalleElementoChange(conjunto.id, e.id, it, g.equipoId, g.subsistemaId) },
                            unaLinea = false
                        )
                    }
                }
                // Lo que se mide en los marcados que lo piden (D13): opcional, por cada equipo.
                g.elementos.filter { !it.pasoPropio && it.medidas.isNotEmpty() && g.marca(it.id) in uiState.elementosMarcados }.forEach { e ->
                    item(key = "medidas_${llave}_${e.id}") {
                        CamposMedidas(
                            if (g.elegido) "${e.nombre} de ${g.titulo}" else e.nombre,
                            g.marca(e.id), e.medidas, uiState, viewModel
                        )
                    }
                }
            }
            item(key = "otro_${conjunto.id}") {
                BotonOtroElemento(
                    if (marcados.size > 1) "Otro elemento de ${conjunto.nombre}" else "Otro elemento que no está en la lista",
                    conjunto.id in uiState.otrosElementosActivos
                ) { viewModel.onElementoOtroToggle(conjunto.id) }
            }
            if (conjunto.id in uiState.otrosElementosActivos) {
                item(key = "otro_campo_${conjunto.id}") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CampoOtro(
                            "¿Qué otro elemento?", uiState.otrosElementos[conjunto.id] ?: "", "Ej. Bornera auxiliar",
                            { viewModel.onElementoOtroChange(conjunto.id, it) }
                        )
                        SubestacionType.Hint("Lo que escribas queda «Por revisar» hasta que el administrador lo confirme.")
                    }
                }
                // En un conjunto por par: de cuál es (obligatorio). El servidor lo crea con ese destino.
                if (uiState.preguntaDestinoOtro(conjunto.id)) {
                    item(key = "otro_destino_${conjunto.id}") {
                        val elegido = uiState.otrosDestino[conjunto.id]
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PreguntaCual("¿De cuál es?", "Del motor, de la bomba o de los dos", falta = elegido == null)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DESTINOS_OTRO.forEach { (valor, texto) ->
                                    ChipEquipo(texto, null, elegido == valor, Modifier.weight(1f)) { viewModel.onOtroDestino(conjunto.id, valor) }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (uiState.elementosSinConjunto.isNotEmpty()) {
            item {
                SubestacionType.Hint(
                    "Registrado antes sin conjunto: ${uiState.elementosSinConjunto.joinToString(", ") { it.nombre }}. Se conserva."
                )
            }
        }
    }
}

/** Un aviso corto con algo para tocar al lado («3 marcados no se ven por la búsqueda · Ver todos»). */
@Composable
internal fun AvisoConEnlace(texto: String, enlace: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SubestacionColors.PurpleTint)
            .border(1.5.dp, SubestacionColors.PurpleBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, color = SubestacionColors.TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(enlace, color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}

/** Título de «¿Cuál motor?» con la ayuda; en rojo mientras no elija. */
@Composable
private fun PreguntaCual(titulo: String, ayuda: String, falta: Boolean) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text(
            if (falta) "$ayuda · obligatorio" else ayuda,
            color = if (falta) SubestacionColors.Red else SubestacionColors.TextTertiary,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp
        )
    }
}

/** Un equipo en «¿Cuál?»: botón grande, morado cuando está elegido; debajo su subsistema si es de una línea (D12). */
@Composable
private fun ChipEquipo(nombre: String, subsistema: String?, seleccionado: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(forma)
            .background(if (seleccionado) SubestacionColors.Purple else Color.White)
            .border(2.dp, if (seleccionado) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TextoSinPartir(
                nombre, color = if (seleccionado) Color.White else SubestacionColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            subsistema?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it, color = if (seleccionado) Color.White.copy(alpha = 0.85f) else SubestacionColors.TextTertiary,
                    fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun TituloConjunto(conjunto: ItemIntervenido, titulo: String = conjunto.nombre) {
    val colores = coloresDisciplina(conjunto.disciplina)
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(colores.suave),
            contentAlignment = Alignment.Center
        ) {
            Icon(iconoConjunto(conjunto), contentDescription = null, tint = colores.texto, modifier = Modifier.size(16.dp))
        }
        Text(
            titulo.uppercase(), color = SubestacionColors.TextSecondary, fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp, letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun BotonOtroElemento(texto: String, activo: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(SubestacionShapes.Input)
            .background(if (activo) SubestacionColors.PurpleTint else Color.White)
            .border(2.dp, if (activo) SubestacionColors.Purple else SubestacionColors.DashedUploadBorder, SubestacionShapes.Input)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = SubestacionColors.Purple, modifier = Modifier.size(18.dp))
        Text(texto, color = SubestacionColors.Purple, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}

@Composable
internal fun EncabezadoPregunta(numero: Int, titulo: String, sub: String, marcados: Int, obligatorio: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (marcados > 0) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$numero", color = if (marcados > 0) Color.White else SubestacionColors.TextSecondary,
                fontWeight = FontWeight.ExtraBold, fontSize = 12.sp
            )
        }
        Column(Modifier.weight(1f)) {
            Text(titulo, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(sub, color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (marcados > 0) SubestacionColors.Purple else SubestacionColors.ChipBg)
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text(
                when (marcados) {
                    0 -> if (obligatorio) "Obligatorio" else "Opcional"
                    1 -> "1 marcado"
                    else -> "$marcados marcados"
                },
                color = if (marcados > 0) Color.White else SubestacionColors.TextSecondary,
                fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun MosaicoConjunto(
    nombre: String,
    icono: ImageVector,
    seleccionado: Boolean,
    esOtro: Boolean,
    colores: ColoresDisciplina,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = 96.dp)
            .clip(forma)
            .background(if (seleccionado) SubestacionColors.Purple else Color.White)
            .border(
                2.dp,
                when {
                    seleccionado -> SubestacionColors.Purple
                    esOtro -> SubestacionColors.DashedUploadBorder
                    else -> SubestacionColors.PurpleBorderLight
                },
                forma
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        when {
                            seleccionado -> Color.White.copy(alpha = 0.16f)
                            esOtro -> SubestacionColors.PurpleSurface
                            else -> colores.suave
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icono, contentDescription = null, modifier = Modifier.size(22.dp),
                    tint = when {
                        seleccionado -> Color.White
                        esOtro -> SubestacionColors.Purple
                        else -> colores.texto
                    }
                )
            }
            TextoSinPartir(
                nombre, color = if (seleccionado) Color.White else SubestacionColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, textAlign = TextAlign.Center
            )
        }
        if (seleccionado) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = SubestacionColors.Purple, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun CasillaElemento(nombre: String, seleccionado: Boolean, pista: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (seleccionado) SubestacionColors.PurpleTint else Color.White)
            .border(2.dp, if (seleccionado) SubestacionColors.Purple else SubestacionColors.PurpleBorderLight, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (seleccionado) SubestacionColors.Purple else Color.White)
                .border(2.dp, if (seleccionado) SubestacionColors.Purple else SubestacionColors.PurpleBorder, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (seleccionado) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column {
            TextoSinPartir(nombre, color = SubestacionColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            pista?.let {
                Text(it, color = SubestacionColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
    }
}

@Composable
internal fun CampoOtro(etiqueta: String, valor: String, ejemplo: String, onChange: (String) -> Unit, unaLinea: Boolean = true, falta: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(etiqueta, color = if (falta) SubestacionColors.Red else SubestacionColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        OutlinedTextField(
            value = valor,
            onValueChange = onChange,
            placeholder = { Text(ejemplo) },
            singleLine = unaLinea,
            maxLines = if (unaLinea) 1 else 4,
            shape = SubestacionShapes.Input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SubestacionColors.Purple,
                unfocusedBorderColor = SubestacionColors.Purple
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
