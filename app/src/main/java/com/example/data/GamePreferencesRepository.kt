package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.RaceMode
import com.example.model.SteeringMode
import com.example.model.WeatherEnvironment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "apex_drive_prefs")

data class SavedGameSettings(
    val selectedCar: CarClassId = CarClassId.VELOCE_GT,
    val selectedPaint: CarPaint = CarPaint.CRIMSON,
    val selectedEnvironment: WeatherEnvironment = WeatherEnvironment.SUNSET,
    val selectedRaceMode: RaceMode = RaceMode.RACE_3_LAPS,
    val steeringMode: SteeringMode = SteeringMode.BUTTONS,
    val soundEnabled: Boolean = true,
    val bestLapMs: Long? = null,
)

class GamePreferencesRepository(private val context: Context) {
    private object Keys {
        val SELECTED_CAR = stringPreferencesKey("selected_car")
        val SELECTED_PAINT = stringPreferencesKey("selected_paint")
        val SELECTED_ENV = stringPreferencesKey("selected_env")
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val STEERING_MODE = stringPreferencesKey("steering_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val BEST_LAP_MS = longPreferencesKey("best_lap_ms")
    }

    val settingsFlow: Flow<SavedGameSettings> = context.dataStore.data.map { prefs ->
        SavedGameSettings(
            selectedCar = prefs[Keys.SELECTED_CAR]?.let { runCatching { CarClassId.valueOf(it) }.getOrNull() }
                ?: CarClassId.VELOCE_GT,
            selectedPaint = prefs[Keys.SELECTED_PAINT]?.let { runCatching { CarPaint.valueOf(it) }.getOrNull() }
                ?: CarPaint.CRIMSON,
            selectedEnvironment = prefs[Keys.SELECTED_ENV]?.let { runCatching { WeatherEnvironment.valueOf(it) }.getOrNull() }
                ?: WeatherEnvironment.SUNSET,
            selectedRaceMode = prefs[Keys.SELECTED_MODE]?.let { runCatching { RaceMode.valueOf(it) }.getOrNull() }
                ?: RaceMode.RACE_3_LAPS,
            steeringMode = prefs[Keys.STEERING_MODE]?.let { runCatching { SteeringMode.valueOf(it) }.getOrNull() }
                ?: SteeringMode.BUTTONS,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            bestLapMs = prefs[Keys.BEST_LAP_MS],
        )
    }

    suspend fun saveCar(carId: CarClassId) {
        context.dataStore.edit { it[Keys.SELECTED_CAR] = carId.name }
    }

    suspend fun savePaint(paint: CarPaint) {
        context.dataStore.edit { it[Keys.SELECTED_PAINT] = paint.name }
    }

    suspend fun saveEnvironment(env: WeatherEnvironment) {
        context.dataStore.edit { it[Keys.SELECTED_ENV] = env.name }
    }

    suspend fun saveRaceMode(mode: RaceMode) {
        context.dataStore.edit { it[Keys.SELECTED_MODE] = mode.name }
    }

    suspend fun saveSteeringMode(mode: SteeringMode) {
        context.dataStore.edit { it[Keys.STEERING_MODE] = mode.name }
    }

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateBestLapIfFaster(lapTimeMs: Long): Boolean {
        var isNewRecord = false
        context.dataStore.edit { prefs ->
            val currentBest = prefs[Keys.BEST_LAP_MS]
            if (currentBest == null || lapTimeMs < currentBest) {
                prefs[Keys.BEST_LAP_MS] = lapTimeMs
                isNewRecord = true
            }
        }
        return isNewRecord
    }
}
