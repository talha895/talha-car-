package com.example.adminpanel.data

import android.util.Log
import androidx.annotation.Keep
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

sealed interface AdminUiState<out T> {
    data object Loading : AdminUiState<Nothing>
    data class Success<T>(val data: T) : AdminUiState<T>
    data class Error(val message: String) : AdminUiState<Nothing>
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

enum class AdminCarOption(val id: String, val label: String, val tier: String) {
    CAMARO_SS("CAMARO_SS", "Camaro SS", "D"),
    VELOCE_GT("VELOCE_GT", "911 RSR GT", "C"),
    APEX_R("APEX_R", "NSX R-Spec", "B"),
    TITAN_V8("TITAN_V8", "R8 Ultra V8", "A"),
    VENENO_HYPER("VENENO_HYPER", "Veneno Hyper", "S"),
}

enum class FeaturedEventOption(val id: String, val label: String) {
    NY_DAYLIGHT("ny_daylight", "Downtown City Sprint"),
    ROUTE66_SUNSET("route66_sunset", "Golden Bridge Sprint"),
    HIGHWAY_120("highway_120", "Highway 120 Rush"),
    MOUNTAIN_PASS("mountain_pass", "Waterfall Summit"),
    LONDON_RAIN("london_rain", "Wet Asphalt Run"),
    ICELAND_STORM("iceland_storm", "Storm Ridge Cup"),
    CHAMPIONSHIP_FINALE("championship_finale", "Grand 3-Lap Tour"),
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Street Racer",
    val email: String? = null,
    val photoUrl: String? = null,
    val selectedCar: String = "VELOCE_GT",
    val selectedPaint: String = "CRIMSON",
    val selectedEnvironment: String = "ALPINE_DAY",
    val selectedRaceMode: String = "RACE_3_LAPS",
    val steeringMode: String = "BUTTONS",
    val soundEnabled: Boolean = true,
    val autoDayNightCycle: Boolean = false,
    val bestLapMs: Long? = null,
    val coins: Long = 0L,
    val diamonds: Long = 0L,
    val trophies: Long = 0L,
    val wins: Long = 0L,
    val totalRaces: Long = 0L,
    val engineLevel: Long = 0L,
    val turboLevel: Long = 0L,
    val tiresLevel: Long = 0L,
    val nitroLevel: Long = 0L,
    val forceSignOutAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlayerRaceRecord(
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
data class LiveGameConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val welcomeBonusCoins: Long = 48500L,
    val rewardMultiplierPercent: Long = 100L,
    val announcementTitle: String = "Apex Drive Live",
    val announcementBody: String = "Welcome to the Open World Street GT Championship!",
    val featuredEventId: String = "route66_sunset",
    val updatedByEmail: String = "talhasajidh3@gmail.com",
    val globalSignOutBefore: Timestamp? = null,
    val paymentEnabled: Boolean = false,
    val paymentProviderLabel: String = "Official Merchant Checkout",
    val paymentDisplayAlias: String = "Apex Drive Store",
    val paymentCheckoutUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val playerEmail: String? = null,
    val packId: String = "PACK_STARTER",
    val packTitle: String = "",
    val amountPkr: Long = 0L,
    val coinsReward: Long = 0L,
    val diamondsReward: Long = 0L,
    val transactionRef: String = "",
    val paymentChannelLabel: String = "",
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String? = null,
    val role: String = "MODERATOR",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
