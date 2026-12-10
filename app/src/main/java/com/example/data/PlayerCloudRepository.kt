package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import com.example.model.CarClassId
import com.example.model.CarPaint
import com.example.model.CarRefit
import com.example.model.CarUpgrades
import com.example.model.RaceMode
import com.example.model.SteeringMode
import com.example.model.WeatherEnvironment
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@SuppressLint("DiscouragedApi")
private fun resolveFirestore(context: Context): FirebaseFirestore {
    val appCtx = context.applicationContext ?: context
    val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
    return if (resId != 0) {
        FirebaseFirestore.getInstance(appCtx.getString(resId))
    } else {
        FirebaseFirestore.getInstance()
    }
}

class PlayerCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(resolveFirestore(context))

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerCloudProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerCloudProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRaceHistory(userId: String): Flow<List<RaceRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/raceHistory"
        emitAll(
            db.collection("users").document(userId).collection("raceHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RaceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLiveStatus(): Flow<GameLiveStatus?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(null)
            return@flow
        }
        val path = "game_config/live_settings"
        emitAll(
            db.collection("game_config").document("live_settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            GameLiveStatus::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        user: FirebaseUser,
        seed: SavedGameSettings,
    ): Result<Unit> {
        var docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user mismatch during profile initialization." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Street Racer").take(60)
            val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(160)
            val safePhoto = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500)

            val existingSnap = docRef.get().await()
            if (!existingSnap.exists()) {
                val liveWelcomeCoins = runCatching {
                    val cfgSnap = db.collection("game_config").document("live_settings").get().await()
                    (cfgSnap.getLong("welcomeBonusCoins"))?.coerceIn(0L, 500_000L)
                }.getOrNull()
                val startingCoins = (liveWelcomeCoins ?: seed.coins.toLong()).coerceIn(0L, 999_999_999L)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("selectedCar", seed.selectedCar.name)
                    put("selectedPaint", seed.selectedPaint.name)
                    put("selectedEnvironment", seed.selectedEnvironment.name)
                    put("selectedRaceMode", seed.selectedRaceMode.name)
                    put("steeringMode", seed.steeringMode.name)
                    put("soundEnabled", seed.soundEnabled)
                    put("autoDayNightCycle", seed.autoDayNightCycle)
                    seed.bestLapMs?.takeIf { it in 1L..36_000_000L }?.let { put("bestLapMs", it) }
                    put("coins", startingCoins)
                    put("diamonds", seed.diamonds.toLong().coerceIn(0L, 999_999_999L))
                    put("trophies", seed.trophies.toLong().coerceIn(0L, 999_999_999L))
                    put("wins", seed.wins.toLong().coerceIn(0L, 99_999_999L))
                    put("totalRaces", seed.totalRaces.toLong().coerceIn(0L, 99_999_999L))
                    put("engineLevel", seed.upgrades.engineLevel.toLong().coerceIn(0L, 5L))
                    put("turboLevel", seed.upgrades.turboLevel.toLong().coerceIn(0L, 5L))
                    put("tiresLevel", seed.upgrades.tiresLevel.toLong().coerceIn(0L, 5L))
                    put("nitroLevel", seed.upgrades.nitroLevel.toLong().coerceIn(0L, 5L))
                    put("refitSpoiler", seed.refit.spoiler.name)
                    put("refitWheels", seed.refit.wheels.name)
                    put("refitExhaust", seed.refit.exhaust.name)
                    put("refitLivery", seed.refit.livery.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncGarageCustomization(
        userId: String,
        selectedCar: CarClassId,
        selectedPaint: CarPaint,
        selectedEnvironment: WeatherEnvironment,
        selectedRaceMode: RaceMode,
        steeringMode: SteeringMode,
        soundEnabled: Boolean,
        autoDayNightCycle: Boolean,
        refit: CarRefit,
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "selectedCar" to selectedCar.name,
                    "selectedPaint" to selectedPaint.name,
                    "selectedEnvironment" to selectedEnvironment.name,
                    "selectedRaceMode" to selectedRaceMode.name,
                    "steeringMode" to steeringMode.name,
                    "soundEnabled" to soundEnabled,
                    "autoDayNightCycle" to autoDayNightCycle,
                    "refitSpoiler" to refit.spoiler.name,
                    "refitWheels" to refit.wheels.name,
                    "refitExhaust" to refit.exhaust.name,
                    "refitLivery" to refit.livery.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncProgression(
        userId: String,
        coins: Int,
        diamonds: Int,
        trophies: Int,
        wins: Int,
        totalRaces: Int,
        bestLapMs: Long?,
        upgrades: CarUpgrades,
        selectedEnvironment: WeatherEnvironment,
        selectedRaceMode: RaceMode,
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("coins", coins.toLong().coerceIn(0L, 999_999_999L))
                put("diamonds", diamonds.toLong().coerceIn(0L, 999_999_999L))
                put("trophies", trophies.toLong().coerceIn(0L, 999_999_999L))
                put("wins", wins.toLong().coerceIn(0L, 99_999_999L))
                put("totalRaces", totalRaces.toLong().coerceIn(0L, 99_999_999L))
                bestLapMs?.takeIf { it in 1L..36_000_000L }?.let { put("bestLapMs", it) }
                put("engineLevel", upgrades.engineLevel.toLong().coerceIn(0L, 5L))
                put("turboLevel", upgrades.turboLevel.toLong().coerceIn(0L, 5L))
                put("tiresLevel", upgrades.tiresLevel.toLong().coerceIn(0L, 5L))
                put("nitroLevel", upgrades.nitroLevel.toLong().coerceIn(0L, 5L))
                put("selectedEnvironment", selectedEnvironment.name)
                put("selectedRaceMode", selectedRaceMode.name)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedRace(
        userId: String,
        trackTitle: String,
        raceMode: String,
        carName: String,
        position: Int,
        earnedCoins: Int,
        earnedDiamonds: Int,
        pvpDuel: Boolean,
        bestLapMs: Long?,
    ): Result<Unit> {
        var docPath = "users/$userId/raceHistory"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid).collection("raceHistory").document()
            docPath = docRef.path
            val safeTrack = trackTitle.ifBlank { "Open World Tour" }.take(80)
            val safeMode = raceMode.ifBlank { "RACE" }.take(40)
            val safeCar = carName.ifBlank { "GT Car" }.take(40)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("trackTitle", safeTrack)
                put("raceMode", safeMode)
                put("carName", safeCar)
                put("position", position.toLong().coerceIn(1L, 20L))
                put("earnedCoins", earnedCoins.toLong().coerceIn(0L, 1_000_000L))
                put("earnedDiamonds", earnedDiamonds.toLong().coerceIn(0L, 100_000L))
                put("pvpDuel", pvpDuel)
                bestLapMs?.takeIf { it in 1L..36_000_000L }?.let { put("bestLapMs", it) }
                put("createdAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyPaymentOrders(userId: String): Flow<List<PlayerPaymentOrder>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "payment_orders"
        emitAll(
            db.collection("payment_orders")
                .whereEqualTo("userId", userId)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlayerPaymentOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitPaymentOrder(
        userId: String,
        playerName: String,
        playerEmail: String?,
        pack: TopUpPack,
        transactionRef: String,
        paymentChannelLabel: String,
    ): Result<Unit> {
        var docPath = "payment_orders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user order submission." }
            val trimmedRef = transactionRef.trim()
            if (trimmedRef.length !in 4..80) {
                return Result.failure(IllegalArgumentException("Enter a valid Transaction / Reference ID (4-80 characters)."))
            }
            val safeName = playerName.trim().ifBlank { "Street Racer" }.take(60)
            val safeEmail = playerEmail?.trim()?.takeIf { it.isNotBlank() }?.take(160)
            val safeChannel = paymentChannelLabel.trim().ifBlank { "Official Merchant Checkout" }.take(60)
            val docRef = db.collection("payment_orders").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("playerName", safeName)
                if (safeEmail != null) put("playerEmail", safeEmail)
                put("packId", pack.id)
                put("packTitle", pack.title.take(60))
                put("amountPkr", pack.amountPkr.coerceIn(50L, 100_000L))
                put("coinsReward", pack.coinsReward.coerceIn(0L, 500_000L))
                put("diamondsReward", pack.diamondsReward.coerceIn(0L, 5_000L))
                put("transactionRef", trimmedRef)
                put("paymentChannelLabel", safeChannel)
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}

