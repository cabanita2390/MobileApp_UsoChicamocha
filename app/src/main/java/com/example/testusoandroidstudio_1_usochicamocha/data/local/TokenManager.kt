package com.example.testusoandroidstudio_1_usochicamocha.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the storage and retrieval of session data (tokens and userId)
 * safely using Jetpack DataStore.
 * Integrated with Hilt to be a Singleton throughout the app.
 */
@Singleton
class TokenManager @Inject constructor(private val dataStore: DataStore<Preferences>) {

    companion object {
        // --- SESSION DATA KEYS ---
        val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        val USER_ID_KEY = intPreferencesKey("user_id")
        val INSPECTOR_INFO_KEY = stringPreferencesKey("inspector_info")
        val USERNAME_KEY = stringPreferencesKey("username")
        val FULL_NAME_KEY = stringPreferencesKey("full_name")
        val USER_ROLE_KEY = stringPreferencesKey("user_role")
        val ARCHIVOS_TOKEN_KEY = stringPreferencesKey("archivos_token")
        /** No es de la sesión: la disciplina de la última actividad no programada registrada en este teléfono. */
        val ULTIMA_DISCIPLINA_NO_PROGRAMADA_KEY = stringPreferencesKey("ultima_disciplina_no_programada")
    }

    // --- SAVE METHODS ---

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN_KEY] = accessToken
            preferences[REFRESH_TOKEN_KEY] = refreshToken
        }
    }

    suspend fun saveUserId(id: Int) {
        dataStore.edit { preferences ->
            preferences[USER_ID_KEY] = id
        }
    }

    suspend fun saveInspectorInfo(info: String) {
        dataStore.edit { preferences ->
            preferences[INSPECTOR_INFO_KEY] = info
        }
    }

    suspend fun saveUsername(username: String) {
        dataStore.edit { preferences ->
            preferences[USERNAME_KEY] = username
        }
    }

    /** Nombre completo del usuario («Oscar Operario»); null o vacío lo borra. */
    suspend fun saveFullName(fullName: String?) {
        dataStore.edit { preferences ->
            if (fullName.isNullOrBlank()) preferences.remove(FULL_NAME_KEY) else preferences[FULL_NAME_KEY] = fullName.trim()
        }
    }

    suspend fun saveRole(role: String) {
        dataStore.edit { preferences ->
            preferences[USER_ROLE_KEY] = role
        }
    }

    // --- READ METHODS ---

    fun getAccessToken(): Flow<String?> {
        return dataStore.data.map { preferences ->
            preferences[ACCESS_TOKEN_KEY]
        }
    }

    fun getRefreshToken(): Flow<String?> {
        return dataStore.data.map { preferences ->
            preferences[REFRESH_TOKEN_KEY]
        }
    }

    fun getUserId(): Flow<Int?> {
        return dataStore.data.map { preferences ->
            preferences[USER_ID_KEY]
        }
    }

    fun getInspectorInfo(): Flow<String?> {
        return dataStore.data.map { preferences ->
            preferences[INSPECTOR_INFO_KEY]
        }
    }

    fun getUsername(): Flow<String?> {
        return dataStore.data.map { preferences ->
            preferences[USERNAME_KEY]
        }
    }

    /**
     * Cómo se muestra a quien está en sesión: su nombre completo, o el usuario si no lo hay (una sesión iniciada
     * antes de guardarse el nombre).
     */
    fun getNombreVisible(): Flow<String?> {
        return dataStore.data.map { preferences ->
            preferences[FULL_NAME_KEY]?.takeIf { it.isNotBlank() } ?: preferences[USERNAME_KEY]
        }
    }

    fun getRole(): Flow<String?> {
        return dataStore.data.map { preferences ->
            preferences[USER_ROLE_KEY]
        }
    }

    suspend fun saveArchivosToken(token: String) {
        dataStore.edit { it[ARCHIVOS_TOKEN_KEY] = token }
    }

    fun getArchivosToken(): Flow<String?> = dataStore.data.map { it[ARCHIVOS_TOKEN_KEY] }

    /**
     * La disciplina de la última «Actividad no programada» guardada en este teléfono: la próxima arranca con ella
     * (QA 2026-12-21, 4.ª ronda). No se borra al cerrar sesión (no es de la sesión).
     */
    suspend fun saveUltimaDisciplinaNoProgramada(codigo: String) {
        dataStore.edit { it[ULTIMA_DISCIPLINA_NO_PROGRAMADA_KEY] = codigo }
    }

    fun getUltimaDisciplinaNoProgramada(): Flow<String?> = dataStore.data.map { it[ULTIMA_DISCIPLINA_NO_PROGRAMADA_KEY] }

    // --- DELETE METHOD ---

    /**
     * Borra solo los datos de la sesión. Antes hacía preferences.clear() sobre todo el DataStore,
     * que también guarda datos que no son de la sesión (p. ej. las observaciones frecuentes).
     */
    suspend fun clearSessionData() {
        dataStore.edit { preferences ->
            preferences.remove(ACCESS_TOKEN_KEY)
            preferences.remove(REFRESH_TOKEN_KEY)
            preferences.remove(USER_ID_KEY)
            preferences.remove(INSPECTOR_INFO_KEY)
            preferences.remove(USERNAME_KEY)
            preferences.remove(FULL_NAME_KEY)
            preferences.remove(USER_ROLE_KEY)
            preferences.remove(ARCHIVOS_TOKEN_KEY)
        }
    }
}
