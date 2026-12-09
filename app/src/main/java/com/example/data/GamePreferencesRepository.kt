package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarRefit
import com.example.model.CarUpgrades
import com.example.model.ExhaustStyle
import com.example.model.LiveryStyle
import com.example.model.RaceMode
import com.example.model.SpoilerStyle
import com.example.model.SteeringMode
import com.example.model.WeatherEnvironment
import com.example.model.WheelStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "apex_drive_prefs")

data class SavedGameSettings(
    val selectedCar: CarClassId = CarClassId.VELOCE_GT,
    val selectedPaint: CarPaint = CarPaint.CRIMSON,
    val selectedEnvironment: WeatherEnvironment = WeatherEnvironment.ALPINE_DAY,
    val selectedRaceMode: RaceMode = RaceMode.RACE_3_LAPS,
    val steeringMode: SteeringMode = SteeringMode.BUTTONS,
    val soundEnabled: Boolean = true,
    val autoDayNightCycle: Boolean = false,
    val bestLapMs: Long? = null,
    val coins: Int = 48500,
    val diamonds: Int = 120,
    val trophies: Int = 1450,
    val wins: Int = 3,
    val totalRaces: Int = 5,
    val upgrades: CarUpgrades = CarUpgrades(),
    val refit: CarRefit = CarRefit(),
)

class GamePreferencesRepository(private val context: Context) {
    private object Keys {
        val SELECTED_CAR = stringPreferencesKey("selected_car")
        val SELECTED_PAINT = stringPreferencesKey("selected_paint")
        val SELECTED_ENV = stringPreferencesKey("selected_env")
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val STEERING_MODE = stringPreferencesKey("steering_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val AUTO_DAY_NIGHT = booleanPreferencesKey("auto_day_night")
        val BEST_LAP_MS = longPreferencesKey("best_lap_ms")
        val COINS = intPreferencesKey("coins")
        val DIAMONDS = intPreferencesKey("diamonds")
        val TROPHIES = intPreferencesKey("trophies")
        val WINS = intPreferencesKey("wins")
        val TOTAL_RACES = intPreferencesKey("total_races")
        val ENGINE_LVL = intPreferencesKey("engine_lvl")
        val TURBO_LVL = intPreferencesKey("turbo_lvl")
        val TIRES_LVL = intPreferencesKey("tires_lvl")
        val NITRO_LVL = intPreferencesKey("nitro_lvl")
        val REFIT_SPOILER = stringPreferencesKey("refit_spoiler")
        val REFIT_WHEELS = stringPreferencesKey("refit_wheels")
        val REFIT_EXHAUST = stringPreferencesKey("refit_exhaust")
        val REFIT_LIVERY = stringPreferencesKey("refit_livery")
        val OWNER_UID = stringPreferencesKey("owner_uid")
    }

