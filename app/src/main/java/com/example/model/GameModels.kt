package com.example.model

import androidx.compose.ui.graphics.Color

enum class CarClassId(val displayName: String) {
    VELOCE_GT("Veloce GT"),
    APEX_R("Apex R"),
    TITAN_V8("Titan V8"),
}

data class CarSpec(
    val id: CarClassId,
    val name: String,
    val tagline: String,
    val topSpeedKmh: Float,
    val acceleration: Float,
    val handling: Float,
    val driftControl: Float,
    val nitroBoost: Float,
    val width: Float,
    val length: Float,
    val height: Float,
    val wingHeight: Float,
    val noseSlope: Float,
) {
    companion object {
        val ALL = listOf(
            CarSpec(
                id = CarClassId.VELOCE_GT,
                name = "Veloce GT",
                tagline = "Balanced twin-turbo grand tourer",
                topSpeedKmh = 255f,
                acceleration = 0.84f,
                handling = 0.86f,
                driftControl = 0.88f,
                nitroBoost = 0.82f,
                width = 1.98f,
                length = 4.45f,
                height = 1.18f,
                wingHeight = 0.22f,
                noseSlope = 0.42f,
            ),
            CarSpec(
                id = CarClassId.APEX_R,
                name = "Apex R-Spec",
                tagline = "Razor-sharp track aero prototype",
                topSpeedKmh = 246f,
                acceleration = 0.90f,
                handling = 0.96f,
                driftControl = 0.92f,
                nitroBoost = 0.80f,
                width = 2.04f,
                length = 4.38f,
                height = 1.12f,
                wingHeight = 0.34f,
                noseSlope = 0.36f,
            ),
            CarSpec(
                id = CarClassId.TITAN_V8,
                name = "Titan V8",
                tagline = "Brutal straight-line hypercar",
                topSpeedKmh = 278f,
                acceleration = 0.93f,
                handling = 0.76f,
                driftControl = 0.82f,
                nitroBoost = 0.96f,
                width = 2.08f,
                length = 4.62f,
                height = 1.20f,
                wingHeight = 0.26f,
                noseSlope = 0.46f,
            ),
        )

        fun byId(id: CarClassId): CarSpec = ALL.firstOrNull { it.id == id } ?: ALL.first()
    }
}

enum class CarPaint(
    val displayName: String,
    val r: Float,
    val g: Float,
    val b: Float,
    val uiColor: Color,
) {
    CRIMSON("Crimson Rosso", 0.88f, 0.11f, 0.18f, Color(0xFFE01C2E)),
    SAPPHIRE("Sapphire Blue", 0.08f, 0.38f, 0.92f, Color(0xFF1461EB)),
    SOLAR_GOLD("Solar Gold", 0.95f, 0.66f, 0.08f, Color(0xFFF2A814)),
    EMERALD("British Emerald", 0.05f, 0.54f, 0.34f, Color(0xFF0D8A57)),
    PEARL("Pearl Titanium", 0.86f, 0.89f, 0.94f, Color(0xFFDBE3F0)),
    OBSIDIAN("Stealth Carbon", 0.16f, 0.18f, 0.22f, Color(0xFF292E38)),
}

