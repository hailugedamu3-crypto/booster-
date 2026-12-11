package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.AuditLogEntry
import com.example.data.model.ReferralRecord
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.remote.CatalogDefaults
import com.example.ui.components.PlatformAvatarBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCatalogTab(
    platforms: List<SocialPlatform>,
    services: List<SocialService>,
    isBusy: Boolean,
    onSavePlatform: (SocialPlatform, () -> Unit) -> Unit,
    onSaveService: (SocialService, () -> Unit) -> Unit,
    onDeleteService: (SocialService) -> Unit,
) {
    var editingPlatform by remember { mutableStateOf<SocialPlatform?>(null) }
    var editingService by remember { mutableStateOf<SocialService?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Platforms (${platforms.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = {
                        editingPlatform = SocialPlatform(
                            sortOrder = (platforms.size + 1).toLong(),
                            officialApiStatus = "manual_fulfillment",
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Platform")
                }
            }
        }

        items(platforms, key = { it.id }) { plat ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlatformAvatarBadge(plat.name, plat.iconKey, plat.brandColorHex, plat.logoUrl, 38.dp)
                        Column {
                            Text(plat.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${if (plat.enabled) "Enabled" else "Disabled"} • ${plat.officialApiStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { editingPlatform = plat }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit platform")
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Services (${services.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = {
                        val firstPlat = platforms.firstOrNull()
                        editingService = SocialService(
                            platformId = firstPlat?.id ?: "tiktok",
                            platformName = firstPlat?.name ?: "TikTok",
                            category = "Followers",
                            pricePer1000Etb = 200.0,
                            minQuantity = 100L,
                            maxQuantity = 10000L,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Service")
                }
            }
        }

        items(services, key = { it.id }) { svc ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${svc.platformName} • ${svc.category}", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                        Text(svc.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${formatEtb(svc.pricePer1000Etb)} / 1k • ${if (svc.enabled) "Active" else "Disabled"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        IconButton(onClick = { editingService = svc }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit service")
                        }
                        IconButton(onClick = { onDeleteService(svc) }, enabled = !isBusy) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete service", tint = CoralError)
                        }
                    }
                }
            }
        }
    }

    editingPlatform?.let { initial ->
        var name by remember { mutableStateOf(initial.name) }
        var slug by remember { mutableStateOf(initial.slug) }
        var desc by remember { mutableStateOf(initial.description) }
        var descAm by remember { mutableStateOf(initial.descriptionAm) }
        var colorHex by remember { mutableStateOf(initial.brandColorHex) }
        var logoUrl by remember { mutableStateOf(initial.logoUrl.orEmpty()) }
        var enabled by remember { mutableStateOf(initial.enabled) }
        var apiStatus by remember { mutableStateOf(initial.officialApiStatus) }

        ModalBottomSheet(onDismissRequest = { editingPlatform = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (initial.id.isBlank()) "Add Platform" else "Edit ${initial.name}", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (EN)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descAm, onValueChange = { descAm = it }, label = { Text("Description (AM)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = colorHex, onValueChange = { colorHex = it }, label = { Text("Brand Color Hex (#...)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = logoUrl, onValueChange = { logoUrl = it }, label = { Text("Logo URL (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("authorized_provider", "manual_fulfillment", "official_link", "unavailable").forEach { st ->
                        FilterChip(selected = apiStatus == st, onClick = { apiStatus = st }, label = { Text(st.take(10)) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Platform Enabled")
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Button(
                    onClick = {
                        onSavePlatform(
                            initial.copy(
                                name = name,
                                slug = slug.ifBlank { name.lowercase() },
                                description = desc.ifBlank { "$name services" },
                                descriptionAm = descAm.ifBlank { desc.ifBlank { name } },
                                brandColorHex = colorHex,
                                iconKey = slug.ifBlank { name.lowercase() },
                                logoUrl = logoUrl.ifBlank { null },
                                enabled = enabled,
                                officialApiStatus = apiStatus,
                            )
                        ) { editingPlatform = null }
                    },
                    enabled = !isBusy && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save Platform") }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    editingService?.let { initial ->
        var platId by remember { mutableStateOf(initial.platformId) }
        var platName by remember { mutableStateOf(initial.platformName) }
        var category by remember { mutableStateOf(initial.category) }
        var title by remember { mutableStateOf(initial.title) }
        var titleAm by remember { mutableStateOf(initial.titleAm) }
        var desc by remember { mutableStateOf(initial.description) }
        var priceStr by remember { mutableStateOf(initial.pricePer1000Etb.toString()) }
        var minStr by remember { mutableStateOf(initial.minQuantity.toString()) }
        var maxStr by remember { mutableStateOf(initial.maxQuantity.toString()) }
        var method by remember { mutableStateOf(initial.fulfillmentMethod) }
        var rechargeUrl by remember { mutableStateOf(initial.officialRechargeUrl.orEmpty()) }
        var enabled by remember { mutableStateOf(initial.enabled) }

        ModalBottomSheet(onDismissRequest = { editingService = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (initial.id.isBlank()) "Add Service" else "Edit Service", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    platforms.take(4).forEach { p ->
                        FilterChip(selected = platId == p.id, onClick = { platId = p.id; platName = p.name }, label = { Text(p.name) })
                    }
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (EN)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = titleAm, onValueChange = { titleAm = it }, label = { Text("Title (AM)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Price / 1k ETB") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = minStr,
                        onValueChange = { minStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Min Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = maxStr,
                        onValueChange = { maxStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Max Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("authorized_api", "manual_verified", "official_link", "unavailable").forEach { fm ->
                        FilterChip(selected = method == fm, onClick = { method = fm }, label = { Text(fm.take(10)) })
                    }
                }
                if (method == "official_link") {
                    OutlinedTextField(value = rechargeUrl, onValueChange = { rechargeUrl = it }, label = { Text("Official Recharge URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Service Enabled")
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Button(
                    onClick = {
                        onSaveService(
                            initial.copy(
                                platformId = platId,
                                platformName = platName,
                                category = category,
                                title = title,
                                titleAm = titleAm.ifBlank { title },
                                description = desc.ifBlank { title },
                                descriptionAm = desc.ifBlank { title },
                                fulfillmentMethod = method,
                                officialRechargeUrl = rechargeUrl.ifBlank { null },
                                pricePer1000Etb = priceStr.toDoubleOrNull() ?: 0.0,
                                minQuantity = minStr.toLongOrNull() ?: 100L,
                                maxQuantity = maxStr.toLongOrNull() ?: 10000L,
                                enabled = enabled,
                            )
                        ) { editingService = null }
                    },
                    enabled = !isBusy && title.isNotBlank() && category.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save Service") }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    referrals: List<ReferralRecord>,
    settings: AppSettings,
    currentAdminUid: String,
    isBusy: Boolean,
    onToggleUserStatus: (UserProfile) -> Unit,
    onToggleUserAdminRole: (UserProfile, Boolean) -> Unit,
    onApproveReferral: (ReferralRecord, Double) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(users, search) {
        users.filter {
            search.isBlank() ||
                it.email.contains(search, ignoreCase = true) ||
                it.displayName.contains(search, ignoreCase = true) ||
                it.username.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search users by name or email") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
        }

        items(filtered, key = { it.userId }) { user ->
            val isBootstrap = user.email.equals(CatalogDefaults.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("${user.email} • @${user.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(user.status)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(user.role)
                        Text("Code: ${user.referralCode}", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    }
                    if (!isBootstrap && user.userId != currentAdminUid) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onToggleUserStatus(user) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(if (user.status == "active") "Suspend" else "Restore")
                            }
                            TextButton(
                                onClick = { onToggleUserAdminRole(user, user.role != "admin") },
                                enabled = !isBusy,
                            ) {
                                Text(if (user.role == "admin") "Revoke Admin" else "Make Admin")
                            }
                        }
                    }
                }
            }
        }

        if (referrals.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Referrals (${referrals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(referrals, key = { it.id }) { ref ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ref.referralCode} -> ${ref.referredEmail}", style = MaterialTheme.typography.titleSmall)
                            Text("Reward: ${formatEtb(ref.rewardAmountEtb)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (ref.status == "Pending") {
                            Button(
                                onClick = { onApproveReferral(ref, settings.referralRewardEtb) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Credit ${settings.referralRewardEtb} ETB")
                            }
                        } else {
                            StatusPill(ref.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsAndAuditTab(
    settings: AppSettings,
    tickets: List<SupportTicket>,
    auditLogs: List<AuditLogEntry>,
    isBusy: Boolean,
    onSaveSettings: (AppSettings) -> Unit,
    onSendAnnouncement: (String, String, String, String, () -> Unit) -> Unit,
    onReplyTicket: (SupportTicket, String, String, () -> Unit) -> Unit,
) {
    var draft by remember { mutableStateOf(settings) }
    LaunchedEffect(settings) { draft = settings }

    var annTitle by remember { mutableStateOf("") }
    var annTitleAm by remember { mutableStateOf("") }
    var annMsg by remember { mutableStateOf("") }
    var annMsgAm by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App & Payment Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = draft.appName, onValueChange = { draft = draft.copy(appName = it) }, label = { Text("App Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.tagline, onValueChange = { draft = draft.copy(tagline = it) }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.announcementEn, onValueChange = { draft = draft.copy(announcementEn = it) }, label = { Text("Home Banner (EN)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.announcementAm, onValueChange = { draft = draft.copy(announcementAm = it) }, label = { Text("Home Banner (AM)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = draft.telebirrName, onValueChange = { draft = draft.copy(telebirrName = it) }, label = { Text("Telebirr Account Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.telebirrNumber, onValueChange = { draft = draft.copy(telebirrNumber = it) }, label = { Text("Telebirr Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.cbeAccountName, onValueChange = { draft = draft.copy(cbeAccountName = it) }, label = { Text("CBE Account Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.cbeAccountNumber, onValueChange = { draft = draft.copy(cbeAccountNumber = it) }, label = { Text("CBE Account Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.otherProviderName, onValueChange = { draft = draft.copy(otherProviderName = it) }, label = { Text("Other Provider Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.otherProviderAccount, onValueChange = { draft = draft.copy(otherProviderAccount = it) }, label = { Text("Other Provider Account") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.supportEmail, onValueChange = { draft = draft.copy(supportEmail = it) }, label = { Text("Support Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = draft.supportTelegram, onValueChange = { draft = draft.copy(supportTelegram = it) }, label = { Text("Support Telegram") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(
                        value = draft.referralRewardEtb.toString(),
                        onValueChange = { v -> draft = draft.copy(referralRewardEtb = v.toDoubleOrNull() ?: draft.referralRewardEtb) },
                        label = { Text("Referral Reward (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Maintenance Mode")
                        Switch(checked = draft.maintenanceMode, onCheckedChange = { draft = draft.copy(maintenanceMode = it) })
                    }
                    Button(
                        onClick = { onSaveSettings(draft) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    ) { Text("Save Settings") }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = CyanPulse)
                        Text("Broadcast Notification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title (EN)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = annTitleAm, onValueChange = { annTitleAm = it }, label = { Text("Title (AM)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = annMsg, onValueChange = { annMsg = it }, label = { Text("Message (EN)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = annMsgAm, onValueChange = { annMsgAm = it }, label = { Text("Message (AM)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSendAnnouncement(annTitle, annTitleAm, annMsg, annMsgAm) {
                                annTitle = ""; annTitleAm = ""; annMsg = ""; annMsgAm = ""
                            }
                        },
                        enabled = !isBusy && annTitle.isNotBlank() && annMsg.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Send Announcement") }
                }
            }
        }

        if (tickets.isNotEmpty()) {
            item { Text("Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(tickets, key = { it.id }) { ticket ->
                var replyText by remember(ticket.id) { mutableStateOf(ticket.adminReply.orEmpty()) }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ticket.subject} (${ticket.userEmail})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(ticket.status)
                        }
                        Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onReplyTicket(ticket, "In Progress", replyText) {} }, enabled = !isBusy) { Text("In Progress") }
                            Button(onClick = { onReplyTicket(ticket, "Resolved", replyText) {} }, enabled = !isBusy) { Text("Resolve") }
                        }
                    }
                }
            }
        }

        item { Text("Admin Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(auditLogs.take(40), key = { it.id }) { log ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = CyanPulse)
                        Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${log.adminEmail} • ${log.targetType}:${log.targetId}", style = MaterialTheme.typography.labelSmall)
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