    private fun decodeSettings(prefs: Preferences): SavedGameSettings {
        return SavedGameSettings(
            selectedCar = prefs[Keys.SELECTED_CAR]?.let { runCatching { CarClassId.valueOf(it) }.getOrNull() }
                ?: CarClassId.VELOCE_GT,
            selectedPaint = prefs[Keys.SELECTED_PAINT]?.let { runCatching { CarPaint.valueOf(it) }.getOrNull() }
                ?: CarPaint.CRIMSON,
            selectedEnvironment = prefs[Keys.SELECTED_ENV]?.let { runCatching { WeatherEnvironment.valueOf(it) }.getOrNull() }
                ?: WeatherEnvironment.ALPINE_DAY,
            selectedRaceMode = prefs[Keys.SELECTED_MODE]?.let { runCatching { RaceMode.valueOf(it) }.getOrNull() }
                ?: RaceMode.RACE_3_LAPS,
            steeringMode = prefs[Keys.STEERING_MODE]?.let { runCatching { SteeringMode.valueOf(it) }.getOrNull() }
                ?: SteeringMode.BUTTONS,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            autoDayNightCycle = prefs[Keys.AUTO_DAY_NIGHT] ?: false,
            bestLapMs = prefs[Keys.BEST_LAP_MS],
            coins = prefs[Keys.COINS] ?: 48500,
            diamonds = prefs[Keys.DIAMONDS] ?: 120,
            trophies = prefs[Keys.TROPHIES] ?: 1450,
            wins = prefs[Keys.WINS] ?: 3,
            totalRaces = prefs[Keys.TOTAL_RACES] ?: 5,
            upgrades = CarUpgrades(
                engineLevel = (prefs[Keys.ENGINE_LVL] ?: 0).coerceIn(0, CarUpgrades.MAX_LEVEL),
                turboLevel = (prefs[Keys.TURBO_LVL] ?: 0).coerceIn(0, CarUpgrades.MAX_LEVEL),
                tiresLevel = (prefs[Keys.TIRES_LVL] ?: 0).coerceIn(0, CarUpgrades.MAX_LEVEL),
                nitroLevel = (prefs[Keys.NITRO_LVL] ?: 0).coerceIn(0, CarUpgrades.MAX_LEVEL),
            ),
            refit = CarRefit(
                spoiler = prefs[Keys.REFIT_SPOILER]?.let { runCatching { SpoilerStyle.valueOf(it) }.getOrNull() }
                    ?: SpoilerStyle.GT_WING,
                wheels = prefs[Keys.REFIT_WHEELS]?.let { runCatching { WheelStyle.valueOf(it) }.getOrNull() }
                    ?: WheelStyle.ALLOY_SILVER,
                exhaust = prefs[Keys.REFIT_EXHAUST]?.let { runCatching { ExhaustStyle.valueOf(it) }.getOrNull() }
                    ?: ExhaustStyle.QUAD_TITANIUM,
                livery = prefs[Keys.REFIT_LIVERY]?.let { runCatching { LiveryStyle.valueOf(it) }.getOrNull() }
                    ?: LiveryStyle.RACING_STRIPES,
            ),
        )
    }

    val settingsFlow: Flow<SavedGameSettings> = context.dataStore.data.map(::decodeSettings)

    suspend fun ensureScopedToUser(userId: String): SavedGameSettings {
        var resolved = SavedGameSettings()
        context.dataStore.edit { prefs ->
            val previousOwner = prefs[Keys.OWNER_UID]
            if (previousOwner != null && previousOwner != userId) {
                prefs.clear()
            }
            prefs[Keys.OWNER_UID] = userId
            resolved = decodeSettings(prefs)
        }
        return resolved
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

    suspend fun saveAutoDayNight(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DAY_NIGHT] = enabled }
    }

    suspend fun saveCurrencyAndStats(
        coins: Int,
        diamonds: Int,
        trophies: Int,
        wins: Int,
        totalRaces: Int,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COINS] = coins.coerceAtLeast(0)
            prefs[Keys.DIAMONDS] = diamonds.coerceAtLeast(0)
            prefs[Keys.TROPHIES] = trophies.coerceAtLeast(0)
            prefs[Keys.WINS] = wins.coerceAtLeast(0)
            prefs[Keys.TOTAL_RACES] = totalRaces.coerceAtLeast(0)
        }
    }

    suspend fun saveUpgrades(upgrades: CarUpgrades) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENGINE_LVL] = upgrades.engineLevel
            prefs[Keys.TURBO_LVL] = upgrades.turboLevel
            prefs[Keys.TIRES_LVL] = upgrades.tiresLevel
            prefs[Keys.NITRO_LVL] = upgrades.nitroLevel
        }
    }

    suspend fun saveRefit(refit: CarRefit) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REFIT_SPOILER] = refit.spoiler.name
            prefs[Keys.REFIT_WHEELS] = refit.wheels.name
            prefs[Keys.REFIT_EXHAUST] = refit.exhaust.name
            prefs[Keys.REFIT_LIVERY] = refit.livery.name
        }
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
