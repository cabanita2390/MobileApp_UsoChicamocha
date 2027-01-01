package com.example.testusoandroidstudio_1_usochicamocha.di

import android.content.Context
import androidx.room.Room
import com.example.testusoandroidstudio_1_usochicamocha.data.local.AppDatabase
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "app_database")
            // No existe una ruta de migración real entre la v2 y la v23 (nunca se
            // escribieron Migration para ese rango; MIGRATION_1_2 migraba a una tabla
            // sync_tracking que ya ni siquiera está registrada en @Database). Sin esto,
            // cualquier instalación que haya quedado en esas versiones crashea en bucle
            // al abrir la app en vez de simplemente recrear la base de datos.
            .fallbackToDestructiveMigrationFrom(
                1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22
            )
            .addMigrations(
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26,
                AppDatabase.MIGRATION_26_27,
                AppDatabase.MIGRATION_27_28,
                AppDatabase.MIGRATION_28_29,
                AppDatabase.MIGRATION_29_30,
                AppDatabase.MIGRATION_30_31,
                AppDatabase.MIGRATION_31_32,
                AppDatabase.MIGRATION_32_33,
                AppDatabase.MIGRATION_33_34,
                AppDatabase.MIGRATION_34_35,
                AppDatabase.MIGRATION_35_36,
                AppDatabase.MIGRATION_36_37,
                AppDatabase.MIGRATION_37_38,
                AppDatabase.MIGRATION_38_39,
                AppDatabase.MIGRATION_39_40,
                AppDatabase.MIGRATION_40_41,
                AppDatabase.MIGRATION_41_42,
                AppDatabase.MIGRATION_42_43,
                AppDatabase.MIGRATION_43_44,
                AppDatabase.MIGRATION_44_45,
                AppDatabase.MIGRATION_45_46,
                AppDatabase.MIGRATION_46_47,
                AppDatabase.MIGRATION_47_48,
                AppDatabase.MIGRATION_48_49,
                AppDatabase.MIGRATION_49_50,
                AppDatabase.MIGRATION_50_51,
                AppDatabase.MIGRATION_51_52,
                AppDatabase.MIGRATION_52_53,
                AppDatabase.MIGRATION_53_54,
                AppDatabase.MIGRATION_54_55,
                AppDatabase.MIGRATION_55_56,
                AppDatabase.MIGRATION_56_57,
                AppDatabase.MIGRATION_57_58,
                AppDatabase.MIGRATION_58_59,
                AppDatabase.MIGRATION_59_60,
                AppDatabase.MIGRATION_60_61,
                AppDatabase.MIGRATION_61_62,
                AppDatabase.MIGRATION_62_63,
                AppDatabase.MIGRATION_63_64,
                AppDatabase.MIGRATION_64_65,
                AppDatabase.MIGRATION_65_66,
                AppDatabase.MIGRATION_66_67,
                AppDatabase.MIGRATION_67_68,
                AppDatabase.MIGRATION_68_69,
                AppDatabase.MIGRATION_69_70,
                AppDatabase.MIGRATION_70_71,
                AppDatabase.MIGRATION_71_72,
                AppDatabase.MIGRATION_72_73,
                AppDatabase.MIGRATION_73_74
            )
            // Base recién creada: con las disciplinas sembradas, para no mostrar "0 citas" sin red.
            .addCallback(AppDatabase.SEMBRAR_AL_CREAR)
            .build()
    }

    @Provides
    @Singleton
    fun provideFormDao(db: AppDatabase): FormDao = db.formDao()

    @Provides
    @Singleton
    fun provideImageDao(db: AppDatabase): ImageDao = db.imageDao()

    @Provides
    @Singleton
    fun provideMachineDao(db: AppDatabase): MachineDao = db.machineDao()

    @Provides
    @Singleton
    fun provideLogDao(db: AppDatabase): LogDao = db.logDao()

    @Provides
    @Singleton
    fun provideMachineOilChangeDao(db: AppDatabase): MachineOilChangeDao = db.machineOilChangeDao()

    @Provides
    @Singleton
    fun provideOilDao(db: AppDatabase): OilDao = db.oilDao()

    @Provides
    @Singleton
    fun provideMotoDao(db: AppDatabase): MotoDao = db.motoDao()

    @Provides
    @Singleton
    fun provideUbicacionDao(db: AppDatabase): UbicacionDao = db.ubicacionDao()

    @Provides
    @Singleton
    fun provideDocumentoMotoDao(db: AppDatabase): DocumentoMotoDao = db.documentoMotoDao()

    @Provides
    @Singleton
    fun provideVehiculoInspectionDao(db: AppDatabase): VehiculoInspectionDao = db.vehiculoInspectionDao()

    @Provides
    @Singleton
    fun provideVehiculoDao(db: AppDatabase): VehiculoDao = db.vehiculoDao()

    @Provides
    @Singleton
    fun provideDocumentoVehiculoDao(db: AppDatabase): DocumentoVehiculoDao = db.documentoVehiculoDao()

    @Provides
    @Singleton
    fun provideVehiculoOilChangeDao(db: AppDatabase): VehiculoOilChangeDao = db.vehiculoOilChangeDao()

    @Provides
    @Singleton
    fun provideMotoOilChangeDao(db: AppDatabase): MotoOilChangeDao = db.motoOilChangeDao()

    @Provides
    @Singleton
    fun provideInspeccionMotoDao(db: AppDatabase): InspeccionMotoDao = db.inspeccionMotoDao()

    @Provides
    @Singleton
    fun provideEjecucionDao(db: AppDatabase): EjecucionDao = db.ejecucionDao()

    @Provides
    @Singleton
    fun providePropietarioColasDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.PropietarioColasDao =
        db.propietarioColasDao()

    @Provides
    @Singleton
    fun provideEstacionCacheDao(db: AppDatabase): EstacionCacheDao = db.estacionCacheDao()

    @Provides
    @Singleton
    fun provideActividadCacheDao(db: AppDatabase): ActividadCacheDao = db.actividadCacheDao()

    @Provides
    @Singleton
    fun provideCumplimientoCacheDao(db: AppDatabase): CumplimientoCacheDao = db.cumplimientoCacheDao()

    @Provides
    @Singleton
    fun provideEjecucionDetalleCacheDao(db: AppDatabase): EjecucionDetalleCacheDao = db.ejecucionDetalleCacheDao()

    @Provides
    @Singleton
    fun provideEjecucionNoProgramadaCacheDao(db: AppDatabase): EjecucionNoProgramadaCacheDao = db.ejecucionNoProgramadaCacheDao()

    @Provides
    @Singleton
    fun provideOrdenAsignadaCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.OrdenAsignadaCacheDao =
        db.ordenAsignadaCacheDao()

    @Provides
    @Singleton
    fun provideLlantaConfigCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.LlantaConfigCacheDao =
        db.llantaConfigCacheDao()

    @Provides
    @Singleton
    fun provideConjuntoElementoCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ConjuntoElementoCacheDao =
        db.conjuntoElementoCacheDao()

    @Provides
    @Singleton
    fun provideEquipoCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EquipoCacheDao =
        db.equipoCacheDao()

    @Provides
    @Singleton
    fun provideMotivoRetrasoCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MotivoRetrasoCacheDao =
        db.motivoRetrasoCacheDao()

    @Provides
    @Singleton
    fun provideDisciplinaCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DisciplinaCacheDao =
        db.disciplinaCacheDao()

    @Provides
    @Singleton
    fun provideItemIntervenidoCacheDao(db: AppDatabase): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ItemIntervenidoCacheDao =
        db.itemIntervenidoCacheDao()
}
