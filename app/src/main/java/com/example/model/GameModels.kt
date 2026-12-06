package com.example.model

import androidx.compose.ui.graphics.Color

enum class PerformanceTier(val code: String, val accentColor: Color) {
    D("D", Color(0xFF94A3B8)),
    C("C", Color(0xFF38BDF8)),
    B("B", Color(0xFF10B981)),
    A("A", Color(0xFFFFB800)),
    S("S", Color(0xFFA855F7)),
}

enum class WorldZone(
    val displayName: String,
    val subtitle: String,
    val badgeColor: Color,
) {
    CITY("Main City", "Skyscrapers, Central Spire & Downtown Plaza", Color(0xFF38BDF8)),
    FOREST_AREA("Forest Area", "Dense evergreen woods & winding nature trails", Color(0xFF22C55E)),
    MOUNTAIN("Snowy Mountains", "High alpine switchbacks & cascading waterfalls", Color(0xFFE2E8F0)),
    TUNNEL("Mountain Tunnel", "Illuminated rock vault through alpine ridge", Color(0xFF94A3B8)),
    DESERT_AREA("Desert Area", "Golden sand dunes, canyon cliffs & desert scrub", Color(0xFFF59E0B)),
    MILITARY_BASE("Military Base", "Fortified airbase tarmac, hangars & fighter jets", Color(0xFF84CC16)),
    VALLEY_BRIDGE("Lake View", "Turquoise lake crossing & island arch bridge", Color(0xFF06B6D4)),
    HILL_AREA("Hill Area", "Rolling green switchbacks & summit radio tower", Color(0xFF10B981)),
    AIRPORT("Airport", "Wide paved runway, terminal & parked airliners", Color(0xFF60A5FA)),
    RACING_TRACK("Racing Track", "Stadium grandstands, FIA curbs & circuit oval", Color(0xFFEF4444)),
    PORT_CITY("Port City", "Harbor gantry cranes, containers & cargo ship", Color(0xFFF97316)),
    COASTAL_BRIDGE("Bay Suspension Bridge", "Twin-pylon suspension spans over open ocean", Color(0xFF38BDF8)),
    LIGHTHOUSE_POINT("Lighthouse Point", "Coastal cliff headland & beacon tower", Color(0xFFF43F5E)),
    BEACH_CITY("Beach City", "Golden sandy coast, Ferris wheel & boardwalk", Color(0xFFFBBF24)),
    HIGHWAY("Coastal Highway", "Multi-lane expressway with dedicated racing lane", Color(0xFFFB923C)),
}

enum class PoiType(val label: String, val accentColor: Color) {
    RACE_POINT("Race Point", Color(0xFFFFFFFF)),
    GARAGE("Garage", Color(0xFFEF4444)),
    FUEL_STATION("Fuel Station", Color(0xFFFACC15)),
    WORKSHOP("Workshop", Color(0xFF38BDF8)),
    HOTEL("Hotel", Color(0xFF60A5FA)),
    SHOP("Shop", Color(0xFFA855F7)),
    HOSPITAL("Hospital", Color(0xFFF43F5E)),
    PARK("Park / Nature", Color(0xFF22C55E)),
}

data class WorldPoi(
    val id: String,
    val title: String,
    val type: PoiType,
    val zone: WorldZone,
    val normX: Float,
    val normZ: Float,
    val sampleIndex: Int,
)

enum class TrafficVehicleType {
    SEDAN,
    BUS,
    TRUCK,
}

enum class CarClassId(val displayName: String, val tier: PerformanceTier) {
    VELOCE_GT("911 RSR GT", PerformanceTier.C),
    CAMARO_SS("Camaro SS", PerformanceTier.D),
    APEX_R("NSX R-Spec", PerformanceTier.B),
    TITAN_V8("R8 Ultra V8", PerformanceTier.A),
    VENENO_HYPER("Veneno Hyper", PerformanceTier.S),
}

