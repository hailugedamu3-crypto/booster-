package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminAllowlistEntry
import com.example.data.model.AppSettings
import com.example.data.model.AuditLogEntry
import com.example.data.model.DepositRequest
import com.example.data.model.ReferralRecord
import com.example.data.model.ServiceOrder
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialService
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAdminIdentity(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Admin must be signed in with Google.")
        return user.uid to (user.email ?: "admin@boostora.et")
    }

    private fun <T> Flow<T>.logAdminErrors(op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser != null) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "users")
        )
    }

    fun observeAllOrders(): Flow<List<ServiceOrder>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "orders")
        )
    }

    fun observeAllDeposits(): Flow<List<DepositRequest>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("deposits")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "deposits")
        )
    }

    fun observeAllTransactions(): Flow<List<WalletTransaction>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "transactions")
        )
    }

    fun observeAllAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("auditLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "auditLogs")
        )
    }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("supportTickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "supportTickets")
        )
    }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("referrals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors(OperationType.LIST, "referrals")
        )
    }

    fun observeAllAdmins(): Flow<List<AdminAllowlistEntry>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAllowlistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAdminErrors(OperationType.LIST, "admins")
        )
    }

    private suspend fun writeAuditLog(
        adminUid: String,
        adminEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String,
    ) {
        db.collection("auditLogs").document().set(
            mapOf(
                "adminUid" to adminUid,
                "adminEmail" to adminEmail.take(120),
                "action" to action.take(100),
                "targetType" to targetType.take(60),
                "targetId" to targetId.take(128),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun seedDefaultCatalogIfEmpty(): Result<Boolean> {
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val platformsSnap = db.collection("platforms").limit(1).get().await()
            val settingsSnap = db.collection("settings").document("global").get().await()

            var seeded = false
            if (platformsSnap.isEmpty) {
                val batch = db.batch()
                CatalogDefaults.platforms.forEach { p ->
                    batch.set(
                        db.collection("platforms").document(p.id),
                        mapOf(
                            "name" to p.name,
                            "slug" to p.slug,
                            "description" to p.description,
                            "descriptionAm" to p.descriptionAm,
                            "brandColorHex" to p.brandColorHex,
                            "iconKey" to p.iconKey,
                            "enabled" to true,
                            "sortOrder" to p.sortOrder,
                            "officialApiStatus" to p.officialApiStatus,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                CatalogDefaults.services.forEach { s ->
                    val payload = mapOf(
                        "platformId" to s.platformId,
                        "platformName" to s.platformName,
                        "category" to s.category,
                        "title" to s.title,
                        "titleAm" to s.titleAm,
                        "description" to s.description,
                        "descriptionAm" to s.descriptionAm,
                        "fulfillmentMethod" to s.fulfillmentMethod,
                        "officialRechargeUrl" to s.officialRechargeUrl,
                        "pricePer1000Etb" to s.pricePer1000Etb,
                        "minQuantity" to s.minQuantity,
                        "maxQuantity" to s.maxQuantity,
                        "enabled" to s.enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(db.collection("services").document(s.id), payload)
                }
                batch.commit().await()
                seeded = true
            }

            if (!settingsSnap.exists()) {
                val defaults = AppSettings()
                db.collection("settings").document("global").set(
                    mapOf(
                        "appName" to defaults.appName,
                        "tagline" to defaults.tagline,
                        "announcementEn" to defaults.announcementEn,
                        "announcementAm" to defaults.announcementAm,
                        "telebirrName" to defaults.telebirrName,
                        "telebirrNumber" to defaults.telebirrNumber,
                        "telebirrInstructions" to defaults.telebirrInstructions,
                        "cbeAccountName" to defaults.cbeAccountName,
                        "cbeAccountNumber" to defaults.cbeAccountNumber,
                        "cbeBranch" to defaults.cbeBranch,
                        "cbeInstructions" to defaults.cbeInstructions,
                        "otherProviderName" to defaults.otherProviderName,
                        "otherProviderAccount" to defaults.otherProviderAccount,
                        "otherProviderInstructions" to defaults.otherProviderInstructions,
                        "referralRewardEtb" to defaults.referralRewardEtb,
                        "currencyCode" to defaults.currencyCode,
                        "maintenanceMode" to defaults.maintenanceMode,
                        "supportEmail" to defaults.supportEmail,
                        "supportTelegram" to defaults.supportTelegram,
                        "supportPhone" to defaults.supportPhone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                seeded = true
            }

            if (seeded) {
                writeAuditLog(
                    adminUid = adminUid,
                    adminEmail = adminEmail,
                    action = "SEED_DEFAULT_CATALOG",
                    targetType = "system",
                    targetId = "catalog",
                    details = "Seeded 12 social media platforms, services, and global settings",
                )
            }
            Result.success(seeded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platforms")
            Result.failure(e)
        }
    }

    suspend fun toggleUserStatus(targetUid: String, newStatus: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            require(newStatus in listOf("active", "suspended"))
            db.collection("users").document(targetUid).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLog(adminUid, adminEmail, "USER_STATUS_$newStatus", "user", targetUid, "Updated user status to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserAdminRole(targetUser: UserProfile, makeAdmin: Boolean): Result<Unit> {
        val path = "admins/${targetUser.userId}"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val batch = db.batch()
            val adminRef = db.collection("admins").document(targetUser.userId)
            val userRef = db.collection("users").document(targetUser.userId)
            if (makeAdmin) {
                batch.set(
                    adminRef,
                    mapOf(
                        "uid" to targetUser.userId,
                        "email" to targetUser.email.take(120),
                        "displayName" to targetUser.displayName.ifBlank { "Admin" }.take(80),
                        "addedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(userRef, mapOf("role" to "admin", "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.delete(adminRef)
                batch.update(userRef, mapOf("role" to "user", "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            writeAuditLog(
                adminUid,
                adminEmail,
                if (makeAdmin) "GRANT_ADMIN_ROLE" else "REVOKE_ADMIN_ROLE",
                "user",
                targetUser.userId,
                "Updated admin role for ${targetUser.email} to $makeAdmin",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePlatform(platform: SocialPlatform): Result<Unit> {
        val docId = platform.id.ifBlank { platform.slug.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifBlank { "plat_${System.currentTimeMillis()}" } }
        val path = "platforms/$docId"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val docRef = db.collection("platforms").document(docId)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "name" to platform.name.trim().take(60),
                        "slug" to platform.slug.trim().take(40),
                        "description" to platform.description.trim().take(400),
                        "descriptionAm" to platform.descriptionAm.trim().take(400),
                        "brandColorHex" to platform.brandColorHex.trim().take(10),
                        "iconKey" to platform.iconKey.trim().take(40),
                        "logoUrl" to platform.logoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                        "enabled" to platform.enabled,
                        "sortOrder" to platform.sortOrder,
                        "officialApiStatus" to platform.officialApiStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "name" to platform.name.trim().take(60),
                        "slug" to platform.slug.trim().take(40),
                        "description" to platform.description.trim().take(400),
                        "descriptionAm" to platform.descriptionAm.trim().take(400),
                        "brandColorHex" to platform.brandColorHex.trim().take(10),
                        "iconKey" to platform.iconKey.trim().take(40),
                        "logoUrl" to platform.logoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                        "enabled" to platform.enabled,
                        "sortOrder" to platform.sortOrder,
                        "officialApiStatus" to platform.officialApiStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                ).await()
            }
            writeAuditLog(adminUid, adminEmail, "SAVE_PLATFORM", "platform", docId, "Saved platform ${platform.name} (enabled=${platform.enabled})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveService(service: SocialService): Result<Unit> {
        val docRef = if (service.id.isNotBlank()) {
            db.collection("services").document(service.id)
        } else {
            db.collection("services").document()
        }
        val path = docRef.path
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val exists = service.id.isNotBlank() && docRef.get().await().exists()
            val baseMap = mutableMapOf<String, Any?>(
                "platformId" to service.platformId,
                "platformName" to service.platformName.take(60),
                "category" to service.category.take(50),
                "title" to service.title.trim().take(100),
                "titleAm" to service.titleAm.trim().ifBlank { service.title.trim() }.take(100),
                "description" to service.description.trim().take(500),
                "descriptionAm" to service.descriptionAm.trim().ifBlank { service.description.trim() }.take(500),
                "fulfillmentMethod" to service.fulfillmentMethod,
                "officialRechargeUrl" to service.officialRechargeUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "pricePer1000Etb" to service.pricePer1000Etb.coerceAtLeast(0.0),
                "minQuantity" to service.minQuantity.coerceAtLeast(1L),
                "maxQuantity" to service.maxQuantity.coerceAtLeast(service.minQuantity.coerceAtLeast(1L)),
                "enabled" to service.enabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (exists) {
                docRef.update(baseMap.filterValues { it != null }).await()
            } else {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap.filterValues { it != null }).await()
            }
            writeAuditLog(adminUid, adminEmail, "SAVE_SERVICE", "service", docRef.id, "Saved service ${service.title} (${service.pricePer1000Etb} ETB)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String, title: String): Result<Unit> {
        val path = "services/$serviceId"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            db.collection("services").document(serviceId).delete().await()
            writeAuditLog(adminUid, adminEmail, "DELETE_SERVICE", "service", serviceId, "Deleted service $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        order: ServiceOrder,
        newStatus: String,
        adminNotes: String,
        processRefund: Boolean,
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val walletRef = db.collection("wallets").document(order.userId)
            val orderRef = db.collection("orders").document(order.id)
            val txRef = db.collection("transactions").document()
            val notifRef = db.collection("notifications").document()

            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                val walletSnap = tx.get(walletRef)
                val existingStatus = orderSnap.getString("status") ?: order.status
                val currentBalance = walletSnap.getDouble("availableBalanceEtb") ?: 0.0
                val cleanNote = adminNotes.trim().takeIf { it.isNotEmpty() }?.take(500)

                val orderUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanNote != null) {
                    orderUpdates["adminNotes"] = cleanNote
                }
                tx.update(orderRef, orderUpdates)

                val shouldRefund = processRefund && existingStatus != "Refunded"
                if (shouldRefund) {
                    val newBalance = ((currentBalance + order.totalPriceEtb) * 100.0).roundToInt() / 100.0
                    tx.update(
                        walletRef,
                        mapOf(
                            "availableBalanceEtb" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to order.userId,
                            "type" to "refund",
                            "amountEtb" to order.totalPriceEtb,
                            "balanceAfterEtb" to newBalance,
                            "status" to "Completed",
                            "referenceId" to order.id,
                            "description" to "Refund for ${order.orderNumber}",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to order.userId,
                        "title" to "Order ${order.orderNumber} Updated",
                        "titleAm" to "ትዕዛዝ ${order.orderNumber} ተዘምኗል",
                        "message" to "Status changed to $newStatus.${if (shouldRefund) " Refund credited to your wallet." else ""}",
                        "messageAm" to "የትዕዛዝ ሁኔታ ወደ $newStatus ተቀይሯል።",
                        "type" to "order",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            writeAuditLog(
                adminUid,
                adminEmail,
                "UPDATE_ORDER_$newStatus",
                "order",
                order.id,
                "Order ${order.orderNumber} -> $newStatus (refund=$processRefund)",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewDeposit(
        deposit: DepositRequest,
        approve: Boolean,
        adminNote: String,
    ): Result<Unit> {
        val path = "deposits/${deposit.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val depositRef = db.collection("deposits").document(deposit.id)
            val walletRef = db.collection("wallets").document(deposit.userId)
            val txRef = db.collection("transactions").document()
            val notifRef = db.collection("notifications").document()
            val newStatus = if (approve) "Approved" else "Rejected"

            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val currentBalance = walletSnap.getDouble("availableBalanceEtb") ?: 0.0
                val currentDeposited = walletSnap.getDouble("totalDepositedEtb") ?: 0.0

                val depositUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "reviewedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                adminNote.trim().takeIf { it.isNotEmpty() }?.take(300)?.let {
                    depositUpdates["adminNote"] = it
                }
                tx.update(depositRef, depositUpdates)

                if (approve) {
                    val newBalance = ((currentBalance + deposit.amountEtb) * 100.0).roundToInt() / 100.0
                    val newDeposited = ((currentDeposited + deposit.amountEtb) * 100.0).roundToInt() / 100.0
                    tx.update(
                        walletRef,
                        mapOf(
                            "availableBalanceEtb" to newBalance,
                            "totalDepositedEtb" to newDeposited,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to deposit.userId,
                            "type" to "deposit",
                            "amountEtb" to deposit.amountEtb,
                            "balanceAfterEtb" to newBalance,
                            "status" to "Completed",
                            "referenceId" to deposit.id,
                            "description" to "${deposit.provider} Deposit (${deposit.transactionRef})",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to deposit.userId,
                        "title" to if (approve) "Deposit Approved" else "Deposit Rejected",
                        "titleAm" to if (approve) "ገንዘብ ማስገባት ጸድቋል" else "ገንዘብ ማስገባት ውድቅ ተደርጓል",
                        "message" to if (approve) {
                            "${deposit.amountEtb} ETB via ${deposit.provider} has been credited to your wallet."
                        } else {
                            "Your ${deposit.provider} deposit (${deposit.transactionRef}) was rejected. ${adminNote.trim()}"
                        }.take(500),
                        "messageAm" to if (approve) {
                            "${deposit.amountEtb} ብር በ${deposit.provider} ወደ ቦርሳዎ ገብቷል።"
                        } else {
                            "የ${deposit.provider} ክፍያ ማረጋገጫዎ ውድቅ ተደርጓል።"
                        }.take(500),
                        "type" to "payment",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            writeAuditLog(
                adminUid,
                adminEmail,
                if (approve) "APPROVE_DEPOSIT" else "REJECT_DEPOSIT",
                "deposit",
                deposit.id,
                "${deposit.provider} ${deposit.amountEtb} ETB (${deposit.transactionRef}) -> $newStatus",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveReferralReward(referral: ReferralRecord, rewardAmountEtb: Double): Result<Unit> {
        val path = "referrals/${referral.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            require(rewardAmountEtb > 0.0)
            val refDoc = db.collection("referrals").document(referral.id)
            val walletRef = db.collection("wallets").document(referral.referrerUid)
            val txRef = db.collection("transactions").document()
            val notifRef = db.collection("notifications").document()

            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val currentBalance = walletSnap.getDouble("availableBalanceEtb") ?: 0.0
                val newBalance = ((currentBalance + rewardAmountEtb) * 100.0).roundToInt() / 100.0

                tx.update(
                    refDoc,
                    mapOf(
                        "status" to "Credited",
                        "rewardAmountEtb" to rewardAmountEtb,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "availableBalanceEtb" to newBalance,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to referral.referrerUid,
                        "type" to "referral_reward",
                        "amountEtb" to rewardAmountEtb,
                        "balanceAfterEtb" to newBalance,
                        "status" to "Completed",
                        "referenceId" to referral.id,
                        "description" to "Referral reward (${referral.referredEmail})",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to referral.referrerUid,
                        "title" to "Referral Bonus Credited",
                        "titleAm" to "የግብዣ ሽልማት ገብቷል",
                        "message" to "You earned $rewardAmountEtb ETB from referral ${referral.referralCode}.",
                        "messageAm" to "ከግብዣ ኮድ ${referral.referralCode} $rewardAmountEtb ብር አግኝተዋል።",
                        "type" to "promo",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            writeAuditLog(adminUid, adminEmail, "CREDIT_REFERRAL", "referral", referral.id, "Credited $rewardAmountEtb ETB to ${referral.referrerUid}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(settings: AppSettings): Result<Unit> {
        val path = "settings/global"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val docRef = db.collection("settings").document("global")
            val exists = docRef.get().await().exists()
            val map = mutableMapOf<String, Any?>(
                "appName" to settings.appName.trim().ifBlank { "BOOSTORA" }.take(40),
                "tagline" to settings.tagline.trim().ifBlank { "ONE PLATFORM. ALL SOCIALS." }.take(100),
                "logoUrl" to settings.logoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                "announcementEn" to settings.announcementEn.trim().take(400),
                "announcementAm" to settings.announcementAm.trim().take(400),
                "telebirrName" to settings.telebirrName.trim().take(100),
                "telebirrNumber" to settings.telebirrNumber.trim().take(40),
                "telebirrInstructions" to settings.telebirrInstructions.trim().take(400),
                "cbeAccountName" to settings.cbeAccountName.trim().take(100),
                "cbeAccountNumber" to settings.cbeAccountNumber.trim().take(40),
                "cbeBranch" to settings.cbeBranch.trim().take(80),
                "cbeInstructions" to settings.cbeInstructions.trim().take(400),
                "otherProviderName" to settings.otherProviderName.trim().take(80),
                "otherProviderAccount" to settings.otherProviderAccount.trim().take(80),
                "otherProviderInstructions" to settings.otherProviderInstructions.trim().take(400),
                "referralRewardEtb" to settings.referralRewardEtb.coerceAtLeast(0.0),
                "currencyCode" to settings.currencyCode.trim().ifBlank { "ETB" }.take(8),
                "maintenanceMode" to settings.maintenanceMode,
                "supportEmail" to settings.supportEmail.trim().take(120),
                "supportTelegram" to settings.supportTelegram.trim().take(80),
                "supportPhone" to settings.supportPhone.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (exists) {
                docRef.update(map.filterValues { it != null }).await()
            } else {
                map["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(map.filterValues { it != null }).await()
            }
            writeAuditLog(adminUid, adminEmail, "UPDATE_SETTINGS", "settings", "global", "Updated app, payment, and referral settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendAnnouncement(
        title: String,
        titleAm: String,
        message: String,
        messageAm: String,
    ): Result<Unit> {
        val path = "notifications"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to "ALL",
                    "title" to title.trim().take(120),
                    "titleAm" to titleAm.trim().ifBlank { title.trim() }.take(120),
                    "message" to message.trim().take(500),
                    "messageAm" to messageAm.trim().ifBlank { message.trim() }.take(500),
                    "type" to "promo",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeAuditLog(adminUid, adminEmail, "BROADCAST_ANNOUNCEMENT", "notification", "ALL", title.trim().take(120))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(
        ticket: SupportTicket,
        newStatus: String,
        adminReply: String,
    ): Result<Unit> {
        val path = "supportTickets/${ticket.id}"
        return try {
            val (adminUid, adminEmail) = requireAdminIdentity()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            adminReply.trim().takeIf { it.isNotEmpty() }?.take(1000)?.let {
                updates["adminReply"] = it
            }
            db.collection("supportTickets").document(ticket.id).update(updates).await()
            writeAuditLog(adminUid, adminEmail, "REPLY_TICKET", "supportTicket", ticket.id, "Status -> $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
