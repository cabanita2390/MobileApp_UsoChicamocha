package com.example.testusoandroidstudio_1_usochicamocha.data.repository

import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.OrdenAsignadaCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.OrdenAsignada
import androidx.datastore.preferences.core.edit
import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ActividadCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.CumplimientoCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionDetalleCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EjecucionNoProgramadaCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EstacionCacheDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ImageDao
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.ImageEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.ApiService
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.esRechazoPermanente
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.mensajeErrorBackend
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.motivoRechazoServidor
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EjecucionEditRequestDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EjecucionRequestDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.EjecucionResponseDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.elementosCache
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toDomain
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toDto
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toEntity
import com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.toNoProgramadaCacheEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ActividadCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.CitaProgramada
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.Ejecucion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionDetalle
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EjecucionEdicion
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.EstacionCatalogo
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.ProgramacionCita
import com.example.testusoandroidstudio_1_usochicamocha.domain.model.toEntity
import com.example.testusoandroidstudio_1_usochicamocha.domain.repository.SubestacionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

class SubestacionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ejecucionDao: EjecucionDao,
    private val estacionCacheDao: EstacionCacheDao,
    private val actividadCacheDao: ActividadCacheDao,
    private val imageDao: ImageDao,
    private val apiService: ApiService,
    private val cumplimientoCacheDao: CumplimientoCacheDao,
    private val ejecucionDetalleCacheDao: EjecucionDetalleCacheDao,
    private val ejecucionNoProgramadaCacheDao: EjecucionNoProgramadaCacheDao,
    private val ordenAsignadaCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.OrdenAsignadaCacheDao,
    private val dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>,
    private val itemIntervenidoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ItemIntervenidoCacheDao,
    private val disciplinaCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.DisciplinaCacheDao,
    private val conjuntoElementoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.ConjuntoElementoCacheDao,
    private val equipoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.EquipoCacheDao,
    private val motivoRetrasoCacheDao: com.example.testusoandroidstudio_1_usochicamocha.data.local.dao.MotivoRetrasoCacheDao
) : SubestacionRepository {

    init {
        // Las disciplinas de Room quedan en memoria para las pantallas (ver DisciplinasVigentes) y se
        // vuelven a publicar cada vez que una sincronización las cambia.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
            disciplinaCacheDao.getAllFlow().collect { filas ->
                com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes.actualizar(filas.map { it.toDomain() })
            }
        }
    }

    companion object {
        private const val TAG = "SubestacionRepositoryImpl"
        /** Páginas de las no programadas del año; MAX_PAGINAS es solo un tope de seguridad. */
        private const val TAMANO_PAGINA = 500
        private const val MAX_PAGINAS = 100
        /** JSON {"DISCIPLINA:TIPO": [textos]} con las observaciones más usadas (DataStore, sin migración de Room). */
        private val KEY_OBS_FRECUENTES = androidx.datastore.preferences.core.stringPreferencesKey("subestacion_obs_frecuentes")
        /** JSON {"DISCIPLINA": [textos]} con los críticos escritos más usados (DataStore, sin migración de Room). */
        private val KEY_CRITICOS_FRECUENTES = androidx.datastore.preferences.core.stringPreferencesKey("subestacion_criticos_frecuentes")
        /** Fin de la última descarga completa (12 meses) del cumplimiento de un año, en epoch ms. */
        private fun keyCumplimientoCompleto(anio: Int) =
            androidx.datastore.preferences.core.longPreferencesKey("subestacion_cumplimiento_completo_$anio")
        private val gson = com.google.gson.Gson()
        private val tipoMapa = object : com.google.gson.reflect.TypeToken<Map<String, List<String>>>() {}.type
    }

    // --- Captura offline ---

    override fun getPendingEjecuciones(): Flow<List<Ejecucion>> {
        return ejecucionDao.getPendingFlow().map { entities -> entities.map { it.toDomain() } }
    }

    override fun getEjecucionesCola(): Flow<List<Ejecucion>> {
        return ejecucionDao.getColaFlow().map { filas ->
            filas.map { it.entity.toDomain().copy(
                fotosCount = it.fotosCount,
                fotosSincronizadas = it.fotosSincronizadas,
                fotosPerdidas = it.fotosPerdidas,
                deOtroUsuario = it.deOtroUsuario
            ) }
        }
    }

    override fun observarEjecucionLocal(uuidCliente: String): Flow<Ejecucion?> =
        ejecucionDao.getByUuidFlow(uuidCliente).map { it?.toDomain() }

    override suspend fun reemplazarFotoPerdida(ejecucionUuid: String, nuevaUri: String): Boolean {
        val perdida = imageDao.getPerdidasDeEjecucion(ejecucionUuid).firstOrNull() ?: return false
        imageDao.reemplazarFotoPerdida(perdida.localId, nuevaUri)
        return true
    }

    override suspend fun descartarFotosPerdidas(ejecucionUuid: String) {
        imageDao.descartarPerdidas(ejecucionUuid)
    }

    override fun contarRechazados(): Flow<Int> = ejecucionDao.contarRechazadosFlow()

    override suspend fun reintentarRechazado(ejecucionUuid: String) {
        ejecucionDao.quitarRechazo(ejecucionUuid)
    }

    // Sus fotos se quedan en pending_images pero nunca suben: la ejecución no tiene serverId (ver
    // ImageDao.getPendingImagesForSync), y la Cola ya no la muestra.
    override suspend fun quitarAvisoCita(ejecucionUuid: String) = ejecucionDao.quitarAvisoCita(ejecucionUuid)

    override suspend fun descartarEjecucion(ejecucionUuid: String) {
        ejecucionDao.descartar(ejecucionUuid)
    }

    override suspend fun saveEjecucionLocally(ejecucion: Ejecucion, imageUris: List<String>) {
        // El uuidCliente es uno por captura: si ya se guardó (doble toque, borrador retomado tras guardar),
        // no se encola dos veces.
        if (ejecucionDao.getByUuid(ejecucion.uuidCliente) != null) {
            Log.w(TAG, "Ejecucion ${ejecucion.uuidCliente} ya estaba en el equipo: no se vuelve a guardar")
            return
        }
        val entity = ejecucion.toEntity()
        ejecucionDao.insertEjecucion(entity)
        // La orden ya se ejecutó en el teléfono: sale de "Prioritarias" aunque no haya señal.
        ejecucion.ordenId?.let { ordenAsignadaCacheDao.deleteById(it) }

        if (imageUris.isNotEmpty()) {
            val imageEntities = imageUris.map { uri ->
                ImageEntity(
                    ejecucionUUID = ejecucion.uuidCliente,
                    localUri = uri,
                    isSynced = false,
                    tipo = ImageEntity.TIPO_SUBESTACION
                )
            }
            imageDao.insertImages(imageEntities)
        }
    }

    /**
     * Mismo flujo de idempotencia + lock atómico que FormRepositoryImpl.syncForm:
     * 1) si ya está sincronizada localmente, no hace nada; 2) intenta el lock atómico
     * (0 = otro proceso ya la está subiendo); 3) POST; 4) marca sincronizada en éxito,
     * libera el lock en fallo; 5) siempre libera el lock al final.
     */
    override suspend fun syncEjecucion(ejecucion: Ejecucion): Result<Unit> {
        Log.d(TAG, "🔄 Starting sync for ejecucion: ${ejecucion.uuidCliente}")
        return try {
            val isAlreadySynced = ejecucionDao.isAlreadySynced(ejecucion.uuidCliente)
            if (isAlreadySynced == true) {
                Log.d(TAG, "✅ Ejecucion ${ejecucion.uuidCliente} already synced, skipping")
                return Result.success(Unit)
            }

            val lockResult = ejecucionDao.acquireLock(ejecucion.uuidCliente)
            if (lockResult == 0) {
                Log.d(TAG, "🔒 Ejecucion ${ejecucion.uuidCliente} is being synced by another process")
                return Result.success(Unit)
            }

            val request = EjecucionRequestDto(
                fecha = ejecucion.fecha,
                mesEjecucion = ejecucion.mesEjecucion,
                semanaEjecucion = ejecucion.semanaEjecucion,
                estacionId = ejecucion.estacionId,
                disciplina = ejecucion.disciplina,
                tipoMantenimiento = ejecucion.tipoMantenimiento,
                tipoActividad = ejecucion.tipoActividad,
                actividadId = ejecucion.actividadId,
                programacionId = ejecucion.programacionId,
                motivoNoCatalogado = ejecucion.motivoNoCatalogado,
                resultado = ejecucion.resultado,
                observaciones = ejecucion.observaciones,
                descripcionLibre = ejecucion.descripcionLibre,
                uuidCliente = ejecucion.uuidCliente,
                ordenId = ejecucion.ordenId,
                conjuntoIds = ejecucion.conjuntoIds.takeIf { it.isNotEmpty() },
                elementoIds = ejecucion.elementoIds.takeIf { it.isNotEmpty() },
                conjuntoOtro = ejecucion.conjuntoOtro,
                elementoOtro = ejecucion.elementoOtro,
                elementosMarcados = ejecucion.elementosMarcados.map { it.toDto() }.takeIf { it.isNotEmpty() },
                elementosOtros = ejecucion.elementosOtros.map { it.toDto() }.takeIf { it.isNotEmpty() },
                repuestos = ejecucion.repuestos.map { it.toDto() }.takeIf { it.isNotEmpty() },
                lecturasHoras = ejecucion.lecturasHoras.map { it.toDto() }.takeIf { it.isNotEmpty() },
                motivoRetrasoId = ejecucion.motivoRetrasoId,
                motivoRetrasoDetalle = ejecucion.motivoRetrasoDetalle?.trim()?.takeIf { ejecucion.motivoRetrasoId == null && it.isNotEmpty() },
                criticoOtro = ejecucion.criticoOtro?.trim()?.takeIf { it.isNotEmpty() }
            )
            val response = apiService.registrarEjecucionSubestacion(request)

            if (response.isSuccessful && response.body() != null) {
                val serverId = response.body()!!.id
                ejecucionDao.markAsSynced(ejecucion.uuidCliente, serverId,
                    avisoCitaNoEnlazada(ejecucion.programacionId, ejecucion.ordenId, response.body()!!.programacionId))
                Log.d(TAG, "✅ Ejecucion ${ejecucion.uuidCliente} synced with serverId: $serverId")
                Result.success(Unit)
            } else if (esRechazoPermanente(response.code())) {
                // Reintentar no lo arregla (p. ej. la actividad o la orden ya no existen): se guarda el motivo
                // y espera al técnico en la Cola en vez de reintentarse para siempre sin decir por qué.
                val motivo = motivoRechazoServidor(runCatching { response.errorBody()?.string() }.getOrNull(), response.code())
                ejecucionDao.marcarRechazado(ejecucion.uuidCliente, motivo)
                Log.e(TAG, "⛔ Ejecucion ${ejecucion.uuidCliente} rechazada por el servidor (${response.code()}): $motivo")
                Result.failure(Exception(motivo))
            } else {
                ejecucionDao.markSyncFailed(ejecucion.uuidCliente)
                Log.e(TAG, "❌ Ejecucion ${ejecucion.uuidCliente} sync failed: ${response.code()}")
                Result.failure(Exception("Error del servidor al sincronizar ejecución: ${response.code()}"))
            }
        } catch (e: CancellationException) {
            // Cancelado a mitad del envío (p. ej. el withTimeout del worker): se suelta el lock
            // fuera de la cancelación; si no, el registro quedaba en "ENVIANDO" para siempre.
            withContext(NonCancellable) { ejecucionDao.markSyncFailed(ejecucion.uuidCliente) }
            throw e
        } catch (e: Exception) {
            ejecucionDao.markSyncFailed(ejecucion.uuidCliente)
            Log.e(TAG, "❌ Exception syncing ejecucion ${ejecucion.uuidCliente}", e)
            Result.failure(e)
        }
    }

    // --- Evidencia ---

    /** Mismo flujo que FormRepositoryImpl.syncImage, pero con nombre de parte "file" (no "imagen"). */
    override suspend fun syncEvidencia(ejecucionServerId: Long, imageUri: String): Result<Unit> {
        var tempFile: File? = null
        return try {
            val uri = Uri.parse(imageUri)
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("No se pudo abrir el URI: $imageUri"))

            val copia = File(context.cacheDir, "temp_ejecucion_${System.currentTimeMillis()}.jpg")
            tempFile = copia
            inputStream.use { input ->
                copia.outputStream().use { output -> input.copyTo(output) }
            }

            val requestFile = copia.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val filePart = MultipartBody.Part.createFormData("file", copia.name, requestFile)

            val response = apiService.subirEvidenciaSubestacion(ejecucionServerId, filePart)

            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "❌ Error del servidor al subir evidencia: ${response.code()} - $errorBody")
                Result.failure(Exception("Error del servidor al subir evidencia: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "❌ Exception subiendo evidencia", e)
            Result.failure(e)
        } finally {
            // Auditoría H-33: la copia temporal ya no sirve, se haya subido o no.
            tempFile?.delete()
        }
    }

    // --- Catálogos cacheados ---

    override fun getEstacionesCache(): Flow<List<EstacionCatalogo>> {
        return estacionCacheDao.getAllFlow().map { entities -> entities.map { it.toDomain() } }
    }

    /**
     * Sugerencias del formulario: las observaciones más usadas, calculadas por el backend con los
     * registros reales. Si falla (sin red, backend viejo) se conserva lo último guardado y el
     * catálogo igual se da por sincronizado: no es un dato crítico.
     */
    private suspend fun sincronizarObservacionesFrecuentes() {
        try {
            val mapa = mutableMapOf<String, List<String>>()
            for (disciplina in com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes.actual.filter { it.capturaMovil }.map { it.codigo }) {
                val r = apiService.getObservacionesFrecuentes(disciplina)
                val body = r.body()
                if (!r.isSuccessful || body == null) {
                    Log.w(TAG, "Observaciones frecuentes de $disciplina no disponibles: ${r.code()}")
                    return
                }
                body.forEach { mapa[com.example.testusoandroidstudio_1_usochicamocha.domain.repository.claveObsFrecuentes(disciplina, it.tipoActividad)] = it.textos.take(5) }
            }
            dataStore.edit { it[KEY_OBS_FRECUENTES] = gson.toJson(mapa) }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudieron actualizar las observaciones frecuentes", e)
        }
    }

    override fun getObservacionesFrecuentes(): Flow<Map<String, List<String>>> = mapaGuardado(KEY_OBS_FRECUENTES)

    /**
     * Sugerencias de «¿Otro componente crítico?» (backend V61), solo de las disciplinas que lo preguntan.
     * Como las observaciones: si falla (sin red, backend anterior a V61) se conserva lo último guardado.
     */
    private suspend fun sincronizarCriticosFrecuentes() {
        try {
            val mapa = mutableMapOf<String, List<String>>()
            for (disciplina in com.example.testusoandroidstudio_1_usochicamocha.domain.model.DisciplinasVigentes.actual
                .filter { it.capturaMovil && it.usaCriticos }.map { it.codigo }) {
                val r = apiService.getCriticosFrecuentes(disciplina)
                val body = r.body()
                if (!r.isSuccessful || body == null) {
                    Log.w(TAG, "Críticos frecuentes de $disciplina no disponibles: ${r.code()}")
                    return
                }
                mapa[disciplina] = body.filter { it.isNotBlank() }
            }
            dataStore.edit { it[KEY_CRITICOS_FRECUENTES] = gson.toJson(mapa) }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudieron actualizar los críticos frecuentes", e)
        }
    }

    override fun getCriticosFrecuentes(): Flow<Map<String, List<String>>> = mapaGuardado(KEY_CRITICOS_FRECUENTES)

    override fun getRepuestosOtroEnCola(): Flow<Map<String, List<String>>> =
        ejecucionDao.repuestosEnColaFlow().map { com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.repuestosOtroEnCola(it) }

    private fun mapaGuardado(clave: androidx.datastore.preferences.core.Preferences.Key<String>): Flow<Map<String, List<String>>> =
        dataStore.data.map { prefs ->
            prefs[clave]?.let {
                runCatching { gson.fromJson<Map<String, List<String>>>(it, tipoMapa) }.getOrNull()
            } ?: emptyMap()
        }

    override fun getActividadesCache(): Flow<List<ActividadCatalogo>> {
        return actividadCacheDao.getAllFlow().map { entities -> entities.map { it.toDomain() } }
    }

    /** Conjuntos y elementos, cada conjunto con lo que tiene adentro (en su orden). */
    override fun getItemsIntervenidosCache(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido>> =
        combine(itemIntervenidoCacheDao.getAllFlow(), conjuntoElementoCacheDao.getAllFlow()) { items, contenido ->
            val porConjunto = contenido.groupBy { it.conjuntoId }
            items.map { item ->
                val base = item.toDomain()
                if (base.tipo != com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido.CONJUNTO) base
                else porConjunto[item.id].orEmpty().sortedBy { it.orden }.map {
                    com.example.testusoandroidstudio_1_usochicamocha.domain.model.ElementoDeConjunto(
                        it.elementoId, it.nombre, it.pideDetalle,
                        com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.repuestosDeCache(it.repuestosJson),
                        vidaCompletoMeses = it.vidaCompletoMeses, vidaCompletoHoras = it.vidaCompletoHoras,
                        medidas = com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.medidasDeCache(it.medidasJson),
                        destino = it.destino, pasoPropio = it.pasoPropio, listaRepuestosId = it.listaRepuestosId,
                        listaRepuestosNombre = it.listaRepuestosNombre, piezaUnica = it.piezaUnica,
                        // 0 = propia del conjunto (Room 72); las demás vienen de un tipo de equipo (backend V74).
                        tipoEquipoId = it.tipoEquipoId.takeIf { t -> t != 0L }, tipoComponenteId = it.tipoComponenteId,
                        equipoId = it.equipoId.takeIf { e -> e != 0L }
                    )
                }.let { filas ->
                    // elementos = las propias (lo de siempre); filas = todas, para armar lo de cada equipo.
                    base.copy(elementos = filas.filter { it.delConjunto },
                        filas = filas.takeIf { f -> f.any { !it.delConjunto } }.orEmpty())
                }
            }
        }

    /** Equipos de cada estación guardados en el teléfono (para «¿Cuál motor?» sin señal). */
    override fun getEquiposCache(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.EquipoCatalogo>> =
        // La última lectura de horas también sale de las visitas guardadas en el teléfono (en cola o ya enviadas).
        kotlinx.coroutines.flow.combine(equipoCacheDao.getAllFlow(), ejecucionDao.lecturasHorasFlow()) { filas, visitas ->
            com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.conLecturasLocales(filas.map { it.toDomain() }, visitas)
        }

    /**
     * Equipos de las disciplinas que los usan y se registran desde el móvil. No es crítico: si falla
     * (sin red, backend anterior a V55) se conserva lo último guardado. Si alguna disciplina falla no se
     * reemplaza nada, para no borrar los equipos de las otras.
     */
    private suspend fun sincronizarEquipos() {
        try {
            val disciplinas = disciplinaCacheDao.getAllFlow().first().filter { it.usaEquipos && it.capturaMovil }
            val todos = mutableMapOf<Long, com.example.testusoandroidstudio_1_usochicamocha.data.local.entity.EquipoCacheEntity>()
            for (d in disciplinas) {
                val r = apiService.getEquiposSubestacion(d.codigo)
                val body = r.body()
                if (!r.isSuccessful || body == null) {
                    Log.w(TAG, "Equipos de ${d.codigo} no disponibles: ${r.code()}")
                    return
                }
                // Un equipo compartido (motor en Eléctrico y Electromecánico) llega en las dos: va una vez.
                body.filter { it.activo != false }.forEach { todos[it.id] = it.toEntity() }
            }
            equipoCacheDao.reemplazar(todos.values.toList())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudieron actualizar los equipos", e)
        }
    }

    /** Motivos de retraso activos guardados en el teléfono, por orden. */
    override fun getMotivosRetrasoCache(): Flow<List<com.example.testusoandroidstudio_1_usochicamocha.domain.model.MotivoRetraso>> =
        motivoRetrasoCacheDao.getAllFlow().map { filas -> filas.map { it.toDomain() } }

    /**
     * Motivos de «¿Por qué no se hizo a tiempo?». No es crítico: si falla (sin red, backend sin el catálogo)
     * se conservan los últimos guardados y la pantalla igual ofrece «Otro motivo».
     */
    private suspend fun sincronizarMotivosRetraso() {
        try {
            val r = apiService.getMotivosRetrasoSubestacion()
            val body = r.body()
            if (r.isSuccessful && body != null) {
                motivoRetrasoCacheDao.reemplazar(body.mapNotNull { it.toEntity() })
            } else {
                Log.w(TAG, "Motivos de retraso no disponibles: ${r.code()}")
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudieron actualizar los motivos de retraso", e)
        }
    }

    /**
     * Disciplinas y lo que hace cada una. Si falla (sin red, backend anterior a V53) se conservan las
     * últimas guardadas: sin ellas la app no sabría qué disciplinas registrar.
     */
    private suspend fun sincronizarDisciplinas() {
        try {
            val r = apiService.getDisciplinasSubestacion()
            val body = r.body()
            if (r.isSuccessful && body != null) {
                val filas = body.mapNotNull { it.toEntity() }
                if (filas.isNotEmpty()) disciplinaCacheDao.clearAndInsert(filas)
            } else {
                Log.w(TAG, "Disciplinas no disponibles: ${r.code()}")
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudieron actualizar las disciplinas", e)
        }
    }

    /**
     * Conjuntos y elementos de «¿Qué se intervino?». No es crítico: si falla (sin red, backend sin
     * Eléctrico todavía) se conserva lo último guardado y el resto del catálogo se da por sincronizado.
     */
    private suspend fun sincronizarItemsIntervenidos() {
        try {
            val conjuntos = apiService.getConjuntosSubestacion()
            val elementos = apiService.getElementosSubestacion()
            val tipoConjunto = com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido.CONJUNTO
            val tipoElemento = com.example.testusoandroidstudio_1_usochicamocha.domain.model.ItemIntervenido.ELEMENTO
            if (conjuntos.isSuccessful && conjuntos.body() != null) {
                itemIntervenidoCacheDao.reemplazar(tipoConjunto, conjuntos.body()!!.map { it.toEntity(tipoConjunto) })
                // Lo que tiene adentro cada conjunto; un backend anterior a V54 no lo manda y queda vacío.
                conjuntoElementoCacheDao.reemplazar(conjuntos.body()!!.flatMap { it.elementosCache() })
            } else {
                Log.w(TAG, "Conjuntos no disponibles: ${conjuntos.code()}")
            }
            if (elementos.isSuccessful && elementos.body() != null) {
                itemIntervenidoCacheDao.reemplazar(tipoElemento, elementos.body()!!.map { it.toEntity(tipoElemento) })
            } else {
                Log.w(TAG, "Elementos no disponibles: ${elementos.code()}")
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudieron actualizar conjuntos y elementos", e)
        }
    }

    // ---- Órdenes de trabajo (OT-EB) ----

    override fun getOrdenesAsignadas(): Flow<List<OrdenAsignada>> =
        ordenAsignadaCacheDao.delUsuarioFlow().map { lista -> lista.map { it.toDomain() } }

    override suspend fun getOrdenAsignada(id: Long): OrdenAsignada? = ordenAsignadaCacheDao.getById(id)?.toDomain()

    override suspend fun quitarOrdenAsignada(id: Long) = ordenAsignadaCacheDao.deleteById(id)

    /**
     * Trae las órdenes del usuario en sesión y reemplaza la caché. Las que ya se registraron en el
     * teléfono y siguen en la cola no vuelven a aparecer (el servidor todavía las ve asignadas).
     */
    override suspend fun sincronizarOrdenesAsignadas(): Result<Unit> = try {
        val usuarioId = ordenAsignadaCacheDao.usuarioEnSesion()
        val response = apiService.getOrdenesAsignadas()
        if (usuarioId != null && response.isSuccessful && response.body() != null) {
            val enCola = ejecucionDao.ordenesEnCola().toSet()
            // Una orden sin disciplina es un error del servidor: se descarta (con aviso) en vez de suponerla Civil.
            val ordenes = response.body()!!.mapNotNull { dto ->
                if (dto.orden.disciplina.isNullOrBlank()) {
                    Log.w(TAG, "Orden ${dto.orden.id} sin disciplina: se descarta")
                    null
                } else dto.toCache(usuarioId)
            }
            ordenAsignadaCacheDao.reemplazar(usuarioId, ordenes, enCola)
            Result.success(Unit)
        } else {
            Result.failure(Exception("No se pudieron traer las órdenes de trabajo: ${response.code()}"))
        }
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w(TAG, "Órdenes de trabajo sin actualizar (sin red?): ${e.message}")
        Result.failure(e)
    }

    private fun com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.OrdenAsignadaDto.toCache(usuarioId: Long) =
        OrdenAsignadaCacheEntity(
            id = orden.id,
            usuarioId = usuarioId,
            consecutivo = orden.consecutivo,
            prioridad = orden.prioridad,
            fechaLimite = orden.fechaLimite,
            vencida = orden.vencida == true,
            estacionId = orden.estacionId,
            estacionNombre = orden.estacionNombre,
            actividadId = orden.actividadId,
            actividadNombre = orden.actividadNombre,
            instrucciones = orden.instrucciones,
            hallazgoFecha = orden.hallazgoFecha ?: "",
            hallazgoResultado = orden.hallazgoResultado ?: "",
            hallazgoObservaciones = orden.hallazgoObservaciones ?: "",
            motivoDevolucion = motivoDevolucion,
            fotosHallazgo = evidenciasHallazgo.orEmpty().joinToString("\n") { it.rutaArchivo },
            paraCualquiera = orden.paraCualquiera == true,
            disciplina = orden.disciplina!!,
            dondeProblemaJson = com.example.testusoandroidstudio_1_usochicamocha.data.remote.dto.dondeProblemaACache(dondeProblema)
        )

    override suspend fun sincronizarCatalogos(): Result<Unit> {
        return try {
            sincronizarDisciplinas()
            val estacionesResponse = apiService.getEstacionesSubestacion()
            // Todas las disciplinas con captura móvil: el wizard filtra por la que elija el técnico.
            val actividadesResponse = apiService.getActividadesSubestacion()

            if (estacionesResponse.isSuccessful && estacionesResponse.body() != null) {
                estacionCacheDao.clearAndInsert(estacionesResponse.body()!!.map { it.toEntity() })
            } else {
                return Result.failure(Exception("Error al obtener estaciones: ${estacionesResponse.code()}"))
            }

            if (actividadesResponse.isSuccessful && actividadesResponse.body() != null) {
                actividadCacheDao.clearAndInsert(actividadesResponse.body()!!.mapNotNull { it.toEntity() })
            } else {
                return Result.failure(Exception("Error al obtener actividades: ${actividadesResponse.code()}"))
            }

            sincronizarObservacionesFrecuentes()
            sincronizarCriticosFrecuentes()
            sincronizarItemsIntervenidos()
            sincronizarEquipos()
            sincronizarMotivosRetraso()

            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "❌ Exception sincronizando catálogos de subestaciones", e)
            Result.failure(e)
        }
    }

    // --- Consultas online ---

    override suspend fun getProgramacion(estacionId: Long, anio: Int, mes: Int): Result<List<ProgramacionCita>> {
        return try {
            val response = apiService.getProgramacionSubestacion(estacionId, anio, mes)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.map { it.toDomain() })
            } else {
                Result.failure(Exception("Error al obtener programación: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    override suspend fun getCumplimientoPorMes(anio: Int, mes: Int): Result<List<CitaProgramada>> {
        return try {
            val response = apiService.getCumplimientoSubestacion(anio = anio, mes = mes)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.map { it.toDomain() })
            } else {
                Result.failure(Exception("Error al obtener cumplimiento: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    override suspend fun getCumplimientoPorEstacion(estacionId: Long, anio: Int): Result<List<CitaProgramada>> {
        return try {
            val response = apiService.getCumplimientoSubestacion(estacionId = estacionId, anio = anio)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.map { it.toDomain() })
            } else {
                Result.failure(Exception("Error al obtener cumplimiento: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    /**
     * No existe un endpoint "todo el año, todas las estaciones" en el backend — se
     * hace un llamado por mes (1..mesActual) y se combinan los resultados. Si un mes
     * falla, se aborta y se retorna el error (mejor que mostrar datos incompletos sin
     * avisar).
     */
    override suspend fun getPendientesDelAnio(anio: Int, mesActual: Int): Result<List<CitaProgramada>> {
        val todas = mutableListOf<CitaProgramada>()
        for (mes in 1..mesActual) {
            val result = getCumplimientoPorMes(anio, mes)
            if (result.isFailure) {
                return Result.failure(result.exceptionOrNull() ?: Exception("Error al obtener pendientes del mes $mes"))
            }
            todas.addAll(result.getOrDefault(emptyList()))
        }
        return Result.success(marcarRegistrosLocales(todas, ejecucionDao.getConCita()))
    }

    override suspend fun getDetalleEjecucion(id: Long): Result<EjecucionDetalle> {
        return try {
            val response = apiService.getEjecucionSubestacion(id)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error al obtener el detalle de la ejecución: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    override suspend fun getEjecucionPorProgramacion(programacionId: Long): Result<EjecucionDetalle?> {
        return try {
            val response = apiService.getEjecucionPorProgramacion(programacionId)
            when {
                response.isSuccessful && response.body() != null -> Result.success(response.body()!!.toDomain())
                response.code() == 404 -> Result.success(null)
                else -> Result.failure(Exception("Error al buscar la ejecución de la cita: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    override suspend fun editarEjecucion(id: Long, edicion: EjecucionEdicion): Result<EjecucionDetalle> {
        return try {
            val request = EjecucionEditRequestDto(
                fecha = edicion.fecha,
                mesEjecucion = edicion.mesEjecucion,
                semanaEjecucion = edicion.semanaEjecucion,
                tipoMantenimiento = edicion.tipoMantenimiento,
                tipoActividad = edicion.tipoActividad,
                actividadId = edicion.actividadId,
                motivoNoCatalogado = edicion.motivoNoCatalogado,
                resultado = edicion.resultado,
                observaciones = edicion.observaciones,
                descripcionLibre = edicion.descripcionLibre,
                motivoEdicion = edicion.motivoEdicion,
                conjuntoIds = edicion.conjuntoIds,
                elementoIds = edicion.elementoIds,
                conjuntoOtro = edicion.conjuntoOtro,
                elementoOtro = edicion.elementoOtro,
                elementosMarcados = edicion.elementosMarcados?.map { it.toDto() },
                elementosOtros = edicion.elementosOtros?.map { it.toDto() },
                repuestos = edicion.repuestos?.map { it.toDto() },
                lecturasHoras = edicion.lecturasHoras?.map { it.toDto() },
                motivoRetrasoId = edicion.motivoRetrasoId,
                motivoRetrasoDetalle = edicion.motivoRetrasoDetalle,
                criticoOtro = edicion.criticoOtro,
                version = edicion.version
            )
            val response = apiService.editarEjecucionSubestacion(id, request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(
                    Exception(
                        mensajeErrorBackend(
                            response.errorBody()?.string(),
                            generico = "Error al editar la ejecución: ${response.code()}"
                        )
                    )
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    // --- Cumplimiento cacheado (offline-first: Cronograma/Pendientes/Home) ---

    override fun getCumplimientoLocalPorMesFlow(anio: Int, mes: Int): Flow<List<CitaProgramada>> {
        return cumplimientoCacheDao.getPorMesFlow(anio, mes)
            .combine(ejecucionDao.getConCitaFlow()) { entities, locales ->
                marcarRegistrosLocales(entities.map { it.toDomain() }, locales)
            }
    }

    override suspend fun getCitaLocal(programacionId: Long): CitaProgramada? =
        cumplimientoCacheDao.getPorProgramacion(programacionId)?.toDomain()

    override fun getCumplimientoLocalDelAnioFlow(anio: Int): Flow<List<CitaProgramada>> {
        return cumplimientoCacheDao.getDelAnioFlow(anio)
            .combine(ejecucionDao.getConCitaFlow()) { entities, locales ->
                marcarRegistrosLocales(entities.map { it.toDomain() }, locales)
            }
    }

    override fun getCumplimientoSinMesFlow(anio: Int): Flow<List<CitaProgramada>> {
        return cumplimientoCacheDao.getSinMesFlow(anio)
            .combine(ejecucionDao.getConCitaFlow()) { entities, locales ->
                marcarRegistrosLocales(entities.map { it.toDomain() }, locales)
            }
    }

    /**
     * Las citas sin mes (backend V62) se piden aparte, con incluirSinMes: los móviles anteriores no las reciben.
     * Un backend anterior a V62 responde vacío y el caché queda sin ellas.
     */
    override suspend fun sincronizarCumplimientoSinMes(anio: Int): Result<Unit> {
        return try {
            val response = apiService.getCumplimientoSubestacion(anio = anio, mes = null, incluirSinMes = true)
            if (response.isSuccessful && response.body() != null) {
                cumplimientoCacheDao.reemplazarSinMes(anio, response.body()!!.filter { it.mes == null }.map { it.toEntity() })
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error al sincronizar las citas sin mes: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "❌ Exception sincronizando citas sin mes $anio", e)
            Result.failure(e)
        }
    }

    override suspend fun sincronizarCumplimientoMes(anio: Int, mes: Int): Result<Unit> {
        return try {
            val response = apiService.getCumplimientoSubestacion(anio = anio, mes = mes)
            if (response.isSuccessful && response.body() != null) {
                cumplimientoCacheDao.reemplazarMes(anio, mes, response.body()!!.map { it.toEntity() })
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error al sincronizar cumplimiento: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "❌ Exception sincronizando cumplimiento $anio-$mes", e)
            Result.failure(e)
        }
    }

    /**
     * Mes por mes, se aborta en el primer fallo. Los 12 meses, no solo hasta el actual: una
     * cita futura ejecutada por adelantado también tiene que llegar a "Realizadas".
     */
    override suspend fun sincronizarCumplimientoDelAnio(anio: Int): Result<Unit> {
        for (mes in 1..12) {
            val result = sincronizarCumplimientoMes(anio, mes)
            if (result.isFailure) return result
        }
        // Las sin mes no invalidan la descarga: con un backend anterior a V62 simplemente no hay.
        sincronizarCumplimientoSinMes(anio)
        // El Home solo vuelve a bajar los 12 meses cuando esta marca envejece (ver SincronizarCumplimientoAnioUseCase).
        try {
            dataStore.edit { it[keyCumplimientoCompleto(anio)] = System.currentTimeMillis() }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudo guardar la hora de la descarga del cumplimiento $anio", e)
        }
        return Result.success(Unit)
    }

    override suspend fun ultimaDescargaCumplimientoAnio(anio: Int): Long? =
        try {
            dataStore.data.first()[keyCumplimientoCompleto(anio)]
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        }

    // --- Ejecuciones NO programadas cacheadas (offline-first: pestaña "Realizadas" de Pendientes) ---

    override fun getEjecucionesNoProgramadasLocalDelAnioFlow(anio: Int): Flow<List<CitaProgramada>> {
        return ejecucionNoProgramadaCacheDao.getDelAnioFlow(anio).map { entities -> entities.map { it.toDomain() } }
    }

    /**
     * Trae TODAS las páginas del año. Antes pedía una sola página de 500 y, si había más, el
     * resto se cortaba sin aviso (faltaban registros en "Realizadas"). Si una página falla no
     * se toca el caché: mejor lo anterior completo que una mezcla a medias.
     */
    override suspend fun sincronizarEjecucionesNoProgramadasDelAnio(anio: Int): Result<Unit> {
        return try {
            val desde = LocalDate.of(anio, 1, 1)
            val hasta = LocalDate.of(anio, 12, 31)
            val todas = mutableListOf<EjecucionResponseDto>()
            var pagina = 0
            while (pagina < MAX_PAGINAS) {
                val response = apiService.getEjecucionesSubestacion(
                    estacionId = null,
                    fechaInicio = desde.toString(),
                    fechaFin = hasta.toString(),
                    esProgramada = false,
                    page = pagina,
                    size = TAMANO_PAGINA
                )
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    return Result.failure(Exception("Error al sincronizar ejecuciones no programadas: ${response.code()}"))
                }
                todas += body.content
                if (body.last != false || body.content.size < TAMANO_PAGINA) break
                pagina++
            }
            val entidades = todas
                // Defensivo: si el backend no filtró (esProgramada quedó fuera del query
                // por alguna razón), no se cachean ejecuciones programadas por error.
                .filter { !it.esProgramada }
                .map { it.toNoProgramadaCacheEntity() }
            ejecucionNoProgramadaCacheDao.reemplazarAnio(anio, entidades)
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "❌ Exception sincronizando ejecuciones no programadas $anio", e)
            Result.failure(e)
        }
    }

    // --- Detalle de ejecución cacheado bajo demanda (offline-first: pantalla Detalle) ---

    override fun getDetalleLocalFlow(id: Long): Flow<EjecucionDetalle?> {
        return ejecucionDetalleCacheDao.getByIdFlow(id).map { it?.toDomain() }
    }

    override suspend fun sincronizarDetalle(id: Long): Result<Unit> {
        return try {
            val response = apiService.getEjecucionSubestacion(id)
            if (response.isSuccessful && response.body() != null) {
                ejecucionDetalleCacheDao.upsert(response.body()!!.toCacheEntity())
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error al obtener el detalle de la ejecución: ${response.code()}"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "❌ Exception sincronizando detalle de ejecución $id", e)
            Result.failure(e)
        }
    }
}

/** Texto del aviso que muestra la Cola cuando la visita se guardó sin cumplir la cita. */
internal const val AVISO_CITA_NO_ENLAZADA =
    "Se guardó como visita no programada: la cita ya estaba registrada por otra persona o no coincidía."

/**
 * Auditoría S-04: se envió con cita pero el servidor no la enlazó (una cita = una visita; si otro la
 * registró antes, esta se guarda igual, sin cita). Sin aviso el técnico creía haber cumplido la cita.
 */
internal fun avisoCitaNoEnlazada(programacionEnviada: Long?, ordenId: Long?, programacionGuardada: Long?): String? =
    if (programacionEnviada != null && ordenId == null && programacionGuardada == null) AVISO_CITA_NO_ENLAZADA else null
