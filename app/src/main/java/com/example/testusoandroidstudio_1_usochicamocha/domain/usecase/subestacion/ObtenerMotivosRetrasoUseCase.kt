package com.example.testusoandroidstudio_1_usochicamocha.domain.usecase.subestacion

import com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.SubestacionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Motivos de «¿Por qué no se hizo a tiempo?» guardados en el teléfono, para preguntarlos sin señal. */
class ObtenerMotivosRetrasoUseCase @Inject constructor(
    private val repository: SubestacionRepository
) {
    operator fun invoke(): Flow<List<MotivoRetraso>> = repository.getMotivosRetrasoCache()
}
