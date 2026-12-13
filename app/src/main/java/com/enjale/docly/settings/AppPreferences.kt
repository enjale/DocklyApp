package com.enjale.docly.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.enjale.docly.ui.design.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore("docly_preferences")
internal class AppPreferences(private val context: Context) {
    private val appearanceKey = stringPreferencesKey("appearance_mode")
    val appearance: Flow<AppearanceMode> = context.dataStore.data
        .catch { failure -> if (failure is IOException) emit(emptyPreferences()) else throw failure }
        .map { savedAppearance(it[appearanceKey]) }
        .distinctUntilChanged()

    suspend fun setAppearance(mode: AppearanceMode) {
        context.dataStore.edit { it[appearanceKey] = mode.name }
    }
}

internal fun savedAppearance(name: String?): AppearanceMode =
    AppearanceMode.entries.firstOrNull { it.name == name } ?: AppearanceMode.Light