data class CarSpec(
    val id: CarClassId,
    val name: String,
    val tagline: String,
    val basePi: Int,
    val unlockCostCoins: Int,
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
    fun zeroToHundredSec(): Float {
        return (4.9f - acceleration * 2.2f).coerceIn(1.9f, 5.2f)
    }

    companion object {
        // Keep VELOCE_GT at index 0 for test compatibility; GARAGE_ORDER sorts D -> C -> B -> A -> S
        val ALL = listOf(
            CarSpec(
                id = CarClassId.VELOCE_GT,
                name = "911 RSR GT",
                tagline = "Twin-turbo street & circuit coupe",
                basePi = 640,
                unlockCostCoins = 0,
                topSpeedKmh = 264f,
                acceleration = 0.84f,
                handling = 0.88f,
                driftControl = 0.89f,
                nitroBoost = 0.83f,
                width = 1.98f,
                length = 4.44f,
                height = 1.18f,
                wingHeight = 0.28f,
                noseSlope = 0.40f,
            ),
            CarSpec(
                id = CarClassId.CAMARO_SS,
                name = "Camaro SS",
                tagline = "V8 street muscle with wide rear stance",
                basePi = 355,
                unlockCostCoins = 0,
                topSpeedKmh = 242f,
                acceleration = 0.78f,
                handling = 0.77f,
                driftControl = 0.86f,
                nitroBoost = 0.80f,
                width = 2.04f,
                length = 4.56f,
                height = 1.24f,
                wingHeight = 0.24f,
                noseSlope = 0.48f,
            ),
            CarSpec(
                id = CarClassId.APEX_R,
                name = "NSX R-Spec",
                tagline = "Mid-engine hybrid cornering weapon",
                basePi = 913,
                unlockCostCoins = 12000,
                topSpeedKmh = 276f,
                acceleration = 0.90f,
                handling = 0.96f,
                driftControl = 0.92f,
                nitroBoost = 0.85f,
                width = 2.04f,
                length = 4.42f,
                height = 1.13f,
                wingHeight = 0.34f,
                noseSlope = 0.36f,
            ),
            CarSpec(
                id = CarClassId.TITAN_V8,
                name = "R8 Ultra V8",
                tagline = "All-wheel street predator with twin intake",
                basePi = 1320,
                unlockCostCoins = 24000,
                topSpeedKmh = 294f,
                acceleration = 0.93f,
                handling = 0.85f,
                driftControl = 0.86f,
                nitroBoost = 0.94f,
                width = 2.08f,
                length = 4.58f,
                height = 1.16f,
                wingHeight = 0.30f,
                noseSlope = 0.42f,
            ),
            CarSpec(
                id = CarClassId.VENENO_HYPER,
                name = "Veneno Hyper",
                tagline = "V12 track-bred prototype hypercar",
                basePi = 1760,
                unlockCostCoins = 42000,
                topSpeedKmh = 324f,
                acceleration = 0.98f,
                handling = 0.93f,
                driftControl = 0.91f,
                nitroBoost = 1.00f,
                width = 2.14f,
                length = 4.68f,
                height = 1.10f,
                wingHeight = 0.38f,
                noseSlope = 0.32f,
            ),
        )

        val GARAGE_ORDER: List<CarSpec> = listOf(
            byId(CarClassId.CAMARO_SS),
            byId(CarClassId.VELOCE_GT),
            byId(CarClassId.APEX_R),
            byId(CarClassId.TITAN_V8),
            byId(CarClassId.VENENO_HYPER),
        )

        fun byId(id: CarClassId): CarSpec = ALL.firstOrNull { it.id == id } ?: ALL.first()
    }
}

enum class SpoilerStyle(val displayName: String, val costCoins: Int) {
    STOCK_LIP("Stock Lip", 0),
    GT_WING("Street GT Wing", 2500),
    HYPER_CARBON("Twin Carbon Aero", 6000),
}

enum class WheelStyle(
    val displayName: String,
    val costCoins: Int,
    val r: Float,
    val g: Float,
    val b: Float,
) {
    ALLOY_SILVER("10-Spoke Alloy", 0, 0.84f, 0.87f, 0.92f),
    CHROME_VIP("Deep Chrome", 3000, 0.95f, 0.97f, 1.00f),
    GOLD_FORGED("Forged Gold", 5200, 0.96f, 0.75f, 0.22f),
    CARBON_BLACK("Matte Track", 3800, 0.20f, 0.22f, 0.26f),
}

enum class ExhaustStyle(val displayName: String, val costCoins: Int) {
    DUAL_CHROME("Dual Chrome", 0),
    QUAD_TITANIUM("Quad Titanium", 2800),
    CENTER_HYPER("Center Jet", 5500),
}

