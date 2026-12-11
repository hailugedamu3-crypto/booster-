package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.DepositRequest
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.MetricTileCard
import com.example.ui.components.ReceiptImagePickerSection
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.BoostoraStrings
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    strings: BoostoraStrings,
    profileState: UiState<UserProfile?>,
    walletState: UiState<Wallet>,
    transactionsState: UiState<List<WalletTransaction>>,
    depositsState: UiState<List<DepositRequest>>,
    settings: AppSettings,
    isBusy: Boolean,
    onSubmitDeposit: (
        userName: String,
        provider: String,
        accountName: String,
        accountNumber: String,
        amountEtb: Double,
        transactionRef: String,
        receiptNote: String?,
        receiptBase64: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val profile = (profileState as? UiState.Success)?.data
    val wallet = (walletState as? UiState.Success)?.data ?: Wallet()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val deposits = (depositsState as? UiState.Success)?.data.orEmpty()
    val currency = settings.currencyCode.ifBlank { "ETB" }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDepositSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = strings.navWallet,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.4f)),
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_banner),
                        contentDescription = null,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.75f),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xE6080D1E), Color(0xA623134F))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(strings.walletBalance, style = MaterialTheme.typography.labelLarge, color = Color(0xFFCBD5E1))
                        Text(
                            text = formatEtb(wallet.availableBalanceEtb, currency),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Button(
                            onClick = { showDepositSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_deposit_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        ) {
                            Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.depositEtb)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTileCard(
                    title = "Verified Deposits",
                    value = formatEtb(wallet.totalDepositedEtb, currency),
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                )
                MetricTileCard(
                    title = "Total Spent",
                    value = formatEtb(wallet.totalSpentEtb, currency),
                    accent = CyanPulse,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.transactionHistory, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.depositRequests} (${deposits.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        if (selectedTab == 0) {
            if (transactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = strings.emptyTransactions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(tx.description, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${tx.type} • ${formatTimestamp(tx.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Balance after: ${formatEtb(tx.balanceAfterEtb, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val sign = if (tx.amountEtb >= 0) "+" else ""
                                Text(
                                    text = "$sign${formatEtb(tx.amountEtb, currency)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.amountEtb >= 0) EmeraldSuccess else MaterialTheme.colorScheme.onSurface,
                                )
                                StatusPill(tx.status)
                            }
                        }
                    }
                }
            }
        } else {
            if (deposits.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = "No deposit requests yet. Tap Deposit ETB above to top up via Telebirr or CBE.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(deposits, key = { it.id }) { dep ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                Text(
                                    "${dep.provider} • ${formatEtb(dep.amountEtb, currency)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                StatusPill(dep.status)
                            }
                            Text(
                                "Ref: ${dep.transactionRef} • ${formatTimestamp(dep.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!dep.receiptNote.isNullOrBlank()) {
                                Text(dep.receiptNote, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!dep.adminNote.isNullOrBlank()) {
                                Text("Admin Note: ${dep.adminNote}", style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                            }
                            if (!dep.receiptImageBase64.isNullOrBlank()) {
                                Base64ImagePreview(
                                    base64 = dep.receiptImageBase64,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showDepositSheet) {
        EthiopianDepositSheet(
            strings = strings,
            settings = settings,
            isBusy = isBusy,
            onDismiss = { showDepositSheet = false },
            onShowMessage = onShowMessage,
            onSubmit = { provider, acctName, acctNum, amount, ref, note, base64 ->
                onSubmitDeposit(
                    profile?.displayName ?: "Boostora User",
                    provider,
                    acctName,
                    acctNum,
                    amount,
                    ref,
                    note,
                    base64,
                ) {
                    showDepositSheet = false
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EthiopianDepositSheet(
    strings: BoostoraStrings,
    settings: AppSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSubmit: (String, String, String, Double, String, String?, String?) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var provider by remember { mutableStateOf("Telebirr") }
    var amountText by remember { mutableStateOf("") }
    var transactionRef by remember { mutableStateOf("") }
    var receiptNote by remember { mutableStateOf("") }
    var receiptBase64 by remember { mutableStateOf<String?>(null) }

    val (acctName, acctNumber, instructions) = when (provider) {
        "Telebirr" -> Triple(settings.telebirrName, settings.telebirrNumber, settings.telebirrInstructions)
        "CBE" -> Triple(settings.cbeAccountName, "${settings.cbeAccountNumber} (${settings.cbeBranch})", settings.cbeInstructions)
        else -> Triple(settings.otherProviderName, settings.otherProviderAccount, settings.otherProviderInstructions)
    }

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val isValid = amount in 1.0..500000.0 && transactionRef.trim().length in 2..80

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(strings.depositEtb, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text(strings.paymentProvider, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Telebirr", "CBE", "Other").forEach { option ->
                    FilterChip(
                        selected = provider == option,
                        onClick = { provider = option },
                        label = { Text(option) },
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = CyanPulse)
                        Text(acctName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(acctNumber, style = MaterialTheme.typography.titleMedium, color = ElectricViolet)
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(acctNumber))
                                onShowMessage("Account number copied")
                            },
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy account number")
                        }
                    }
                    Text(strings.paymentInstructions, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(instructions, style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) amountText = input
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_amount_input"),
                label = { Text("Amount (${settings.currencyCode.ifBlank { "ETB" }})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = transactionRef,
                onValueChange = { transactionRef = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_ref_input"),
                label = { Text(strings.transactionRefLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = receiptNote,
                onValueChange = { receiptNote = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings.receiptNoteLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            ReceiptImagePickerSection(
                buttonLabel = strings.attachReceiptPhoto,
                attachedLabel = strings.receiptAttached,
                receiptBase64 = receiptBase64,
                onReceiptPicked = { receiptBase64 = it },
                onError = onShowMessage,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldSuccess.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Text(strings.depositPendingNotice, style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        provider,
                        acctName,
                        acctNumber,
                        amount,
                        transactionRef.trim(),
                        receiptNote.trim().takeIf { it.isNotEmpty() },
                        receiptBase64,
                    )
                },
                enabled = !isBusy && isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_deposit_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(strings.submitDepositForReview)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
