package com.example.data

import android.util.Log
import androidx.annotation.Keep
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class PlayerCloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Street Racer",
    val email: String? = null,
    val photoUrl: String? = null,
    val selectedCar: String = CarClassId.VELOCE_GT.name,
    val selectedPaint: String = CarPaint.CRIMSON.name,
    val selectedEnvironment: String = WeatherEnvironment.ALPINE_DAY.name,
    val selectedRaceMode: String = RaceMode.RACE_3_LAPS.name,
    val steeringMode: String = SteeringMode.BUTTONS.name,
    val soundEnabled: Boolean = true,
    val autoDayNightCycle: Boolean = false,
    val bestLapMs: Long? = null,
    val coins: Long = 48500L,
    val diamonds: Long = 120L,
    val trophies: Long = 1450L,
    val wins: Long = 3L,
    val totalRaces: Long = 5L,
    val engineLevel: Long = 0L,
    val turboLevel: Long = 0L,
    val tiresLevel: Long = 0L,
    val nitroLevel: Long = 0L,
    val refitSpoiler: String = SpoilerStyle.GT_WING.name,
    val refitWheels: String = WheelStyle.ALLOY_SILVER.name,
    val refitExhaust: String = ExhaustStyle.QUAD_TITANIUM.name,
    val refitLivery: String = LiveryStyle.RACING_STRIPES.name,
    val forceSignOutAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toSavedSettings(): SavedGameSettings {
        return SavedGameSettings(
            selectedCar = enumValues<CarClassId>().firstOrNull { it.name == selectedCar }
                ?: CarClassId.VELOCE_GT,
            selectedPaint = enumValues<CarPaint>().firstOrNull { it.name == selectedPaint }
                ?: CarPaint.CRIMSON,
            selectedEnvironment = enumValues<WeatherEnvironment>().firstOrNull { it.name == selectedEnvironment }
                ?: WeatherEnvironment.ALPINE_DAY,
            selectedRaceMode = enumValues<RaceMode>().firstOrNull { it.name == selectedRaceMode }
                ?: RaceMode.RACE_3_LAPS,
            steeringMode = enumValues<SteeringMode>().firstOrNull { it.name == steeringMode }
                ?: SteeringMode.BUTTONS,
            soundEnabled = soundEnabled,
            autoDayNightCycle = autoDayNightCycle,
            bestLapMs = bestLapMs?.takeIf { it > 0L },
            coins = coins.coerceIn(0L, 999_999_999L).toInt(),
            diamonds = diamonds.coerceIn(0L, 999_999_999L).toInt(),
            trophies = trophies.coerceIn(0L, 999_999_999L).toInt(),
            wins = wins.coerceIn(0L, 99_999_999L).toInt(),
            totalRaces = totalRaces.coerceIn(0L, 99_999_999L).toInt(),
            upgrades = CarUpgrades(
                engineLevel = engineLevel.toInt().coerceIn(0, CarUpgrades.MAX_LEVEL),
                turboLevel = turboLevel.toInt().coerceIn(0, CarUpgrades.MAX_LEVEL),
                tiresLevel = tiresLevel.toInt().coerceIn(0, CarUpgrades.MAX_LEVEL),
                nitroLevel = nitroLevel.toInt().coerceIn(0, CarUpgrades.MAX_LEVEL),
            ),
            refit = CarRefit(
                spoiler = enumValues<SpoilerStyle>().firstOrNull { it.name == refitSpoiler }
                    ?: SpoilerStyle.GT_WING,
                wheels = enumValues<WheelStyle>().firstOrNull { it.name == refitWheels }
                    ?: WheelStyle.ALLOY_SILVER,
                exhaust = enumValues<ExhaustStyle>().firstOrNull { it.name == refitExhaust }
                    ?: ExhaustStyle.QUAD_TITANIUM,
                livery = enumValues<LiveryStyle>().firstOrNull { it.name == refitLivery }
                    ?: LiveryStyle.RACING_STRIPES,
            ),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class RaceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackTitle: String = "",
    val raceMode: String = "",
    val carName: String = "",
    val position: Long = 1L,
    val earnedCoins: Long = 0L,
    val earnedDiamonds: Long = 0L,
    val pvpDuel: Boolean = false,
    val bestLapMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GameLiveStatus(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val rewardMultiplierPercent: Long = 100L,
    val announcementTitle: String = "",
    val announcementBody: String = "",
    val globalSignOutBefore: Timestamp? = null,
    val paymentEnabled: Boolean = false,
    val paymentProviderLabel: String = "Official Merchant Checkout",
    val paymentDisplayAlias: String = "Apex Drive Store",
    val paymentCheckoutUrl: String = "",
)

enum class TopUpPack(
    val id: String,
    val title: String,
    val amountPkr: Long,
    val coinsReward: Long,
    val diamondsReward: Long,
) {
    PACK_STARTER(
        id = "PACK_STARTER",
        title = "Starter Boost Pack",
        amountPkr = 250L,
        coinsReward = 50_000L,
        diamondsReward = 100L,
    ),
    PACK_PRO(
        id = "PACK_PRO",
        title = "Pro Tuner Pack",
        amountPkr = 600L,
        coinsReward = 150_000L,
        diamondsReward = 350L,
    ),
    PACK_HYPER(
        id = "PACK_HYPER",
        title = "Hyper Garage Pack",
        amountPkr = 1500L,
        coinsReward = 400_000L,
        diamondsReward = 1_000L,
    ),
}

@Keep
@IgnoreExtraProperties
data class PlayerPaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "Street Racer",
    val playerEmail: String? = null,
    val packId: String = TopUpPack.PACK_STARTER.id,
    val packTitle: String = TopUpPack.PACK_STARTER.title,
    val amountPkr: Long = TopUpPack.PACK_STARTER.amountPkr,
    val coinsReward: Long = TopUpPack.PACK_STARTER.coinsReward,
    val diamondsReward: Long = TopUpPack.PACK_STARTER.diamondsReward,
    val transactionRef: String = "",
    val paymentChannelLabel: String = "Official Merchant Checkout",
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

