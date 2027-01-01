package com.example.testusoandroidstudio_1_usochicamocha.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EquipoCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipoCacheDao {
    @Query("SELECT * FROM mant_equipo_cache ORDER BY estacionId, conjuntoId, orden, nombre")
    fun getAllFlow(): Flow<List<EquipoCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<EquipoCacheEntity>)

    @Query("DELETE FROM mant_equipo_cache")
    suspend fun deleteAll()

    @Transaction
    suspend fun reemplazar(items: List<EquipoCacheEntity>) {
        deleteAll()
        insertAll(items)
    }
}
