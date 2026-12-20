package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.schoolDataStore by preferencesDataStore(name = "shree_abhimanyu_prefs")

class SchoolPreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("app_language")
    private val adminSessionKey = booleanPreferencesKey("admin_session_active")
    private val portalLoggedOutKey = booleanPreferencesKey("portal_logged_out")

    val languageFlow: Flow<AppLanguage> = context.schoolDataStore.data.map { prefs ->
        if (prefs[langKey] == AppLanguage.HI.name) AppLanguage.HI else AppLanguage.EN
    }

    val adminSessionFlow: Flow<Boolean> = context.schoolDataStore.data.map { prefs ->
        prefs[adminSessionKey] ?: false
    }

    val portalLoggedOutFlow: Flow<Boolean> = context.schoolDataStore.data.map { prefs ->
        prefs[portalLoggedOutKey] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.schoolDataStore.edit { it[langKey] = language.name }
    }

    suspend fun setAdminSessionActive(active: Boolean) {
        context.schoolDataStore.edit { it[adminSessionKey] = active }
    }

    suspend fun setPortalLoggedOut(loggedOut: Boolean) {
        context.schoolDataStore.edit { it[portalLoggedOutKey] = loggedOut }
    }
}
