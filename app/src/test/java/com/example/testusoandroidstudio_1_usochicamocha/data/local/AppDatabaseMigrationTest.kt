package com.example.testusoandroidstudio_1_usochicamocha.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlinx.coroutines.flow.first
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain

/**
 * Migraciones contra los esquemas exportados en app/schemas. La base vieja se arma con el
 * createSql del JSON de esa versión; al abrirla, Room corre la migración y valida que cada tabla
 * quede idéntica al esquema actual (si no, lanza IllegalStateException con la diferencia).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AppDatabaseMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val nombreDb = "migracion_test.db"

    private companion object {
        const val VERSION_ACTUAL = 74
    }

    @Before
    @After
    fun limpiar() {
        context.deleteDatabase(nombreDb)
    }

    /**
     * Las migraciones desde [version] hasta la actual: cada test abre la base en la versión de hoy,
     * así que al subir de versión los anteriores siguen probando su migración más las siguientes.
     */
    private fun migracionesDesde(version: Int) = listOf(
        AppDatabase.MIGRATION_53_54, AppDatabase.MIGRATION_54_55, AppDatabase.MIGRATION_55_56,
        AppDatabase.MIGRATION_56_57, AppDatabase.MIGRATION_57_58, AppDatabase.MIGRATION_58_59,
        AppDatabase.MIGRATION_59_60, AppDatabase.MIGRATION_60_61, AppDatabase.MIGRATION_61_62,
        AppDatabase.MIGRATION_62_63, AppDatabase.MIGRATION_63_64, AppDatabase.MIGRATION_64_65,
        AppDatabase.MIGRATION_65_66, AppDatabase.MIGRATION_66_67, AppDatabase.MIGRATION_67_68,
        AppDatabase.MIGRATION_68_69, AppDatabase.MIGRATION_69_70, AppDatabase.MIGRATION_70_71,
        AppDatabase.MIGRATION_71_72, AppDatabase.MIGRATION_72_73,
        AppDatabase.MIGRATION_73_74
    ).filter { it.startVersion >= version }.toTypedArray()

    private fun crearBaseEnVersion(version: Int): SQLiteDatabase {
        val esquema = File("schemas/${AppDatabase::class.java.name}/$version.json")
        val db = JSONObject(esquema.readText()).getJSONObject("database")
        val sqlite = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(nombreDb).apply { parentFile?.mkdirs() }, null)
        val entidades = db.getJSONArray("entities")
        for (i in 0 until entidades.length()) {
            val e = entidades.getJSONObject(i)
            val tabla = e.getString("tableName")
            sqlite.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", tabla))
            e.optJSONArray("indices")?.let { indices ->
                for (j in 0 until indices.length()) {
                    sqlite.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", tabla))
                }
            }
        }
        val setup = db.getJSONArray("setupQueries")
        for (i in 0 until setup.length()) sqlite.execSQL(setup.getString(i))
        sqlite.version = version
        return sqlite
    }

    @Test
    fun migracion_53_a_54_conserva_las_inspecciones_pendientes_sin_lecturas() {
        crearBaseEnVersion(53).apply {
            execSQL(
                "INSERT INTO pending_inspecciones_moto (uuid, timestamp, idVehiculo, kilometrajeReportado, estadoVehiculo, " +
                    "observacionesFinales, checkSoat, checkTecno, checkLicencia, checkExtintor, idUbicacion, isSynced, isSyncing, " +
                    "fechaSoat, fechaTecno, fechaLicencia) " +
                    "VALUES ('u-1', 1, 4, 150, 'BUENO', '', 'Vigente', 'Vigente', 'Vigente', 'N/A', 2, 0, 0, '', '', '')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(53))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT presionesLlantasJson FROM pending_inspecciones_moto WHERE uuid = 'u-1'").use { c ->
                c.moveToFirst()
                assertEquals("", c.getString(0))
            }
            sqlite.query("SELECT COUNT(*) FROM llanta_config_cache").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_54_a_55_deja_lo_pendiente_en_civil_y_crea_el_cache_de_conjuntos_y_elementos() {
        crearBaseEnVersion(54).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, estacionNombre, " +
                    "tipoMantenimiento, tipoActividad, esProgramada, resultado, observaciones, isSynced, isSyncing, syncFallido) " +
                    "VALUES ('e-1', '2026-10-27', 10, 4, 1, 'Surba', 'PREVENTIVO', 'INSPECCION', 0, 'CONFORME', 'ok', 0, 0, 0)"
            )
            execSQL("INSERT INTO mant_actividad_cache (id, nombre) VALUES (11, 'Pintura muros')")
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(54))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT disciplina, conjuntoIds, elementoIds, conjuntoOtro FROM pending_mant_ejecucion WHERE uuidCliente = 'e-1'").use { c ->
                c.moveToFirst()
                assertEquals("CIVIL", c.getString(0))
                assertEquals("", c.getString(1))
                assertEquals("", c.getString(2))
                assertTrue(c.isNull(3))
            }
            sqlite.query("SELECT disciplina FROM mant_actividad_cache WHERE id = 11").use { c ->
                c.moveToFirst()
                assertEquals("CIVIL", c.getString(0))
            }
            sqlite.query("SELECT COUNT(*) FROM mant_intervenido_cache").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_55_a_56_agrega_el_icono_de_los_conjuntos_sin_perder_el_cache() {
        crearBaseEnVersion(55).apply {
            execSQL("INSERT INTO mant_intervenido_cache (tipo, id, nombre, disciplina) VALUES ('CONJUNTO', 101, 'Motores', 'ELECTRICO')")
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(55))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT nombre, icono FROM mant_intervenido_cache WHERE id = 101").use { c ->
                c.moveToFirst()
                assertEquals("Motores", c.getString(0))
                assertTrue(c.isNull(1))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_56_a_57_crea_el_cache_de_disciplinas_con_lo_que_trae_el_backend() {
        crearBaseEnVersion(56).close()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(56))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT codigo, nombre, capturaMovil, conjuntos, usaElementos FROM mant_disciplina_cache ORDER BY orden").use { c ->
                val filas = mutableListOf<String>()
                while (c.moveToNext()) filas += "${c.getString(0)}|${c.getString(1)}|${c.getInt(2)}|${c.getString(3)}|${c.getInt(4)}"
                assertEquals(
                    listOf("CIVIL|Civil|1|NO|0", "ELECTRICO|Eléctrico|1|OPCIONAL|1", "ELECTROMECANICO|Electromecánico|0|OBLIGATORIO|1"),
                    filas
                )
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun una_base_nueva_trae_las_disciplinas_sembradas() {
        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addCallback(AppDatabase.SEMBRAR_AL_CREAR)
            .allowMainThreadQueries()
            .build()
        try {
            db.openHelper.writableDatabase.query(
                "SELECT codigo, capturaMovil, conjuntos FROM mant_disciplina_cache ORDER BY orden"
            ).use { c ->
                val filas = buildList { while (c.moveToNext()) add("${c.getString(0)}:${c.getInt(1)}:${c.getString(2)}") }
                assertEquals(listOf("CIVIL:1:NO", "ELECTRICO:1:OBLIGATORIO", "ELECTROMECANICO:0:OBLIGATORIO"), filas)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_57_a_58_siembra_las_disciplinas_si_faltan_y_no_toca_las_del_backend() {
        crearBaseEnVersion(57).apply {
            execSQL("DELETE FROM mant_disciplina_cache")
            execSQL(
                "INSERT INTO mant_disciplina_cache (codigo, nombre, sigla, orden, capturaMovil, conjuntos, usaElementos, usaEquipos, usaControles) " +
                    "VALUES ('CIVIL', 'Civil del backend', 'C', 1, 1, 'NO', 0, 0, 0)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(57))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT codigo, nombre FROM mant_disciplina_cache ORDER BY orden").use { c ->
                val filas = buildList { while (c.moveToNext()) add("${c.getString(0)}:${c.getString(1)}") }
                assertEquals(listOf("CIVIL:Civil del backend", "ELECTRICO:Eléctrico", "ELECTROMECANICO:Electromecánico"), filas)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_58_a_59_conserva_lo_pendiente_sin_repuestos_y_crea_el_cache_de_equipos() {
        crearBaseEnVersion(58).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, estacionNombre, " +
                    "tipoMantenimiento, tipoActividad, esProgramada, resultado, observaciones, isSynced, isSyncing, syncFallido, " +
                    "disciplina, conjuntoIds, elementoIds, elementosMarcadosJson, elementosOtrosJson) VALUES " +
                    "('u-1', '2026-11-20', 11, 3, 5, 'Ayalas', 'PREVENTIVO', 'INSPECCION', 0, 'CONFORME', 'Bien', 0, 0, 0, " +
                    "'ELECTRICO', '8', '', '[{\"conjuntoId\":8,\"elementoId\":31}]', '')"
            )
            execSQL("INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden) VALUES (8, 31, 'Borneras de potencia', 0, 0)")
            execSQL("INSERT INTO mant_intervenido_cache (tipo, id, nombre, disciplina, icono) VALUES ('CONJUNTO', 8, 'Motores', 'ELECTRICO', 'MOTOR')")
            // En un teléfono real la fila la sembró la migración 56→57; la base armada desde 58.json viene vacía.
            execSQL(
                "INSERT INTO mant_disciplina_cache (codigo, nombre, sigla, orden, capturaMovil, conjuntos, usaElementos, usaEquipos, usaControles) " +
                    "VALUES ('ELECTRICO', 'Eléctrico', 'E', 2, 1, 'OBLIGATORIO', 1, 0, 0)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(58))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT uuidCliente, elementosMarcadosJson, repuestosJson, lecturasHorasJson FROM pending_mant_ejecucion").use { c ->
                c.moveToFirst()
                assertEquals("u-1", c.getString(0))
                assertEquals("[{\"conjuntoId\":8,\"elementoId\":31}]", c.getString(1))
                assertEquals("", c.getString(2))
                assertEquals("", c.getString(3))
            }
            sqlite.query("SELECT repuestosJson FROM mant_conjunto_elemento_cache").use { c ->
                c.moveToFirst()
                assertEquals("", c.getString(0))
            }
            sqlite.query("SELECT variosEquipos, llevaHoras FROM mant_intervenido_cache").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
                assertEquals(0, c.getInt(1))
            }
            sqlite.query("SELECT usaRepuestos FROM mant_disciplina_cache WHERE codigo = 'ELECTRICO'").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
            sqlite.query("SELECT COUNT(*) FROM mant_equipo_cache").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
            // Lo que estaba en cola se lee igual: sin repuestos ni horas y con su elemento sin equipo.
            val pendiente = kotlinx.coroutines.runBlocking { db.ejecucionDao().getPendingFlow().first() }.single().toDomain()
            assertEquals(emptyList<Any>(), pendiente.repuestos)
            assertEquals(emptyList<Any>(), pendiente.lecturasHoras)
            assertEquals(null, pendiente.elementosMarcados.single().equipoId)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_61_a_62_conserva_la_cola_y_el_cache_sin_medidas_ni_criticos() {
        crearBaseEnVersion(61).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, estacionNombre, " +
                    "tipoMantenimiento, tipoActividad, esProgramada, resultado, observaciones, isSynced, isSyncing, syncFallido, " +
                    "disciplina, conjuntoIds, elementoIds, elementosMarcadosJson, elementosOtrosJson, repuestosJson, lecturasHorasJson) VALUES " +
                    "('u-2', '2026-12-02', 12, 1, 5, 'Ayalas', 'PREVENTIVO', 'INSPECCION', 0, 'CON_HALLAZGOS', 'Ruido', 0, 0, 0, " +
                    "'ELECTRICO', '8', '', '[{\"conjuntoId\":8,\"elementoId\":31,\"equipoId\":5,\"conHallazgo\":true}]', '', '', '')"
            )
            execSQL(
                "INSERT INTO mant_equipo_cache (id, estacionId, conjuntoId, nombre, llevaHoras, orden) " +
                    "VALUES (5, 5, 8, 'Motor eléctrico 1', 1, 1)"
            )
            execSQL(
                "INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson) " +
                    "VALUES (8, 31, 'Borneras de potencia', 0, 0, '')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(61))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT conjuntoIds, subsistemaId, subsistemaNombre FROM mant_equipo_cache WHERE id = 5").use { c ->
                c.moveToFirst()
                assertEquals("", c.getString(0))
                assertTrue(c.isNull(1))
                assertTrue(c.isNull(2))
            }
            sqlite.query("SELECT medidasJson FROM mant_conjunto_elemento_cache").use { c ->
                c.moveToFirst()
                assertEquals("", c.getString(0))
            }
            sqlite.query("SELECT usaCriticos FROM mant_disciplina_cache").use { c ->
                while (c.moveToNext()) assertEquals(0, c.getInt(0))
            }
            // Un equipo de antes queda en su conjunto de origen hasta la próxima descarga.
            val equipo = kotlinx.coroutines.runBlocking { db.equipoCacheDao().getAllFlow().first() }.single().toDomain()
            assertTrue(equipo.estaEn(8L))
            // Lo que estaba en cola se lee y se envía igual: sin crítico ni medidas.
            val pendiente = kotlinx.coroutines.runBlocking { db.ejecucionDao().getPendingFlow().first() }.single().toDomain()
            val marca = pendiente.elementosMarcados.single()
            assertTrue(marca.conHallazgo)
            assertEquals(false, marca.critico)
            assertEquals(emptyList<Any>(), marca.medidas)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_62_a_63_lo_pendiente_conserva_sus_datos_y_queda_sin_rechazo() {
        crearBaseEnVersion(62).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, estacionNombre, " +
                    "tipoMantenimiento, tipoActividad, programacionId, esProgramada, resultado, observaciones, isSynced, isSyncing, syncFallido, " +
                    "disciplina, conjuntoIds, elementoIds, elementosMarcadosJson, elementosOtrosJson, repuestosJson, lecturasHorasJson) VALUES " +
                    "('u-3', '2026-12-05', 12, 1, 5, 'Ayalas', 'PREVENTIVO', 'INSPECCION', 84, 1, 'CONFORME', 'Sin novedad', 0, 0, 1, " +
                    "'ELECTRICO', '8', '', '[{\"conjuntoId\":8,\"elementoId\":31}]', '', '', '')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(62))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT errorServidor, rechazado, descartado FROM pending_mant_ejecucion WHERE uuidCliente = 'u-3'").use { c ->
                c.moveToFirst()
                assertTrue(c.isNull(0))
                assertEquals(0, c.getInt(1))
                assertEquals(0, c.getInt(2))
            }
            // Sigue en la cola de envío con todos sus datos.
            val pendiente = kotlinx.coroutines.runBlocking { db.ejecucionDao().getPendingFlow().first() }.single().toDomain()
            assertEquals("u-3", pendiente.uuidCliente)
            assertEquals(84L, pendiente.programacionId)
            assertEquals("Sin novedad", pendiente.observaciones)
            assertEquals("ELECTRICO", pendiente.disciplina)
            assertEquals(31L, pendiente.elementosMarcados.single().elementoId)
            assertEquals(false, pendiente.rechazado)
            assertEquals(null, pendiente.errorServidor)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_63_a_64_la_orden_asignada_conserva_sus_datos_y_queda_sin_donde_problema() {
        crearBaseEnVersion(63).apply {
            execSQL("INSERT INTO sesion_actual (id, usuarioId) VALUES (1, 7)")
            execSQL(
                "INSERT INTO mant_orden_asignada_cache (id, usuarioId, consecutivo, prioridad, fechaLimite, vencida, estacionId, " +
                    "estacionNombre, actividadId, actividadNombre, instrucciones, hallazgoFecha, hallazgoResultado, hallazgoObservaciones, " +
                    "motivoDevolucion, fotosHallazgo, paraCualquiera, disciplina) VALUES " +
                    "(40, 7, 'OT-EB-0040', 'ALTA', '2026-12-10', 0, 5, 'Ayalas', 12, 'Revisión tablero', 'Cambiar breaker', " +
                    "'2026-12-01', 'REQUIERE_INTERVENCION', 'Breaker caliente', NULL, '', 0, 'ELECTRICO')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(63))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT dondeProblemaJson FROM mant_orden_asignada_cache WHERE id = 40").use { c ->
                c.moveToFirst()
                assertEquals("", c.getString(0))
            }
            val orden = kotlinx.coroutines.runBlocking { db.ordenAsignadaCacheDao().getById(40) }!!.toDomain()
            assertEquals("OT-EB-0040", orden.consecutivo)
            assertEquals("Cambiar breaker", orden.instrucciones)
            assertEquals("ELECTRICO", orden.disciplina)
            assertEquals(emptyList<Any>(), orden.dondeProblema)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_64_a_65_lo_pendiente_conserva_sus_datos_y_queda_sin_motivo_de_retraso() {
        crearBaseEnVersion(64).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, estacionNombre, " +
                    "tipoMantenimiento, tipoActividad, programacionId, esProgramada, resultado, observaciones, isSynced, isSyncing, syncFallido, " +
                    "disciplina, conjuntoIds, elementoIds, elementosMarcadosJson, elementosOtrosJson, repuestosJson, lecturasHorasJson, " +
                    "errorServidor, rechazado, descartado) VALUES " +
                    "('u-4', '2026-12-09', 12, 2, 5, 'Ayalas', 'CORRECTIVO', 'INSPECCION', 91, 1, 'CONFORME', 'Sin novedad', 0, 0, 0, " +
                    "'CIVIL', '', '', '', '', '', '', NULL, 0, 0)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(64))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT motivoRetrasoId, motivoRetrasoDetalle FROM pending_mant_ejecucion WHERE uuidCliente = 'u-4'").use { c ->
                c.moveToFirst()
                assertTrue(c.isNull(0))
                assertTrue(c.isNull(1))
            }
            val pendiente = kotlinx.coroutines.runBlocking { db.ejecucionDao().getPendingFlow().first() }.single().toDomain()
            assertEquals("u-4", pendiente.uuidCliente)
            assertEquals(91L, pendiente.programacionId)
            assertEquals(null, pendiente.motivoRetrasoId)
            assertEquals(null, pendiente.motivoRetrasoDetalle)
            // El catálogo de motivos queda creado y vacío hasta la próxima descarga.
            assertEquals(0, kotlinx.coroutines.runBlocking { db.motivoRetrasoCacheDao().getAllFlow().first() }.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_65_a_66_lo_pendiente_queda_sin_critico_escrito_y_el_catalogo_sin_datos_de_electromecanico() {
        crearBaseEnVersion(65).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, estacionNombre, " +
                    "tipoMantenimiento, tipoActividad, programacionId, esProgramada, resultado, observaciones, isSynced, isSyncing, syncFallido, " +
                    "disciplina, conjuntoIds, elementoIds, elementosMarcadosJson, elementosOtrosJson, repuestosJson, lecturasHorasJson, " +
                    "errorServidor, rechazado, descartado, motivoRetrasoId, motivoRetrasoDetalle) VALUES " +
                    "('u-5', '2026-12-15', 12, 3, 5, 'Ayalas', 'PREVENTIVO', 'INSPECCION', 92, 1, 'CONFORME', 'Sin novedad', 0, 0, 0, " +
                    "'ELECTROMECANICO', '', '', '', '', '', '', NULL, 0, 0, 2, NULL)"
            )
            execSQL(
                "INSERT INTO mant_disciplina_cache (codigo, nombre, sigla, orden, capturaMovil, conjuntos, usaElementos, usaEquipos, " +
                    "usaControles, usaRepuestos, usaCriticos) VALUES ('ELECTROMECANICO', 'Electromecánico', 'EM', 3, 1, 'OBLIGATORIO', 1, 1, 0, 1, 1)"
            )
            execSQL(
                "INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, medidasJson) " +
                    "VALUES (7, 70, 'Rodamientos', 0, 1, '', '')"
            )
            execSQL(
                "INSERT INTO mant_equipo_cache (id, estacionId, conjuntoId, nombre, llevaHoras, orden, conjuntoIds) " +
                    "VALUES (300, 5, 7, 'Motor 1', 1, 1, '7')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(65))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            sqlite.query("SELECT criticoOtro, motivoRetrasoId FROM pending_mant_ejecucion WHERE uuidCliente = 'u-5'").use { c ->
                c.moveToFirst()
                assertTrue(c.isNull(0))
                assertEquals(2L, c.getLong(1))
            }
            sqlite.query("SELECT usaEstado, usaCriticos FROM mant_disciplina_cache WHERE codigo = 'ELECTROMECANICO'").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
                assertEquals(1, c.getInt(1))
            }
            sqlite.query("SELECT destino, pasoPropio, listaRepuestosId FROM mant_conjunto_elemento_cache WHERE elementoId = 70").use { c ->
                c.moveToFirst()
                assertTrue(c.isNull(0))
                assertEquals(0, c.getInt(1))
                assertTrue(c.isNull(2))
            }
            sqlite.query("SELECT rolPar FROM mant_equipo_cache WHERE id = 300").use { c ->
                c.moveToFirst()
                assertTrue(c.isNull(0))
            }
            val pendiente = kotlinx.coroutines.runBlocking { db.ejecucionDao().getPendingFlow().first() }.single().toDomain()
            assertEquals("u-5", pendiente.uuidCliente)
            assertEquals(null, pendiente.criticoOtro)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_66_a_67_el_cumplimiento_guardado_se_conserva_y_admite_citas_sin_mes() {
        crearBaseEnVersion(66).apply {
            execSQL(
                "INSERT INTO mant_cumplimiento_cache (programacionId, anio, mes, estacionId, estacionNombre, estacionTipo, actividadId, " +
                    "actividadNombre, disciplina, ejecutado, cumple) VALUES (900, 2026, 12, 5, 'Ayalas', 'BOMBEO', 20, 'Pintura', 'CIVIL', 0, 0)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(66))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            val dao = db.cumplimientoCacheDao()
            val delMes = kotlinx.coroutines.runBlocking { dao.getPorMesFlow(2026, 12).first() }.single()
            assertEquals(900L, delMes.programacionId)
            assertEquals(null, delMes.plazo)
            kotlinx.coroutines.runBlocking {
                dao.reemplazarSinMes(2026, listOf(delMes.copy(programacionId = 901, mes = null, plazo = "2026-12-31")))
            }
            val sinMes = kotlinx.coroutines.runBlocking { dao.getSinMesFlow(2026).first() }.single()
            assertEquals(901L, sinMes.programacionId)
            assertEquals("2026-12-31", sinMes.plazo)
            // Las sin mes no aparecen en ningún mes, y reemplazar un mes no las borra.
            kotlinx.coroutines.runBlocking { dao.reemplazarMes(2026, 12, emptyList()) }
            assertEquals(1, kotlinx.coroutines.runBlocking { dao.getDelAnioFlow(2026).first() }.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_67_a_68_el_catalogo_guardado_se_conserva_sin_nombre_de_lista() {
        crearBaseEnVersion(67).apply {
            execSQL(
                "INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, medidasJson, " +
                    "pasoPropio, listaRepuestosId) VALUES (7, 70, 'Rodamientos', 0, 1, '', '', 0, 4)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(67))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            val fila = kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().getAllFlow().first() }.single()
            assertEquals(4L, fila.listaRepuestosId)
            assertEquals(null, fila.listaRepuestosNombre)
            kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().reemplazar(listOf(fila.copy(listaRepuestosNombre = "Rodamientos de bombas"))) }
            assertEquals("Rodamientos de bombas",
                kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().getAllFlow().first() }.single().listaRepuestosNombre)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_68_a_69_las_colas_de_flota_quedan_sin_rechazo_y_los_cambios_de_aceite_con_uuid() {
        crearBaseEnVersion(68).apply {
            execSQL(
                "INSERT INTO vehiculo_oil_changes (placa, timestamp, oilType, oilBrandId, oilBrandName, quantity, kmAtChange, " +
                    "intervalKm, airFilterChanged, assetType, isSynced, isSyncing) VALUES ('ABC123', 1, '15W40', 2, 'Mobil', 4.0, " +
                    "1000, 5000, 0, 'VEHICLE', 0, 0)"
            )
            execSQL(
                "INSERT INTO vehiculo_oil_changes (placa, timestamp, oilType, oilBrandId, oilBrandName, quantity, kmAtChange, " +
                    "intervalKm, airFilterChanged, assetType, isSynced, isSyncing) VALUES ('XYZ987', 2, '15W40', 2, 'Mobil', 4.0, " +
                    "2000, 5000, 0, 'VEHICLE', 0, 0)"
            )
            execSQL(
                "INSERT INTO maintenance_forms (machineId, brandId, dateTime, brand, quantity, currentHourMeter, averageHoursChange, " +
                    "type, isSynced, isSyncing, syncError) VALUES (1, 3, 1, 'Shell', 5.0, 900, 250, 'motor', 0, 0, 'Error 400')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(68))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            val cambios = kotlinx.coroutines.runBlocking { db.vehiculoOilChangeDao().getPending() }
            assertEquals(2, cambios.size)
            assertTrue(cambios.all { it.uuidCliente.length == 36 && !it.rechazado && it.errorServidor == null })
            assertEquals("cada cambio en cola recibe su propio UUID", 2, cambios.map { it.uuidCliente }.toSet().size)
            val maquina = kotlinx.coroutines.runBlocking { db.machineOilChangeDao().getPendingMachineOilChangeForms().first() }.single()
            assertEquals(36, maquina.uuidCliente.length)
            assertEquals(false, maquina.rechazado)
            assertEquals("Error 400", maquina.syncError)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_69_a_70_las_visitas_en_cola_quedan_sin_aviso_de_cita() {
        crearBaseEnVersion(69).apply {
            execSQL(
                "INSERT INTO pending_mant_ejecucion (uuidCliente, fecha, mesEjecucion, semanaEjecucion, estacionId, " +
                    "estacionNombre, tipoMantenimiento, tipoActividad, actividadId, programacionId, esProgramada, resultado, " +
                    "observaciones, isSynced, isSyncing, syncFallido) VALUES ('u-1', '2026-12-05', 12, 1, 13, 'Holanda', " +
                    "'PREVENTIVO', 'INSPECCION', 5, 84, 1, 'CONFORME', 'obs', 1, 0, 0)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(69))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase
            assertEquals(VERSION_ACTUAL, sqlite.version)
            val fila = kotlinx.coroutines.runBlocking { db.ejecucionDao().getByUuid("u-1") }!!
            assertEquals(null, fila.avisoCita)
            assertTrue("una visita ya enviada no reaparece en la Cola",
                kotlinx.coroutines.runBlocking { db.ejecucionDao().getColaFlow().first() }.isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_70_a_71_el_catalogo_guardado_queda_sin_pieza_unica() {
        crearBaseEnVersion(70).apply {
            execSQL(
                "INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, medidasJson, " +
                    "pasoPropio) VALUES (7, 71, 'Acoplamiento', 0, 1, '', '', 0)"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(70))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            val fila = kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().getAllFlow().first() }.single()
            assertEquals(false, fila.piezaUnica)
            kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().reemplazar(listOf(fila.copy(piezaUnica = true))) }
            assertEquals(true, kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().getAllFlow().first() }.single().piezaUnica)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_72_a_73_el_cronograma_guardado_se_conserva_y_admite_semana() {
        crearBaseEnVersion(72).apply {
            execSQL(
                "INSERT INTO mant_cumplimiento_cache (programacionId, anio, mes, estacionId, estacionNombre, estacionTipo, actividadId, " +
                    "actividadNombre, disciplina, ejecutado, cumple) VALUES (900, 2026, 12, 5, 'Ayalas', 'BOMBEO', 20, 'Pintura', 'CIVIL', 0, 0)"
            )
            close()
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(72))
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(VERSION_ACTUAL, db.openHelper.writableDatabase.version)
            val dao = db.cumplimientoCacheDao()
            val cita = kotlinx.coroutines.runBlocking { dao.getPorMesFlow(2026, 12).first() }.single()
            assertEquals(null, cita.semana)
            kotlinx.coroutines.runBlocking { dao.reemplazarMes(2026, 12, listOf(cita.copy(semana = 3))) }
            assertEquals(3, kotlinx.coroutines.runBlocking { dao.getPorMesFlow(2026, 12).first() }.single().semana)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_73_a_74_el_catalogo_guardado_se_conserva_y_admite_piezas_de_un_equipo() {
        crearBaseEnVersion(73).apply {
            execSQL(
                "INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, medidasJson, " +
                    "destino, pasoPropio, listaRepuestosId, listaRepuestosNombre, piezaUnica, tipoEquipoId, tipoComponenteId, vidaCompletoHoras) " +
                    "VALUES (7, 70, 'Variador', 1, 2, '[r]', '[m]', 'MOTOR', 0, 4, 'Lista', 0, 3, 9, 5000), " +
                    "(7, 70, 'Variador', 0, 1, '', '', NULL, 0, NULL, NULL, 0, 0, NULL, NULL)"
            )
            close()
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(73))
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(VERSION_ACTUAL, db.openHelper.writableDatabase.version)
            val dao = db.conjuntoElementoCacheDao()
            val filas = kotlinx.coroutines.runBlocking { dao.getAllFlow().first() }
            assertEquals(listOf(0L, 3L), filas.map { it.tipoEquipoId })
            assertEquals(listOf(0L, 0L), filas.map { it.equipoId })
            val delTipo = filas[1]
            assertEquals("[r]", delTipo.repuestosJson)
            assertEquals("[m]", delTipo.medidasJson)
            assertEquals("MOTOR", delTipo.destino)
            assertEquals(9L, delTipo.tipoComponenteId)
            assertEquals(5000, delTipo.vidaCompletoHoras)
            // La misma pieza en dos equipos no se pisa.
            kotlinx.coroutines.runBlocking {
                dao.insertAll(listOf(31L, 32L).map { filas[0].copy(equipoId = it, tipoComponenteId = it + 100) })
            }
            assertEquals(4, kotlinx.coroutines.runBlocking { dao.getAllFlow().first() }.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migracion_71_a_72_el_catalogo_guardado_queda_como_propio_y_admite_filas_por_tipo() {
        crearBaseEnVersion(71).apply {
            execSQL(
                "INSERT INTO mant_conjunto_elemento_cache (conjuntoId, elementoId, nombre, pideDetalle, orden, repuestosJson, medidasJson, " +
                    "destino, pasoPropio, listaRepuestosId, listaRepuestosNombre, piezaUnica) VALUES (7, 70, 'Rodamientos del motor', 1, 2, " +
                    "'[r]', '[m]', 'MOTOR', 0, 4, 'Rodamientos de motores', 1)"
            )
            execSQL(
                "INSERT INTO mant_intervenido_cache (tipo, id, nombre, disciplina, icono, variosEquipos, llevaHoras, esPar) " +
                    "VALUES ('CONJUNTO', 7, 'Conjunto Motor-Bomba', 'ELECTROMECANICO', NULL, 0, 1, 1)"
            )
            execSQL(
                "INSERT INTO mant_equipo_cache (id, estacionId, conjuntoId, nombre, llevaHoras, orden, conjuntoIds, subsistemaId, rolPar) " +
                    "VALUES (31, 13, 7, 'Motor 1', 1, 0, '7', 5, 'MOTOR')"
            )
            close()
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, nombreDb)
            .addMigrations(*migracionesDesde(71))
            .allowMainThreadQueries()
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase // aquí corre la migración y la validación del esquema
            assertEquals(VERSION_ACTUAL, sqlite.version)
            val fila = kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().getAllFlow().first() }.single()
            assertEquals("Rodamientos del motor", fila.nombre)
            assertEquals(true, fila.pideDetalle)
            assertEquals(2, fila.orden)
            assertEquals("[r]", fila.repuestosJson)
            assertEquals("[m]", fila.medidasJson)
            assertEquals("MOTOR", fila.destino)
            assertEquals(4L, fila.listaRepuestosId)
            assertEquals("Rodamientos de motores", fila.listaRepuestosNombre)
            assertEquals(true, fila.piezaUnica)
            assertEquals("lo que había queda como propio del conjunto", 0L, fila.tipoEquipoId)
            assertEquals(null, fila.tipoComponenteId)
            // El mismo elemento en el mismo conjunto, ahora también desde un tipo de equipo: no pisa la propia.
            kotlinx.coroutines.runBlocking {
                db.conjuntoElementoCacheDao().insertAll(listOf(fila.copy(tipoEquipoId = 3L, tipoComponenteId = 9L, nombre = "Rodamientos (tipo)")))
            }
            val filas = kotlinx.coroutines.runBlocking { db.conjuntoElementoCacheDao().getAllFlow().first() }
            assertEquals(setOf(0L, 3L), filas.map { it.tipoEquipoId }.toSet())
            assertEquals(9L, filas.single { it.tipoEquipoId == 3L }.tipoComponenteId)

            val conjunto = kotlinx.coroutines.runBlocking { db.itemIntervenidoCacheDao().getAllFlow().first() }.single()
            assertEquals(true, conjunto.esPar)
            assertEquals(null, conjunto.tipoEquipoId)
            assertEquals(null, conjunto.tipoEquipoBombaId)
            val equipo = kotlinx.coroutines.runBlocking { db.equipoCacheDao().getAllFlow().first() }.single()
            assertEquals("Motor 1", equipo.nombre)
            assertEquals(5L, equipo.subsistemaId)
            assertEquals(null, equipo.tipoEquipoId)
            assertEquals("", equipo.componentesQuitados)
            assertEquals(emptySet<Long>(), equipo.toDomain().componentesQuitados)
        } finally {
            db.close()
        }
    }
}
