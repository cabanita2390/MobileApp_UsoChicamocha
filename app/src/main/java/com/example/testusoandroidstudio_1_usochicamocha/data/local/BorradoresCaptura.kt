package com.example.testusoandroidstudio_1_usochicamocha.data.local

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * El formulario de captura de Estaciones a medio llenar, guardado en disco por usuario de sesión: el
 * SavedStateHandle solo sobrevive a la muerte del proceso, no a cerrar la app o reiniciar el teléfono.
 * Un archivo por contexto (la cita, la orden o la captura libre), con el JSON de BorradorCaptura tal cual.
 *
 * Las fotos del borrador viven en el directorio de fotos pendientes: [fotosEnUso] le dice a
 * AlmacenFotosPendientes cuáles no debe borrar. Un borrador sin tocar en [EDAD_MAXIMA_MS] se borra.
 */
@Singleton
class BorradoresCaptura @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokenManager: TokenManager
) {
    companion object {
        private const val TAG = "BorradoresCaptura"
        private const val DIRECTORIO = "borradores_captura"
        internal const val EDAD_MAXIMA_MS = 30L * 24 * 60 * 60 * 1000
    }

    private val mutex = Mutex()
    private val raiz: File get() = File(context.filesDir, DIRECTORIO)

    private suspend fun carpetaUsuario(): File {
        val usuario = runCatching { tokenManager.getUserId().first() }.getOrNull()
        return File(raiz, "u${usuario ?: "sin_sesion"}")
    }

    private suspend fun archivo(clave: String): File =
        File(carpetaUsuario(), clave.replace(Regex("[^A-Za-z0-9_]"), "_") + ".json")

    suspend fun leer(clave: String): String? = io {
        mutex.withLock { archivo(clave).takeIf { it.exists() }?.readText() }
    }

    /** Escribe en un temporal y lo renombra: un corte a mitad no deja un JSON roto. */
    suspend fun guardar(clave: String, json: String) {
        io {
            mutex.withLock {
                val destino = archivo(clave)
                destino.parentFile?.mkdirs()
                val temporal = File(destino.parentFile, destino.name + ".tmp")
                temporal.writeText(json)
                if (!temporal.renameTo(destino)) {
                    destino.delete()
                    temporal.renameTo(destino)
                }
            }
        }
    }

    suspend fun borrar(clave: String) {
        io { mutex.withLock { archivo(clave).delete() } }
    }

    /**
     * Las fotos (URI tal cual) de todos los borradores guardados, de cualquier usuario. De paso borra los
     * borradores viejos: sus fotos quedan huérfanas y el almacén las limpia.
     */
    suspend fun fotosEnUso(): Set<String> = io {
        mutex.withLock {
            val limite = System.currentTimeMillis() - EDAD_MAXIMA_MS
            val gson = Gson()
            raiz.walkTopDown().filter { it.isFile && it.name.endsWith(".json") }.flatMap { f ->
                if (f.lastModified() < limite) {
                    f.delete()
                    emptySequence()
                } else {
                    runCatching {
                        gson.fromJson(f.readText(), JsonObject::class.java)?.getAsJsonArray("fotos")
                            ?.mapNotNull { e -> e.takeIf { it.isJsonPrimitive }?.asString }.orEmpty()
                    }.getOrDefault(emptyList()).asSequence()
                }
            }.toSet()
        }
    } ?: emptySet()

    /** Un fallo de disco no rompe la captura: se registra y se sigue con lo que hay en memoria. */
    private suspend fun <T> io(bloque: suspend () -> T): T? = withContext(Dispatchers.IO) {
        try {
            bloque()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "No se pudo usar el borrador en disco", e)
            null
        }
    }
}
