package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.UiState
import com.example.data.remote.AdminRepository
import com.example.data.remote.BoostoraRepository
import com.example.ui.auth.signOutUser
import com.example.ui.i18n.rememberStrings
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.BoostoraTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.BoostoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoostoraRootApp()
        }
    }
}

private enum class BoostoraTab(
    val route: String,
    val icon: ImageVector,
) {
    HOME("home", Icons.Rounded.Home),
    SERVICES("services", Icons.Rounded.GridView),
    ORDERS("orders", Icons.AutoMirrored.Rounded.ReceiptLong),
    WALLET("wallet", Icons.Rounded.AccountBalanceWallet),
    PROFILE("profile", Icons.Rounded.Person),
}

private fun FirebaseAuth.authUserFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun BoostoraRootApp() {
    val authFlow = remember { Firebase.auth.authUserFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var preAuthLanguageCode by rememberSaveable { mutableStateOf(AppLanguage.EN.code) }
    val preAuthLanguage = AppLanguage.fromCode(preAuthLanguageCode)

    val activeUser = currentUser
    if (activeUser == null) {
        BoostoraTheme(darkTheme = true) {
            AuthScreen(
                selectedLanguage = preAuthLanguage,
                onLanguageChange = { preAuthLanguageCode = it.code },
                onAuthSuccess = {},
            )
        }
    } else {
        key(activeUser.uid) {
            AuthenticatedBoostoraShell(
                user = activeUser,
                initialLanguage = preAuthLanguage,
            )
        }
    }
}

@Composable
private fun AuthenticatedBoostoraShell(
    user: FirebaseUser,
    initialLanguage: AppLanguage,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val boostoraViewModel: BoostoraViewModel = viewModel(
        key = "boostora_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                BoostoraViewModel(
                    repository = BoostoraRepository(db = db),
                    adminRepository = AdminRepository(db = db),
                    currentUserId = user.uid,
                    currentUserEmail = user.email ?: "",
                )
            }
        },
    )

    val isAdmin by boostoraViewModel.isAdmin.collectAsStateWithLifecycle()
    val profileState by boostoraViewModel.userProfile.collectAsStateWithLifecycle()
    val walletState by boostoraViewModel.wallet.collectAsStateWithLifecycle()
    val platformsState by boostoraViewModel.platforms.collectAsStateWithLifecycle()
    val servicesState by boostoraViewModel.services.collectAsStateWithLifecycle()
    val settings by boostoraViewModel.settings.collectAsStateWithLifecycle()
    val ordersState by boostoraViewModel.orders.collectAsStateWithLifecycle()
    val transactionsState by boostoraViewModel.transactions.collectAsStateWithLifecycle()
    val depositsState by boostoraViewModel.deposits.collectAsStateWithLifecycle()
    val notificationsState by boostoraViewModel.notifications.collectAsStateWithLifecycle()
    val referralsState by boostoraViewModel.referrals.collectAsStateWithLifecycle()
    val ticketsState by boostoraViewModel.supportTickets.collectAsStateWithLifecycle()
    val isBusy by boostoraViewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val language = profile?.language?.let { AppLanguage.fromCode(it) } ?: initialLanguage
    val themeMode = profile?.themeMode?.let { AppThemeMode.fromCode(it) } ?: AppThemeMode.DARK
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val strings = rememberStrings(language)

    var selectedTab by rememberSaveable { mutableStateOf(BoostoraTab.HOME) }
    var selectedPlatformId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAdminDashboard by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(boostoraViewModel) {
        boostoraViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(isAdmin) {
        if (!isAdmin && showAdminDashboard) {
            showAdminDashboard = false
        }
    }

    BoostoraTheme(darkTheme = useDarkTheme) {
        if (isAdmin && showAdminDashboard) {
            val adminViewModel: AdminViewModel = viewModel(
                key = "admin_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = this[APPLICATION_KEY] as Application
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        AdminViewModel(
                            adminRepository = AdminRepository(db = db),
                            currentAdminUid = user.uid,
                        )
                    }
                },
            )
            val platformsList = (platformsState as? UiState.Success)?.data.orEmpty()
            val servicesList = (servicesState as? UiState.Success)?.data.orEmpty()
            AdminDashboardScreen(
                adminViewModel = adminViewModel,
                platforms = platformsList,
                services = servicesList,
                settings = settings,
                onBack = { showAdminDashboard = false },
            )
        } else {
            if (selectedTab != BoostoraTab.HOME) {
                BackHandler { selectedTab = BoostoraTab.HOME }
            }

            fun labelFor(tab: BoostoraTab): String = when (tab) {
                BoostoraTab.HOME -> strings.navHome
                BoostoraTab.SERVICES -> strings.navServices
                BoostoraTab.ORDERS -> strings.navOrders
                BoostoraTab.WALLET -> strings.navWallet
                BoostoraTab.PROFILE -> strings.navProfile
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideLayout = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!isWideLayout) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                BoostoraTab.entries.forEach { tab ->
                                    val label = labelFor(tab)
                                    NavigationBarItem(
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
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
                        if (isWideLayout) {
                            NavigationRail(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                BoostoraTab.entries.forEach { tab ->
                                    val label = labelFor(tab)
                                    NavigationRailItem(
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (selectedTab) {
                                BoostoraTab.HOME -> HomeScreen(
                                    strings = strings,
                                    language = language,
                                    profileState = profileState,
                                    walletState = walletState,
                                    ordersState = ordersState,
                                    platformsState = platformsState,
                                    servicesState = servicesState,
                                    transactionsState = transactionsState,
                                    notificationsState = notificationsState,
                                    settings = settings,
                                    onOpenPlatformServices = { platformId ->
                                        selectedPlatformId = platformId
                                        selectedTab = BoostoraTab.SERVICES
                                    },
                                    onNavigateToServices = { selectedTab = BoostoraTab.SERVICES },
                                    onNavigateToWallet = { selectedTab = BoostoraTab.WALLET },
                                    onNavigateToOrders = { selectedTab = BoostoraTab.ORDERS },
                                    onNavigateToProfileSupport = { selectedTab = BoostoraTab.PROFILE },
                                    onMarkNotificationRead = { boostoraViewModel.markNotificationRead(it) },
                                )

                                BoostoraTab.SERVICES -> ServicesScreen(
                                    strings = strings,
                                    language = language,
                                    platformsState = platformsState,
                                    servicesState = servicesState,
                                    walletState = walletState,
                                    settings = settings,
                                    initialSelectedPlatformId = selectedPlatformId,
                                    isBusy = isBusy,
                                    onPlatformSelected = { selectedPlatformId = it },
                                    onPlaceOrder = { platform, service, targetUrl, qty, onSuccess ->
                                        boostoraViewModel.placeOrder(
                                            platform = platform,
                                            service = service,
                                            targetUrl = targetUrl,
                                            quantity = qty,
                                            onSuccess = { _ -> onSuccess() },
                                        )
                                    },
                                )

                                BoostoraTab.ORDERS -> OrdersScreen(
                                    strings = strings,
                                    ordersState = ordersState,
                                    transactionsState = transactionsState,
                                    settings = settings,
                                    isBusy = isBusy,
                                    onSubmitSupportTicket = { orderId, subject, message, onDone ->
                                        boostoraViewModel.submitSupportTicket(orderId, subject, message, onDone)
                                    },
                                )

                                BoostoraTab.WALLET -> WalletScreen(
                                    strings = strings,
                                    profileState = profileState,
                                    walletState = walletState,
                                    transactionsState = transactionsState,
                                    depositsState = depositsState,
                                    settings = settings,
                                    isBusy = isBusy,
                                    onSubmitDeposit = { userName, provider, acctName, acctNum, amount, ref, note, base64, onDone ->
                                        boostoraViewModel.submitDeposit(
                                            userName = userName,
                                            provider = provider,
                                            accountName = acctName,
                                            accountNumber = acctNum,
                                            amountEtb = amount,
                                            transactionRef = ref,
                                            receiptNote = note,
                                            receiptImageBase64 = base64,
                                            onSuccess = onDone,
                                        )
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )

                                BoostoraTab.PROFILE -> ProfileScreen(
                                    strings = strings,
                                    language = language,
                                    themeMode = themeMode,
                                    profileState = profileState,
                                    referralsState = referralsState,
                                    ticketsState = ticketsState,
                                    settings = settings,
                                    isAdmin = isAdmin,
                                    isBusy = isBusy,
                                    onSavePreferences = { name, username, lang, theme ->
                                        boostoraViewModel.updatePreferences(name, username, lang, theme)
                                    },
                                    onApplyReferralCode = { code, onDone ->
                                        boostoraViewModel.applyReferralCode(code, onDone)
                                    },
                                    onSubmitSupportTicket = { orderId, subject, message, onDone ->
                                        boostoraViewModel.submitSupportTicket(orderId, subject, message, onDone)
                                    },
                                    onOpenAdminConsole = {
                                        if (isAdmin) {
                                            showAdminDashboard = true
                                        }
                                    },
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                        )
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