enum class LiveryStyle(val displayName: String, val costCoins: Int) {
    SOLID_GLOSS("Clearcoat Gloss", 0),
    RACING_STRIPES("Twin Racing Stripes", 2200),
    TWO_TONE_AERO("Carbon Aero Trim", 4500),
}

data class CarRefit(
    val spoiler: SpoilerStyle = SpoilerStyle.GT_WING,
    val wheels: WheelStyle = WheelStyle.ALLOY_SILVER,
    val exhaust: ExhaustStyle = ExhaustStyle.QUAD_TITANIUM,
    val livery: LiveryStyle = LiveryStyle.RACING_STRIPES,
)

data class CarUpgrades(
    val engineLevel: Int = 0,
    val turboLevel: Int = 0,
    val tiresLevel: Int = 0,
    val nitroLevel: Int = 0,
) {
    val totalLevel: Int get() = engineLevel + turboLevel + tiresLevel + nitroLevel

    fun applyTo(base: CarSpec): CarSpec {
        return base.copy(
            basePi = base.basePi + engineLevel * 32 + turboLevel * 28 + tiresLevel * 24 + nitroLevel * 26,
            topSpeedKmh = base.topSpeedKmh + engineLevel * 8.5f + turboLevel * 4.5f,
            acceleration = (base.acceleration + turboLevel * 0.032f + engineLevel * 0.015f).coerceAtMost(1.12f),
            handling = (base.handling + tiresLevel * 0.032f).coerceAtMost(1.10f),
            driftControl = (base.driftControl + tiresLevel * 0.025f).coerceAtMost(1.08f),
            nitroBoost = (base.nitroBoost + nitroLevel * 0.042f).coerceAtMost(1.15f),
        )
    }

    companion object {
        const val MAX_LEVEL = 5
        fun costForNextLevel(currentLevel: Int): Int = when (currentLevel) {
            0 -> 1800
            1 -> 3400
            2 -> 5600
            3 -> 8800
            4 -> 13500
            else -> 0
        }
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
    SAPPHIRE("Street Blue", 0.08f, 0.42f, 0.96f, Color(0xFF146BFF)),
    VENENO_GREEN("Viper Emerald", 0.08f, 0.72f, 0.30f, Color(0xFF14B84D)),
    SOLAR_GOLD("Solar Gold", 0.95f, 0.66f, 0.08f, Color(0xFFF2A814)),
    NEON_PINK("Cyber Rose", 0.92f, 0.24f, 0.62f, Color(0xFFEB3D9E)),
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
    val rainIntensity: Float,
    val wetness: Float,
    val hasLightning: Boolean,
    val lightningIntervalSec: Float,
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
        rainIntensity = 0f,
        wetness = 0.10f,
        hasLightning = false,
        lightningIntervalSec = 999f,
    ),
    ALPINE_DAY(
        displayName = "Metro Daylight",
        subtitle = "Crisp downtown glass & sharp shadows",
        skyZenith = floatArrayOf(0.12f, 0.45f, 0.88f),
        skyHorizon = floatArrayOf(0.68f, 0.86f, 0.98f),
        sunColor = floatArrayOf(1.0f, 0.97f, 0.92f),
        sunDir = floatArrayOf(0.45f, 0.78f, 0.42f),
        fogColor = floatArrayOf(0.62f, 0.78f, 0.90f),
        fogDensity = 0.0014f,
        ambientSky = floatArrayOf(0.56f, 0.65f, 0.78f),
        ambientGround = floatArrayOf(0.22f, 0.23f, 0.25f),
        terrainGrass = floatArrayOf(0.20f, 0.21f, 0.23f),
        headlightIntensity = 0.18f,
        isNight = false,
        rainIntensity = 0f,
        wetness = 0.0f,
        hasLightning = false,
        lightningIntervalSec = 999f,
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
        rainIntensity = 0f,
        wetness = 0.18f,
        hasLightning = false,
        lightningIntervalSec = 999f,
    ),
    RAINY_CITY(
        displayName = "Rainy City",
        subtitle = "Steady rain, wet asphalt puddles & occasional lightning",
        skyZenith = floatArrayOf(0.09f, 0.13f, 0.20f),
        skyHorizon = floatArrayOf(0.26f, 0.33f, 0.42f),
        sunColor = floatArrayOf(0.62f, 0.70f, 0.82f),
        sunDir = floatArrayOf(0.25f, 0.72f, -0.35f),
        fogColor = floatArrayOf(0.22f, 0.28f, 0.36f),
        fogDensity = 0.0034f,
        ambientSky = floatArrayOf(0.32f, 0.38f, 0.48f),
        ambientGround = floatArrayOf(0.11f, 0.13f, 0.16f),
        terrainGrass = floatArrayOf(0.11f, 0.12f, 0.15f),
        headlightIntensity = 0.85f,
        isNight = false,
        rainIntensity = 0.68f,
        wetness = 0.85f,
        hasLightning = true,
        lightningIntervalSec = 10.5f,
    ),
    THUNDER_STORM(
        displayName = "Thunderstorm",
        subtitle = "Heavy storm rain & sky-splitting lightning bolts",
        skyZenith = floatArrayOf(0.02f, 0.03f, 0.07f),
        skyHorizon = floatArrayOf(0.10f, 0.14f, 0.24f),
        sunColor = floatArrayOf(0.45f, 0.56f, 0.78f),
        sunDir = floatArrayOf(-0.30f, 0.70f, 0.40f),
        fogColor = floatArrayOf(0.08f, 0.11f, 0.19f),
        fogDensity = 0.0042f,
        ambientSky = floatArrayOf(0.20f, 0.25f, 0.38f),
        ambientGround = floatArrayOf(0.07f, 0.08f, 0.12f),
        terrainGrass = floatArrayOf(0.07f, 0.08f, 0.11f),
        headlightIntensity = 1.05f,
        isNight = true,
        rainIntensity = 1.0f,
        wetness = 1.0f,
        hasLightning = true,
        lightningIntervalSec = 4.6f,
    ),
}

