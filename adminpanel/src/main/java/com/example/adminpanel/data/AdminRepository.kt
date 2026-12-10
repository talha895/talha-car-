package com.example.adminpanel.data

import android.annotation.SuppressLint
import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
private fun resolveAdminFirestore(context: Context): FirebaseFirestore {
    val appCtx = context.applicationContext ?: context
    val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
    return if (resId != 0) {
        FirebaseFirestore.getInstance(appCtx.getString(resId))
    } else {
        FirebaseFirestore.getInstance()
    }
}

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(resolveAdminFirestore(context))

    companion object {
        const val SUPER_ADMIN_EMAIL = "talhasajidh3@gmail.com"
        const val LIVE_CONFIG_DOC_ID = "live_settings"
        const val MAX_MANAGED_PLAYERS = 1000
    }

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Admin must sign in with Google first.")
    }

    fun verifyAdminAccess(): Result<Boolean> {
        val user = auth.currentUser ?: return Result.success(false)
        return Result.success(
            user.email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
        )
    }

    fun observePlayers(): Flow<List<PlayerProfile>> = flow {
        val uid = requireSignedInUid()
        val path = "users"
        emitAll(
            db.collection(path)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(MAX_MANAGED_PLAYERS.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlayerRaces(playerUid: String): Flow<List<PlayerRaceRecord>> = flow {
        if (playerUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val uid = requireSignedInUid()
        val path = "users/$playerUid/raceHistory"
        emitAll(
            db.collection("users").document(playerUid).collection("raceHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlayerRaceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLiveConfig(): Flow<LiveGameConfig> = flow {
        val uid = requireSignedInUid()
        val path = "game_config/$LIVE_CONFIG_DOC_ID"
        emitAll(
            db.collection("game_config").document(LIVE_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LiveGameConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: LiveGameConfig()
                    } else {
                        LiveGameConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePaymentOrders(): Flow<List<PaymentOrder>> = flow {
        val uid = requireSignedInUid()
        val path = "payment_orders"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updatePlayerEconomyAndCar(
        playerUid: String,
        coins: Long,
        diamonds: Long,
        trophies: Long,
        selectedCar: String,
        engineLevel: Long,
        turboLevel: Long,
        tiresLevel: Long,
        nitroLevel: Long,
    ): Result<Unit> {
        val docPath = "users/$playerUid"
        return try {
            requireSignedInUid()
            require(playerUid.isNotBlank()) { "Player UID cannot be blank." }
            db.collection("users").document(playerUid).update(
                mapOf(
                    "coins" to coins.coerceIn(0L, 999_999_999L),
                    "diamonds" to diamonds.coerceIn(0L, 999_999_999L),
                    "trophies" to trophies.coerceIn(0L, 999_999_999L),
                    "selectedCar" to selectedCar,
                    "engineLevel" to engineLevel.coerceIn(0L, 5L),
                    "turboLevel" to turboLevel.coerceIn(0L, 5L),
                    "tiresLevel" to tiresLevel.coerceIn(0L, 5L),
                    "nitroLevel" to nitroLevel.coerceIn(0L, 5L),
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

    suspend fun deleteRaceRecord(playerUid: String, raceId: String): Result<Unit> {
        val docPath = "users/$playerUid/raceHistory/$raceId"
        return try {
            requireSignedInUid()
            require(playerUid.isNotBlank() && raceId.isNotBlank())
            db.collection("users").document(playerUid)
                .collection("raceHistory").document(raceId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun forceSignOutPlayer(playerUid: String): Result<Unit> {
        val docPath = "users/$playerUid"
        return try {
            requireSignedInUid()
            require(playerUid.isNotBlank()) { "Player UID cannot be blank." }
            db.collection("users").document(playerUid).update(
                mapOf(
                    "forceSignOutAt" to FieldValue.serverTimestamp(),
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

    suspend fun forceSignOutAllPlayers(playerUids: List<String>): Result<Int> {
        val cfgPath = "game_config/$LIVE_CONFIG_DOC_ID"
        return try {
            requireSignedInUid()
            val adminEmail = (auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: SUPER_ADMIN_EMAIL).take(160)
            val cfgRef = db.collection("game_config").document(LIVE_CONFIG_DOC_ID)
            val cfgSnap = cfgRef.get().await()
            if (!cfgSnap.exists()) {
                cfgRef.set(
                    mapOf(
                        "maintenanceMode" to false,
                        "welcomeBonusCoins" to 48500L,
                        "rewardMultiplierPercent" to 100L,
                        "announcementTitle" to "Apex Drive Live",
                        "announcementBody" to "Welcome to the Open World Street GT Championship!",
                        "featuredEventId" to "route66_sunset",
                        "updatedByEmail" to adminEmail,
                        "globalSignOutBefore" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                cfgRef.update(
                    mapOf(
                        "globalSignOutBefore" to FieldValue.serverTimestamp(),
                        "updatedByEmail" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val targets = playerUids.asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(MAX_MANAGED_PLAYERS)
                .toList()

            targets.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { targetUid ->
                    val ref = db.collection("users").document(targetUid)
                    batch.update(
                        ref,
                        mapOf(
                            "forceSignOutAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }

            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, cfgPath)
            Result.failure(e)
        }
    }

    suspend fun resolvePaymentOrder(
        order: PaymentOrder,
        approve: Boolean,
        adminNote: String? = null,
    ): Result<Unit> {
        val orderPath = "payment_orders/${order.id}"
        return try {
            requireSignedInUid()
            require(order.id.isNotBlank() && order.userId.isNotBlank()) { "Invalid payment order." }
            val orderRef = db.collection("payment_orders").document(order.id)
            val userRef = db.collection("users").document(order.userId)
            val safeNote = adminNote?.trim()?.take(160)?.takeIf { it.isNotBlank() }

            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) {
                    throw IllegalStateException("Order no longer exists.")
                }
                val currentStatus = orderSnap.getString("status") ?: "PENDING"
                if (currentStatus != "PENDING") {
                    throw IllegalStateException("Order is already $currentStatus.")
                }

                if (approve) {
                    val userSnap = tx.get(userRef)
                    if (userSnap.exists()) {
                        val currentCoins = (userSnap.getLong("coins") ?: 0L).coerceAtLeast(0L)
                        val currentDiamonds = (userSnap.getLong("diamonds") ?: 0L).coerceAtLeast(0L)
                        val newCoins = (currentCoins + order.coinsReward).coerceIn(0L, 999_999_999L)
                        val newDiamonds = (currentDiamonds + order.diamondsReward).coerceIn(0L, 999_999_999L)
                        tx.update(
                            userRef,
                            mapOf(
                                "coins" to newCoins,
                                "diamonds" to newDiamonds,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }

                val orderUpdates = buildMap<String, Any> {
                    put("status", if (approve) "APPROVED" else "REJECTED")
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (safeNote != null) {
                        put("adminNote", safeNote)
                    } else {
                        put("adminNote", if (approve) "Verified by Owner" else "Transaction ref not found")
                    }
                }
                tx.update(orderRef, orderUpdates)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, orderPath)
            Result.failure(e)
        }
    }

    suspend fun saveLiveConfig(
        maintenanceMode: Boolean,
        welcomeBonusCoins: Long,
        rewardMultiplierPercent: Long,
        announcementTitle: String,
        announcementBody: String,
        featuredEventId: String,
        paymentEnabled: Boolean,
        paymentProviderLabel: String,
        paymentDisplayAlias: String,
        paymentCheckoutUrl: String,
    ): Result<Unit> {
        val docPath = "game_config/$LIVE_CONFIG_DOC_ID"
        return try {
            requireSignedInUid()
            val adminEmail = (auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: SUPER_ADMIN_EMAIL).take(160)
            val safeCoins = welcomeBonusCoins.coerceIn(0L, 500_000L)
            val safeMultiplier = rewardMultiplierPercent.coerceIn(50L, 500L)
            val safeTitle = announcementTitle.trim().take(80)
            val safeBody = announcementBody.trim().take(240)
            val safeEvent = featuredEventId.trim().ifBlank { "route66_sunset" }.take(40)
            val safeProviderLabel = paymentProviderLabel.trim().ifBlank { "Official Merchant Checkout" }.take(60)
            val safeAlias = paymentDisplayAlias.trim().ifBlank { "Apex Drive Store" }.take(80)
            val cleanUrl = paymentCheckoutUrl.trim().take(300)
            require(cleanUrl.isEmpty() || cleanUrl.startsWith("https://")) {
                "Checkout URL must start with https://"
            }

            val docRef = db.collection("game_config").document(LIVE_CONFIG_DOC_ID)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "maintenanceMode" to maintenanceMode,
                        "welcomeBonusCoins" to safeCoins,
                        "rewardMultiplierPercent" to safeMultiplier,
                        "announcementTitle" to safeTitle,
                        "announcementBody" to safeBody,
                        "featuredEventId" to safeEvent,
                        "paymentEnabled" to paymentEnabled,
                        "paymentProviderLabel" to safeProviderLabel,
                        "paymentDisplayAlias" to safeAlias,
                        "paymentCheckoutUrl" to cleanUrl,
                        "updatedByEmail" to adminEmail,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "maintenanceMode" to maintenanceMode,
                        "welcomeBonusCoins" to safeCoins,
                        "rewardMultiplierPercent" to safeMultiplier,
                        "announcementTitle" to safeTitle,
                        "announcementBody" to safeBody,
                        "featuredEventId" to safeEvent,
                        "paymentEnabled" to paymentEnabled,
                        "paymentProviderLabel" to safeProviderLabel,
                        "paymentDisplayAlias" to safeAlias,
                        "paymentCheckoutUrl" to cleanUrl,
                        "updatedByEmail" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
