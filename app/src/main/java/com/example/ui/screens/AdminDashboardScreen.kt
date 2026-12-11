package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.DepositRequest
import com.example.data.model.ServiceOrder
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.UiState
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.MetricTileCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    platforms: List<SocialPlatform>,
    services: List<SocialService>,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val usersState by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val ordersState by adminViewModel.allOrders.collectAsStateWithLifecycle()
    val depositsState by adminViewModel.allDeposits.collectAsStateWithLifecycle()
    val auditState by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val ticketsState by adminViewModel.allTickets.collectAsStateWithLifecycle()
    val referralsState by adminViewModel.allReferrals.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        adminViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val deposits = (depositsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    val adminTabs = listOf("Overview", "Deposits", "Orders", "Catalog", "Users", "Settings")

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("BOOSTORA Admin", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to app")
                    }
                },
                actions = {
                    IconButton(onClick = { adminViewModel.seedDefaults() }, enabled = !isBusy) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Seed default catalog")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(adminTabs.indices.toList()) { index ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(adminTabs[index]) },
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    usersCount = users.size,
                    activeUsersCount = users.count { it.status == "active" },
                    orders = orders,
                    deposits = deposits,
                    currency = settings.currencyCode.ifBlank { "ETB" },
                    onJumpToDeposits = { selectedTab = 1 },
                    onJumpToOrders = { selectedTab = 2 },
                )

                1 -> AdminDepositsTab(
                    deposits = deposits,
                    currency = settings.currencyCode.ifBlank { "ETB" },
                    isBusy = isBusy,
                    onReviewDeposit = { dep, approve, note, done ->
                        adminViewModel.reviewDeposit(dep, approve, note, done)
                    },
                )

                2 -> AdminOrdersTab(
                    orders = orders,
                    currency = settings.currencyCode.ifBlank { "ETB" },
                    isBusy = isBusy,
                    onUpdateOrder = { order, status, notes, refund, done ->
                        adminViewModel.updateOrderStatus(order, status, notes, refund, done)
                    },
                )

                3 -> AdminCatalogTab(
                    platforms = platforms,
                    services = services,
                    isBusy = isBusy,
                    onSavePlatform = { plat, done -> adminViewModel.savePlatform(plat, done) },
                    onSaveService = { svc, done -> adminViewModel.saveService(svc, done) },
                    onDeleteService = { svc -> adminViewModel.deleteService(svc) },
                )

                4 -> AdminUsersTab(
                    users = users,
                    referrals = referrals,
                    settings = settings,
                    currentAdminUid = adminViewModel.currentAdminUid,
                    isBusy = isBusy,
                    onToggleUserStatus = { adminViewModel.toggleUserStatus(it) },
                    onToggleUserAdminRole = { u, make -> adminViewModel.toggleUserAdminRole(u, make) },
                    onApproveReferral = { r, amt -> adminViewModel.approveReferralReward(r, amt) },
                )

                5 -> AdminSettingsAndAuditTab(
                    settings = settings,
                    tickets = tickets,
                    auditLogs = auditLogs,
                    isBusy = isBusy,
                    onSaveSettings = { adminViewModel.saveSettings(it) },
                    onSendAnnouncement = { t, tAm, m, mAm, done ->
                        adminViewModel.sendAnnouncement(t, tAm, m, mAm, done)
                    },
                    onReplyTicket = { ticket, status, reply, done ->
                        adminViewModel.replySupportTicket(ticket, status, reply, done)
                    },
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    usersCount: Int,
    activeUsersCount: Int,
    orders: List<ServiceOrder>,
    deposits: List<DepositRequest>,
    currency: String,
    onJumpToDeposits: () -> Unit,
    onJumpToOrders: () -> Unit,
) {
    val pendingOrders = orders.count { it.status == "Pending" || it.status == "Processing" }
    val completedOrders = orders.count { it.status == "Completed" }
    val verifiedDepositsSum = deposits.filter { it.status == "Approved" }.sumOf { it.amountEtb }
    val pendingDepositsCount = deposits.count { it.status == "Pending verification" }
    val revenueSum = orders.filter { it.status != "Refunded" && it.status != "Cancelled" }.sumOf { it.totalPriceEtb }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTileCard("Total Users", usersCount.toString(), ElectricViolet, Modifier.weight(1f))
                MetricTileCard("Active Users", activeUsersCount.toString(), EmeraldSuccess, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTileCard("Total Orders", orders.size.toString(), CyanPulse, Modifier.weight(1f))
                MetricTileCard("Pending Orders", pendingOrders.toString(), AmberPending, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTileCard("Completed Orders", completedOrders.toString(), EmeraldSuccess, Modifier.weight(1f))
                MetricTileCard("Order Revenue", formatEtb(revenueSum, currency), ElectricBlue, Modifier.weight(1f))
            }
        }
        item {
            MetricTileCard(
                title = "Total Verified Deposits ($pendingDepositsCount awaiting verification)",
                value = formatEtb(verifiedDepositsSum, currency),
                accent = EmeraldSuccess,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onJumpToDeposits,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                ) {
                    Text("Review Deposits ($pendingDepositsCount)")
                }
                OutlinedButton(
                    onClick = onJumpToOrders,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Manage Orders ($pendingOrders)")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDepositsTab(
    deposits: List<DepositRequest>,
    currency: String,
    isBusy: Boolean,
    onReviewDeposit: (DepositRequest, Boolean, String, () -> Unit) -> Unit,
) {
    var activeDeposit by remember { mutableStateOf<DepositRequest?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(deposits, key = { it.id }) { dep ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${dep.provider} • ${formatEtb(dep.amountEtb, currency)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(dep.status)
                    }
                    Text("${dep.userName} (${dep.userEmail})", style = MaterialTheme.typography.bodySmall)
                    Text("Ref: ${dep.transactionRef} • ${formatTimestamp(dep.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!dep.receiptImageBase64.isNullOrBlank()) {
                        Base64ImagePreview(
                            base64 = dep.receiptImageBase64,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                        )
                    }
                    if (dep.status == "Pending verification") {
                        Button(
                            onClick = { activeDeposit = dep },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Verify & Process")
                        }
                    }
                }
            }
        }
    }

    activeDeposit?.let { dep ->
        var note by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { activeDeposit = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Verify ${dep.provider} Deposit", style = MaterialTheme.typography.titleLarge)
                Text("${dep.userEmail} • ${formatEtb(dep.amountEtb, currency)} • Ref ${dep.transactionRef}")
                if (!dep.receiptImageBase64.isNullOrBlank()) {
                    Base64ImagePreview(
                        base64 = dep.receiptImageBase64,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                    )
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Verification Note") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onReviewDeposit(dep, false, note) { activeDeposit = null } },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralError),
                    ) { Text("Reject") }
                    Button(
                        onClick = { onReviewDeposit(dep, true, note) { activeDeposit = null } },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    ) { Text("Approve & Credit") }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminOrdersTab(
    orders: List<ServiceOrder>,
    currency: String,
    isBusy: Boolean,
    onUpdateOrder: (ServiceOrder, String, String, Boolean, () -> Unit) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var editingOrder by remember { mutableStateOf<ServiceOrder?>(null) }

    val filtered = remember(orders, search) {
        orders.filter {
            search.isBlank() ||
                it.orderNumber.contains(search, ignoreCase = true) ||
                it.userEmail.contains(search, ignoreCase = true) ||
                it.platformName.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search orders by ID, email, platform") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
        }

        items(filtered, key = { it.id }) { order ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.orderNumber} • ${order.platformName}", style = MaterialTheme.typography.titleSmall)
                        StatusPill(order.status)
                    }
                    Text("${order.serviceTitle} (Qty ${order.quantity})", style = MaterialTheme.typography.bodySmall)
                    Text("${order.userEmail} • ${formatEtb(order.totalPriceEtb, currency)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { editingOrder = order },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("Manage Status / Refund") }
                }
            }
        }
    }

    editingOrder?.let { order ->
        var selectedStatus by remember { mutableStateOf(order.status) }
        var notes by remember { mutableStateOf(order.adminNotes.orEmpty()) }
        var processRefund by remember { mutableStateOf(false) }

        ModalBottomSheet(onDismissRequest = { editingOrder = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Manage ${order.orderNumber}", style = MaterialTheme.typography.titleLarge)
                Text(order.targetUrl, style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Pending", "Processing", "Completed", "Cancelled", "Refunded", "Failed")) { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = {
                                selectedStatus = st
                                if (st == "Refunded") processRefund = true
                            },
                            label = { Text(st) },
                        )
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Internal / User Notes") }, modifier = Modifier.fillMaxWidth())
                if (order.status != "Refunded") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Credit Wallet Refund (${formatEtb(order.totalPriceEtb, currency)})")
                        Switch(checked = processRefund, onCheckedChange = { processRefund = it })
                    }
                }
                Button(
                    onClick = {
                        onUpdateOrder(order, selectedStatus, notes, processRefund) { editingOrder = null }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                ) { Text("Update Order") }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