enum class WeatherEnvironment(
    val displayName: String,
    val subtitle: String,
    val skyZenith: FloatArray,
    val skyHorizon: FloatArray,
    val sunColor: FloatArray,
    val sunDir: FloatArray,
    val fogColor: FloatArray,
    val fogDensity: Float,
    val ambientSky: FloatArray,
    val ambientGround: FloatArray,
    val terrainGrass: FloatArray,
    val headlightIntensity: Float,
    val isNight: Boolean,
) {
    SUNSET(
        displayName = "Golden Sunset",
        subtitle = "Warm amber skyline & asphalt reflections",
        skyZenith = floatArrayOf(0.11f, 0.16f, 0.34f),
        skyHorizon = floatArrayOf(0.95f, 0.52f, 0.28f),
        sunColor = floatArrayOf(1.0f, 0.80f, 0.55f),
        sunDir = floatArrayOf(0.65f, 0.38f, -0.65f),
        fogColor = floatArrayOf(0.76f, 0.48f, 0.36f),
        fogDensity = 0.0020f,
        ambientSky = floatArrayOf(0.48f, 0.40f, 0.45f),
        ambientGround = floatArrayOf(0.18f, 0.15f, 0.16f),
        terrainGrass = floatArrayOf(0.16f, 0.17f, 0.19f),
        headlightIntensity = 0.48f,
        isNight = false,
    ),
    ALPINE_DAY(
        displayName = "Metro Daylight",
        subtitle = "Crisp downtown glass & sharp shadows",
        skyZenith = floatArrayOf(0.14f, 0.42f, 0.82f),
        skyHorizon = floatArrayOf(0.66f, 0.84f, 0.96f),
        sunColor = floatArrayOf(1.0f, 0.97f, 0.92f),
        sunDir = floatArrayOf(0.45f, 0.78f, 0.42f),
        fogColor = floatArrayOf(0.62f, 0.78f, 0.90f),
        fogDensity = 0.0016f,
        ambientSky = floatArrayOf(0.54f, 0.62f, 0.74f),
        ambientGround = floatArrayOf(0.20f, 0.22f, 0.24f),
        terrainGrass = floatArrayOf(0.20f, 0.21f, 0.23f),
        headlightIntensity = 0.18f,
        isNight = false,
    ),
    NIGHT_NEON(
        displayName = "Midnight City",
        subtitle = "Lit skyscrapers, neon & headlight beams",
        skyZenith = floatArrayOf(0.02f, 0.04f, 0.09f),
        skyHorizon = floatArrayOf(0.08f, 0.13f, 0.25f),
        sunColor = floatArrayOf(0.55f, 0.68f, 0.95f),
        sunDir = floatArrayOf(-0.45f, 0.65f, 0.60f),
        fogColor = floatArrayOf(0.05f, 0.08f, 0.15f),
        fogDensity = 0.0026f,
        ambientSky = floatArrayOf(0.24f, 0.30f, 0.46f),
        ambientGround = floatArrayOf(0.08f, 0.10f, 0.14f),
        terrainGrass = floatArrayOf(0.09f, 0.10f, 0.13f),
        headlightIntensity = 1.0f,
        isNight = true,
    ),
}

enum class SteeringMode(val displayName: String) {
    BUTTONS("Buttons"),
    WHEEL("Touch Wheel"),
    TILT("Tilt Gyro"),
}

enum class CameraMode(val displayName: String) {
    CHASE("Chase"),
    FAR_CHASE("Dynamic"),
    HOOD("Hood"),
}

enum class RaceMode(val displayName: String, val laps: Int, val hasAi: Boolean) {
    RACE_3_LAPS("3-Lap Race", 3, true),
    TIME_TRIAL("Time Trial", 3, false),
    FREE_DRIVE("Free Drive", 99, false),
}

enum class AppScreen {
    GARAGE,
    RACING,
}

data class ControlInputs(
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val steer: Float = 0f, // -1f = left, +1f = right
    val drift: Boolean = false,
    val nitro: Boolean = false,
)

data class TelemetryState(
    val speedKmh: Int = 0,
    val rpmNormalized: Float = 0.15f,
    val gear: String = "1",
    val nitroNormalized: Float = 1.0f,
    val carHealth: Int = 100,
    val isOnFire: Boolean = false,
    val isExploded: Boolean = false,
    val isAirborne: Boolean = false,
    val isOnShortcut: Boolean = false,
    val recentAlert: String? = null,
    val currentLap: Int = 1,
    val totalLaps: Int = 3,
    val position: Int = 1,
    val totalRacers: Int = 4,
    val currentLapTimeMs: Long = 0L,
    val bestLapTimeMs: Long? = null,
    val lastLapTimeMs: Long? = null,
    val totalRaceTimeMs: Long = 0L,
    val isDrifting: Boolean = false,
    val isNitroActive: Boolean = false,
    val isWrongWay: Boolean = false,
    val countdownValue: Int = 3, // 3, 2, 1, 0 (GO), -1 (active)
    val raceFinished: Boolean = false,
    val finishPosition: Int = 1,
    val isNewRecord: Boolean = false,
    val playerNormX: Float = 0f,
    val playerNormZ: Float = 0f,
    val playerHeadingRad: Float = 0f,
    val rivalMapDots: List<Pair<Float, Float>> = emptyList(),
)
