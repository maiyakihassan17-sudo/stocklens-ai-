package com.example.data.remote

import android.util.Log
import com.example.data.local.AuditLogEntity
import com.example.data.local.CreditCustomerEntity
import com.example.data.local.CreditTransactionEntity
import com.example.data.local.IntakeRecordEntity
import com.example.data.local.SeedData
import com.example.data.local.SkuEntity
import com.example.data.local.StockLedgerEntity
import com.example.data.model.ManagerPermissions
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreSyncRepo"

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val uid: String
) {
    private val userDocRef get() = db.collection("users").document(uid)
    private val permissionsDocRef get() = userDocRef.collection("managerPermissions").document("default")
    private val skusCol get() = userDocRef.collection("skus")
    private val auditsCol get() = userDocRef.collection("audits")
    private val intakesCol get() = userDocRef.collection("intakes")
    private val ledgerCol get() = userDocRef.collection("ledger")
    private val customersCol get() = userDocRef.collection("creditCustomers")
    private val creditTxsCol get() = userDocRef.collection("creditTxs")

    fun observeManagerPermissions(): Flow<ManagerPermissions> = callbackFlow {
        val registration = permissionsDocRef.addSnapshotListener { snap, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val parsed = snap?.toObject(
                FirestoreManagerPermissions::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomain()
            if (parsed != null) {
                trySend(parsed)
            }
        }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.GET, "users/$uid/managerPermissions/default")
        }
        throw error
    }

    fun observeSkus(businessId: String, branchId: String): Flow<List<SkuEntity>> = callbackFlow {
        val registration = skusCol
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreSku::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }.orEmpty()
                    .filter { it.businessId == businessId && it.branchId == branchId }
                    .sortedBy { it.name }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.LIST, "users/$uid/skus")
        }
        throw error
    }

    fun observeAuditLogs(businessId: String, branchId: String): Flow<List<AuditLogEntity>> = callbackFlow {
        val registration = auditsCol
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreAuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }.orEmpty()
                    .filter { it.businessId == businessId && it.branchId == branchId }
                    .sortedByDescending { it.timestampMs }
                    .take(80)
                trySend(list)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.LIST, "users/$uid/audits")
        }
        throw error
    }

    fun observeIntakeRecords(businessId: String, branchId: String): Flow<List<IntakeRecordEntity>> = callbackFlow {
        val registration = intakesCol
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreIntakeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }.orEmpty()
                    .filter { it.businessId == businessId && it.branchId == branchId }
                    .sortedByDescending { it.timestampMs }
                    .take(80)
                trySend(list)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.LIST, "users/$uid/intakes")
        }
        throw error
    }

    fun observeLedger(businessId: String, branchId: String): Flow<List<StockLedgerEntity>> = callbackFlow {
        val registration = ledgerCol
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreStockLedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }.orEmpty()
                    .filter { it.businessId == businessId && it.branchId == branchId }
                    .sortedByDescending { it.timestampMs }
                    .take(120)
                trySend(list)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.LIST, "users/$uid/ledger")
        }
        throw error
    }

    fun observeCreditCustomers(businessId: String, branchId: String): Flow<List<CreditCustomerEntity>> = callbackFlow {
        val registration = customersCol
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreCreditCustomer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }.orEmpty()
                    .filter { it.businessId == businessId && it.branchId == branchId }
                    .sortedByDescending { it.outstandingBalanceNaira }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.LIST, "users/$uid/creditCustomers")
        }
        throw error
    }

    fun observeCreditTransactions(businessId: String, branchId: String): Flow<List<CreditTransactionEntity>> = callbackFlow {
        val registration = creditTxsCol
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreCreditTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }.orEmpty()
                    .filter { it.businessId == businessId && it.branchId == branchId }
                    .sortedByDescending { it.timestampMs }
                    .take(60)
                trySend(list)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.LIST, "users/$uid/creditTxs")
        }
        throw error
    }

    fun observeActiveTemplateId(): Flow<String?> = callbackFlow {
        val registration = userDocRef.addSnapshotListener { snap, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val valStr = snap?.getString("activeTemplateId")
            trySend(valStr)
        }
        awaitClose { registration.remove() }
    }.map { it }.catch { error ->
        val fsErr = FirestoreErrorHandler.extractFirestoreException(error)
        if (fsErr != null) {
            FirestoreErrorHandler.handleFirestoreError(fsErr, OperationType.GET, "users/$uid")
        }
        throw error
    }

    suspend fun ensureWorkspaceInitialized(
        displayName: String,
        email: String,
        bundle: SeedData.Bundle
    ) {
        try {
            val profileSnap = userDocRef.get().await()
            if (!profileSnap.exists()) {
                val ownerName = displayName.ifBlank { "Store Owner" }
                val profileData = mapOf(
                    "uid" to uid,
                    "displayName" to ownerName.take(120),
                    "email" to email.take(200),
                    "activeTemplateId" to "building_materials",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef.set(profileData).await()
                val defaultPerms = ManagerPermissions(updatedByName = ownerName)
                permissionsDocRef.set(defaultPerms.toCreateMap()).await()
                seedBundleToFirestore(bundle)
            } else {
                val permSnap = permissionsDocRef.get().await()
                if (!permSnap.exists()) {
                    val ownerName = displayName.ifBlank { "Store Owner" }
                    permissionsDocRef.set(ManagerPermissions(updatedByName = ownerName).toCreateMap()).await()
                }
                val skuCheck = skusCol.limit(1).get().await()
                if (skuCheck.isEmpty) {
                    seedBundleToFirestore(bundle)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ensureWorkspaceInitialized deferred or offline: ${e.message}")
        }
    }

    private suspend fun seedBundleToFirestore(bundle: SeedData.Bundle) {
        val batch = db.batch()
        bundle.skus.forEach { sku ->
            batch.set(skusCol.document(sku.id), sku.toCreateMap())
        }
        bundle.customers.forEach { cust ->
            batch.set(customersCol.document(cust.id), cust.toCreateMap())
        }
        bundle.audits.forEach { aud ->
            batch.set(auditsCol.document(aud.id), aud.toCreateMap())
        }
        bundle.intakes.forEach { intake ->
            batch.set(intakesCol.document(intake.id), intake.toCreateMap())
        }
        bundle.ledger.forEach { entry ->
            batch.set(ledgerCol.document(entry.id), entry.toCreateMap())
        }
        bundle.creditTxs.forEach { tx ->
            batch.set(creditTxsCol.document(tx.id), tx.toCreateMap())
        }
        batch.commit().await()
    }

    suspend fun saveManagerPermissions(permissions: ManagerPermissions) {
        try {
            val snap = permissionsDocRef.get().await()
            if (snap.exists()) {
                permissionsDocRef.update(permissions.toUpdateMap()).await()
            } else {
                permissionsDocRef.set(permissions.toCreateMap()).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/managerPermissions/default")
        }
    }

    suspend fun updateActiveTemplate(templateId: String) {
        try {
            userDocRef.update(
                mapOf(
                    "activeTemplateId" to templateId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Template update deferred: ${e.message}")
        }
    }

    suspend fun pushAudit(audit: AuditLogEntity, updatedSku: SkuEntity, ledger: StockLedgerEntity) {
        try {
            val batch = db.batch()
            batch.set(auditsCol.document(audit.id), audit.toCreateMap())
            batch.update(skusCol.document(updatedSku.id), updatedSku.toUpdateMap())
            batch.set(ledgerCol.document(ledger.id), ledger.toCreateMap())
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/audits/${audit.id}")
        }
    }

    suspend fun pushIntake(
        intake: IntakeRecordEntity,
        updatedSku: SkuEntity?,
        ledger: StockLedgerEntity?
    ) {
        try {
            val batch = db.batch()
            batch.set(intakesCol.document(intake.id), intake.toCreateMap())
            if (updatedSku != null) {
                batch.update(skusCol.document(updatedSku.id), updatedSku.toUpdateMap())
            }
            if (ledger != null) {
                batch.set(ledgerCol.document(ledger.id), ledger.toCreateMap())
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/intakes/${intake.id}")
        }
    }

    suspend fun pushClearQuarantine(
        intake: IntakeRecordEntity,
        updatedSku: SkuEntity?,
        ledger: StockLedgerEntity?
    ) {
        try {
            val batch = db.batch()
            batch.update(intakesCol.document(intake.id), intake.toUpdateMap())
            if (updatedSku != null) {
                batch.update(skusCol.document(updatedSku.id), updatedSku.toUpdateMap())
            }
            if (ledger != null) {
                batch.set(ledgerCol.document(ledger.id), ledger.toCreateMap())
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/$uid/intakes/${intake.id}")
        }
    }

    suspend fun pushSkuPriceUpdate(sku: SkuEntity) {
        try {
            skusCol.document(sku.id).update(sku.toUpdateMap()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/$uid/skus/${sku.id}")
        }
    }

    suspend fun pushCustomSku(
        sku: SkuEntity,
        isNew: Boolean,
        openingLedger: StockLedgerEntity? = null
    ) {
        try {
            val docRef = skusCol.document(sku.id)
            val snap = if (isNew) null else docRef.get().await()
            val batch = db.batch()
            if (snap != null && snap.exists()) {
                batch.update(docRef, sku.toUpdateMap())
            } else {
                batch.set(docRef, sku.toCreateMap())
            }
            if (openingLedger != null) {
                batch.set(ledgerCol.document(openingLedger.id), openingLedger.toCreateMap())
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/skus/${sku.id}")
        }
    }

    suspend fun pushSale(
        updatedSku: SkuEntity,
        ledger: StockLedgerEntity,
        updatedCustomer: CreditCustomerEntity?,
        creditTx: CreditTransactionEntity?
    ) {
        try {
            val batch = db.batch()
            batch.update(skusCol.document(updatedSku.id), updatedSku.toUpdateMap())
            batch.set(ledgerCol.document(ledger.id), ledger.toCreateMap())
            if (updatedCustomer != null) {
                batch.update(customersCol.document(updatedCustomer.id), updatedCustomer.toUpdateMap())
            }
            if (creditTx != null) {
                batch.set(creditTxsCol.document(creditTx.id), creditTx.toCreateMap())
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/ledger/${ledger.id}")
        }
    }

    suspend fun pushCreditRepayment(
        updatedCustomer: CreditCustomerEntity,
        creditTx: CreditTransactionEntity
    ) {
        try {
            val batch = db.batch()
            batch.update(customersCol.document(updatedCustomer.id), updatedCustomer.toUpdateMap())
            batch.set(creditTxsCol.document(creditTx.id), creditTx.toCreateMap())
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/creditTxs/${creditTx.id}")
        }
    }

    suspend fun flushPendingRecords(
        skus: List<SkuEntity>,
        customers: List<CreditCustomerEntity>,
        audits: List<AuditLogEntity>,
        intakes: List<IntakeRecordEntity>,
        ledger: List<StockLedgerEntity>,
        creditTxs: List<CreditTransactionEntity>,
        onSkuSynced: (String) -> Unit = {},
        onCustomerSynced: (String) -> Unit = {},
        onAuditSynced: suspend (String) -> Unit = {},
        onIntakeSynced: suspend (String) -> Unit = {},
        onLedgerSynced: suspend (String) -> Unit = {},
        onCreditTxSynced: suspend (String) -> Unit = {}
    ) {
        try {
            for (sku in skus) {
                val docRef = skusCol.document(sku.id)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(sku.toUpdateMap()).await()
                } else {
                    docRef.set(sku.toCreateMap()).await()
                }
                onSkuSynced(sku.id)
            }
            for (cust in customers) {
                val docRef = customersCol.document(cust.id)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(cust.toUpdateMap()).await()
                } else {
                    docRef.set(cust.toCreateMap()).await()
                }
                onCustomerSynced(cust.id)
            }
            for (intake in intakes.filter { !it.synced }) {
                val docRef = intakesCol.document(intake.id)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(intake.toUpdateMap()).await()
                } else {
                    docRef.set(intake.toCreateMap()).await()
                }
                onIntakeSynced(intake.id)
            }
            for (audit in audits.filter { !it.synced }) {
                val docRef = auditsCol.document(audit.id)
                if (!docRef.get().await().exists()) {
                    docRef.set(audit.toCreateMap()).await()
                }
                onAuditSynced(audit.id)
            }
            for (entry in ledger.filter { !it.synced }) {
                val docRef = ledgerCol.document(entry.id)
                if (!docRef.get().await().exists()) {
                    docRef.set(entry.toCreateMap()).await()
                }
                onLedgerSynced(entry.id)
            }
            for (tx in creditTxs.filter { !it.synced }) {
                val docRef = creditTxsCol.document(tx.id)
                if (!docRef.get().await().exists()) {
                    docRef.set(tx.toCreateMap()).await()
                }
                onCreditTxSynced(tx.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/syncFlush")
        }
    }

    suspend fun resetEditableCatalogToSeed(bundle: SeedData.Bundle) {
        try {
            val existingSkuIds = skusCol.get().await().documents.map { it.id }.toSet()
            val existingCustomerIds = customersCol.get().await().documents.map { it.id }.toSet()
            val existingIntakeIds = intakesCol.get().await().documents.map { it.id }.toSet()
            val batch = db.batch()
            bundle.skus.forEach { sku ->
                val ref = skusCol.document(sku.id)
                if (sku.id in existingSkuIds) {
                    batch.update(ref, sku.toUpdateMap())
                } else {
                    batch.set(ref, sku.toCreateMap())
                }
            }
            bundle.customers.forEach { cust ->
                val ref = customersCol.document(cust.id)
                if (cust.id in existingCustomerIds) {
                    batch.update(ref, cust.toUpdateMap())
                } else {
                    batch.set(ref, cust.toCreateMap())
                }
            }
            bundle.intakes.filter { it.id !in existingIntakeIds }.forEach { intake ->
                batch.set(intakesCol.document(intake.id), intake.toCreateMap())
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud catalog reset warning: ${e.message}")
        }
    }
}
