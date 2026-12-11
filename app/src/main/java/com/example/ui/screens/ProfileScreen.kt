package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeMode
import com.example.data.model.ReferralRecord
import com.example.data.model.SupportTicket
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.CatalogDefaults
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.BoostoraStrings
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    strings: BoostoraStrings,
    language: AppLanguage,
    themeMode: AppThemeMode,
    profileState: UiState<UserProfile?>,
    referralsState: UiState<List<ReferralRecord>>,
    ticketsState: UiState<List<SupportTicket>>,
    settings: AppSettings,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSavePreferences: (displayName: String, username: String, lang: String, theme: String) -> Unit,
    onApplyReferralCode: (String, () -> Unit) -> Unit,
    onSubmitSupportTicket: (String?, String, String, () -> Unit) -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profile = (profileState as? UiState.Success)?.data
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val currency = settings.currencyCode.ifBlank { "ETB" }

    var displayNameInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf(language) }
    var selectedTheme by remember { mutableStateOf(themeMode) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayNameInput = profile.displayName
            usernameInput = profile.username
            selectedLang = AppLanguage.fromCode(profile.language)
            selectedTheme = AppThemeMode.fromCode(profile.themeMode)
        }
    }

    var referralCodeInput by remember { mutableStateOf("") }
    var showTicketSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = strings.navProfile,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile.photoUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Surface(
                            modifier = Modifier.size(62.dp),
                            shape = CircleShape,
                            color = ElectricViolet.copy(alpha = 0.18f),
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = "Profile placeholder",
                                tint = ElectricViolet,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(profile?.displayName?.ifBlank { "Boostora Member" } ?: "Boostora Member", style = MaterialTheme.typography.titleLarge)
                        Text("@${profile?.username ?: "user"}", style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                        Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(profile?.status ?: "active")
                }
            }
        }

        // Hidden Admin Entry: ONLY visible when server-verified admin status is true!
        if (isAdmin) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminConsole)
                        .testTag("hidden_admin_console_button"),
                    shape = RoundedCornerShape(18.dp),
                    color = ElectricViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CyanPulse)
                            Column {
                                Text(strings.adminConsole, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Server-verified administrator controls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusPill("Verified")
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.accountSettings, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = displayNameInput,
                        onValueChange = { displayNameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )

                    Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = { selectedLang = lang },
                                label = { Text(lang.label) },
                            )
                        }
                    }

                    Text(strings.themeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppThemeMode.DARK to strings.darkMode,
                            AppThemeMode.LIGHT to strings.lightMode,
                            AppThemeMode.SYSTEM to strings.systemMode,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = selectedTheme == mode,
                                onClick = { selectedTheme = mode },
                                label = { Text(label) },
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSavePreferences(
                                displayNameInput,
                                usernameInput,
                                selectedLang.code,
                                selectedTheme.code,
                            )
                        },
                        enabled = !isBusy && displayNameInput.isNotBlank() && usernameInput.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_preferences_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    ) {
                        Text(strings.saveSettings)
                    }
                }
            }
        }

        item {
            val myCode = profile?.referralCode.orEmpty()
            val creditedTotal = referrals.filter { it.status == "Credited" }.sumOf { it.rewardAmountEtb }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CyanPulse)
                        Text(strings.referralProgram, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Earn ${formatEtb(settings.referralRewardEtb, currency)} per verified friend referral.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (myCode.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(strings.yourReferralCode, style = MaterialTheme.typography.labelSmall)
                                    Text(myCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CyanPulse)
                                }
                                Row {
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(myCode))
                                        onShowMessage("Referral code copied")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyCode)
                                    }
                                    IconButton(onClick = {
                                        val shareText = "Join BOOSTORA with my referral code $myCode: https://boostora.et/ref/$myCode"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, "Share Referral")) }
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share referral link")
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Referred Users: ${referrals.size}", style = MaterialTheme.typography.bodySmall)
                        Text("Earned: ${formatEtb(creditedTotal, currency)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess, fontWeight = FontWeight.SemiBold)
                    }

                    if (profile?.referredBy.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = referralCodeInput,
                                onValueChange = { referralCodeInput = it.uppercase() },
                                label = { Text(strings.applyReferralCode) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Button(
                                onClick = {
                                    onApplyReferralCode(referralCodeInput) { referralCodeInput = "" }
                                },
                                enabled = !isBusy && referralCodeInput.trim().length >= 4,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Apply")
                            }
                        }
                    } else {
                        Text("Referred by code: ${profile.referredBy}", style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                    }

                    if (referrals.isNotEmpty()) {
                        HorizontalDivider()
                        Text(strings.referralHistory, style = MaterialTheme.typography.labelLarge)
                        referrals.take(5).forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(rec.referredEmail, style = MaterialTheme.typography.bodySmall)
                                StatusPill(rec.status)
                            }
                        }
                    }
                }
            }
        }

        item {
            val faqs = if (language == AppLanguage.AM) CatalogDefaults.faqsAm else CatalogDefaults.faqsEn
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ElectricViolet)
                        Text(strings.helpCenter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Email: ${settings.supportEmail} • Telegram: ${settings.supportTelegram} • Phone: ${settings.supportPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Button(
                        onClick = { showTicketSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_support_ticket_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(strings.submitTicket)
                    }

                    Text(strings.faqTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    faqs.forEach { (question, answer) ->
                        var expanded by remember { mutableStateOf(false) }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(question, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                    )
                                }
                                if (expanded) {
                                    Text(answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (tickets.isNotEmpty()) {
                        HorizontalDivider()
                        Text(strings.supportTickets, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        tickets.forEach { ticket ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(ticket.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(ticket.status)
                                    }
                                    Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!ticket.adminReply.isNullOrBlank()) {
                                        Text("Support Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                                    }
                                    Text(formatTimestamp(ticket.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showTicketSheet) {
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showTicketSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.submitTicket, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("How can we help?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                )
                Button(
                    onClick = {
                        onSubmitSupportTicket(null, subject, message) {
                            showTicketSheet = false
                        }
                    },
                    enabled = !isBusy && subject.trim().length >= 2 && message.trim().length >= 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(strings.submit)
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
