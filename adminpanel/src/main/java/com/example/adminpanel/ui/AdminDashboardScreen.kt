package com.example.adminpanel.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adminpanel.data.AdminRepository
import com.example.adminpanel.data.AdminUiState
import com.example.adminpanel.data.FeaturedEventOption
import com.example.adminpanel.data.LiveGameConfig
import com.example.adminpanel.data.PaymentOrder
import com.example.adminpanel.data.PlayerProfile
import com.example.adminpanel.data.PlayerRaceRecord
import com.example.adminpanel.ui.theme.AdminAmber
import com.example.adminpanel.ui.theme.AdminBorder
import com.example.adminpanel.ui.theme.AdminCrimson
import com.example.adminpanel.ui.theme.AdminCyan
import com.example.adminpanel.ui.theme.AdminElevated
import com.example.adminpanel.ui.theme.AdminEmerald
import com.example.adminpanel.ui.theme.AdminSurface
import com.example.adminpanel.ui.theme.AdminTextPrimary
import com.example.adminpanel.ui.theme.AdminTextSecondary
import com.example.adminpanel.ui.theme.AdminVoid

private enum class AdminTab(val label: String, val icon: ImageVector) {
    PLAYERS("Players", Icons.Default.Group),
    ORDERS("Orders", Icons.Default.ReceiptLong),
    LIVE_OPS("Live Ops", Icons.Default.Tune),
}