enum class CareerLeague(val title: String) {
    AMATEUR("Amateur Challenge"),
    URBAN_RIVALS("Urban Rivals"),
    CLUB_LEAGUE("Club League"),
    CHAMPIONSHIP("Championship"),
}

data class CareerEvent(
    val id: String,
    val league: CareerLeague,
    val cityName: String,
    val trackTitle: String,
    val ruleLabel: String,
    val environment: WeatherEnvironment,
    val raceMode: RaceMode,
    val rewardCoins: Int,
    val rewardDiamonds: Int,
    val aiPaceScale: Float,
    val accentColor: Color,
) {
    companion object {
        val ALL = listOf(
            CareerEvent(
                id = "ny_daylight",
                league = CareerLeague.AMATEUR,
                cityName = "Downtown",
                trackTitle = "City Sprint",
                ruleLabel = "CITY RACE",
                environment = WeatherEnvironment.ALPINE_DAY,
                raceMode = RaceMode.CITY_RACE,
                rewardCoins = 4200,
                rewardDiamonds = 12,
                aiPaceScale = 0.90f,
                accentColor = Color(0xFF38BDF8),
            ),
            CareerEvent(
                id = "route66_sunset",
                league = CareerLeague.AMATEUR,
                cityName = "Bay Harbor",
                trackTitle = "Golden Bridge Sprint",
                ruleLabel = "BRIDGE RACE",
                environment = WeatherEnvironment.SUNSET,
                raceMode = RaceMode.BRIDGE_RACE,
                rewardCoins = 5200,
                rewardDiamonds = 16,
                aiPaceScale = 0.94f,
                accentColor = Color(0xFFFFB800),
            ),
            CareerEvent(
                id = "highway_120",
                league = CareerLeague.URBAN_RIVALS,
                cityName = "Pacific Coast",
                trackTitle = "Highway 120 Rush",
                ruleLabel = "HIGHWAY RACE",
                environment = WeatherEnvironment.ALPINE_DAY,
                raceMode = RaceMode.HIGHWAY_RACE,
                rewardCoins = 6800,
                rewardDiamonds = 22,
                aiPaceScale = 0.98f,
                accentColor = Color(0xFF00E5FF),
            ),
            CareerEvent(
                id = "mountain_pass",
                league = CareerLeague.URBAN_RIVALS,
                cityName = "Alpine Ridge",
                trackTitle = "Waterfall Summit",
                ruleLabel = "MOUNTAIN RACE",
                environment = WeatherEnvironment.SUNSET,
                raceMode = RaceMode.MOUNTAIN_RACE,
                rewardCoins = 7600,
                rewardDiamonds = 25,
                aiPaceScale = 1.00f,
                accentColor = Color(0xFF10B981),
            ),
            CareerEvent(
                id = "london_rain",
                league = CareerLeague.CLUB_LEAGUE,
                cityName = "Metro Bay",
                trackTitle = "Wet Asphalt Run",
                ruleLabel = "WET TRACK",
                environment = WeatherEnvironment.RAINY_CITY,
                raceMode = RaceMode.RACE_3_LAPS,
                rewardCoins = 8400,
                rewardDiamonds = 28,
                aiPaceScale = 1.02f,
                accentColor = Color(0xFF38BDF8),
            ),
            CareerEvent(
                id = "iceland_storm",
                league = CareerLeague.CLUB_LEAGUE,
                cityName = "Thunder Gorge",
                trackTitle = "Storm Ridge Cup",
                ruleLabel = "STORM CUP",
                environment = WeatherEnvironment.THUNDER_STORM,
                raceMode = RaceMode.MOUNTAIN_RACE,
                rewardCoins = 9800,
                rewardDiamonds = 34,
                aiPaceScale = 1.06f,
                accentColor = Color(0xFFFF2E4C),
            ),
            CareerEvent(
                id = "apex_time_trial",
                league = CareerLeague.CLUB_LEAGUE,
                cityName = "Coastal Loop",
                trackTitle = "Apex Time Attack",
                ruleLabel = "SOLO RUN",
                environment = WeatherEnvironment.NIGHT_NEON,
                raceMode = RaceMode.TIME_TRIAL,
                rewardCoins = 6200,
                rewardDiamonds = 20,
                aiPaceScale = 1.0f,
                accentColor = Color(0xFFA855F7),
            ),
            CareerEvent(
                id = "championship_finale",
                league = CareerLeague.CHAMPIONSHIP,
                cityName = "Open World",
                trackTitle = "Grand 3-Lap Tour",
                ruleLabel = "ELITE 3-LAP",
                environment = WeatherEnvironment.SUNSET,
                raceMode = RaceMode.RACE_3_LAPS,
                rewardCoins = 15000,
                rewardDiamonds = 55,
                aiPaceScale = 1.10f,
                accentColor = Color(0xFFFFB800),
            ),
            CareerEvent(
                id = "free_roam_city",
                league = CareerLeague.CHAMPIONSHIP,
                cityName = "Open World",
                trackTitle = "Free Roam Explorer",
                ruleLabel = "FREE ROAM",
                environment = WeatherEnvironment.ALPINE_DAY,
                raceMode = RaceMode.FREE_DRIVE,
                rewardCoins = 3000,
                rewardDiamonds = 10,
                aiPaceScale = 1.0f,
                accentColor = Color(0xFF00E5FF),
            ),
        )
    }
}

