package com.example.adminpanel.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.adminpanel.data.AdminRepository
import com.example.adminpanel.data.AdminUiState
import com.example.adminpanel.data.LiveGameConfig
import com.example.adminpanel.data.PaymentOrder
import com.example.adminpanel.data.PlayerProfile
import com.example.adminpanel.data.PlayerRaceRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdminAccessStatus {
    data object Checking : AdminAccessStatus
    data object Authorized : AdminAccessStatus
    data class Denied(val email: String?, val reason: String) : AdminAccessStatus
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    val currentUserId: String,
    val adminEmail: String?,
    val adminName: String,
    private val repo: AdminRepository,
) : ViewModel() {

    private val _accessStatus = MutableStateFlow<AdminAccessStatus>(AdminAccessStatus.Checking)
    val accessStatus: StateFlow<AdminAccessStatus> = _accessStatus.asStateFlow()

    private val _selectedPlayerUid = MutableStateFlow<String?>(null)
    val selectedPlayerUid: StateFlow<String?> = _selectedPlayerUid.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val playersState: StateFlow<AdminUiState<List<PlayerProfile>>> =
        _accessStatus.flatMapLatest { status ->
            if (status !is AdminAccessStatus.Authorized) {
                flowOf(AdminUiState.Loading)
            } else {
                repo.observePlayers()
                    .map<List<PlayerProfile>, AdminUiState<List<PlayerProfile>>> { AdminUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing players", rootError)
                        emit(AdminUiState.Error(rootError.message ?: "Failed to load players"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AdminUiState.Loading,
        )

    val liveConfigState: StateFlow<AdminUiState<LiveGameConfig>> =
        _accessStatus.flatMapLatest { status ->
            if (status !is AdminAccessStatus.Authorized) {
                flowOf(AdminUiState.Loading)
            } else {
                repo.observeLiveConfig()
                    .map<LiveGameConfig, AdminUiState<LiveGameConfig>> { AdminUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing live config", rootError)
                        emit(AdminUiState.Error(rootError.message ?: "Failed to load live config"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AdminUiState.Loading,
        )

    val paymentOrdersState: StateFlow<AdminUiState<List<PaymentOrder>>> =
        _accessStatus.flatMapLatest { status ->
            if (status !is AdminAccessStatus.Authorized) {
                flowOf(AdminUiState.Loading)
            } else {
                repo.observePaymentOrders()
                    .map<List<PaymentOrder>, AdminUiState<List<PaymentOrder>>> { AdminUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing payment orders", rootError)
                        emit(AdminUiState.Error(rootError.message ?: "Failed to load orders"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AdminUiState.Loading,
        )

    val selectedPlayerRacesState: StateFlow<AdminUiState<List<PlayerRaceRecord>>> =
        _selectedPlayerUid.flatMapLatest { uid ->
            if (uid.isNullOrBlank() || _accessStatus.value !is AdminAccessStatus.Authorized) {
                flowOf(AdminUiState.Success(emptyList()))
            } else {
                repo.observePlayerRaces(uid)
                    .map<List<PlayerRaceRecord>, AdminUiState<List<PlayerRaceRecord>>> { AdminUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing player races", rootError)
                        emit(AdminUiState.Error(rootError.message ?: "Failed to load player races"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AdminUiState.Loading,
        )

    init {
        recheckAdminAccess()
    }

    fun recheckAdminAccess() {
        viewModelScope.launch {
            _accessStatus.value = AdminAccessStatus.Checking
            repo.verifyAdminAccess()
                .onSuccess { isAdmin ->
                    _accessStatus.value = if (isAdmin) {
                        AdminAccessStatus.Authorized
                    } else {
                        AdminAccessStatus.Denied(
                            email = adminEmail,
                            reason = "Owner Only: Only ${AdminRepository.SUPER_ADMIN_EMAIL} can control this Admin Panel."
                        )
                    }
                }
                .onFailure { err ->
                    _accessStatus.value = AdminAccessStatus.Denied(
                        email = adminEmail,
                        reason = err.localizedMessage ?: "Admin verification failed."
                    )
                }
        }
    }

    fun selectPlayerForEdit(playerUid: String?) {
        _selectedPlayerUid.value = playerUid
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun updatePlayer(
        playerUid: String,
        coins: Long,
        diamonds: Long,
        trophies: Long,
        selectedCar: String,
        engineLevel: Long,
        turboLevel: Long,
        tiresLevel: Long,
        nitroLevel: Long,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repo.updatePlayerEconomyAndCar(
                playerUid = playerUid,
                coins = coins,
                diamonds = diamonds,
                trophies = trophies,
                selectedCar = selectedCar,
                engineLevel = engineLevel,
                turboLevel = turboLevel,
                tiresLevel = tiresLevel,
                nitroLevel = nitroLevel,
            ).onSuccess {
                _feedbackMessage.value = "Player profile updated in Firebase."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to update player."
            }
            _isSaving.value = false
        }
    }

    fun deletePlayerRace(playerUid: String, raceId: String) {
        viewModelScope.launch {
            repo.deleteRaceRecord(playerUid, raceId)
                .onSuccess { _feedbackMessage.value = "Race record removed." }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Delete failed." }
        }
    }

    fun forceSignOutPlayer(playerUid: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            repo.forceSignOutPlayer(playerUid)
                .onSuccess {
                    _feedbackMessage.value = "Player signed out from game session."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Force sign-out failed."
                }
            _isSaving.value = false
        }
    }

    fun forceSignOutAllPlayers(playerUids: List<String>) {
        viewModelScope.launch {
            _isSaving.value = true
            repo.forceSignOutAllPlayers(playerUids)
                .onSuccess { count ->
                    _feedbackMessage.value = if (count > 0) {
                        "Signed out all $count players (up to 1,000 capacity)."
                    } else {
                        "Global sign-out broadcast active for all players."
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Bulk sign-out failed."
                }
            _isSaving.value = false
        }
    }

    fun resolvePaymentOrder(order: PaymentOrder, approve: Boolean) {
        viewModelScope.launch {
            _isSaving.value = true
            repo.resolvePaymentOrder(order, approve)
                .onSuccess {
                    _feedbackMessage.value = if (approve) {
                        "Order approved & ${order.coinsReward} coins / ${order.diamondsReward} diamonds credited."
                    } else {
                        "Order rejected."
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to process order."
                }
            _isSaving.value = false
        }
    }

    fun saveLiveConfig(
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
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repo.saveLiveConfig(
                maintenanceMode = maintenanceMode,
                welcomeBonusCoins = welcomeBonusCoins,
                rewardMultiplierPercent = rewardMultiplierPercent,
                announcementTitle = announcementTitle,
                announcementBody = announcementBody,
                featuredEventId = featuredEventId,
                paymentEnabled = paymentEnabled,
                paymentProviderLabel = paymentProviderLabel,
                paymentDisplayAlias = paymentDisplayAlias,
                paymentCheckoutUrl = paymentCheckoutUrl,
            ).onSuccess {
                _feedbackMessage.value = "Live Game & Store Config published to Firebase."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to publish config."
            }
            _isSaving.value = false
        }
    }

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
