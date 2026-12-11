package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminAllowlistEntry
import com.example.data.model.AppSettings
import com.example.data.model.AuditLogEntry
import com.example.data.model.DepositRequest
import com.example.data.model.ReferralRecord
import com.example.data.model.ServiceOrder
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.SupportTicket
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.AdminRepository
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

class AdminViewModel(
    private val adminRepository: AdminRepository,
    val currentAdminUid: String,
) : ViewModel() {

    private fun <T> Flow<T>.toAdminState(tag: String, fallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "$tag error", root)
                emit(UiState.Error(root.localizedMessage ?: fallback))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allUsers: StateFlow<UiState<List<UserProfile>>> =
        adminRepository.observeAllUsers().toAdminState("AdminUsers", "Failed to load users")

    val allOrders: StateFlow<UiState<List<ServiceOrder>>> =
        adminRepository.observeAllOrders().toAdminState("AdminOrders", "Failed to load orders")

    val allDeposits: StateFlow<UiState<List<DepositRequest>>> =
        adminRepository.observeAllDeposits().toAdminState("AdminDeposits", "Failed to load deposits")

    val allTransactions: StateFlow<UiState<List<WalletTransaction>>> =
        adminRepository.observeAllTransactions().toAdminState("AdminTx", "Failed to load transactions")

    val auditLogs: StateFlow<UiState<List<AuditLogEntry>>> =
        adminRepository.observeAllAuditLogs().toAdminState("AdminAudit", "Failed to load audit logs")

    val allTickets: StateFlow<UiState<List<SupportTicket>>> =
        adminRepository.observeAllSupportTickets().toAdminState("AdminTickets", "Failed to load support tickets")

    val allReferrals: StateFlow<UiState<List<ReferralRecord>>> =
        adminRepository.observeAllReferrals().toAdminState("AdminReferrals", "Failed to load referrals")

    val adminsList: StateFlow<UiState<List<AdminAllowlistEntry>>> =
        adminRepository.observeAllAdmins().toAdminState("AdminAllowlist", "Failed to load admins")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun seedDefaults() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.seedDefaultCatalogIfEmpty()
            _isBusy.value = false
            res.onSuccess { seeded ->
                _events.emit(if (seeded) "Default platforms & settings seeded" else "Catalog already populated")
            }.onFailure { _events.emit(it.localizedMessage ?: "Failed to seed defaults") }
        }
    }

    fun toggleUserStatus(user: UserProfile) {
        val next = if (user.status == "active") "suspended" else "active"
        runAction("User ${user.email} set to $next") {
            adminRepository.toggleUserStatus(user.userId, next)
        }
    }

    fun toggleUserAdminRole(user: UserProfile, makeAdmin: Boolean) {
        runAction("Updated admin access for ${user.email}") {
            adminRepository.setUserAdminRole(user, makeAdmin)
        }
    }

    fun savePlatform(platform: SocialPlatform, onDone: () -> Unit = {}) {
        runAction("Platform ${platform.name} saved", onDone) {
            adminRepository.savePlatform(platform)
        }
    }

    fun saveService(service: SocialService, onDone: () -> Unit = {}) {
        runAction("Service ${service.title} saved", onDone) {
            adminRepository.saveService(service)
        }
    }

    fun deleteService(service: SocialService) {
        runAction("Deleted ${service.title}") {
            adminRepository.deleteService(service.id, service.title)
        }
    }

    fun updateOrderStatus(
        order: ServiceOrder,
        newStatus: String,
        adminNotes: String,
        processRefund: Boolean,
        onDone: () -> Unit = {},
    ) {
        runAction("Order ${order.orderNumber} updated to $newStatus", onDone) {
            adminRepository.updateOrderStatus(order, newStatus, adminNotes, processRefund)
        }
    }

    fun reviewDeposit(
        deposit: DepositRequest,
        approve: Boolean,
        adminNote: String,
        onDone: () -> Unit = {},
    ) {
        runAction(if (approve) "Deposit approved & wallet credited" else "Deposit rejected", onDone) {
            adminRepository.reviewDeposit(deposit, approve, adminNote)
        }
    }

    fun approveReferralReward(referral: ReferralRecord, rewardAmountEtb: Double) {
        runAction("Referral reward credited ($rewardAmountEtb ETB)") {
            adminRepository.approveReferralReward(referral, rewardAmountEtb)
        }
    }

    fun saveSettings(settings: AppSettings) {
        runAction("Application & payment settings saved") {
            adminRepository.updateSettings(settings)
        }
    }

    fun sendAnnouncement(title: String, titleAm: String, message: String, messageAm: String, onDone: () -> Unit = {}) {
        runAction("Announcement sent to all users", onDone) {
            adminRepository.sendAnnouncement(title, titleAm, message, messageAm)
        }
    }

    fun replySupportTicket(ticket: SupportTicket, newStatus: String, reply: String, onDone: () -> Unit = {}) {
        runAction("Ticket updated to $newStatus", onDone) {
            adminRepository.replySupportTicket(ticket, newStatus, reply)
        }
    }

    private fun runAction(
        successMessage: String,
        onDone: () -> Unit = {},
        block: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _events.emit(successMessage)
                onDone()
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Admin action failed")
            }
        }
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
