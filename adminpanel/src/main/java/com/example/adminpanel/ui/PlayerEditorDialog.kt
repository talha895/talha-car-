package com.example.adminpanel.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.adminpanel.data.AdminCarOption
import com.example.adminpanel.data.AdminUiState
import com.example.adminpanel.data.PlayerProfile
import com.example.adminpanel.data.PlayerRaceRecord
import com.example.adminpanel.ui.theme.AdminAmber
import com.example.adminpanel.ui.theme.AdminBorder
import com.example.adminpanel.ui.theme.AdminCrimson
import com.example.adminpanel.ui.theme.AdminCyan
import com.example.adminpanel.ui.theme.AdminElevated
import com.example.adminpanel.ui.theme.AdminSurface
import com.example.adminpanel.ui.theme.AdminTextPrimary
import com.example.adminpanel.ui.theme.AdminTextSecondary
import com.example.adminpanel.ui.theme.AdminVoid

@Composable
fun PlayerEditorDialog(
    player: PlayerProfile,
    racesState: AdminUiState<List<PlayerRaceRecord>>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        coins: Long,
        diamonds: Long,
        trophies: Long,
        selectedCar: String,
        engineLevel: Long,
        turboLevel: Long,
        tiresLevel: Long,
        nitroLevel: Long,
    ) -> Unit,
    onDeleteRace: (String) -> Unit,
    onForceSignOutPlayer: () -> Unit,
) {
    var coinsText by remember(player.userId) { mutableStateOf(player.coins.toString()) }
    var diamondsText by remember(player.userId) { mutableStateOf(player.diamonds.toString()) }
    var trophiesText by remember(player.userId) { mutableStateOf(player.trophies.toString()) }
    var selectedCar by remember(player.userId) { mutableStateOf(player.selectedCar) }
    var engineLvl by remember(player.userId) { mutableLongStateOf(player.engineLevel.coerceIn(0L, 5L)) }
    var turboLvl by remember(player.userId) { mutableLongStateOf(player.turboLevel.coerceIn(0L, 5L)) }
    var tiresLvl by remember(player.userId) { mutableLongStateOf(player.tiresLevel.coerceIn(0L, 5L)) }
    var nitroLvl by remember(player.userId) { mutableLongStateOf(player.nitroLevel.coerceIn(0L, 5L)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(22.dp),
            color = AdminSurface,
            border = BorderStroke(1.dp, AdminBorder),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AdminTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = player.email ?: player.userId,
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close editor", tint = AdminTextSecondary)
                    }
                }

                // Quick grant buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val current = coinsText.toLongOrNull() ?: 0L
                            coinsText = (current + 25_000L).coerceAtMost(999_999_999L).toString()
                        },
                        border = BorderStroke(1.dp, AdminAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = AdminAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("25k Coins", color = AdminAmber)
                    }
                    OutlinedButton(
                        onClick = {
                            val current = diamondsText.toLongOrNull() ?: 0L
                            diamondsText = (current + 100L).coerceAtMost(999_999_999L).toString()
                        },
                        border = BorderStroke(1.dp, AdminCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = AdminCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("100 Diamonds", color = AdminCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            engineLvl = 5L
                            turboLvl = 5L
                            tiresLvl = 5L
                            nitroLvl = 5L
                        },
                        border = BorderStroke(1.dp, AdminBorder),
                    ) {
                        Text("Max Upgrades")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = coinsText,
                        onValueChange = { coinsText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Coins") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = diamondsText,
                        onValueChange = { diamondsText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Diamonds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = trophiesText,
                    onValueChange = { trophiesText = it.filter(Char::isDigit).take(9) },
                    label = { Text("Trophies") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "ASSIGNED GARAGE CAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminTextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AdminCarOption.entries.forEach { car ->
                        FilterChip(
                            selected = selectedCar == car.id,
                            onClick = { selectedCar = car.id },
                            label = { Text("${car.tier} · ${car.label}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminCyan.copy(alpha = 0.22f),
                                selectedLabelColor = AdminCyan,
                            ),
                        )
                    }
                }

                // Upgrade Steppers
                UpgradeStepperRow("Engine", engineLvl) { engineLvl = it }
                UpgradeStepperRow("Turbo", turboLvl) { turboLvl = it }
                UpgradeStepperRow("Tires", tiresLvl) { tiresLvl = it }
                UpgradeStepperRow("Nitro", nitroLvl) { nitroLvl = it }

                // Recent Races for moderation
                Text(
                    text = "RECENT RACE LOGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminTextSecondary,
                )
                when (racesState) {
                    is AdminUiState.Loading -> CircularProgressIndicator(
                        color = AdminCyan,
                        modifier = Modifier.size(22.dp),
                    )
                    is AdminUiState.Error -> Text(
                        text = racesState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminCrimson,
                    )
                    is AdminUiState.Success -> {
                        val races = racesState.data
                        if (races.isEmpty()) {
                            Text(
                                text = "No cloud race logs recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminTextSecondary,
                            )
                        } else {
                            Column(
                                modifier = Modifier.heightIn(max = 150.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                races.take(5).forEach { race ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AdminElevated,
                                        border = BorderStroke(0.5.dp, AdminBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${race.trackTitle} (P${race.position})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AdminTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${race.carName} · +${race.earnedCoins} coins",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AdminTextSecondary,
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteRace(race.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete race record",
                                                    tint = AdminCrimson,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onForceSignOutPlayer,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_force_sign_out_player_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = AdminCrimson,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Force Sign Out Player", color = AdminCrimson, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onSave(
                            coinsText.toLongOrNull() ?: player.coins,
                            diamondsText.toLongOrNull() ?: player.diamonds,
                            trophiesText.toLongOrNull() ?: player.trophies,
                            selectedCar,
                            engineLvl,
                            turboLvl,
                            tiresLvl,
                            nitroLvl,
                        )
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_save_player_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminCyan,
                        contentColor = AdminVoid,
                    ),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = AdminVoid, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Player Changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeStepperRow(
    label: String,
    level: Long,
    onChange: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "$label Lv.$level / 5", style = MaterialTheme.typography.bodyMedium, color = AdminTextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { onChange((level - 1L).coerceAtLeast(0L)) },
                enabled = level > 0L,
            ) { Text("-") }
            OutlinedButton(
                onClick = { onChange((level + 1L).coerceAtMost(5L)) },
                enabled = level < 5L,
            ) { Text("+") }
        }
    }
}
