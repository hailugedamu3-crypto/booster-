package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val language: String = "en",
    val themeMode: String = "dark",
    val role: String = "user",
    val status: String = "active",
    val referralCode: String = "",
    val referredBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminAllowlistEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SocialPlatform(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val descriptionAm: String = "",
    val brandColorHex: String = "#6366F1",
    val iconKey: String = "public",
    val logoUrl: String? = null,
    val enabled: Boolean = true,
    val sortOrder: Long = 0L,
    val officialApiStatus: String = "authorized_provider",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SocialService(
    @DocumentId val id: String = "",
    val platformId: String = "",
    val platformName: String = "",
    val category: String = "",
    val title: String = "",
    val titleAm: String = "",
    val description: String = "",
    val descriptionAm: String = "",
    val fulfillmentMethod: String = "authorized_api",
    val officialRechargeUrl: String? = null,
    val pricePer1000Etb: Double = 0.0,
    val minQuantity: Long = 100L,
    val maxQuantity: Long = 10000L,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availableBalanceEtb: Double = 0.0,
    val totalDepositedEtb: Double = 0.0,
    val totalSpentEtb: Double = 0.0,
    val currency: String = "ETB",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServiceOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val platformId: String = "",
    val platformName: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val category: String = "",
    val fulfillmentMethod: String = "",
    val targetUrl: String = "",
    val quantity: Long = 0L,
    val unitPricePer1000Etb: Double = 0.0,
    val totalPriceEtb: Double = 0.0,
    val status: String = "Pending",
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "deposit",
    val amountEtb: Double = 0.0,
    val balanceAfterEtb: Double = 0.0,
    val status: String = "Completed",
    val referenceId: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val provider: String = "Telebirr",
    val providerAccountName: String = "",
    val providerAccountNumber: String = "",
    val amountEtb: Double = 0.0,
    val transactionRef: String = "",
    val receiptNote: String? = null,
    val receiptImageBase64: String? = null,
    val status: String = "Pending verification",
    val adminNote: String? = null,
    val reviewedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val titleAm: String = "",
    val message: String = "",
    val messageAm: String = "",
    val type: String = "system",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referredUid: String = "",
    val referredEmail: String = "",
    val referralCode: String = "",
    val rewardAmountEtb: Double = 0.0,
    val status: String = "Pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val appName: String = "BOOSTORA",
    val tagline: String = "ONE PLATFORM. ALL SOCIALS.",
    val logoUrl: String? = null,
    val announcementEn: String = "Welcome to BOOSTORA — Authorized social media growth & recharge hub.",
    val announcementAm: String = "እንኳን ወደ ቡስቶራ በደህና መጡ — የተፈቀደ የማህበራዊ ሚዲያ አገልግሎት መድረክ።",
    val telebirrName: String = "Boostora Digital Services",
    val telebirrNumber: String = "+251 911 000 000",
    val telebirrInstructions: String = "Send exact ETB amount via Telebirr SuperApp, then submit the transaction reference and receipt screenshot.",
    val cbeAccountName: String = "Boostora Digital Services PLC",
    val cbeAccountNumber: String = "1000000000000",
    val cbeBranch: String = "Addis Ababa Main Branch",
    val cbeInstructions: String = "Transfer via CBE Birr or Mobile Banking and enter your FT reference number below.",
    val otherProviderName: String = "Bank of Abyssinia (Apollo)",
    val otherProviderAccount: String = "Configured by Admin",
    val otherProviderInstructions: String = "Transfer to the listed account and upload your transfer confirmation.",
    val referralRewardEtb: Double = 25.0,
    val currencyCode: String = "ETB",
    val maintenanceMode: Boolean = false,
    val supportEmail: String = "support@boostora.et",
    val supportTelegram: String = "@BoostoraSupport",
    val supportPhone: String = "+251 911 000 000",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val orderId: String? = null,
    val subject: String = "",
    val message: String = "",
    val status: String = "Open",
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    AM("am", "አማርኛ");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class AppThemeMode(val code: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromCode(raw: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: DARK
    }
}

enum class OrderStatus(val value: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    REFUNDED("Refunded"),
    FAILED("Failed");

    companion object {
        fun fromValue(raw: String?): OrderStatus =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class FulfillmentMethod(val key: String) {
    AUTHORIZED_API("authorized_api"),
    MANUAL_VERIFIED("manual_verified"),
    OFFICIAL_LINK("official_link"),
    UNAVAILABLE("unavailable");

    companion object {
        fun fromKey(raw: String?): FulfillmentMethod =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MANUAL_VERIFIED
    }
}