@Composable
fun AdminDashboardScreen(
    adminEmail: String?,
    adminName: String,
    playersState: AdminUiState<List<PlayerProfile>>,
    liveConfigState: AdminUiState<LiveGameConfig>,
    paymentOrdersState: AdminUiState<List<PaymentOrder>>,
    selectedPlayerUid: String?,
    selectedPlayerRacesState: AdminUiState<List<PlayerRaceRecord>>,
    isSaving: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onSelectPlayer: (String?) -> Unit,
    onUpdatePlayer: (
        playerUid: String,
        coins: Long,
        diamonds: Long,
        trophies: Long,
        selectedCar: String,
        engineLevel: Long,
        turboLevel: Long,
        tiresLevel: Long,
        nitroLevel: Long,
    ) -> Unit,
    onDeletePlayerRace: (String, String) -> Unit,
    onForceSignOutPlayer: (String) -> Unit,
    onForceSignOutAll: (List<String>) -> Unit,
    onResolvePaymentOrder: (PaymentOrder, Boolean) -> Unit,
    onSaveLiveConfig: (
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
    ) -> Unit,
    onSignOut: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(AdminTab.PLAYERS) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    val editingPlayer = remember(playersState, selectedPlayerUid) {
        (playersState as? AdminUiState.Success)?.data?.firstOrNull { it.userId == selectedPlayerUid }
    }

    if (editingPlayer != null) {
        PlayerEditorDialog(
            player = editingPlayer,
            racesState = selectedPlayerRacesState,
            isSaving = isSaving,
            onDismiss = { onSelectPlayer(null) },
            onSave = { coins, diamonds, trophies, car, eng, trb, tir, nit ->
                onUpdatePlayer(editingPlayer.userId, coins, diamonds, trophies, car, eng, trb, tir, nit)
            },
            onDeleteRace = { raceId -> onDeletePlayerRace(editingPlayer.userId, raceId) },
            onForceSignOutPlayer = { onForceSignOutPlayer(editingPlayer.userId) },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = AdminVoid,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = AdminSurface,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        AdminTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = AdminSurface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AdminTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header Bar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AdminSurface,
                        border = BorderStroke(1.dp, AdminBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = AdminCyan,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column {
                                    Text(
                                        text = "ADMIN PANEL · OWNER ONLY",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = AdminTextPrimary,
                                    )
                                    Text(
                                        text = "$adminName · ${adminEmail ?: AdminRepository.SUPER_ADMIN_EMAIL}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AdminCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign out of Admin Panel",
                                    tint = AdminCrimson,
                                )
                            }
                        }
                    }

                    when (activeTab) {
                        AdminTab.PLAYERS -> PlayersTabContent(
                            playersState = playersState,
                            liveConfigState = liveConfigState,
                            isSaving = isSaving,
                            onSelectPlayer = { onSelectPlayer(it) },
                            onForceSignOutPlayer = onForceSignOutPlayer,
                        )
                        AdminTab.ORDERS -> OrdersTabContent(
                            ordersState = paymentOrdersState,
                            isSaving = isSaving,
                            onResolveOrder = onResolvePaymentOrder,
                        )
                        AdminTab.LIVE_OPS -> LiveOpsTabContent(
                            liveConfigState = liveConfigState,
                            playerCount = (playersState as? AdminUiState.Success)?.data?.size ?: 0,
                            playerUids = (playersState as? AdminUiState.Success)?.data?.map { it.userId }.orEmpty(),
                            isSaving = isSaving,
                            onSave = onSaveLiveConfig,
                            onForceSignOutAll = onForceSignOutAll,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayersTabContent(
    playersState: AdminUiState<List<PlayerProfile>>,
    liveConfigState: AdminUiState<LiveGameConfig>,
    isSaving: Boolean,
    onSelectPlayer: (String) -> Unit,
    onForceSignOutPlayer: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val multiplier = (liveConfigState as? AdminUiState.Success)?.data?.rewardMultiplierPercent ?: 100L

    when (playersState) {
        is AdminUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AdminCyan)
            }
        }
        is AdminUiState.Error -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AdminCrimson.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AdminCrimson),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = playersState.message,
                    color = AdminTextPrimary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        is AdminUiState.Success -> {
            val players = playersState.data
            val filtered = remember(players, searchQuery) {
                if (searchQuery.isBlank()) players
                else {
                    val q = searchQuery.trim().lowercase()
                    players.filter {
                        it.displayName.lowercase().contains(q) ||
                            (it.email?.lowercase()?.contains(q) == true) ||
                            it.userId.lowercase().contains(q)
                    }
                }
            }
            val totalCoins = remember(players) { players.sumOf { it.coins } }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminKpiCard("ACCOUNTS", "${players.size}/1000", AdminCyan, Modifier.weight(1f))
                AdminKpiCard("ECONOMY", "%,d".format(totalCoins), AdminAmber, Modifier.weight(1f))
                AdminKpiCard("BOOST", "${multiplier}%", AdminEmerald, Modifier.weight(1f))
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search player name, email, or UID") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_player_search"),
            )

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminSurface,
                    border = BorderStroke(1.dp, AdminBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = AdminCyan, modifier = Modifier.size(30.dp))
                        Text("No players found yet", style = MaterialTheme.typography.titleSmall, color = AdminTextPrimary)
                        Text(
                            "Players appear here automatically after signing in to Apex Drive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminTextSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.userId.ifEmpty { it.id } }) { player ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectPlayer(player.userId) }
                                .testTag("admin_player_card_${player.userId}"),
                            shape = RoundedCornerShape(14.dp),
                            color = AdminSurface,
                            border = BorderStroke(1.dp, AdminBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = player.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MiniStatBadge(Icons.Default.MonetizationOn, "%,d".format(player.coins), AdminAmber)
                                        MiniStatBadge(Icons.Default.Diamond, "${player.diamonds}", AdminCyan)
                                        MiniStatBadge(Icons.Default.EmojiEvents, "${player.wins}W", AdminEmerald)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    IconButton(
                                        onClick = { onForceSignOutPlayer(player.userId) },
                                        enabled = !isSaving,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_sign_out_player_${player.userId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = "Sign out ${player.displayName}",
                                            tint = AdminCrimson,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit player",
                                        tint = AdminCyan,
                                        modifier = Modifier.size(20.dp),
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

@Composable
private fun OrdersTabContent(
    ordersState: AdminUiState<List<PaymentOrder>>,
    isSaving: Boolean,
    onResolveOrder: (PaymentOrder, Boolean) -> Unit,
) {
    when (ordersState) {
        is AdminUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AdminCyan)
            }
        }
        is AdminUiState.Error -> {
            Text(ordersState.message, color = AdminCrimson)
        }
        is AdminUiState.Success -> {
            val orders = ordersState.data
            val pendingCount = remember(orders) { orders.count { it.status == "PENDING" } }
            val approvedPkr = remember(orders) { orders.filter { it.status == "APPROVED" }.sumOf { it.amountPkr } }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminKpiCard("PENDING", "$pendingCount", AdminAmber, Modifier.weight(1f))
                AdminKpiCard("TOTAL ORDERS", "${orders.size}", AdminCyan, Modifier.weight(1f))
                AdminKpiCard("APPROVED PKR", "Rs. %,d".format(approvedPkr), AdminEmerald, Modifier.weight(1f))
            }

            if (orders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminSurface,
                    border = BorderStroke(1.dp, AdminBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = AdminCyan, modifier = Modifier.size(30.dp))
                        Text("No top-up orders yet", style = MaterialTheme.typography.titleSmall, color = AdminTextPrimary)
                        Text(
                            "Enable your Hosted Checkout Link in Live Ops so players can purchase coin & diamond packs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminTextSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(orders, key = { it.id }) { order ->
                        val statusTint = when (order.status) {
                            "APPROVED" -> AdminEmerald
                            "REJECTED" -> AdminCrimson
                            else -> AdminAmber
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AdminSurface,
                            border = BorderStroke(1.dp, statusTint.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${order.playerName} · Rs. ${order.amountPkr}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = AdminTextPrimary,
                                        )
                                        Text(
                                            text = order.playerEmail ?: order.userId,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AdminTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusTint.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = order.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = statusTint,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = "${order.packTitle} (+%,d coins, +%d diamonds)".format(order.coinsReward, order.diamondsReward),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminCyan,
                                )
                                Text(
                                    text = "TRX Ref: ${order.transactionRef}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AdminAmber,
                                )

                                if (order.status == "PENDING") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { onResolveOrder(order, false) },
                                            enabled = !isSaving,
                                            border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("admin_reject_order_${order.id}"),
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, tint = AdminCrimson, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Reject", color = AdminCrimson)
                                        }
                                        Button(
                                            onClick = { onResolveOrder(order, true) },
                                            enabled = !isSaving,
                                            colors = ButtonDefaults.buttonColors(containerColor = AdminEmerald, contentColor = AdminVoid),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(44.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("admin_approve_order_${order.id}"),
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Approve & Credit", fontWeight = FontWeight.Bold)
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

@Composable
private fun LiveOpsTabContent(
    liveConfigState: AdminUiState<LiveGameConfig>,
    playerCount: Int,
    playerUids: List<String>,
    isSaving: Boolean,
    onSave: (Boolean, Long, Long, String, String, String, Boolean, String, String, String) -> Unit,
    onForceSignOutAll: (List<String>) -> Unit,
) {
    var showBulkSignOutConfirm by remember { mutableStateOf(false) }

    when (liveConfigState) {
        is AdminUiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AdminCyan)
        }
        is AdminUiState.Error -> Text(liveConfigState.message, color = AdminCrimson)
        is AdminUiState.Success -> {
            val cfg = liveConfigState.data
            var maintenance by remember(cfg) { mutableStateOf(cfg.maintenanceMode) }
            var welcomeCoins by remember(cfg) { mutableStateOf(cfg.welcomeBonusCoins.toString()) }
            var multiplier by remember(cfg) { mutableStateOf(cfg.rewardMultiplierPercent.toString()) }
            var title by remember(cfg) { mutableStateOf(cfg.announcementTitle) }
            var body by remember(cfg) { mutableStateOf(cfg.announcementBody) }
            var featuredEvent by remember(cfg) { mutableStateOf(cfg.featuredEventId) }
            var paymentEnabled by remember(cfg) { mutableStateOf(cfg.paymentEnabled) }
            var paymentProviderLabel by remember(cfg) { mutableStateOf(cfg.paymentProviderLabel) }
            var paymentDisplayAlias by remember(cfg) { mutableStateOf(cfg.paymentDisplayAlias) }
            var paymentCheckoutUrl by remember(cfg) { mutableStateOf(cfg.paymentCheckoutUrl) }

            if (showBulkSignOutConfirm) {
                AlertDialog(
                    onDismissRequest = { if (!isSaving) showBulkSignOutConfirm = false },
                    containerColor = AdminSurface,
                    title = {
                        Text(
                            text = "Sign Out Active Sessions?",
                            color = AdminTextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    text = {
                        Text(
                            text = "This will sign out all $playerCount loaded racers (and any offline racers) so they re-authenticate with Google on next launch.",
                            color = AdminTextSecondary,
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showBulkSignOutConfirm = false
                                onForceSignOutAll(playerUids)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdminCrimson,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.testTag("admin_confirm_sign_out_all_button"),
                        ) {
                            Text("Confirm Sign Out", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showBulkSignOutConfirm = false }) {
                            Text("Cancel", color = AdminTextSecondary)
                        }
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminSurface,
                    border = BorderStroke(1.dp, AdminBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall, color = AdminTextPrimary)
                            Text("Pause new multiplayer / seasonal entries", style = MaterialTheme.typography.bodySmall, color = AdminTextSecondary)
                        }
                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                    }
                }

                // Hosted Merchant Payment Config (No Personal Number Shown)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminElevated,
                    border = BorderStroke(1.dp, AdminCyan.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Top-Up Store & Hosted Checkout", style = MaterialTheme.typography.titleSmall, color = AdminCyan)
                                Text(
                                    "Use a free merchant link (PayFast, Safepay, or JazzCash Business) so your personal number stays hidden.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminTextSecondary,
                                )
                            }
                            Switch(checked = paymentEnabled, onCheckedChange = { paymentEnabled = it })
                        }

                        OutlinedTextField(
                            value = paymentProviderLabel,
                            onValueChange = { paymentProviderLabel = it.take(60) },
                            label = { Text("Payment Method Label") },
                            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = paymentDisplayAlias,
                            onValueChange = { paymentDisplayAlias = it.take(80) },
                            label = { Text("Public Business Name / Till Alias (No Personal Phone)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = paymentCheckoutUrl,
                            onValueChange = { paymentCheckoutUrl = it.take(300) },
                            label = { Text("Hosted Checkout URL (https://...)") },
                            placeholder = { Text("https://pay.example.com/your-store") },
                            leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_payment_checkout_url"),
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = welcomeCoins,
                        onValueChange = { welcomeCoins = it.filter(Char::isDigit).take(6) },
                        label = { Text("New Account Coins") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = multiplier,
                        onValueChange = { multiplier = it.filter(Char::isDigit).take(3) },
                        label = { Text("Reward % (50-500)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("100" to "1x Normal", "150" to "1.5x Boost", "200" to "2x Coins", "300" to "3x Mega").forEach { (pct, label) ->
                        FilterChip(
                            selected = multiplier == pct,
                            onClick = { multiplier = pct },
                            label = { Text(label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Announcement Title") },
                    leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(240) },
                    label = { Text("Announcement Message") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("FEATURED EVENT", style = MaterialTheme.typography.labelSmall, color = AdminTextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FeaturedEventOption.entries.forEach { ev ->
                        FilterChip(
                            selected = featuredEvent == ev.id,
                            onClick = { featuredEvent = ev.id },
                            label = { Text(ev.label) },
                        )
                    }
                }

                val urlValid = paymentCheckoutUrl.isBlank() || paymentCheckoutUrl.trim().startsWith("https://")
                Button(
                    onClick = {
                        onSave(
                            maintenance,
                            (welcomeCoins.toLongOrNull() ?: 48500L).coerceIn(0L, 500_000L),
                            (multiplier.toLongOrNull() ?: 100L).coerceIn(50L, 500L),
                            title,
                            body,
                            featuredEvent,
                            paymentEnabled,
                            paymentProviderLabel,
                            paymentDisplayAlias,
                            paymentCheckoutUrl,
                        )
                    },
                    enabled = !isSaving && urlValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_save_config_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCyan, contentColor = AdminVoid),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = AdminVoid, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (urlValid) "Publish Live Config" else "Checkout URL must use https://",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showBulkSignOutConfirm = true },
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_sign_out_all_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = AdminCrimson,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out All Active Sessions ($playerCount)",
                        color = AdminCrimson,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = AdminSurface,
        border = BorderStroke(1.dp, AdminBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = AdminTextSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MiniStatBadge(icon: ImageVector, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, color = AdminTextPrimary)
    }
}
