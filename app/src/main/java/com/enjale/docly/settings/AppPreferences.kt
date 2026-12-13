package com.enjale.docly.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.enjale.docly.ui.design.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("docly_preferences")
class AppPreferences(private val context: Context) {
    private val appearanceKey = stringPreferencesKey("appearance_mode")
    val appearance: Flow<AppearanceMode> = context.dataStore.data.map { preferences -> runCatching { AppearanceMode.valueOf(preferences[appearanceKey] ?: AppearanceMode.Light.name) }.getOrDefault(AppearanceMode.Light) }
    suspend fun setAppearance(mode: AppearanceMode) { context.dataStore.edit { it[appearanceKey] = mode.name } }
}
