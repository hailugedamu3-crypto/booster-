package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.DepositRequest
import com.example.data.model.ReferralRecord
import com.example.data.model.ServiceOrder
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt
import kotlin.random.Random

class BoostoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Boolean> {
        val uid = user.uid
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val walletRef = db.collection("wallets").document(uid)

            val userSnap = userRef.get().await()
            val cleanPrefix = uid.replace(Regex("[^a-zA-Z0-9]"), "").take(8).uppercase().ifBlank { "USER0001" }
            val refCode = "BST_$cleanPrefix"

            if (!userSnap.exists()) {
                val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Boostora User").take(80)
                val baseUsername = displayName.lowercase()
                    .replace(Regex("[^a-z0-9_.]"), "")
                    .ifBlank { "user_${cleanPrefix.take(6).lowercase()}" }
                    .take(36)
                val email = (user.email ?: "user_$uid@boostora.et").take(120)

                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "username" to baseUsername.padEnd(2, '0'),
                    "email" to email,
                    "photoUrl" to user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(600),
                    "language" to "en",
                    "themeMode" to "dark",
                    "role" to "user",
                    "status" to "active",
                    "referralCode" to refCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                userRef.set(userPayload).await()
            }

            val refLookupRef = db.collection("referralCodes").document(refCode)
            val refSnap = refLookupRef.get().await()
            if (!refSnap.exists()) {
                refLookupRef.set(
                    mapOf(
                        "code" to refCode,
                        "referrerUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val walletSnap = walletRef.get().await()
            if (!walletSnap.exists()) {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "availableBalanceEtb" to 0.0,
                        "totalDepositedEtb" to 0.0,
                        "totalSpentEtb" to 0.0,
                        "currency" to "ETB",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val isBootstrapAdmin = user.isEmailVerified &&
                user.email.equals(CatalogDefaults.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

            if (isBootstrapAdmin) {
                val adminRef = db.collection("admins").document(uid)
                val adminSnap = adminRef.get().await()
                if (!adminSnap.exists()) {
                    adminRef.set(
                        mapOf(
                            "uid" to uid,
                            "email" to (user.email ?: CatalogDefaults.BOOTSTRAP_ADMIN_EMAIL),
                            "displayName" to (user.displayName ?: "Boostora Admin").take(80),
                            "addedBy" to "system_bootstrap",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            Result.success(isBootstrapAdmin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeIsAdmin(uid: String): Flow<Boolean> = flow {
        val current = auth.currentUser
        val isBootstrap = current != null &&
            current.uid == uid &&
            current.isEmailVerified &&
            current.email.equals(CatalogDefaults.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
        if (isBootstrap) {
            emit(true)
            return@flow
        }
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(false)
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.GET, "users/$uid")
        )
    }

    fun observeWallet(uid: String): Flow<Wallet> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("wallets").document(uid)
                .snapshots()
                .map {
                    it.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: Wallet(userId = uid)
                }
                .logFirestoreErrors(uid, OperationType.GET, "wallets/$uid")
        )
    }

    fun observePlatforms(): Flow<List<SocialPlatform>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platforms")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialPlatform::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "platforms")
        )
    }

    fun observeServices(): Flow<List<SocialService>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("services")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SocialService> { it.platformName }.thenBy { it.category }.thenBy { it.pricePer1000Etb })
                }
                .logFirestoreErrors(uid, OperationType.LIST, "services")
        )
    }

    fun observeSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("settings").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                }
                .logFirestoreErrors(uid, OperationType.GET, "settings/global")
        )
    }

    fun observeUserOrders(uid: String): Flow<List<ServiceOrder>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "orders")
        )
    }

    fun observeUserTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "transactions")
        )
    }

    fun observeUserDeposits(uid: String): Flow<List<DepositRequest>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("deposits")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "deposits")
        )
    }

    fun observeUserNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val personal = db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val broadcasts = db.collection("notifications")
            .whereEqualTo("userId", "ALL")
            .snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        emitAll(
            combine(personal, broadcasts) { p, b ->
                (p + b)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }.logFirestoreErrors(uid, OperationType.LIST, "notifications")
        )
    }

    fun observeUserReferrals(uid: String): Flow<List<ReferralRecord>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "referrals")
        )
    }

    fun observeUserSupportTickets(uid: String): Flow<List<SupportTicket>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("supportTickets")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "supportTickets")
        )
    }

    suspend fun updateProfilePreferences(
        uid: String,
        displayName: String,
        username: String,
        language: String,
        themeMode: String,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanName = displayName.trim().take(80)
            val cleanUser = username.trim().take(40)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            require(cleanUser.length >= 2) { "Username must be at least 2 characters." }
            require(language in listOf("en", "am"))
            require(themeMode in listOf("dark", "light", "system"))

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUser,
                    "language" to language,
                    "themeMode" to themeMode,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        uid: String,
        userEmail: String,
        platform: SocialPlatform,
        service: SocialService,
        targetUrl: String,
        quantity: Long,
    ): Result<String> {
        val path = "orders"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanUrl = targetUrl.trim()
            require(cleanUrl.length in 4..400) { "Enter a valid public profile or post URL." }
            require(service.enabled && service.fulfillmentMethod != "unavailable") {
                "This service is currently unavailable."
            }
            require(quantity in service.minQuantity..service.maxQuantity) {
                "Quantity must be between ${service.minQuantity} and ${service.maxQuantity}."
            }
            val rawPrice = (quantity.toDouble() / 1000.0) * service.pricePer1000Etb
            val totalPriceEtb = ((rawPrice * 100.0).roundToInt() / 100.0).coerceAtLeast(0.01)

            val userRef = db.collection("users").document(uid)
            val orderRef = db.collection("orders").document()
            val txRef = db.collection("transactions").document()
            val walletRef = db.collection("wallets").document(uid)
            val orderNumber = "BST-${100000 + Random.nextInt(899999)}"

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (userSnap.getString("status") == "suspended") {
                    throw IllegalStateException("Your account is suspended. Please contact Boostora support.")
                }
                val walletSnap = tx.get(walletRef)
                val currentBalance = walletSnap.getDouble("availableBalanceEtb") ?: 0.0
                val currentSpent = walletSnap.getDouble("totalSpentEtb") ?: 0.0
                if (currentBalance < totalPriceEtb) {
                    throw IllegalStateException("Insufficient wallet balance. Please deposit ETB first.")
                }
                val newBalance = ((currentBalance - totalPriceEtb) * 100.0).roundToInt() / 100.0
                val newSpent = ((currentSpent + totalPriceEtb) * 100.0).roundToInt() / 100.0

                tx.update(
                    walletRef,
                    mapOf(
                        "availableBalanceEtb" to newBalance,
                        "totalSpentEtb" to newSpent,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    orderRef,
                    mapOf(
                        "orderNumber" to orderNumber,
                        "userId" to uid,
                        "userEmail" to userEmail.take(120),
                        "platformId" to platform.id,
                        "platformName" to platform.name,
                        "serviceId" to service.id,
                        "serviceTitle" to service.title,
                        "category" to service.category,
                        "fulfillmentMethod" to service.fulfillmentMethod,
                        "targetUrl" to cleanUrl,
                        "quantity" to quantity,
                        "unitPricePer1000Etb" to service.pricePer1000Etb,
                        "totalPriceEtb" to totalPriceEtb,
                        "status" to "Pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "order_deduction",
                        "amountEtb" to -totalPriceEtb,
                        "balanceAfterEtb" to newBalance,
                        "status" to "Completed",
                        "referenceId" to orderRef.id,
                        "description" to "$orderNumber • ${service.title.take(80)}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDeposit(
        uid: String,
        userEmail: String,
        userName: String,
        provider: String,
        providerAccountName: String,
        providerAccountNumber: String,
        amountEtb: Double,
        transactionRef: String,
        receiptNote: String?,
        receiptImageBase64: String?,
    ): Result<Unit> {
        val path = "deposits"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            require(provider in listOf("Telebirr", "CBE", "Other"))
            require(amountEtb > 0.0 && amountEtb <= 500000.0) { "Amount must be between 1 and 500,000 ETB." }
            val cleanRef = transactionRef.trim()
            require(cleanRef.length in 2..80) { "Enter a valid transaction reference." }
            if (receiptImageBase64 != null) {
                require(receiptImageBase64.length <= 195000) { "Receipt image is too large." }
            }

            val docRef = db.collection("deposits").document()
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to userEmail.take(120),
                "userName" to userName.ifBlank { "User" }.take(80),
                "provider" to provider,
                "providerAccountName" to providerAccountName.ifBlank { provider }.take(100),
                "providerAccountNumber" to providerAccountNumber.ifBlank { "-" }.take(60),
                "amountEtb" to amountEtb,
                "transactionRef" to cleanRef,
                "receiptNote" to receiptNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "receiptImageBase64" to receiptImageBase64,
                "status" to "Pending verification",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(
        uid: String,
        userEmail: String,
        rawCode: String,
    ): Result<Unit> {
        val code = rawCode.trim().uppercase()
        val path = "referrals/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            require(code.matches(Regex("^[a-zA-Z0-9_\\-]{4,24}$"))) { "Invalid referral code format." }

            val codeSnap = db.collection("referralCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found."))
            }
            val referrerUid = codeSnap.getString("referrerUid")
                ?: return Result.failure(IllegalStateException("Invalid referral record."))
            if (referrerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot refer yourself."))
            }

            val existingReferral = db.collection("referrals").document(uid).get().await()
            if (existingReferral.exists()) {
                return Result.failure(IllegalStateException("A referral code has already been applied to your account."))
            }

            val batch = db.batch()
            batch.set(
                db.collection("referrals").document(uid),
                mapOf(
                    "referrerUid" to referrerUid,
                    "referredUid" to uid,
                    "referredEmail" to userEmail.take(120),
                    "referralCode" to code,
                    "rewardAmountEtb" to 0.0,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "referredBy" to code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        uid: String,
        userEmail: String,
        orderId: String?,
        subject: String,
        message: String,
    ): Result<Unit> {
        val path = "supportTickets"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanSubject = subject.trim()
            val cleanMessage = message.trim()
            require(cleanSubject.length in 2..120) { "Subject must be 2 to 120 characters." }
            require(cleanMessage.length in 4..1000) { "Message must be 4 to 1000 characters." }

            val payload = mapOf(
                "userId" to uid,
                "userEmail" to userEmail.take(120),
                "orderId" to orderId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to "Open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection("supportTickets").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
