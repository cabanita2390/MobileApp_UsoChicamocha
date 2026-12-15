package com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion

import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.SubestacionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Sugerencias del formulario: observaciones más usadas por tipo de actividad y críticos escritos (del último
 * sync), y los repuestos escritos con «Otro» que siguen en la cola. Todo sirve sin conexión.
 */
class ObtenerObservacionesFrecuentesUseCase @Inject constructor(
    private val repository: SubestacionRepository
) {
    operator fun invoke(): Flow<Map<String, List<String>>> = repository.getObservacionesFrecuentes()

    /** Componentes críticos escritos más usados, por disciplina (también del último sync). */
    fun criticos(): Flow<Map<String, List<String>>> = repository.getCriticosFrecuentes()

    /** Repuestos escritos con «Otro» en este teléfono que siguen en cola, por parte (sin señal también). */
    fun repuestosEnCola(): Flow<Map<String, List<String>>> = repository.getRepuestosOtroEnCola()
}
