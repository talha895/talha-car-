package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.CloudUiState
import com.example.data.RaceRecord
import com.example.game.GameUiState
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.NitroEmerald
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DriverProfileDialog(
    uiState: GameUiState,
    raceHistoryState: CloudUiState<List<RaceRecord>>,
    isSigningOut: Boolean,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, CarbonBorder),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(TelemetryCyan.copy(alpha = 0.16f))
                                .border(1.5.dp, TelemetryCyan, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            val initial = uiState.driverName.firstOrNull()?.uppercaseChar()
                            if (initial != null) {
                                Text(
                                    text = initial.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = TelemetryCyan,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Driver avatar",
                                    tint = TelemetryCyan,
                                )
                            }
                        }
                        Column {
                            Text(
                                text = uiState.driverName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!uiState.driverEmail.isNullOrBlank()) {
                                Text(
                                    text = uiState.driverEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close profile",
                            tint = TextSecondary,
                        )
                    }
                }

                // Cloud sync status chip
                val chipColor = when {
                    uiState.isOfflineMode -> SolarAmber
                    uiState.cloudSyncError == null -> NitroEmerald
                    else -> RacingCrimson
                }
                val chipText = when {
                    uiState.isOfflineMode -> "Offline Local Garage (Cloud sync disabled)"
                    else -> uiState.cloudSyncError ?: "Firebase Cloud Garage synced"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = chipColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, chipColor.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (!uiState.isOfflineMode && uiState.cloudSyncError == null) {
                                Icons.Default.CloudDone
                            } else {
                                Icons.Default.CloudOff
                            },
                            contentDescription = null,
                            tint = chipColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.cloudSyncError != null && !uiState.isOfflineMode) Color(0xFFFFB4BE) else chipColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Career Summary Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileStatBox(
                        label = "WINS",
                        value = "${uiState.wins}/${uiState.totalRaces}",
                        tint = SolarAmber,
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStatBox(
                        label = "TROPHIES",
                        value = "${uiState.trophies}",
                        tint = TelemetryCyan,
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStatBox(
                        label = "BEST LAP",
                        value = uiState.bestLapMs?.let { formatLapTime(it) } ?: "--:--",
                        tint = NitroEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Recent Cloud Race History
                Text(
                    text = "RECENT CLOUD RACES",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = TextSecondary,
                )

                when (raceHistoryState) {
                    is CloudUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = TelemetryCyan,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp,
                            )
                        }
                    }
                    is CloudUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = raceHistoryState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = RacingCrimson,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    is CloudUiState.Success -> {
                        val records = raceHistoryState.data
                        if (records.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CarbonElevated,
                                border = BorderStroke(0.5.dp, CarbonBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = SolarAmber,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = if (uiState.isOfflineMode) {
                                            "Race rewards and upgrades save locally on this device in Offline Mode."
                                        } else {
                                            "Complete a race to log your results to Firebase."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 140.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(records, key = { it.id.ifEmpty { "${it.trackTitle}_${it.createdAt?.seconds}" } }) { record ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CarbonElevated,
                                        border = BorderStroke(0.5.dp, CarbonBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = record.trackTitle,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${record.carName} • P${record.position}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (record.bestLapMs != null) {
                                                    Icon(
                                                        imageVector = Icons.Default.Timer,
                                                        contentDescription = null,
                                                        tint = TelemetryCyan,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = formatLapTime(record.bestLapMs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TelemetryCyan,
                                                    )
                                                } else {
                                                    Text(
                                                        text = "+${record.earnedCoins}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SolarAmber,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sign Out Button
                Button(
                    onClick = onSignOut,
                    enabled = !isSigningOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RacingCrimson.copy(alpha = 0.18f),
                        contentColor = RacingCrimson,
                    ),
                    border = BorderStroke(1.dp, RacingCrimson.copy(alpha = 0.6f)),
                ) {
                    if (isSigningOut) {
                        CircularProgressIndicator(
                            color = RacingCrimson,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isOfflineMode) "Exit Offline Mode" else "Sign Out",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarbonElevated,
        border = BorderStroke(0.5.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextSecondary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = tint,
                maxLines = 1,
            )
        }
    }
}
