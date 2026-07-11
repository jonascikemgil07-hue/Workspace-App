package com.example.workspace.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.workspace.core.model.Settings
import com.example.workspace.core.model.ThemePreference
import com.example.workspace.core.model.GeminiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "workspace_settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<Settings> = dataStore.data.map { preferences ->
        Settings(
            workspaceName = preferences[WORKSPACE_NAME] ?: "Workspace",
            ownerName = preferences[OWNER_NAME] ?: "Jonas",
            aiModelName = GeminiModel.fromModelName(preferences[AI_MODEL_NAME]).modelName,
            greetingsEnabled = preferences[GREETINGS_ENABLED] ?: true,
            themePreference = preferences[THEME_PREFERENCE]?.let { stored ->
                ThemePreference.entries.firstOrNull { it.name == stored }
            } ?: ThemePreference.System,
            reduceMotion = preferences[REDUCE_MOTION] ?: false,
            languageTag = preferences[LANGUAGE_TAG] ?: "de",
        )
    }.distinctUntilChanged()

    suspend fun updateWorkspaceName(name: String) {
        dataStore.edit { preferences ->
            preferences[WORKSPACE_NAME] = name.ifBlank { "Workspace" }
        }
    }

    suspend fun updateOwnerName(name: String) {
        dataStore.edit { preferences ->
            preferences[OWNER_NAME] = name.trim()
        }
    }

    suspend fun updateAiModel(model: GeminiModel) {
        dataStore.edit { preferences ->
            preferences[AI_MODEL_NAME] = model.modelName
        }
    }

    suspend fun updateAiModelName(name: String) {
        updateAiModel(GeminiModel.fromModelName(name))
    }

    suspend fun updateGreetingsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[GREETINGS_ENABLED] = enabled
        }
    }

    suspend fun updateThemePreference(preference: ThemePreference) {
        dataStore.edit { preferences ->
            preferences[THEME_PREFERENCE] = preference.name
        }
    }

    suspend fun updateReduceMotion(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[REDUCE_MOTION] = enabled
        }
    }

    companion object {
        fun from(context: Context): SettingsRepository = SettingsRepository(context.settingsDataStore)

        private val WORKSPACE_NAME = stringPreferencesKey("workspace_name")
        private val OWNER_NAME = stringPreferencesKey("owner_name")
        private val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
        private val GREETINGS_ENABLED = booleanPreferencesKey("greetings_enabled")
        private val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val LANGUAGE_TAG = stringPreferencesKey("language_tag")
    }
}
