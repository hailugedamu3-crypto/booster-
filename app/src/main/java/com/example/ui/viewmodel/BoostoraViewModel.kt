package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.DepositRequest
import com.example.data.model.ReferralRecord
import com.example.data.model.ServiceOrder
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.SupportTicket
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.data.remote.AdminRepository
import com.example.data.remote.BoostoraRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BoostoraViewModel(
    private val repository: BoostoraRepository,
    private val adminRepository: AdminRepository,
    val currentUserId: String,
    val currentUserEmail: String,
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("UserProfile", "Failed to load profile")

    val wallet: StateFlow<UiState<Wallet>> =
        repository.observeWallet(currentUserId).toUiStateFlow("Wallet", "Failed to load wallet")

    val platforms: StateFlow<UiState<List<SocialPlatform>>> =
        repository.observePlatforms().toUiStateFlow("Platforms", "Failed to load platforms")

    val services: StateFlow<UiState<List<SocialService>>> =
        repository.observeServices().toUiStateFlow("Services", "Failed to load services")

    val settings: StateFlow<AppSettings> =
        repository.observeSettings()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val orders: StateFlow<UiState<List<ServiceOrder>>> =
        repository.observeUserOrders(currentUserId).toUiStateFlow("Orders", "Failed to load orders")

    val transactions: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeUserTransactions(currentUserId).toUiStateFlow("Transactions", "Failed to load transactions")

    val deposits: StateFlow<UiState<List<DepositRequest>>> =
        repository.observeUserDeposits(currentUserId).toUiStateFlow("Deposits", "Failed to load deposits")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeUserNotifications(currentUserId).toUiStateFlow("Notifications", "Failed to load notifications")

    val referrals: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeUserReferrals(currentUserId).toUiStateFlow("Referrals", "Failed to load referrals")

    val supportTickets: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeUserSupportTickets(currentUserId).toUiStateFlow("Support", "Failed to load support tickets")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                val initResult = repository.ensureUserInitialized(user)
                if (initResult.getOrDefault(false)) {
                    adminRepository.seedDefaultCatalogIfEmpty()
                }
            }
        }
    }

    fun placeOrder(
        platform: SocialPlatform,
        service: SocialService,
        targetUrl: String,
        quantity: Long,
        onSuccess: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeOrder(
                uid = currentUserId,
                userEmail = currentUserEmail,
                platform = platform,
                service = service,
                targetUrl = targetUrl,
                quantity = quantity,
            )
            _isBusy.value = false
            result.onSuccess { orderNumber ->
                _events.emit("Order $orderNumber submitted")
                onSuccess(orderNumber)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to submit order")
            }
        }
    }

    fun submitDeposit(
        userName: String,
        provider: String,
        accountName: String,
        accountNumber: String,
        amountEtb: Double,
        transactionRef: String,
        receiptNote: String?,
        receiptImageBase64: String?,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitDeposit(
                uid = currentUserId,
                userEmail = currentUserEmail,
                userName = userName,
                provider = provider,
                providerAccountName = accountName,
                providerAccountNumber = accountNumber,
                amountEtb = amountEtb,
                transactionRef = transactionRef,
                receiptNote = receiptNote,
                receiptImageBase64 = receiptImageBase64,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.emit("Deposit submitted for admin verification")
                onSuccess()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to submit deposit")
            }
        }
    }

    fun updatePreferences(
        displayName: String,
        username: String,
        language: String,
        themeMode: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfilePreferences(
                uid = currentUserId,
                displayName = displayName,
                username = username,
                language = language,
                themeMode = themeMode,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.emit("Preferences saved")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to save preferences")
            }
        }
    }

    fun applyReferralCode(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.applyReferralCode(currentUserId, currentUserEmail, code)
            _isBusy.value = false
            result.onSuccess {
                _events.emit("Referral code applied and awaiting verification")
                onSuccess()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Unable to apply referral code")
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun submitSupportTicket(
        orderId: String?,
        subject: String,
        message: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitSupportTicket(
                uid = currentUserId,
                userEmail = currentUserEmail,
                orderId = orderId,
                subject = subject,
                message = message,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.emit("Support ticket submitted")
                onSuccess()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to submit ticket")
            }
        }
    }

    private companion object {
        const val TAG = "BoostoraVM"
    }
}
