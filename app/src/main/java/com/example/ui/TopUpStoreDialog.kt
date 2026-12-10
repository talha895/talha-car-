package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.CloudUiState
import com.example.data.GameLiveStatus
import com.example.data.PlayerPaymentOrder
import com.example.data.TopUpPack
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.NitroEmerald
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TopUpStoreDialog(
    liveStatus: GameLiveStatus?,
    ordersState: CloudUiState<List<PlayerPaymentOrder>>,
    isSubmitting: Boolean,
    feedbackMessage: String?,
    isOfflineMode: Boolean = false,
    onSubmitOrder: (TopUpPack, String) -> Unit,
    onClearFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedPack by remember { mutableStateOf(TopUpPack.PACK_STARTER) }
    var transactionRef by remember { mutableStateOf("") }
    var localLaunchError by remember { mutableStateOf<String?>(null) }

    val checkoutUrl = liveStatus?.paymentCheckoutUrl?.trim().orEmpty()
    val checkoutAvailable = liveStatus?.paymentEnabled == true && checkoutUrl.startsWith("https://")
    val storeAlias = liveStatus?.paymentDisplayAlias?.takeIf { it.isNotBlank() } ?: "Apex Drive Store"
    val providerLabel = liveStatus?.paymentProviderLabel?.takeIf { it.isNotBlank() } ?: "Official Merchant Checkout"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(22.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, CarbonBorder),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SolarAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "Top-Up Store",
                                tint = SolarAmber,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "GARAGE TOP-UP STORE",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$storeAlias • $providerLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("store_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Top-Up Store",
                            tint = TextSecondary,
                        )
                    }
                }

                // Merchant Privacy & Hosted Checkout Notice
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (checkoutAvailable) NitroEmerald.copy(alpha = 0.12f) else CarbonElevated,
                    border = BorderStroke(
                        1.dp,
                        if (checkoutAvailable) NitroEmerald.copy(alpha = 0.45f) else CarbonBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (checkoutAvailable) Icons.Default.VerifiedUser else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (checkoutAvailable) NitroEmerald else SolarAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = when {
                                isOfflineMode -> "Top-Up Store is unavailable in Offline Mode because Firebase configuration is missing from this build."
                                checkoutAvailable -> "Pay securely through $storeAlias ($providerLabel), then submit your Receipt / Transaction ID below."
                                else -> "Hosted checkout is currently disabled by the Admin. Once enabled in Live Ops, you can pay and submit orders here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                Text(
                    text = "1. CHOOSE A PACK",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = TextSecondary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopUpPack.entries.forEach { pack ->
                        val isSelected = pack == selectedPack
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedPack = pack
                                    onClearFeedback()
                                }
                                .testTag("pack_${pack.id.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) TelemetryCyan.copy(alpha = 0.14f) else CarbonElevated,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) TelemetryCyan else CarbonBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = pack.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MonetizationOn,
                                                contentDescription = null,
                                                tint = SolarAmber,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "%,d".format(pack.coinsReward),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SolarAmber,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Diamond,
                                                contentDescription = null,
                                                tint = TelemetryCyan,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "${pack.diamondsReward}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TelemetryCyan,
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) TelemetryCyan else CarbonVoid,
                                    border = BorderStroke(1.dp, if (isSelected) TelemetryCyan else CarbonBorder),
                                ) {
                                    Text(
                                        text = "PKR ${pack.amountPkr}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isSelected) CarbonVoid else TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "2. PAY & SUBMIT RECEIPT ID",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = TextSecondary,
                )

                Button(
                    onClick = {
                        localLaunchError = null
                        val launched = runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checkoutUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.isSuccess
                        if (!launched) {
                            localLaunchError = "Could not open a browser for the checkout link."
                        }
                    },
                    enabled = checkoutAvailable,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("open_checkout_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NitroEmerald,
                        contentColor = CarbonVoid,
                        disabledContainerColor = CarbonElevated,
                        disabledContentColor = TextSecondary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (checkoutAvailable) "Pay PKR ${selectedPack.amountPkr} via $storeAlias" else "Checkout Disabled by Admin",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedTextField(
                    value = transactionRef,
                    onValueChange = {
                        transactionRef = it.take(80)
                        localLaunchError = null
                        onClearFeedback()
                    },
                    label = { Text("Transaction / Receipt Reference ID") },
                    placeholder = { Text("e.g. TXN-94827165") },
                    singleLine = true,
                    enabled = checkoutAvailable && !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_tx_ref_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TelemetryCyan,
                        unfocusedBorderColor = CarbonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = TelemetryCyan,
                        unfocusedLabelColor = TextSecondary,
                    ),
                )

                val statusText = localLaunchError ?: feedbackMessage
                if (!statusText.isNullOrBlank()) {
                    val isError = localLaunchError != null ||
                        statusText.contains("fail", ignoreCase = true) ||
                        statusText.contains("not enabled", ignoreCase = true) ||
                        statusText.contains("valid", ignoreCase = true)
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) RacingCrimson else NitroEmerald,
                    )
                }

                Button(
                    onClick = { onSubmitOrder(selectedPack, transactionRef) },
                    enabled = checkoutAvailable && !isSubmitting && transactionRef.trim().length >= 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("submit_topup_order_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TelemetryCyan,
                        contentColor = CarbonVoid,
                    ),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = CarbonVoid,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Submit Order for Verification",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Text(
                    text = "MY TOP-UP ORDERS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = TextSecondary,
                )

                when (ordersState) {
                    is CloudUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = TelemetryCyan,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                    is CloudUiState.Error -> {
                        Text(
                            text = ordersState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = RacingCrimson,
                        )
                    }
                    is CloudUiState.Success -> {
                        val orders = ordersState.data
                        if (orders.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CarbonElevated,
                                border = BorderStroke(0.5.dp, CarbonBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReceiptLong,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "No top-up orders submitted yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 150.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(orders, key = { it.id.ifEmpty { "${it.transactionRef}_${it.createdAt?.seconds}" } }) { order ->
                                    val badgeColor = when (order.status) {
                                        "APPROVED" -> NitroEmerald
                                        "REJECTED" -> RacingCrimson
                                        else -> SolarAmber
                                    }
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
                                                    text = "${order.packTitle} • PKR ${order.amountPkr}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "Ref: ${order.transactionRef}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (!order.adminNote.isNullOrBlank()) {
                                                    Text(
                                                        text = order.adminNote,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TelemetryCyan,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeColor.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                                            ) {
                                                Text(
                                                    text = order.status,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
        }
    }
}
