package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.UiState
import com.example.data.model.Wallet
import com.example.data.remote.CatalogDefaults
import com.example.ui.components.PlatformAvatarBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.i18n.BoostoraStrings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    strings: BoostoraStrings,
    language: AppLanguage,
    platformsState: UiState<List<SocialPlatform>>,
    servicesState: UiState<List<SocialService>>,
    walletState: UiState<Wallet>,
    settings: AppSettings,
    initialSelectedPlatformId: String?,
    isBusy: Boolean,
    onPlatformSelected: (String?) -> Unit,
    onPlaceOrder: (SocialPlatform, SocialService, String, Long, () -> Unit) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val platforms = (platformsState as? UiState.Success)?.data.orEmpty().filter { it.enabled }
    val allServices = (servicesState as? UiState.Success)?.data.orEmpty()
    val wallet = (walletState as? UiState.Success)?.data ?: Wallet()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeServiceForOrder by remember { mutableStateOf<SocialService?>(null) }

    val filteredServices = remember(allServices, initialSelectedPlatformId, selectedCategory, searchQuery, platforms) {
        val enabledPlatformIds = platforms.map { it.id }.toSet()
        allServices.filter { svc ->
            (enabledPlatformIds.isEmpty() || svc.platformId in enabledPlatformIds) &&
                (initialSelectedPlatformId == null || svc.platformId == initialSelectedPlatformId) &&
                (selectedCategory == "All" || svc.category.equals(selectedCategory, ignoreCase = true)) &&
                (searchQuery.isBlank() ||
                    svc.title.contains(searchQuery, ignoreCase = true) ||
                    svc.platformName.contains(searchQuery, ignoreCase = true) ||
                    svc.category.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = strings.navServices,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_search_input"),
                placeholder = { Text(strings.searchServicesHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = initialSelectedPlatformId == null,
                        onClick = { onPlatformSelected(null) },
                        label = { Text(strings.allPlatforms) },
                    )
                }
                items(platforms, key = { it.id }) { plat ->
                    FilterChip(
                        selected = initialSelectedPlatformId == plat.id,
                        onClick = {
                            onPlatformSelected(if (initialSelectedPlatformId == plat.id) null else plat.id)
                        },
                        label = { Text(plat.name) },
                    )
                }
            }
        }

        if (initialSelectedPlatformId != null) {
            val activePlatform = platforms.firstOrNull { it.id == initialSelectedPlatformId }
            if (activePlatform != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlatformAvatarBadge(
                                name = activePlatform.name,
                                iconKey = activePlatform.iconKey,
                                brandColorHex = activePlatform.brandColorHex,
                                logoUrl = activePlatform.logoUrl,
                                size = 50.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(activePlatform.name, style = MaterialTheme.typography.titleMedium)
                                    StatusPill(activePlatform.officialApiStatus.replace("authorized_provider", "authorized_api").replace("manual_fulfillment", "manual_verified"))
                                }
                                Text(
                                    text = if (language == AppLanguage.AM) activePlatform.descriptionAm else activePlatform.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CatalogDefaults.serviceCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }
        }

        if (filteredServices.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        text = if (allServices.isEmpty()) "No services published yet. Contact administrator." else "No matching services for this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filteredServices, key = { it.id }) { svc ->
                val plat = platforms.firstOrNull { it.id == svc.platformId }
                val currency = settings.currencyCode.ifBlank { "ETB" }
                val isUnavailable = !svc.enabled || svc.fulfillmentMethod == "unavailable"
                val isOfficialLink = svc.fulfillmentMethod == "official_link"

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_card_${svc.id}"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                PlatformAvatarBadge(
                                    name = svc.platformName,
                                    iconKey = plat?.iconKey ?: svc.platformId,
                                    brandColorHex = plat?.brandColorHex ?: "#8B5CF6",
                                    logoUrl = plat?.logoUrl,
                                    size = 38.dp,
                                )
                                Column {
                                    Text(
                                        text = "${svc.platformName} • ${svc.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanPulse,
                                    )
                                    Text(
                                        text = if (language == AppLanguage.AM) svc.titleAm else svc.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(if (isUnavailable) "unavailable" else svc.fulfillmentMethod)
                        }

                        Text(
                            text = if (language == AppLanguage.AM) svc.descriptionAm else svc.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isOfficialLink) {
                                Text(
                                    text = "Direct Official Platform Checkout",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanPulse,
                                )
                            } else if (!isUnavailable) {
                                Column {
                                    Text(
                                        text = "${formatEtb(svc.pricePer1000Etb, currency)} / 1,000",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Min ${svc.minQuantity} • Max ${svc.maxQuantity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                Text(
                                    text = strings.serviceUnavailable,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralError,
                                )
                            }

                            when {
                                isUnavailable -> {
                                    OutlinedButton(onClick = {}, enabled = false, shape = RoundedCornerShape(12.dp)) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Unavailable")
                                    }
                                }
                                isOfficialLink -> {
                                    Button(
                                        onClick = {
                                            val url = svc.officialRechargeUrl
                                            if (!url.isNullOrBlank()) {
                                                runCatching { uriHandler.openUri(url) }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Official Link", color = MaterialTheme.colorScheme.onSecondary)
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { activeServiceForOrder = svc },
                                        enabled = !settings.maintenanceMode,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        modifier = Modifier.testTag("order_service_${svc.id}"),
                                    ) {
                                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.placeOrder)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    activeServiceForOrder?.let { svc ->
        val plat = platforms.firstOrNull { it.id == svc.platformId }
            ?: SocialPlatform(id = svc.platformId, name = svc.platformName)
        OrderPlacementSheet(
            strings = strings,
            language = language,
            platform = plat,
            service = svc,
            wallet = wallet,
            currency = settings.currencyCode.ifBlank { "ETB" },
            isBusy = isBusy,
            onDismiss = { activeServiceForOrder = null },
            onConfirm = { url, qty ->
                onPlaceOrder(plat, svc, url, qty) {
                    activeServiceForOrder = null
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderPlacementSheet(
    strings: BoostoraStrings,
    language: AppLanguage,
    platform: SocialPlatform,
    service: SocialService,
    wallet: Wallet,
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit,
) {
    var targetUrl by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf(service.minQuantity.toString()) }

    val qty = quantityText.toLongOrNull()?.coerceIn(service.minQuantity, service.maxQuantity) ?: service.minQuantity
    val calculatedPrice = ((qty.toDouble() / 1000.0) * service.pricePer1000Etb * 100.0).roundToInt() / 100.0
    val safePrice = calculatedPrice.coerceAtLeast(0.01)
    val hasEnoughBalance = wallet.availableBalanceEtb >= safePrice
    val urlLooksValid = targetUrl.trim().length >= 4 && !targetUrl.contains("password", ignoreCase = true)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (language == AppLanguage.AM) service.titleAm else service.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (language == AppLanguage.AM) service.descriptionAm else service.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyanPulse.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.3f)),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(16.dp))
                    Text(strings.noPasswordReminder, style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedTextField(
                value = targetUrl,
                onValueChange = { targetUrl = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_target_url_input"),
                label = { Text(strings.targetUrlLabel) },
                placeholder = { Text(strings.targetUrlPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = quantityText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() }) quantityText = input
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_quantity_input"),
                label = { Text("${strings.quantityLabel} (${service.minQuantity} - ${service.maxQuantity})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            if (service.maxQuantity > service.minQuantity) {
                Slider(
                    value = qty.toFloat(),
                    onValueChange = { quantityText = it.roundToInt().toString() },
                    valueRange = service.minQuantity.toFloat()..service.maxQuantity.toFloat(),
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.estimatedTotal, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = formatEtb(safePrice, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricViolet,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.walletBalance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatEtb(wallet.availableBalanceEtb, currency),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasEnoughBalance) CyanPulse else CoralError,
                        )
                    }
                }
            }

            if (!hasEnoughBalance) {
                Text(
                    text = "Insufficient wallet balance. Deposit ETB in Wallet first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralError,
                )
            }

            Button(
                onClick = { onConfirm(targetUrl.trim(), qty) },
                enabled = !isBusy && urlLooksValid && hasEnoughBalance,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_order_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(strings.confirmOrder)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
