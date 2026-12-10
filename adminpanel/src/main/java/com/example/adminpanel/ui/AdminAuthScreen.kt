package com.example.adminpanel.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.adminpanel.R
import com.example.adminpanel.auth.onGoogleSignInClicked
import com.example.adminpanel.ui.theme.AdminBorder
import com.example.adminpanel.ui.theme.AdminCrimson
import com.example.adminpanel.ui.theme.AdminCyan
import com.example.adminpanel.ui.theme.AdminElevated
import com.example.adminpanel.ui.theme.AdminSurface
import com.example.adminpanel.ui.theme.AdminTextPrimary
import com.example.adminpanel.ui.theme.AdminTextSecondary
import com.example.adminpanel.ui.theme.AdminVoid

@Composable
fun AdminAuthScreen(
    isCheckingSession: Boolean,
    isFirebaseReady: Boolean = true,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AdminVoid, Color(0xFF0A1426), AdminVoid)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            color = AdminSurface,
            border = BorderStroke(1.dp, AdminBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.admin_panel_icon),
                    contentDescription = "Admin Panel emblem",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "ADMIN PANEL",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp,
                        ),
                        color = AdminTextPrimary,
                    )
                    Text(
                        text = "APEX DRIVE OPERATIONS CONSOLE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = AdminCyan,
                    )
                }

                Text(
                    text = "Owner-only console restricted exclusively to talhasajidh3@gmail.com to manage players, coins, upgrades, and live settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdminTextSecondary,
                    textAlign = TextAlign.Center,
                )

                if (!isFirebaseReady) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = AdminCrimson.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "Firebase configuration (google-services.json) is missing in this APK build. Download the Admin Panel APK directly from AI Studio to sign in and manage cloud players.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFB4BE),
                            modifier = Modifier.padding(14.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    AnimatedVisibility(visible = statusMessage != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AdminCrimson.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFB4BE),
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    val busy = isCheckingSession || isSigningIn
                    Button(
                        onClick = {
                            statusMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    statusMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                    statusMessage = "Sign-in was cancelled. Select an admin Google account to continue."
                                },
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminCyan,
                            contentColor = AdminVoid,
                        ),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = AdminVoid,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isCheckingSession) "Checking Session..." else "Signing in...",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAccessGateScreen(
    isChecking: Boolean,
    email: String?,
    uid: String,
    deniedReason: String?,
    onRetryCheck: () -> Unit,
    onSignOut: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            color = AdminSurface,
            border = BorderStroke(1.dp, AdminBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isChecking) {
                    CircularProgressIndicator(color = AdminCyan)
                    Text(
                        text = "Verifying Admin Privileges...",
                        style = MaterialTheme.typography.titleMedium,
                        color = AdminTextPrimary,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AdminCrimson.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Access denied",
                            tint = AdminCrimson,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(32.dp),
                        )
                    }
                    Text(
                        text = "Admin Access Required",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = AdminTextPrimary,
                    )
                    Text(
                        text = deniedReason ?: "This account does not have Admin Panel access.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdminTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AdminElevated,
                        border = BorderStroke(0.5.dp, AdminBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Signed in as: ${email ?: "Unknown"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AdminTextPrimary,
                            )
                            Text(
                                text = "UID: $uid",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminCyan,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRetryCheck,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AdminBorder),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Recheck")
                        }
                        Button(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("admin_denied_sign_out"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AdminCrimson),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }
}
