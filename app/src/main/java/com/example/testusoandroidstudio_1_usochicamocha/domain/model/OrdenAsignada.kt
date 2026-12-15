package com.example.testusoandroidstudio_1_usochicamocha.domain.model

/** Orden de trabajo (OT-EB) que el operario tiene que ejecutar para corregir un hallazgo. */
data class OrdenAsignada(
    val id: Long,
    val consecutivo: String,
    /** ALTA o MEDIA. */
    val prioridad: String,
    /** yyyy-MM-dd */
    val fechaLimite: String,
    val vencida: Boolean,
    val estacionId: Long,
    val estacionNombre: String,
    val actividadId: Long,
    val actividadNombre: String,
    val instrucciones: String,
    val hallazgoFecha: String,
    val hallazgoResultado: String,
    val hallazgoObservaciones: String,
    /** Si el supervisor la devolvió, por qué; null si no. */
    val motivoDevolucion: String?,
    val fotosHallazgo: List<String>,
    /** Para cualquier operario: también les aparece a los demás hasta que alguien la registre. */
    val paraCualquiera: Boolean = false,
    /** Disciplina del hallazgo: la visita que la corrige se registra en esa disciplina. */
    val disciplina: String = "CIVIL",
    /** Elementos que la visita de origen marcó con hallazgo; vacío si no hay (o backend viejo). */
    val dondeProblema: List<ProblemaOrden> = emptyList()
)

/** Un elemento marcado con hallazgo en la visita que originó la orden. */
data class ProblemaOrden(
    val conjunto: String?,
    val equipo: String?,
    val elemento: String,
    val detalle: String?,
    /** Para dejarlo marcado al registrar la corrección; null si la orden llegó sin ids. */
    val elementoId: Long? = null,
    val conjuntoId: Long? = null,
    val equipoId: Long? = null
)

/**
 * Una línea como la de la web: «conjunto › equipo › elemento: detalle». El equipo se omite si no hay o
 * se llama igual que el conjunto; «: detalle» se omite si no hay detalle.
 */
fun ProblemaOrden.linea(): String {
    val partes = buildList {
        conjunto?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        equipo?.trim()?.takeIf { it.isNotEmpty() && !it.equals(conjunto?.trim(), ignoreCase = true) }?.let { add(it) }
        add(elemento.trim())
    }
    val ruta = partes.joinToString(" › ")
    val det = detalle?.trim()?.takeIf { it.isNotEmpty() }
    return if (det == null) ruta else "$ruta: $det"
}