enum class GarageSubScreen {
    MAIN,
    REFIT,
    UPGRADE,
    CAREER,
    PVP_VS,
}

enum class SteeringMode(val displayName: String) {
    BUTTONS("Buttons"),
    WHEEL("Touch Wheel"),
    TILT("Tilt Gyro"),
}

enum class CameraMode(val displayName: String) {
    CHASE("Chase"),
    FAR_CHASE("Dynamic"),
    HOOD("1st Person"),
}

enum class RaceMode(
    val displayName: String,
    val laps: Int,
    val hasAi: Boolean,
    val isSectorMission: Boolean = false,
) {
    FREE_DRIVE("Free Roam", 99, false, false),
    CITY_RACE("City Race", 1, true, true),
    BRIDGE_RACE("Bridge Race", 1, true, true),
    HIGHWAY_RACE("Highway Race", 1, true, true),
    MOUNTAIN_RACE("Mountain Race", 1, true, true),
    RACE_3_LAPS("3-Lap World", 3, true, false),
    TIME_TRIAL("Time Trial", 3, false, false),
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
    val trafficMapDots: List<Pair<Float, Float>> = emptyList(),
    val nextCheckpointMapDot: Pair<Float, Float>? = null,
    val currentZoneName: String = "Main City",
    val currentZone: WorldZone = WorldZone.CITY,
    val checkpointIndex: Int = 0,
    val totalCheckpoints: Int = 0,
    val dayTimeLabel: String = "Daylight",
    val isAutoDayNight: Boolean = false,
)
