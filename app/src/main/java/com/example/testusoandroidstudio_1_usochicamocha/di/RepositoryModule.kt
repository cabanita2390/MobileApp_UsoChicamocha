package com.example.testusoandroidstudio_1_usochicamocha.di

import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoOilChangeDao
import android.content.Context
import com.example.testusoandroidstudio_1_usochicamocha.data.local.TokenManager
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.*
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.repository.*
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(
        apiService: ApiService,
        tokenManager: TokenManager,
        propietarioColas: com.example.testusoandroidstudio_1_usochicamocha.data.local.PropietarioColas
    ): AuthRepository = AuthRepositoryImpl(apiService, tokenManager, propietarioColas)

    @Provides
    @Singleton
    fun provideFormRepository(
        @ApplicationContext context: Context,
        formDao: FormDao,
        imageDao: ImageDao,
        apiService: ApiService
    ): FormRepository = FormRepositoryImpl(context, formDao, imageDao, apiService)

    @Provides
    @Singleton
    fun provideMachineRepository(apiService: ApiService, machineDao: MachineDao): MachineRepository = MachineRepositoryImpl(apiService, machineDao)

    @Provides
    @Singleton
    fun provideLogRepository(logDao: LogDao): LogRepository = LogRepositoryImpl(logDao)

    @Provides
    @Singleton
    fun provideMachineOilChangeRepository(machineOilChangeDao: MachineOilChangeDao, apiService: ApiService): MachineOilChangeRepository {
        return MachineOilChangeRepositoryImpl(machineOilChangeDao, apiService)
    }

    @Provides
    @Singleton
    fun provideVehiculoInspectionRepository(
        vehiculoInspectionDao: VehiculoInspectionDao,
        vehiculoDao: VehiculoDao,
        documentoVehiculoDao: DocumentoVehiculoDao,
        apiService: ApiService,
        vehiculoOilChangeDao: VehiculoOilChangeDao
    ): VehiculoInspectionRepository =
        VehiculoInspectionRepositoryImpl(vehiculoInspectionDao, vehiculoDao, documentoVehiculoDao, apiService, vehiculoOilChangeDao)

    @Provides
    @Singleton
    fun provideVehiculoOilChangeRepository(
        dao: VehiculoOilChangeDao,
        apiService: ApiService
    ): VehiculoOilChangeRepository = VehiculoOilChangeRepositoryImpl(dao, apiService)

    @Provides
    @Singleton
    fun provideMotoOilChangeRepository(
        dao: MotoOilChangeDao,
        apiService: ApiService
    ): MotoOilChangeRepository = MotoOilChangeRepositoryImpl(dao, apiService)

    @Provides
    @Singleton
    fun provideOilRepository(apiService: ApiService, oilDao: OilDao): OilRepository = OilRepositoryImpl(apiService, oilDao)

    @Provides
    @Singleton
    fun provideMotoRepository(
        apiService: ApiService,
        motoDao: MotoDao,
        ubicacionDao: UbicacionDao,
        documentoMotoDao: DocumentoMotoDao
    ): MotoRepository = MotoRepositoryImpl(apiService, motoDao, ubicacionDao, documentoMotoDao)

    @Provides
    @Singleton
    fun provideInspeccionMotoRepository(
        dao: InspeccionMotoDao,
        apiService: ApiService
    ): InspeccionMotoRepository = InspeccionMotoRepositoryImpl(dao, apiService)

    @Provides
    @Singleton
    fun provideLlantasRepository(
        apiService: ApiService,
        dao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.LlantaConfigCacheDao
    ): com.example.testusoandroidstudio_1_usochicamocha.domain.repository.LlantasRepository =
        com.example.testusoandroidstudio_1_usochicamocha.data.repository.LlantasRepositoryImpl(apiService, dao)

    @Provides
    @Singleton
    fun provideSubestacionRepository(
        @ApplicationContext context: Context,
        ejecucionDao: EjecucionDao,
        estacionCacheDao: EstacionCacheDao,
        actividadCacheDao: ActividadCacheDao,
        imageDao: ImageDao,
        apiService: ApiService,
        cumplimientoCacheDao: CumplimientoCacheDao,
        ejecucionDetalleCacheDao: EjecucionDetalleCacheDao,
        ejecucionNoProgramadaCacheDao: EjecucionNoProgramadaCacheDao,
        ordenAsignadaCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.OrdenAsignadaCacheDao,
        dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>,
        itemIntervenidoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ItemIntervenidoCacheDao,
        disciplinaCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DisciplinaCacheDao,
        conjuntoElementoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ConjuntoElementoCacheDao,
        equipoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EquipoCacheDao,
        motivoRetrasoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MotivoRetrasoCacheDao
    ): SubestacionRepository = SubestacionRepositoryImpl(
        context, ejecucionDao, estacionCacheDao, actividadCacheDao, imageDao, apiService,
        cumplimientoCacheDao, ejecucionDetalleCacheDao, ejecucionNoProgramadaCacheDao, ordenAsignadaCacheDao, dataStore,
        itemIntervenidoCacheDao, disciplinaCacheDao, conjuntoElementoCacheDao, equipoCacheDao, motivoRetrasoCacheDao
    )
}
