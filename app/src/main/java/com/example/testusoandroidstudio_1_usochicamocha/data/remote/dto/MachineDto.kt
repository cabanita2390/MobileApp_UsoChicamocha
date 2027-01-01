package com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MachineEntity
import com.google.gson.annotations.SerializedName

data class MachineDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("brand") // Clave JSON del backend
    val brand: String?,
    @SerializedName("model") // Clave JSON del backend
    val model: String?,
    @SerializedName("name")  // Clave JSON del backend
    val name: String?,
    // El backend lo envía como numEngine (MachineResponse); con "num_engine" llegaba siempre nulo (auditoría H-13).
    @SerializedName("numEngine")
    val engineNumber: String?,
    @SerializedName("numInterIdentification") // Clave JSON del backend
    val internalIdentificationNumber: String?,
    @SerializedName("runt") // Clave JSON del backend
    val runtExpirationDate: String?,
    @SerializedName("soat") // Clave JSON del backend
        val soatExpirationDate: String?
)

fun MachineDto.toEntity(): MachineEntity {
    return MachineEntity(
        id = id,
        // Sin valores inventados: lo que el servidor no tiene queda vacío y no se muestra.
        name = name.orEmpty(),
        brand = brand.orEmpty(),
        model = model.orEmpty(),
        engineNumber = engineNumber.orEmpty(),
        internalIdentificationNumber = internalIdentificationNumber.orEmpty(),
        runtExpirationDate = runtExpirationDate, // Puede ser nulo
        soatExpirationDate = soatExpirationDate  // Puede ser nulo
    )
}

