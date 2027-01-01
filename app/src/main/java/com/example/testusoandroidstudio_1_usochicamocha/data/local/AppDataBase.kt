package com.example.testusoandroidstudio_1_usochicamocha.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.testusoandroidstudio_1_usochicamocha.data.local.converter.DateTimeConverters
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.FormDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ImageDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.LogDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MachineDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MachineOilChangeDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DocumentoMotoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.InspeccionMotoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MotoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.OilDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.UbicacionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoInspectionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DocumentoVehiculoDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.VehiculoOilChangeDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.FormEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ImageEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoMotoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.InspeccionMotoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.LogEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MachineEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MachineOilChangeEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.OilEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.UbicacionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoInspectionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoVehiculoEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoOilChangeEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MotoOilChangeDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotoOilChangeEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EstacionCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ActividadCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.CumplimientoCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDetalleCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionNoProgramadaCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EstacionCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ActividadCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.CumplimientoCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionDetalleCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionNoProgramadaCacheEntity

@TypeConverters(DateTimeConverters::class)
@Database(
    entities = [
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.FormEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MachineEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.LogEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MachineOilChangeEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.OilEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ImageEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotoEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.UbicacionEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.InspeccionMotoEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoMotoEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoInspectionEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DocumentoVehiculoEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.VehiculoOilChangeEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotoOilChangeEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EstacionCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ActividadCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.CumplimientoCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionDetalleCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EjecucionNoProgramadaCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.SesionActualEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.OrdenAsignadaCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.LlantaConfigCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ItemIntervenidoCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.DisciplinaCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ConjuntoElementoCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EquipoCacheEntity::class,
        com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.MotivoRetrasoCacheEntity::class
    ],
    version = 74,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    companion object {
        /** Migración 23 → 24: agrega campos mecánicos de inspección de moto */
        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN checkNivelAceite TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN checkEstadoLlantas TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN checkEstadoLuces TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Migración 24 → 25: agrega placa y tipo para visualización en hub */
        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN placaVehiculo TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN tipoVehiculo TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Migración 25 → 26: agrega conscienteResponsabilidad y aprobadoRuta */
        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN conscienteResponsabilidad TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE pending_inspecciones_moto ADD COLUMN aprobadoRuta TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Migración 27 → 28: agrega ubicación base a la tabla de motos */
        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE motos ADD COLUMN idUbicacionBase INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE motos ADD COLUMN ubicacionBase TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Migración 28 → 29: crea tabla de cambios de aceite vehicular independiente */
        val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `vehiculo_oil_changes` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `placa` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `oilType` TEXT NOT NULL,
                        `oilBrandId` INTEGER NOT NULL,
                        `oilBrandName` TEXT NOT NULL,
                        `quantity` REAL,
                        `kmAtChange` INTEGER NOT NULL,
                        `intervalKm` INTEGER NOT NULL,
                        `airFilterChanged` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        /** Migración 29 → 30: crea tabla de registros de combustible offline (esquema inicial) */
        val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `fuel_logs_local` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `remoteId` INTEGER,
                        `syncId` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `assetId` INTEGER NOT NULL,
                        `assetPlate` TEXT,
                        `fuelDate` TEXT NOT NULL,
                        `odometerKm` REAL,
                        `hourMeter` REAL,
                        `litersLoaded` REAL NOT NULL,
                        `costPerLiter` REAL NOT NULL,
                        `fuelType` TEXT NOT NULL,
                        `serviceStation` TEXT,
                        `isFullTank` INTEGER NOT NULL,
                        `notes` TEXT,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        /** Migración 30 → 31: reestructura fuel_logs_local con todos los campos del módulo de combustibles */
        val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `fuel_logs_local_new` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `remoteId` INTEGER,
                        `syncId` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `assetId` INTEGER NOT NULL,
                        `assetPlate` TEXT,
                        `fuelDateTime` TEXT NOT NULL,
                        `odometerKm` REAL,
                        `hourMeter` REAL,
                        `quantity` REAL NOT NULL,
                        `quantityUnit` TEXT NOT NULL,
                        `quantityLiters` REAL NOT NULL,
                        `pricePerUnit` REAL NOT NULL,
                        `totalCostCalculated` REAL NOT NULL,
                        `totalCostActual` REAL,
                        `totalCostMismatch` INTEGER NOT NULL,
                        `fuelType` TEXT NOT NULL,
                        `serviceStation` TEXT,
                        `isFullTank` INTEGER NOT NULL,
                        `discountAmount` REAL,
                        `invoicePhotoPath` TEXT,
                        `invoicePhotoUrl` TEXT,
                        `invoiceStatus` TEXT NOT NULL,
                        `voucherNumber` TEXT,
                        `notes` TEXT,
                        `efficiencyValue` REAL,
                        `efficiencyUnit` TEXT,
                        `isAnomaly` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    INSERT INTO `fuel_logs_local_new`
                        (`localId`, `remoteId`, `syncId`, `assetType`, `assetId`, `assetPlate`,
                         `fuelDateTime`, `odometerKm`, `hourMeter`, `quantity`, `quantityUnit`, `quantityLiters`,
                         `pricePerUnit`, `totalCostCalculated`, `fuelType`, `serviceStation`, `isFullTank`,
                         `notes`, `isSynced`, `isSyncing`, `createdAt`,
                         `totalCostMismatch`, `isAnomaly`, `invoiceStatus`)
                    SELECT `localId`, `remoteId`, `syncId`, `assetType`, `assetId`, `assetPlate`,
                           `fuelDate`, `odometerKm`, `hourMeter`, `litersLoaded`, 'LITERS', `litersLoaded`,
                           `costPerLiter`, (`litersLoaded` * `costPerLiter`), `fuelType`, `serviceStation`, `isFullTank`,
                           `notes`, `isSynced`, `isSyncing`, `createdAt`,
                           0, 0, 'PENDING_REVIEW'
                    FROM `fuel_logs_local`
                """.trimIndent())

                database.execSQL("DROP TABLE `fuel_logs_local`")
                database.execSQL("ALTER TABLE `fuel_logs_local_new` RENAME TO `fuel_logs_local`")
            }
        }

        /** Migración 31 → 32: crea tabla de estaciones de combustible (catálogo del admin) */
        val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `fuel_stations_local` (
                        `id` INTEGER PRIMARY KEY NOT NULL,
                        `name` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        /** Migración 32 → 33: elimina campo isFullTank de fuel_logs_local */
        val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `fuel_logs_local_new` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `remoteId` INTEGER,
                        `syncId` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `assetId` INTEGER NOT NULL,
                        `assetPlate` TEXT,
                        `fuelDateTime` TEXT NOT NULL,
                        `odometerKm` REAL,
                        `hourMeter` REAL,
                        `quantity` REAL NOT NULL,
                        `quantityUnit` TEXT NOT NULL,
                        `quantityLiters` REAL NOT NULL,
                        `pricePerUnit` REAL NOT NULL,
                        `totalCostCalculated` REAL NOT NULL,
                        `totalCostActual` REAL,
                        `totalCostMismatch` INTEGER NOT NULL,
                        `fuelType` TEXT NOT NULL,
                        `serviceStation` TEXT,
                        `discountAmount` REAL,
                        `invoicePhotoPath` TEXT,
                        `invoicePhotoUrl` TEXT,
                        `invoiceStatus` TEXT NOT NULL,
                        `voucherNumber` TEXT,
                        `notes` TEXT,
                        `efficiencyValue` REAL,
                        `efficiencyUnit` TEXT,
                        `isAnomaly` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    INSERT INTO `fuel_logs_local_new`
                        (`localId`, `remoteId`, `syncId`, `assetType`, `assetId`, `assetPlate`,
                         `fuelDateTime`, `odometerKm`, `hourMeter`, `quantity`, `quantityUnit`, `quantityLiters`,
                         `pricePerUnit`, `totalCostCalculated`, `totalCostActual`, `totalCostMismatch`,
                         `fuelType`, `serviceStation`, `discountAmount`, `invoicePhotoPath`, `invoicePhotoUrl`,
                         `invoiceStatus`, `voucherNumber`, `notes`, `efficiencyValue`, `efficiencyUnit`,
                         `isAnomaly`, `isSynced`, `isSyncing`, `createdAt`)
                    SELECT `localId`, `remoteId`, `syncId`, `assetType`, `assetId`, `assetPlate`,
                           `fuelDateTime`, `odometerKm`, `hourMeter`, `quantity`, `quantityUnit`, `quantityLiters`,
                           `pricePerUnit`, `totalCostCalculated`, `totalCostActual`, `totalCostMismatch`,
                           `fuelType`, `serviceStation`, `discountAmount`, `invoicePhotoPath`, `invoicePhotoUrl`,
                           `invoiceStatus`, `voucherNumber`, `notes`, `efficiencyValue`, `efficiencyUnit`,
                           `isAnomaly`, `isSynced`, `isSyncing`, `createdAt`
                    FROM `fuel_logs_local`
                """.trimIndent())

                database.execSQL("DROP TABLE `fuel_logs_local`")
                database.execSQL("ALTER TABLE `fuel_logs_local_new` RENAME TO `fuel_logs_local`")
            }
        }

        val MIGRATION_33_34 = object : Migration(33, 34) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE vehiculo_oil_changes ADD COLUMN assetType TEXT NOT NULL DEFAULT 'VEHICLE'")
            }
        }

        val MIGRATION_34_35 = object : Migration(34, 35) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Crear tabla vehicle_oil_changes_improved
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `vehicle_oil_changes_improved` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `placa` TEXT NOT NULL,
                        `oil_type` TEXT NOT NULL,
                        `brand_name` TEXT,
                        `quantity` REAL NOT NULL,
                        `km_at_change` INTEGER NOT NULL,
                        `next_change_km` INTEGER NOT NULL,
                        `percentage_used` INTEGER NOT NULL,
                        `air_filter_changed` INTEGER NOT NULL,
                        `date_stamp` TEXT NOT NULL,
                        `oil_durability` TEXT NOT NULL,
                        `requirement_id` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `is_synced` INTEGER NOT NULL,
                        `sync_error` TEXT
                    )
                """.trimIndent())

                // Crear tabla machine_oil_changes_improved
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `machine_oil_changes_improved` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `machine_id` INTEGER NOT NULL,
                        `oil_type` TEXT NOT NULL,
                        `brand_name` TEXT,
                        `quantity` REAL NOT NULL,
                        `hour_stamp` INTEGER NOT NULL,
                        `next_change_hours` INTEGER NOT NULL,
                        `percentage_used` INTEGER NOT NULL,
                        `motor_oil` INTEGER NOT NULL,
                        `hydraulic_oil` INTEGER NOT NULL,
                        `date_stamp` TEXT NOT NULL,
                        `oil_durability` TEXT NOT NULL,
                        `requirement_id` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `is_synced` INTEGER NOT NULL,
                        `sync_error` TEXT
                    )
                """.trimIndent())

                // Crear tabla oil_analysis_sos
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `oil_analysis_sos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `machine_id` INTEGER NOT NULL,
                        `machine_name` TEXT NOT NULL,
                        `analysis_date` TEXT NOT NULL,
                        `oil_type` TEXT NOT NULL,
                        `hours_at_analysis` INTEGER NOT NULL,
                        `next_change_hours` INTEGER NOT NULL,
                        `sos_report_url` TEXT NOT NULL,
                        `approved_by_mechanic` TEXT NOT NULL,
                        `observations` TEXT,
                        `is_approved` INTEGER NOT NULL,
                        `extended_hours` INTEGER NOT NULL,
                        `authorizes_extension` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL,
                        `local_created_at` INTEGER NOT NULL,
                        `is_synced` INTEGER NOT NULL,
                        `sync_error` TEXT
                    )
                """.trimIndent())

                // Crear índices
                database.execSQL("CREATE INDEX IF NOT EXISTS idx_vehicle_oil_changes_improved_placa ON vehicle_oil_changes_improved(placa)")
                database.execSQL("CREATE INDEX IF NOT EXISTS idx_machine_oil_changes_improved_machine_id ON machine_oil_changes_improved(machine_id)")
                database.execSQL("CREATE INDEX IF NOT EXISTS idx_oil_analysis_sos_machine_id ON oil_analysis_sos(machine_id)")
            }
        }

        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN urlImagenSoat TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN urlImagenTecno TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN urlImagenLicencia TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN urlImagenExtintor TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN registrarCambioAceite INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN oilType TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN oilBrandId INTEGER")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN oilIntervalKm INTEGER")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN oilQuantity REAL")
                database.execSQL("ALTER TABLE vehiculo_inspections ADD COLUMN oilAirFilterChanged INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_35_36 = object : Migration(35, 36) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE motos ADD COLUMN marca TEXT DEFAULT ''")
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `moto_oil_changes` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `placa` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `oilType` TEXT NOT NULL,
                        `oilBrandId` INTEGER NOT NULL,
                        `oilBrandName` TEXT NOT NULL,
                        `quantity` REAL,
                        `kmAtChange` INTEGER NOT NULL,
                        `intervalKm` INTEGER NOT NULL,
                        `airFilterChanged` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        /**
         * Migración 36 → 37: reconstruye pending_inspecciones_moto para forzar
         * DEFAULT '' en las columnas agregadas por MIGRATION_23_24/24_25/25_26.
         *
         * Dispositivos que ya ejecutaron esas migraciones antes de que se les
         * agregara DEFAULT '' quedaron con esas columnas sin default en SQLite,
         * lo que no coincide con lo que @ColumnInfo(defaultValue = "") declara
         * en InspeccionMotoEntity y hace fallar la validación de Room al migrar
         * (IllegalStateException: "Migration didn't properly handle").
         * SQLite no soporta ALTER COLUMN, así que se recrea la tabla completa.
         */
        val MIGRATION_36_37 = object : Migration(36, 37) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `pending_inspecciones_moto_new` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `serverId` INTEGER,
                        `uuid` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `idVehiculo` INTEGER NOT NULL,
                        `kilometrajeReportado` INTEGER NOT NULL,
                        `estadoVehiculo` TEXT NOT NULL,
                        `conscienteResponsabilidad` TEXT NOT NULL DEFAULT '',
                        `aprobadoRuta` TEXT NOT NULL DEFAULT '',
                        `observacionesFinales` TEXT NOT NULL,
                        `checkSoat` TEXT NOT NULL,
                        `checkTecno` TEXT NOT NULL,
                        `checkLicencia` TEXT NOT NULL,
                        `checkExtintor` TEXT NOT NULL,
                        `idUbicacion` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL,
                        `fechaSoat` TEXT NOT NULL,
                        `fechaTecno` TEXT NOT NULL,
                        `fechaLicencia` TEXT NOT NULL,
                        `checkNivelAceite` TEXT NOT NULL DEFAULT '',
                        `checkEstadoLlantas` TEXT NOT NULL DEFAULT '',
                        `checkEstadoLuces` TEXT NOT NULL DEFAULT '',
                        `placaVehiculo` TEXT NOT NULL DEFAULT '',
                        `tipoVehiculo` TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())

                database.execSQL("""
                    INSERT INTO `pending_inspecciones_moto_new`
                        (`localId`, `serverId`, `uuid`, `timestamp`, `idVehiculo`,
                         `kilometrajeReportado`, `estadoVehiculo`, `conscienteResponsabilidad`,
                         `aprobadoRuta`, `observacionesFinales`, `checkSoat`, `checkTecno`,
                         `checkLicencia`, `checkExtintor`, `idUbicacion`, `isSynced`, `isSyncing`,
                         `fechaSoat`, `fechaTecno`, `fechaLicencia`, `checkNivelAceite`,
                         `checkEstadoLlantas`, `checkEstadoLuces`, `placaVehiculo`, `tipoVehiculo`)
                    SELECT
                        `localId`, `serverId`, `uuid`, `timestamp`, `idVehiculo`,
                        `kilometrajeReportado`, `estadoVehiculo`, `conscienteResponsabilidad`,
                        `aprobadoRuta`, `observacionesFinales`, `checkSoat`, `checkTecno`,
                        `checkLicencia`, `checkExtintor`, `idUbicacion`, `isSynced`, `isSyncing`,
                        `fechaSoat`, `fechaTecno`, `fechaLicencia`, `checkNivelAceite`,
                        `checkEstadoLlantas`, `checkEstadoLuces`, `placaVehiculo`, `tipoVehiculo`
                    FROM `pending_inspecciones_moto`
                """.trimIndent())

                database.execSQL("DROP TABLE `pending_inspecciones_moto`")
                database.execSQL("ALTER TABLE `pending_inspecciones_moto_new` RENAME TO `pending_inspecciones_moto`")
            }
        }

        /**
         * Migración 37 → 38: mismo problema que MIGRATION_36_37 pero en
         * vehiculo_inspections. Las columnas agregadas por MIGRATION_26_27
         * (urlImagenSoat/Tecno/Licencia/Extintor, registrarCambioAceite, oilType,
         * oilAirFilterChanged) quedaron sin DEFAULT en dispositivos que ya habían
         * migrado antes de que VehiculoInspectionEntity declarara
         * @ColumnInfo(defaultValue = ...) en esos campos.
         */
        val MIGRATION_37_38 = object : Migration(37, 38) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `vehiculo_inspections_new` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `UUID` TEXT NOT NULL,
                        `serverId` INTEGER,
                        `timestamp` INTEGER NOT NULL,
                        `placaVehiculo` TEXT NOT NULL,
                        `marca` TEXT NOT NULL,
                        `tipoVehiculo` TEXT NOT NULL,
                        `kilometrajeReportado` INTEGER NOT NULL,
                        `responsableInspeccion` TEXT NOT NULL,
                        `aprobadoRuta` INTEGER NOT NULL,
                        `observacionesFinales` TEXT NOT NULL,
                        `nivelAceite` TEXT NOT NULL,
                        `nivelRefrigerante` TEXT NOT NULL,
                        `nivelFrenos` TEXT NOT NULL,
                        `estadoLlantas` TEXT NOT NULL,
                        `lucesGeneral` TEXT NOT NULL,
                        `estadoVisual` TEXT NOT NULL,
                        `limpiezaGeneral` TEXT NOT NULL,
                        `checkSoat` TEXT NOT NULL,
                        `checkTecno` TEXT NOT NULL,
                        `checkLicencia` TEXT NOT NULL,
                        `checkExtintor` TEXT NOT NULL,
                        `vigenciaExtintor` TEXT NOT NULL,
                        `fechaVencSoat` TEXT NOT NULL,
                        `fechaVencTecno` TEXT NOT NULL,
                        `fechaVencLicencia` TEXT NOT NULL,
                        `urlImagenSoat` TEXT NOT NULL DEFAULT '',
                        `urlImagenTecno` TEXT NOT NULL DEFAULT '',
                        `urlImagenLicencia` TEXT NOT NULL DEFAULT '',
                        `urlImagenExtintor` TEXT NOT NULL DEFAULT '',
                        `registrarCambioAceite` INTEGER NOT NULL DEFAULT 0,
                        `oilType` TEXT NOT NULL DEFAULT '',
                        `oilBrandId` INTEGER,
                        `oilIntervalKm` INTEGER,
                        `oilQuantity` REAL,
                        `oilAirFilterChanged` INTEGER NOT NULL DEFAULT 0,
                        `tieneBotiquin` INTEGER NOT NULL,
                        `tieneSeñalizacion` INTEGER NOT NULL,
                        `tieneLineasEmergencia` INTEGER NOT NULL,
                        `tieneLlantaRepuesto` INTEGER NOT NULL,
                        `tieneGatoHidraulico` INTEGER NOT NULL,
                        `saludFisica` INTEGER NOT NULL,
                        `saludMental` INTEGER NOT NULL,
                        `sobrio` INTEGER NOT NULL,
                        `medicamentos` INTEGER NOT NULL,
                        `conscienteResponsabilidad` INTEGER NOT NULL,
                        `condicionParaConducir` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    INSERT INTO `vehiculo_inspections_new`
                        (`localId`, `UUID`, `serverId`, `timestamp`, `placaVehiculo`, `marca`,
                         `tipoVehiculo`, `kilometrajeReportado`, `responsableInspeccion`, `aprobadoRuta`,
                         `observacionesFinales`, `nivelAceite`, `nivelRefrigerante`, `nivelFrenos`,
                         `estadoLlantas`, `lucesGeneral`, `estadoVisual`, `limpiezaGeneral`, `checkSoat`,
                         `checkTecno`, `checkLicencia`, `checkExtintor`, `vigenciaExtintor`, `fechaVencSoat`,
                         `fechaVencTecno`, `fechaVencLicencia`, `urlImagenSoat`, `urlImagenTecno`,
                         `urlImagenLicencia`, `urlImagenExtintor`, `registrarCambioAceite`, `oilType`,
                         `oilBrandId`, `oilIntervalKm`, `oilQuantity`, `oilAirFilterChanged`, `tieneBotiquin`,
                         `tieneSeñalizacion`, `tieneLineasEmergencia`, `tieneLlantaRepuesto`,
                         `tieneGatoHidraulico`, `saludFisica`, `saludMental`, `sobrio`, `medicamentos`,
                         `conscienteResponsabilidad`, `condicionParaConducir`, `isSynced`, `isSyncing`)
                    SELECT
                        `localId`, `UUID`, `serverId`, `timestamp`, `placaVehiculo`, `marca`,
                        `tipoVehiculo`, `kilometrajeReportado`, `responsableInspeccion`, `aprobadoRuta`,
                        `observacionesFinales`, `nivelAceite`, `nivelRefrigerante`, `nivelFrenos`,
                        `estadoLlantas`, `lucesGeneral`, `estadoVisual`, `limpiezaGeneral`, `checkSoat`,
                        `checkTecno`, `checkLicencia`, `checkExtintor`, `vigenciaExtintor`, `fechaVencSoat`,
                        `fechaVencTecno`, `fechaVencLicencia`, `urlImagenSoat`, `urlImagenTecno`,
                        `urlImagenLicencia`, `urlImagenExtintor`, `registrarCambioAceite`, `oilType`,
                        `oilBrandId`, `oilIntervalKm`, `oilQuantity`, `oilAirFilterChanged`, `tieneBotiquin`,
                        `tieneSeñalizacion`, `tieneLineasEmergencia`, `tieneLlantaRepuesto`,
                        `tieneGatoHidraulico`, `saludFisica`, `saludMental`, `sobrio`, `medicamentos`,
                        `conscienteResponsabilidad`, `condicionParaConducir`, `isSynced`, `isSyncing`
                    FROM `vehiculo_inspections`
                """.trimIndent())

                database.execSQL("DROP TABLE `vehiculo_inspections`")
                database.execSQL("ALTER TABLE `vehiculo_inspections_new` RENAME TO `vehiculo_inspections`")
            }
        }

        /**
         * Migración 38 → 39: mismo problema, esta vez preventivo en
         * vehiculo_oil_changes.assetType (agregada por MIGRATION_33_34). No se
         * confirmó una falla real en este caso, pero sigue el mismo patrón de
         * ALTER TABLE + @ColumnInfo(defaultValue) que ya rompió otras dos tablas,
         * así que se cierra por consistencia antes de que aparezca en producción.
         */
        val MIGRATION_38_39 = object : Migration(38, 39) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `vehiculo_oil_changes_new` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `placa` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `oilType` TEXT NOT NULL,
                        `oilBrandId` INTEGER NOT NULL,
                        `oilBrandName` TEXT NOT NULL,
                        `quantity` REAL,
                        `kmAtChange` INTEGER NOT NULL,
                        `intervalKm` INTEGER NOT NULL,
                        `airFilterChanged` INTEGER NOT NULL,
                        `assetType` TEXT NOT NULL DEFAULT 'VEHICLE',
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    INSERT INTO `vehiculo_oil_changes_new`
                        (`localId`, `placa`, `timestamp`, `oilType`, `oilBrandId`, `oilBrandName`,
                         `quantity`, `kmAtChange`, `intervalKm`, `airFilterChanged`, `assetType`,
                         `isSynced`, `isSyncing`)
                    SELECT
                        `localId`, `placa`, `timestamp`, `oilType`, `oilBrandId`, `oilBrandName`,
                        `quantity`, `kmAtChange`, `intervalKm`, `airFilterChanged`, `assetType`,
                        `isSynced`, `isSyncing`
                    FROM `vehiculo_oil_changes`
                """.trimIndent())

                database.execSQL("DROP TABLE `vehiculo_oil_changes`")
                database.execSQL("ALTER TABLE `vehiculo_oil_changes_new` RENAME TO `vehiculo_oil_changes`")
            }
        }

        /**
         * Migración 39 → 40: elimina las tablas del módulo de combustibles
         * (fuel_logs_local, fuel_stations_local). El módulo se retiró de las
         * entidades de @Database (ver rama desarrollo-modulo-combustibles) sin
         * subir la versión, lo que dejaba el hash de esquema de Room
         * desincronizado en cualquier instalación que ya hubiera llegado a la
         * versión 39 con esas tablas presentes, y la app crasheaba al abrir
         * con "Room cannot verify the data integrity" (checkIdentity).
         */
        val MIGRATION_39_40 = object : Migration(39, 40) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP TABLE IF EXISTS `fuel_logs_local`")
                database.execSQL("DROP TABLE IF EXISTS `fuel_stations_local`")
            }
        }

        // MachineOilChangeImprovedEntity nunca tuvo consumidores reales (sin
        // repositorio, sin caso de uso, sin UI) — se retira sin reemplazo.
        val MIGRATION_40_41 = object : Migration(40, 41) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP TABLE IF EXISTS `machine_oil_changes_improved`")
            }
        }

        // VehicleOilChangeImprovedEntity nunca tuvo consumidores reales (sin
        // repositorio, sin caso de uso, sin UI) — se retira sin reemplazo. Los
        // endpoints /v1/improved-oil-changes/* que la acompañaban en ApiService
        // tampoco tenían controlador en el backend (nunca se implementaron).
        val MIGRATION_41_42 = object : Migration(41, 42) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP TABLE IF EXISTS `vehicle_oil_changes_improved`")
            }
        }

        // OilAnalysisSosEntity nunca tuvo consumidores reales (sin repositorio, sin
        // caso de uso, sin UI) ni del lado backend (sin controlador) — mismo patrón
        // que MachineOilChangeImproved/VehicleOilChangeImproved.
        val MIGRATION_42_43 = object : Migration(42, 43) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP TABLE IF EXISTS `oil_analysis_sos`")
            }
        }

        /**
         * Migración 43 → 44: módulo Subestaciones (Civil). Crea la tabla de ejecuciones
         * pendientes (mismo patrón que pending_forms: UUID + isSynced/isSyncing para
         * idempotencia y lock atómico de sync) y los catálogos cacheados de estaciones/
         * actividades (mismo patrón que `machines`: id sin autogenerar porque viene del
         * servidor, clearAndInsert reemplaza todo). También agrega la 3ª FK polimórfica
         * nullable a pending_images para que la evidencia de una ejecución use el mismo
         * ImageDao/ImageSyncWorker que ya usan Form y Vehículo.
         */
        val MIGRATION_43_44 = object : Migration(43, 44) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `pending_mant_ejecucion` (
                        `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `serverId` INTEGER,
                        `uuidCliente` TEXT NOT NULL,
                        `fecha` TEXT NOT NULL,
                        `mesEjecucion` INTEGER NOT NULL,
                        `semanaEjecucion` INTEGER NOT NULL,
                        `estacionId` INTEGER NOT NULL,
                        `estacionNombre` TEXT NOT NULL,
                        `tipoMantenimiento` TEXT NOT NULL,
                        `tipoActividad` TEXT NOT NULL,
                        `actividadId` INTEGER,
                        `actividadNombre` TEXT,
                        `programacionId` INTEGER,
                        `esProgramada` INTEGER NOT NULL,
                        `motivoNoCatalogado` TEXT,
                        `resultado` TEXT NOT NULL,
                        `observaciones` TEXT NOT NULL,
                        `descripcionLibre` TEXT,
                        `isSynced` INTEGER NOT NULL,
                        `isSyncing` INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `mant_estacion_cache` (
                        `id` INTEGER PRIMARY KEY NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `tipo` TEXT NOT NULL,
                        `frecuenciaBase` TEXT NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `mant_actividad_cache` (
                        `id` INTEGER PRIMARY KEY NOT NULL,
                        `nombre` TEXT NOT NULL
                    )
                """.trimIndent())
                database.execSQL("ALTER TABLE pending_images ADD COLUMN ejecucionUUID TEXT")
            }
        }

        /**
         * Migración 44 → 45: agrega `syncFallido` a `pending_mant_ejecucion` — antes
         * un fallo persistente de envío (red/servidor) era indistinguible de "todavía
         * no hay señal, esperando". Se limpia (`syncFallido=0`) cada vez que se
         * reintenta el envío (ver `EjecucionDao.acquireLock`), y se marca en `1` solo
         * cuando `syncEjecucion` falla de verdad.
         */
        val MIGRATION_44_45 = object : Migration(44, 45) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE pending_mant_ejecucion ADD COLUMN syncFallido INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migración 45 → 46: revierte la simplificación "online-first" del MVP de
         * Subestaciones para Cronograma/Pendientes/Indicadores/Detalle (ver
         * SubestacionRepository) — en modo avión esas 4 pantallas se quedaban vacías o
         * rotas porque dependían de golpear el backend en cada carga. Crea:
         * - `mant_cumplimiento_cache`: caché de la respuesta de cumplimiento del backend
         *   (ejecutado/cumple ya calculados server-side, no recalculados en cliente), una
         *   fila por programacionId — alimenta Cronograma (por año+mes) y Pendientes/Home
         *   (por año, hasta el mes actual).
         * - `mant_ejecucion_detalle_cache`: caché bajo demanda del detalle de una
         *   ejecución ya consultada (JSON crudo de la respuesta, id = ejecucionId), para
         *   poder volver a verla sin señal tras la primera consulta exitosa.
         */
        val MIGRATION_45_46 = object : Migration(45, 46) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `mant_cumplimiento_cache` (
                        `programacionId` INTEGER PRIMARY KEY NOT NULL,
                        `anio` INTEGER NOT NULL,
                        `mes` INTEGER NOT NULL,
                        `estacionId` INTEGER NOT NULL,
                        `estacionNombre` TEXT NOT NULL,
                        `estacionTipo` TEXT NOT NULL,
                        `actividadId` INTEGER NOT NULL,
                        `actividadNombre` TEXT NOT NULL,
                        `disciplina` TEXT NOT NULL,
                        `ejecutado` INTEGER NOT NULL,
                        `cumple` INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `mant_ejecucion_detalle_cache` (
                        `id` INTEGER PRIMARY KEY NOT NULL,
                        `json` TEXT NOT NULL,
                        `cachedAt` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        /**
         * Migración 46 → 47: agrega `mant_ejecucion_no_programada_cache` — caché de
         * ejecuciones NO programadas (sin cita de cronograma, `esProgramada=false`) de todas
         * las estaciones. Antes de esta migración, una actividad civil "no prevista" que sí
         * se había registrado en el servidor nunca aparecía en la pestaña "Realizadas" de
         * Pendientes, porque esa pestaña solo leía `mant_cumplimiento_cache`
         * (alimentado por v_mant_cumplimiento, que arranca desde mant_programacion y por
         * diseño nunca incluye ejecuciones sin programacionId). Ver
         * EjecucionNoProgramadaCacheEntity y GET /api/v1/substation/ejecuciones
         * (estacionId ahora opcional, + filtro esProgramada opcional en el backend).
         */
        val MIGRATION_46_47 = object : Migration(46, 47) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `mant_ejecucion_no_programada_cache` (
                        `ejecucionId` INTEGER PRIMARY KEY NOT NULL,
                        `anio` INTEGER NOT NULL,
                        `mes` INTEGER NOT NULL,
                        `estacionId` INTEGER NOT NULL,
                        `estacionNombre` TEXT NOT NULL,
                        `actividadNombre` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        /**
         * Migración 47 → 48: agrega `pending_images.tipo` (FORM/SUBESTACION). Antes de esta
         * columna, `SyncPendingImagesUseCase` no tenía forma de distinguir de dónde venía
         * cada fila de `pending_images` y enviaba TODAS a `v1/inspection/{id}/image` — para
         * las fotos de evidencia de Subestaciones (join agregado en MIGRATION_46_47 vía
         * pending_mant_ejecucion) eso subía la foto al endpoint de inspección de vehículo
         * usando el id de la ejecución como si fuera un id de inspección, en vez de
         * `v1/substation/ejecuciones/{id}/evidencia`. Las filas existentes se marcan 'FORM'
         * por DEFAULT: no hay usuarios en producción todavía (módulo Subestaciones aún en
         * construcción), así que no hace falta backfill real.
         */
        val MIGRATION_47_48 = object : Migration(47, 48) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `pending_images` ADD COLUMN `tipo` TEXT NOT NULL DEFAULT 'FORM'"
                )
                database.execSQL(
                    "UPDATE `pending_images` SET `tipo` = 'SUBESTACION' WHERE `ejecucionUUID` IS NOT NULL"
                )
            }
        }

        /**
         * Cada registro pendiente guarda su dueño (propietarioId) y sesion_actual dice quién está
         * en sesión: las colas solo envían lo del usuario en sesión. Antes, si el técnico A dejaba
         * registros sin enviar y entraba B en el mismo teléfono, se enviaban a nombre de B.
         * Los registros ya existentes quedan con NULL (= de la sesión actual), como hasta ahora.
         */
        val MIGRATION_49_50 = object : Migration(49, 50) {
            override fun migrate(database: SupportSQLiteDatabase) {
                listOf(
                    "pending_forms", "maintenance_forms", "pending_inspecciones_moto", "vehiculo_inspections",
                    "vehiculo_oil_changes", "moto_oil_changes", "pending_mant_ejecucion"
                ).forEach { tabla ->
                    database.execSQL("ALTER TABLE `$tabla` ADD COLUMN `propietarioId` INTEGER")
                }
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sesion_actual` (`id` INTEGER NOT NULL, `usuarioId` INTEGER, PRIMARY KEY(`id`))"
                )
            }
        }

        /**
         * Órdenes de trabajo (OT-EB): la lista "Prioritarias" en caché (por usuario, los teléfonos se
         * comparten) y la orden que ejecuta cada registro pendiente.
         */
        val MIGRATION_50_51 = object : Migration(50, 51) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_orden_asignada_cache` (`id` INTEGER NOT NULL, `usuarioId` INTEGER NOT NULL, " +
                        "`consecutivo` TEXT NOT NULL, `prioridad` TEXT NOT NULL, `fechaLimite` TEXT NOT NULL, `vencida` INTEGER NOT NULL, " +
                        "`estacionId` INTEGER NOT NULL, `estacionNombre` TEXT NOT NULL, `actividadId` INTEGER NOT NULL, " +
                        "`actividadNombre` TEXT NOT NULL, `instrucciones` TEXT NOT NULL, `hallazgoFecha` TEXT NOT NULL, " +
                        "`hallazgoResultado` TEXT NOT NULL, `hallazgoObservaciones` TEXT NOT NULL, `motivoDevolucion` TEXT, " +
                        "`fotosHallazgo` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `ordenId` INTEGER")
            }
        }

        /**
         * La caché de órdenes pasa a llave (orden, usuario): una orden para cualquiera está una vez por
         * operario. Es solo caché (se vuelve a llenar al sincronizar): se recrea vacía.
         */
        val MIGRATION_52_53 = object : Migration(52, 53) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP TABLE IF EXISTS `mant_orden_asignada_cache`")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_orden_asignada_cache` (`id` INTEGER NOT NULL, `usuarioId` INTEGER NOT NULL, " +
                        "`consecutivo` TEXT NOT NULL, `prioridad` TEXT NOT NULL, `fechaLimite` TEXT NOT NULL, `vencida` INTEGER NOT NULL, " +
                        "`estacionId` INTEGER NOT NULL, `estacionNombre` TEXT NOT NULL, `actividadId` INTEGER NOT NULL, " +
                        "`actividadNombre` TEXT NOT NULL, `instrucciones` TEXT NOT NULL, `hallazgoFecha` TEXT NOT NULL, " +
                        "`hallazgoResultado` TEXT NOT NULL, `hallazgoObservaciones` TEXT NOT NULL, `motivoDevolucion` TEXT, " +
                        "`fotosHallazgo` TEXT NOT NULL, `paraCualquiera` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`, `usuarioId`))"
                )
            }
        }

        /** Orden de trabajo para cualquier operario (la ven todos hasta que alguien la registra). */
        val MIGRATION_51_52 = object : Migration(51, 52) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `mant_orden_asignada_cache` ADD COLUMN `paraCualquiera` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * Presión de llantas: caché del perfil de cada activo y lecturas (JSON) en las tres colas de
         * inspección. Las inspecciones ya pendientes quedan sin lecturas ("").
         */
        val MIGRATION_53_54 = object : Migration(53, 54) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `llanta_config_cache` (`tipoActivo` TEXT NOT NULL, `activoId` INTEGER NOT NULL, " +
                        "`perfilNombre` TEXT NOT NULL, `posicionesJson` TEXT NOT NULL, PRIMARY KEY(`tipoActivo`, `activoId`))"
                )
                database.execSQL("ALTER TABLE `pending_forms` ADD COLUMN `presionesLlantasJson` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `pending_inspecciones_moto` ADD COLUMN `presionesLlantasJson` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `vehiculo_inspections` ADD COLUMN `presionesLlantasJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Disciplina Eléctrico: actividades, órdenes y registros pendientes guardan su disciplina
         * (lo anterior queda en CIVIL, que era lo único que se capturaba), los registros guardan lo
         * marcado en «¿Qué se intervino?», y se cachean los conjuntos y elementos para usarlos sin señal.
         */
        val MIGRATION_54_55 = object : Migration(54, 55) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_actividad_cache` ADD COLUMN `disciplina` TEXT NOT NULL DEFAULT 'CIVIL'")
                database.execSQL("ALTER TABLE `mant_orden_asignada_cache` ADD COLUMN `disciplina` TEXT NOT NULL DEFAULT 'CIVIL'")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `disciplina` TEXT NOT NULL DEFAULT 'CIVIL'")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `conjuntoIds` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `elementoIds` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `conjuntoOtro` TEXT")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `elementoOtro` TEXT")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_intervenido_cache` (`tipo` TEXT NOT NULL, `id` INTEGER NOT NULL, " +
                        "`nombre` TEXT NOT NULL, `disciplina` TEXT NOT NULL, PRIMARY KEY(`tipo`, `id`))"
                )
            }
        }

        /** Ícono de cada conjunto, elegido desde Configuración en la web. */
        val MIGRATION_55_56 = object : Migration(55, 56) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_intervenido_cache` ADD COLUMN `icono` TEXT")
            }
        }

        /**
         * Disciplinas y sus características (lo que el backend sirve en GET /substation/disciplinas).
         * Se siembra con lo que traía el backend al publicar esta versión para que un teléfono que se
         * actualiza sin señal siga pudiendo registrar; la primera sincronización del catálogo lo
         * reemplaza con lo del backend.
         */
        val MIGRATION_56_57 = object : Migration(56, 57) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_disciplina_cache` (`codigo` TEXT NOT NULL, `nombre` TEXT NOT NULL, " +
                        "`sigla` TEXT NOT NULL, `orden` INTEGER NOT NULL, `capturaMovil` INTEGER NOT NULL, " +
                        "`conjuntos` TEXT NOT NULL, `usaElementos` INTEGER NOT NULL, `usaEquipos` INTEGER NOT NULL, " +
                        "`usaControles` INTEGER NOT NULL, PRIMARY KEY(`codigo`))"
                )
                database.execSQL(
                    "INSERT OR IGNORE INTO `mant_disciplina_cache` VALUES " +
                        "('CIVIL', 'Civil', 'C', 1, 1, 'NO', 0, 0, 0), " +
                        "('ELECTRICO', 'Eléctrico', 'E', 2, 1, 'OPCIONAL', 1, 0, 0), " +
                        "('ELECTROMECANICO', 'Electromecánico', 'M', 3, 0, 'OBLIGATORIO', 1, 0, 0)"
                )
            }
        }

        /**
         * Cada conjunto con sus elementos (backend V54): caché de lo que tiene adentro cada conjunto, y en
         * la cola cada elemento marcado con su conjunto (JSON). Las visitas encoladas antes siguen
         * enviando `elementoIds` (sin conjunto).
         */
        /**
         * Las disciplinas como las sirve hoy el backend (V54), para una base recién creada (instalación
         * nueva o borrada). Sin ellas la app no sabe qué disciplinas registrar y el inicio mostraba
         * "0 citas" hasta que una sincronización las trajera (sin red o con un backend anterior a V53,
         * nunca). La primera sincronización del catálogo las reemplaza con lo del backend.
         */
        private const val SEMILLA_DISCIPLINAS =
            "INSERT OR IGNORE INTO `mant_disciplina_cache` (`codigo`, `nombre`, `sigla`, `orden`, `capturaMovil`, " +
                "`conjuntos`, `usaElementos`, `usaEquipos`, `usaControles`) VALUES " +
                "('CIVIL', 'Civil', 'C', 1, 1, 'NO', 0, 0, 0), " +
                "('ELECTRICO', 'Eléctrico', 'E', 2, 1, 'OBLIGATORIO', 1, 0, 0), " +
                "('ELECTROMECANICO', 'Electromecánico', 'M', 3, 0, 'OBLIGATORIO', 1, 0, 0)"

        /** Siembra las disciplinas al crear la base (ver [SEMILLA_DISCIPLINAS]). */
        val SEMBRAR_AL_CREAR = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(SEMILLA_DISCIPLINAS)
            }
        }

        val MIGRATION_57_58 = object : Migration(57, 58) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_conjunto_elemento_cache` (`conjuntoId` INTEGER NOT NULL, " +
                        "`elementoId` INTEGER NOT NULL, `nombre` TEXT NOT NULL, `pideDetalle` INTEGER NOT NULL, " +
                        "`orden` INTEGER NOT NULL, PRIMARY KEY(`conjuntoId`, `elementoId`))"
                )
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `elementosMarcadosJson` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `elementosOtrosJson` TEXT NOT NULL DEFAULT ''")
                // Un teléfono que nunca recibió disciplinas (instalado sin red o contra un backend sin V53)
                // queda con la lista vacía; INSERT OR IGNORE no toca las que ya trajo del backend.
                database.execSQL(SEMILLA_DISCIPLINAS)
            }
        }

        /**
         * Hoja de vida (backend V55): caché de equipos por estación, repuestos de cada elemento, si un
         * conjunto tiene varios equipos o lleva horas, el paso «Repuestos» de la disciplina, y los
         * repuestos y horas de las visitas en cola. Lo encolado antes queda sin repuestos ni horas.
         */
        val MIGRATION_58_59 = object : Migration(58, 59) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_equipo_cache` (`id` INTEGER NOT NULL, `estacionId` INTEGER NOT NULL, " +
                        "`conjuntoId` INTEGER NOT NULL, `nombre` TEXT NOT NULL, `llevaHoras` INTEGER NOT NULL, " +
                        "`orden` INTEGER NOT NULL, `ultimaLecturaHoras` INTEGER, `ultimaLecturaFecha` TEXT, PRIMARY KEY(`id`))"
                )
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `repuestosJson` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `mant_intervenido_cache` ADD COLUMN `variosEquipos` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `mant_intervenido_cache` ADD COLUMN `llevaHoras` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `mant_disciplina_cache` ADD COLUMN `usaRepuestos` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `repuestosJson` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `lecturasHorasJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Disciplina de las actividades no programadas de «Realizadas» (antes salían todas como Civil). Las filas
         * viejas quedan con "" (sin etiqueta) hasta que Pendientes vuelve a bajar el año.
         */
        val MIGRATION_60_61 = object : Migration(60, 61) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_ejecucion_no_programada_cache` ADD COLUMN `disciplina` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Electromecánico (backend V59): los conjuntos de cada equipo (D10, el mismo motor en Eléctrico y en
         * Electromecánico) y su subsistema (D12); las medidas de cada elemento (D13); y si la disciplina pregunta
         * por componentes críticos (pregunta 21). Todo se llena con la próxima descarga del catálogo. Lo encolado
         * no cambia de columnas: el crítico y las medidas viajan dentro de `elementosMarcadosJson`.
         */
        val MIGRATION_61_62 = object : Migration(61, 62) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_equipo_cache` ADD COLUMN `conjuntoIds` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `mant_equipo_cache` ADD COLUMN `subsistemaId` INTEGER")
                database.execSQL("ALTER TABLE `mant_equipo_cache` ADD COLUMN `subsistemaNombre` TEXT")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `medidasJson` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `mant_disciplina_cache` ADD COLUMN `usaCriticos` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Rechazo permanente del servidor (un 4xx que no es de sesión ni de espera): la visita guarda el motivo
         * (`errorServidor`), queda `rechazado` y deja de reintentarse sola; desde la Cola el técnico la reintenta
         * o la descarta (`descartado`, borrado lógico). Lo que ya está en cola sigue igual (0 y 0).
         */
        val MIGRATION_62_63 = object : Migration(62, 63) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `errorServidor` TEXT")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `rechazado` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `descartado` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** «Dónde está el problema» de la orden asignada: se llena con la próxima descarga de órdenes. */
        val MIGRATION_63_64 = object : Migration(63, 64) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_orden_asignada_cache` ADD COLUMN `dondeProblemaJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * «¿Por qué no se hizo a tiempo?» de una cita vencida: el catálogo de motivos (se llena con la próxima
         * descarga) y el motivo elegido en la visita encolada. Lo que ya está en cola queda sin motivo (null).
         */
        val MIGRATION_64_65 = object : Migration(64, 65) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_motivo_retraso_cache` (`id` INTEGER NOT NULL, `nombre` TEXT NOT NULL, " +
                        "`orden` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `motivoRetrasoId` INTEGER")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `motivoRetrasoDetalle` TEXT")
            }
        }

        /**
         * Electromecánico (backend V61): estado por elemento (la disciplina dice si lo pide), conjuntos por par
         * motor-bomba, elementos con su propio paso o con lista de repuestos, el papel de cada equipo en el par
         * y el crítico escrito de la visita encolada. El estado y el grupo de las medidas viajan en los JSON que ya
         * existían. Todo se llena con la próxima descarga; lo que ya está en cola queda sin crítico escrito.
         */
        val MIGRATION_65_66 = object : Migration(65, 66) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_disciplina_cache` ADD COLUMN `usaEstado` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `mant_intervenido_cache` ADD COLUMN `esPar` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `destino` TEXT")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `pasoPropio` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `listaRepuestosId` INTEGER")
                database.execSQL("ALTER TABLE `mant_equipo_cache` ADD COLUMN `rolPar` TEXT")
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `criticoOtro` TEXT")
            }
        }

        /**
         * Citas sin mes (backend V62): `mes` pasa a admitir null y se guarda el plazo. SQLite no cambia el NOT NULL
         * de una columna: se recrea la tabla con lo que tenía (es una caché, pero así no queda vacía sin señal).
         */
        val MIGRATION_66_67 = object : Migration(66, 67) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_cumplimiento_cache_new` (`programacionId` INTEGER NOT NULL, " +
                        "`anio` INTEGER NOT NULL, `mes` INTEGER, `estacionId` INTEGER NOT NULL, `estacionNombre` TEXT NOT NULL, " +
                        "`estacionTipo` TEXT NOT NULL, `actividadId` INTEGER NOT NULL, `actividadNombre` TEXT NOT NULL, " +
                        "`disciplina` TEXT NOT NULL, `ejecutado` INTEGER NOT NULL, `cumple` INTEGER NOT NULL, `plazo` TEXT, " +
                        "PRIMARY KEY(`programacionId`))"
                )
                database.execSQL(
                    "INSERT INTO `mant_cumplimiento_cache_new` (programacionId, anio, mes, estacionId, estacionNombre, estacionTipo, " +
                        "actividadId, actividadNombre, disciplina, ejecutado, cumple) SELECT programacionId, anio, mes, estacionId, " +
                        "estacionNombre, estacionTipo, actividadId, actividadNombre, disciplina, ejecutado, cumple FROM `mant_cumplimiento_cache`"
                )
                database.execSQL("DROP TABLE `mant_cumplimiento_cache`")
                database.execSQL("ALTER TABLE `mant_cumplimiento_cache_new` RENAME TO `mant_cumplimiento_cache`")
            }
        }

        /** Nombre de la lista de repuestos de un elemento (backend V61): se llena con la próxima descarga del catálogo. */
        val MIGRATION_67_68 = object : Migration(67, 68) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `listaRepuestosNombre` TEXT")
            }
        }

        /**
         * Colas de flota (auditoría E2E 2026-12-16). Un registro que el servidor rechaza (4xx permanente) queda
         * `rechazado` con el motivo y deja de reintentarse solo, como las visitas de subestación (63): antes se
         * reenviaba para siempre sin avisar. Desde la lista de pendientes se reintenta o se elimina.
         * Los cambios de aceite llevan además un `uuidCliente` para que un reintento no duplique (backend V64);
         * los que ya estaban en cola reciben uno nuevo aquí.
         */
        val MIGRATION_68_69 = object : Migration(68, 69) {
            private val NUEVO_UUID = "lower(hex(randomblob(4))) || '-' || lower(hex(randomblob(2))) || '-4' || " +
                "substr(lower(hex(randomblob(2))), 2) || '-' || substr('89ab', 1 + (abs(random()) % 4), 1) || " +
                "substr(lower(hex(randomblob(2))), 2) || '-' || lower(hex(randomblob(6)))"

            override fun migrate(database: SupportSQLiteDatabase) {
                for (tabla in listOf("pending_forms", "vehiculo_inspections", "pending_inspecciones_moto",
                        "vehiculo_oil_changes", "moto_oil_changes")) {
                    database.execSQL("ALTER TABLE `$tabla` ADD COLUMN `rechazado` INTEGER NOT NULL DEFAULT 0")
                    database.execSQL("ALTER TABLE `$tabla` ADD COLUMN `errorServidor` TEXT")
                }
                // maintenance_forms ya tenía syncError para el motivo.
                database.execSQL("ALTER TABLE `maintenance_forms` ADD COLUMN `rechazado` INTEGER NOT NULL DEFAULT 0")
                for (tabla in listOf("maintenance_forms", "vehiculo_oil_changes", "moto_oil_changes")) {
                    database.execSQL("ALTER TABLE `$tabla` ADD COLUMN `uuidCliente` TEXT NOT NULL DEFAULT ''")
                    database.execSQL("UPDATE `$tabla` SET `uuidCliente` = $NUEVO_UUID")
                }
            }
        }

        /**
         * Aviso de cita no enlazada (auditoría S-04): la visita se envió con cita, el servidor la guardó
         * pero sin cumplir la cita (ya registrada por otra persona). La Cola la muestra hasta «Entendido».
         */
        val MIGRATION_69_70 = object : Migration(69, 70) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `pending_mant_ejecucion` ADD COLUMN `avisoCita` TEXT")
            }
        }

        /**
         * Pieza única de un par (QA 2026-12-21, 4.ª ronda): lo compartido del motor y la bomba que es una sola pieza
         * («Acoplamiento») no pregunta «¿En cuál?» en los repuestos. Se llena con la próxima descarga del catálogo.
         */
        val MIGRATION_70_71 = object : Migration(70, 71) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `piezaUnica` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * El tipo de equipo como plantilla (backend V74): el mismo elemento puede venir varias veces en un conjunto, una
         * propia y una por cada tipo de equipo. La llave de `mant_conjunto_elemento_cache` pasa a ser (conjunto,
         * elemento, tipo); SQLite no cambia una llave, así que se recrea la tabla y lo que había queda como propio
         * (tipoEquipoId = 0) hasta la próxima descarga. El conjunto guarda su tipo por defecto y el equipo su tipo y los
         * componentes que no tiene.
         */
        val MIGRATION_71_72 = object : Migration(71, 72) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_conjunto_elemento_cache_new` (`conjuntoId` INTEGER NOT NULL, " +
                        "`elementoId` INTEGER NOT NULL, `nombre` TEXT NOT NULL, `pideDetalle` INTEGER NOT NULL, " +
                        "`orden` INTEGER NOT NULL, `repuestosJson` TEXT NOT NULL DEFAULT '', `vidaCompletoMeses` INTEGER, " +
                        "`vidaCompletoHoras` INTEGER, `medidasJson` TEXT NOT NULL DEFAULT '', `destino` TEXT, " +
                        "`pasoPropio` INTEGER NOT NULL DEFAULT 0, `listaRepuestosId` INTEGER, `listaRepuestosNombre` TEXT, " +
                        "`piezaUnica` INTEGER NOT NULL DEFAULT 0, `tipoEquipoId` INTEGER NOT NULL DEFAULT 0, " +
                        "`tipoComponenteId` INTEGER, PRIMARY KEY(`conjuntoId`, `elementoId`, `tipoEquipoId`))"
                )
                database.execSQL(
                    "INSERT INTO `mant_conjunto_elemento_cache_new` (conjuntoId, elementoId, nombre, pideDetalle, orden, " +
                        "repuestosJson, vidaCompletoMeses, vidaCompletoHoras, medidasJson, destino, pasoPropio, " +
                        "listaRepuestosId, listaRepuestosNombre, piezaUnica, tipoEquipoId, tipoComponenteId) " +
                        "SELECT conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, vidaCompletoMeses, " +
                        "vidaCompletoHoras, medidasJson, destino, pasoPropio, listaRepuestosId, listaRepuestosNombre, " +
                        "piezaUnica, 0, NULL FROM `mant_conjunto_elemento_cache`"
                )
                database.execSQL("DROP TABLE `mant_conjunto_elemento_cache`")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache_new` RENAME TO `mant_conjunto_elemento_cache`")
                database.execSQL("ALTER TABLE `mant_intervenido_cache` ADD COLUMN `tipoEquipoId` INTEGER")
                database.execSQL("ALTER TABLE `mant_intervenido_cache` ADD COLUMN `tipoEquipoBombaId` INTEGER")
                database.execSQL("ALTER TABLE `mant_equipo_cache` ADD COLUMN `tipoEquipoId` INTEGER")
                database.execSQL("ALTER TABLE `mant_equipo_cache` ADD COLUMN `componentesQuitados` TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Semana del mes de la cita (backend V76): se llena con la próxima descarga del cronograma. */
        val MIGRATION_72_73 = object : Migration(72, 73) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_cumplimiento_cache` ADD COLUMN `semana` INTEGER")
            }
        }

        /**
         * Pieza solo de un equipo (backend V78): el mismo elemento puede venir también una vez por cada equipo que lo tiene
         * como suyo, así que `equipoId` entra en la llave de `mant_conjunto_elemento_cache`. SQLite no cambia una llave: se
         * recrea la tabla y lo que había se conserva tal cual (equipoId = 0) hasta la próxima descarga.
         */
        val MIGRATION_73_74 = object : Migration(73, 74) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mant_conjunto_elemento_cache_new` (`conjuntoId` INTEGER NOT NULL, " +
                        "`elementoId` INTEGER NOT NULL, `nombre` TEXT NOT NULL, `pideDetalle` INTEGER NOT NULL, " +
                        "`orden` INTEGER NOT NULL, `repuestosJson` TEXT NOT NULL DEFAULT '', `vidaCompletoMeses` INTEGER, " +
                        "`vidaCompletoHoras` INTEGER, `medidasJson` TEXT NOT NULL DEFAULT '', `destino` TEXT, " +
                        "`pasoPropio` INTEGER NOT NULL DEFAULT 0, `listaRepuestosId` INTEGER, `listaRepuestosNombre` TEXT, " +
                        "`piezaUnica` INTEGER NOT NULL DEFAULT 0, `tipoEquipoId` INTEGER NOT NULL DEFAULT 0, " +
                        "`tipoComponenteId` INTEGER, `equipoId` INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(`conjuntoId`, `elementoId`, `tipoEquipoId`, `equipoId`))"
                )
                val columnas = "conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, vidaCompletoMeses, " +
                    "vidaCompletoHoras, medidasJson, destino, pasoPropio, listaRepuestosId, listaRepuestosNombre, " +
                    "piezaUnica, tipoEquipoId, tipoComponenteId"
                database.execSQL(
                    "INSERT INTO `mant_conjunto_elemento_cache_new` ($columnas, equipoId) " +
                        "SELECT $columnas, 0 FROM `mant_conjunto_elemento_cache`"
                )
                database.execSQL("DROP TABLE `mant_conjunto_elemento_cache`")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache_new` RENAME TO `mant_conjunto_elemento_cache`")
            }
        }

        /** Vida útil de «Se cambió completo» (backend V58): se llena con la próxima descarga del catálogo. */
        val MIGRATION_59_60 = object : Migration(59, 60) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `vidaCompletoMeses` INTEGER")
                database.execSQL("ALTER TABLE `mant_conjunto_elemento_cache` ADD COLUMN `vidaCompletoHoras` INTEGER")
            }
        }

        /** Foto pendiente cuyo archivo ya no existe: deja de reintentarse y la Cola lo avisa. */
        val MIGRATION_48_49 = object : Migration(48, 49) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `pending_images` ADD COLUMN `perdida` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }
    abstract fun formDao(): FormDao
    abstract fun machineDao(): MachineDao
    abstract fun logDao(): LogDao
    abstract fun machineOilChangeDao(): MachineOilChangeDao
    abstract fun oilDao(): OilDao
    abstract fun imageDao(): ImageDao
    abstract fun motoDao(): MotoDao
    abstract fun ubicacionDao(): UbicacionDao
    abstract fun inspeccionMotoDao(): InspeccionMotoDao
    abstract fun documentoMotoDao(): DocumentoMotoDao
    abstract fun vehiculoInspectionDao(): VehiculoInspectionDao
    abstract fun vehiculoDao(): VehiculoDao
    abstract fun documentoVehiculoDao(): DocumentoVehiculoDao
    abstract fun vehiculoOilChangeDao(): VehiculoOilChangeDao
    abstract fun motoOilChangeDao(): MotoOilChangeDao
    abstract fun ejecucionDao(): EjecucionDao
    abstract fun estacionCacheDao(): EstacionCacheDao
    abstract fun actividadCacheDao(): ActividadCacheDao
    abstract fun cumplimientoCacheDao(): CumplimientoCacheDao
    abstract fun ejecucionDetalleCacheDao(): EjecucionDetalleCacheDao
    abstract fun ejecucionNoProgramadaCacheDao(): EjecucionNoProgramadaCacheDao
    abstract fun propietarioColasDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.PropietarioColasDao
    abstract fun ordenAsignadaCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.OrdenAsignadaCacheDao
    abstract fun llantaConfigCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.LlantaConfigCacheDao
    abstract fun itemIntervenidoCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ItemIntervenidoCacheDao
    abstract fun disciplinaCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DisciplinaCacheDao
    abstract fun conjuntoElementoCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ConjuntoElementoCacheDao
    abstract fun equipoCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EquipoCacheDao
    abstract fun motivoRetrasoCacheDao(): com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MotivoRetrasoCacheDao
}
