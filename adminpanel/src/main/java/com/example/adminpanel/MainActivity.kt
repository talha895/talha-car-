package com.example.adminpanel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.adminpanel.auth.attemptAutoSignIn
import com.example.adminpanel.auth.authStateFlow
import com.example.adminpanel.auth.isFirebaseInitialized
import com.example.adminpanel.auth.signOut
import com.example.adminpanel.data.AdminRepository
import com.example.adminpanel.ui.AdminAccessGateScreen
import com.example.adminpanel.ui.AdminAuthScreen
import com.example.adminpanel.ui.AdminDashboardScreen
import com.example.adminpanel.ui.theme.AdminPanelTheme
import com.example.adminpanel.viewmodel.AdminAccessStatus
import com.example.adminpanel.viewmodel.AdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdminPanelTheme {
                AdminAppContent()
            }
        }
    }
}

@Composable
private fun AdminAppContent() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) { isFirebaseInitialized(context) }

    if (!isFirebaseReady) {
        AdminAuthScreen(
            isCheckingSession = false,
            isFirebaseReady = false,
            onAuthSuccess = {},
        )
        return
    }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isCheckingSession by remember { mutableStateOf(auth.currentUser == null) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { isCheckingSession = false },
                onUnauthenticated = { isCheckingSession = false },
                scope = scope,
            )
        } else {
            isCheckingSession = false
        }
    }

    val user = currentUser
    if (user == null) {
        AdminAuthScreen(
            isCheckingSession = isCheckingSession,
            isFirebaseReady = true,
            onAuthSuccess = { isCheckingSession = false },
        )
    } else {
        key(user.uid) {
            AuthenticatedAdminSession(
                user = user,
                credentialManager = credentialManager,
            )
        }
    }
}

@Composable
private fun AuthenticatedAdminSession(
    user: FirebaseUser,
    credentialManager: CredentialManager,
) {
    val viewModel: AdminViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbResId = app.resources.getIdentifier(
                    "firestore_database_id",
                    "string",
                    app.packageName,
                )
                val db = if (dbResId != 0) {
                    FirebaseFirestore.getInstance(app.getString(dbResId))
                } else {
                    FirebaseFirestore.getInstance()
                }
                AdminViewModel(
                    currentUserId = user.uid,
                    adminEmail = user.email,
                    adminName = user.displayName?.takeIf { it.isNotBlank() } ?: "Admin",
                    repo = AdminRepository(db),
                )
            }
        }
    )

    val accessStatus by viewModel.accessStatus.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val handleSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    when (val status = accessStatus) {
        is AdminAccessStatus.Checking -> {
            AdminAccessGateScreen(
                isChecking = true,
                email = user.email,
                uid = user.uid,
                deniedReason = null,
                onRetryCheck = viewModel::recheckAdminAccess,
                onSignOut = handleSignOut,
            )
        }
        is AdminAccessStatus.Denied -> {
            AdminAccessGateScreen(
                isChecking = false,
                email = status.email,
                uid = user.uid,
                deniedReason = status.reason,
                onRetryCheck = viewModel::recheckAdminAccess,
                onSignOut = handleSignOut,
            )
        }
        is AdminAccessStatus.Authorized -> {
            val playersState by viewModel.playersState.collectAsStateWithLifecycle()
            val liveConfigState by viewModel.liveConfigState.collectAsStateWithLifecycle()
            val paymentOrdersState by viewModel.paymentOrdersState.collectAsStateWithLifecycle()
            val selectedPlayerUid by viewModel.selectedPlayerUid.collectAsStateWithLifecycle()
            val selectedPlayerRacesState by viewModel.selectedPlayerRacesState.collectAsStateWithLifecycle()
            val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            AdminDashboardScreen(
                adminEmail = viewModel.adminEmail,
                adminName = viewModel.adminName,
                playersState = playersState,
                liveConfigState = liveConfigState,
                paymentOrdersState = paymentOrdersState,
                selectedPlayerUid = selectedPlayerUid,
                selectedPlayerRacesState = selectedPlayerRacesState,
                isSaving = isSaving,
                feedbackMessage = feedbackMessage,
                onClearFeedback = viewModel::clearFeedback,
                onSelectPlayer = viewModel::selectPlayerForEdit,
                onUpdatePlayer = { uid, coins, diamonds, trophies, car, eng, trb, tir, nit ->
                    viewModel.updatePlayer(uid, coins, diamonds, trophies, car, eng, trb, tir, nit) {
                        viewModel.selectPlayerForEdit(null)
                    }
                },
                onDeletePlayerRace = viewModel::deletePlayerRace,
                onForceSignOutPlayer = viewModel::forceSignOutPlayer,
                onForceSignOutAll = viewModel::forceSignOutAllPlayers,
                onResolvePaymentOrder = viewModel::resolvePaymentOrder,
                onSaveLiveConfig = viewModel::saveLiveConfig,
                onSignOut = handleSignOut,
            )
        }
    }
}
