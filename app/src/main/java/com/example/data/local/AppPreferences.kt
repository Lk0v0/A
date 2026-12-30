package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.arkDeckDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "arkdeck_prefs"
)

data class AppSettings(
    val raUsername: String = "",
    val raApiKey: String = "",
    val preferredEmulatorPackage: String = "auto",
    val enableHaptics: Boolean = true,
    val enableControllerHints: Boolean = true,
    val chip8PhosphorTheme: String = "teal",
    val chip8SoundEnabled: Boolean = true,
    val chip8CyclesPerFrame: Int = 10
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val RA_USERNAME = stringPreferencesKey("ra_username")
        val RA_API_KEY = stringPreferencesKey("ra_api_key")
        val PREFERRED_EMU = stringPreferencesKey("preferred_emulator_pkg")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val CONTROLLER_HINTS = booleanPreferencesKey("controller_hints")
        val CHIP8_THEME = stringPreferencesKey("chip8_phosphor_theme")
        val CHIP8_SOUND = booleanPreferencesKey("chip8_sound")
        val CHIP8_SPEED = stringPreferencesKey("chip8_cycles")
    }

    val settingsFlow: Flow<AppSettings> = context.arkDeckDataStore.data.map { prefs ->
        AppSettings(
            raUsername = prefs[Keys.RA_USERNAME].orEmpty(),
            raApiKey = prefs[Keys.RA_API_KEY].orEmpty(),
            preferredEmulatorPackage = prefs[Keys.PREFERRED_EMU] ?: "auto",
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: true,
            enableControllerHints = prefs[Keys.CONTROLLER_HINTS] ?: true,
            chip8PhosphorTheme = prefs[Keys.CHIP8_THEME] ?: "mono",
            chip8SoundEnabled = prefs[Keys.CHIP8_SOUND] ?: true,
            chip8CyclesPerFrame = prefs[Keys.CHIP8_SPEED]?.toIntOrNull()?.coerceIn(4, 30) ?: 10
        )
    }

    suspend fun saveRetroAchievements(username: String, apiKey: String) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.RA_USERNAME] = username.trim()
            prefs[Keys.RA_API_KEY] = apiKey.trim()
        }
    }

    suspend fun clearRetroAchievements() {
        context.arkDeckDataStore.edit { prefs ->
            prefs.remove(Keys.RA_USERNAME)
            prefs.remove(Keys.RA_API_KEY)
        }
    }

    suspend fun setPreferredEmulator(packageName: String) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_EMU] = packageName
        }
    }

    suspend fun setEnableHaptics(enabled: Boolean) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.ENABLE_HAPTICS] = enabled
        }
    }

    suspend fun setControllerHints(enabled: Boolean) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.CONTROLLER_HINTS] = enabled
        }
    }

    suspend fun setChip8Theme(theme: String) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.CHIP8_THEME] = theme
        }
    }

    suspend fun setChip8Sound(enabled: Boolean) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.CHIP8_SOUND] = enabled
        }
    }

    suspend fun setChip8Speed(cycles: Int) {
        context.arkDeckDataStore.edit { prefs ->
            prefs[Keys.CHIP8_SPEED] = cycles.coerceIn(4, 30).toString()
        }
    }
}
