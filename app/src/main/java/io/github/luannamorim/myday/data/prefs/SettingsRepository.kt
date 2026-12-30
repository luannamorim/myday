package io.github.luannamorim.myday.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.luannamorim.myday.domain.model.AppSettings
import io.github.luannamorim.myday.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @Named("settings") private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val autoBackup = booleanPreferencesKey("auto_backup")
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    val settings: Flow<AppSettings> = dataStore.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[Keys.theme] = next.themeMode.name
            prefs[Keys.autoBackup] = next.autoBackup
        }
    }

    suspend fun exportJson(): String = json.encodeToString(AppSettings.serializer(), current())

    suspend fun importJson(text: String) {
        val imported = json.decodeFromString(AppSettings.serializer(), text)
        update { imported }
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = this[Keys.theme]?.let { enumValueOrNull<ThemeMode>(it) } ?: defaults.themeMode,
            autoBackup = this[Keys.autoBackup] ?: defaults.autoBackup,
        )
    }
}

inline fun <reified E : Enum<E>> enumValueOrNull(name: String): E? = enumValues<E>().firstOrNull { it.name == name }
