package com.example.testusoandroidstudio_1_usochicamocha.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotivoRetrasoCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MotivoRetrasoCacheDao {
    @Query("SELECT * FROM mant_motivo_retraso_cache ORDER BY orden ASC, nombre ASC")
    fun getAllFlow(): Flow<List<MotivoRetrasoCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MotivoRetrasoCacheEntity>)

    @Query("DELETE FROM mant_motivo_retraso_cache")
    suspend fun deleteAll()

    @Transaction
    suspend fun reemplazar(items: List<MotivoRetrasoCacheEntity>) {
        deleteAll()
        insertAll(items)
    }
}
