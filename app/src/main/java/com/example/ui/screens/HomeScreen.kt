package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.ServiceOrder
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.ui.components.BoostoraLogoMark
import com.example.ui.components.MetricTileCard
import com.example.ui.components.PlatformAvatarBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.BoostoraStrings
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    strings: BoostoraStrings,
    language: AppLanguage,
    profileState: UiState<UserProfile?>,
    walletState: UiState<Wallet>,
    ordersState: UiState<List<ServiceOrder>>,
    platformsState: UiState<List<SocialPlatform>>,
    servicesState: UiState<List<SocialService>>,
    transactionsState: UiState<List<WalletTransaction>>,
    notificationsState: UiState<List<AppNotification>>,
    settings: AppSettings,
    onOpenPlatformServices: (String) -> Unit,
    onNavigateToServices: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToProfileSupport: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
) {
    val profile = (profileState as? UiState.Success)?.data
    val wallet = (walletState as? UiState.Success)?.data ?: Wallet()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val platforms = (platformsState as? UiState.Success)?.data.orEmpty().filter { it.enabled }
    val services = (servicesState as? UiState.Success)?.data.orEmpty().filter { it.enabled }
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }

    var showNotificationsSheet by remember { mutableStateOf(false) }

    val completedCount = orders.count { it.status == "Completed" }
    val pendingCount = orders.count { it.status == "Pending" || it.status == "Processing" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoostoraLogoMark(
                    appName = settings.appName.ifBlank { strings.brandName },
                    tagline = settings.tagline.ifBlank { strings.tagline },
                    compact = true,
                )
                IconButton(
                    onClick = { showNotificationsSheet = true },
                    modifier = Modifier.testTag("notifications_button"),
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge { Text(unreadCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = strings.notifications,
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${strings.welcomeBack}, ${profile?.displayName?.ifBlank { "Creator" } ?: "Creator"}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (profile?.status == "suspended") {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CoralError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CoralError)
                        Text(strings.suspendedBanner, style = MaterialTheme.typography.bodyMedium, color = CoralError)
                    }
                }
            }
        }

        if (settings.maintenanceMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberPending.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberPending)
                        Text(strings.maintenanceBanner, style = MaterialTheme.typography.bodyMedium, color = AmberPending)
                    }
                }
            }
        }

        val announcement = if (language == AppLanguage.AM) settings.announcementAm else settings.announcementEn
        if (announcement.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = announcement,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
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
                                    colors = listOf(Color(0xD90A1024), Color(0x991E1248))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.walletBalance,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFCBD5E1),
                            )
                            Surface(
                                shape = CircleShape,
                                color = CyanPulse.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = settings.currencyCode.ifBlank { "ETB" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPulse,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = formatEtb(wallet.availableBalanceEtb, settings.currencyCode.ifBlank { "ETB" }),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onNavigateToWallet,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_deposit_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.depositFunds, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = onNavigateToServices,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_new_order_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.newOrder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTileCard(
                        title = strings.totalOrders,
                        value = orders.size.toString(),
                        accent = ElectricViolet,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToOrders),
                    )
                    MetricTileCard(
                        title = strings.completedOrders,
                        value = completedCount.toString(),
                        accent = EmeraldSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToOrders),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTileCard(
                        title = strings.pendingOrders,
                        value = pendingCount.toString(),
                        accent = AmberPending,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToOrders),
                    )
                    MetricTileCard(
                        title = strings.availableServices,
                        value = services.size.toString(),
                        accent = CyanPulse,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToServices),
                    )
                }
            }
        }

        item {
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.AddShoppingCart,
                    label = strings.newOrder,
                    accent = ElectricViolet,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToServices,
                )
                QuickActionTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = strings.depositFunds,
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToWallet,
                )
                QuickActionTile(
                    icon = Icons.Rounded.CardGiftcard,
                    label = strings.referAndEarn,
                    accent = CyanPulse,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToProfileSupport,
                )
                QuickActionTile(
                    icon = Icons.Rounded.SupportAgent,
                    label = strings.helpCenter,
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToProfileSupport,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.platformCategories,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = onNavigateToServices) {
                    Text(strings.viewAll)
                }
            }
            if (platforms.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "Platform catalog is awaiting administrator initialization.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(platforms, key = { it.id }) { platform ->
                        Surface(
                            modifier = Modifier
                                .width(116.dp)
                                .clickable { onOpenPlatformServices(platform.id) }
                                .testTag("home_platform_${platform.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PlatformAvatarBadge(
                                    name = platform.name,
                                    iconKey = platform.iconKey,
                                    brandColorHex = platform.brandColorHex,
                                    logoUrl = platform.logoUrl,
                                )
                                Text(
                                    text = platform.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.recentTransactions,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = onNavigateToWallet) {
                    Text(strings.viewAll)
                }
            }
        }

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
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(transactions.take(5), key = { it.id }) { tx ->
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
                            Text(
                                text = tx.description,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatTimestamp(tx.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val prefix = if (tx.amountEtb >= 0) "+" else ""
                            Text(
                                text = "$prefix${formatEtb(tx.amountEtb, settings.currencyCode.ifBlank { "ETB" })}",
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

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.notifications, style = MaterialTheme.typography.headlineMedium)
                if (notifications.isEmpty()) {
                    Text(
                        text = strings.emptyNotifications,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.read && notif.userId != "ALL") {
                                            onMarkNotificationRead(notif.id)
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (!notif.read) ElectricViolet.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = if (notif.read) Icons.Rounded.MarkEmailRead else Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = if (notif.read) MaterialTheme.colorScheme.onSurfaceVariant else CyanPulse,
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (language == AppLanguage.AM) notif.titleAm else notif.title,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = if (language == AppLanguage.AM) notif.messageAm else notif.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = formatTimestamp(notif.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
