package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StockLensDao {
    // Businesses & Branches (Multi-tenant Registry)
    @Query("SELECT * FROM businesses ORDER BY createdAtMs ASC, name ASC")
    fun observeBusinesses(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses ORDER BY createdAtMs ASC, name ASC")
    suspend fun getAllBusinessesOnce(): List<BusinessEntity>

    @Query("SELECT COUNT(*) FROM businesses")
    suspend fun countBusinesses(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusiness(business: BusinessEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusinesses(businesses: List<BusinessEntity>)

    @Query("SELECT * FROM branches ORDER BY isPrimary DESC, createdAtMs ASC, name ASC")
    fun observeAllBranches(): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE businessId = :businessId ORDER BY isPrimary DESC, createdAtMs ASC, name ASC")
    fun observeBranches(businessId: String): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE businessId = :businessId ORDER BY isPrimary DESC, createdAtMs ASC, name ASC")
    suspend fun getBranchesOnce(businessId: String): List<BranchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranch(branch: BranchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranches(branches: List<BranchEntity>)

    // SKUs — Strictly Partitioned by (businessId, branchId)
    @Query("SELECT * FROM skus WHERE businessId = :businessId AND branchId = :branchId ORDER BY name ASC")
    fun observeSkusByWorkspace(businessId: String, branchId: String): Flow<List<SkuEntity>>

    @Query("SELECT * FROM skus WHERE businessId = :businessId AND branchId = :branchId AND id = :skuId LIMIT 1")
    suspend fun getSkuByIdInWorkspace(businessId: String, branchId: String, skuId: String): SkuEntity?

    @Query("SELECT * FROM skus WHERE id = :skuId LIMIT 1")
    suspend fun getSkuById(skuId: String): SkuEntity?

    @Query("SELECT COUNT(*) FROM skus")
    suspend fun countSkus(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkus(skus: List<SkuEntity>)

    @Update
    suspend fun updateSku(sku: SkuEntity)

    // Ledger — Strictly Partitioned by (businessId, branchId)
    @Query("SELECT * FROM stock_ledger WHERE businessId = :businessId AND branchId = :branchId ORDER BY timestampMs DESC LIMIT 120")
    fun observeLedgerByWorkspace(businessId: String, branchId: String): Flow<List<StockLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntry(entry: StockLedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<StockLedgerEntity>)

    // Audits — Strictly Partitioned by (businessId, branchId)
    @Query("SELECT * FROM audit_logs WHERE businessId = :businessId AND branchId = :branchId ORDER BY timestampMs DESC")
    fun observeAuditLogsByWorkspace(businessId: String, branchId: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(audit: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(audits: List<AuditLogEntity>)

    // Intakes — Strictly Partitioned by (businessId, branchId)
    @Query("SELECT * FROM intake_records WHERE businessId = :businessId AND branchId = :branchId ORDER BY timestampMs DESC")
    fun observeIntakeRecordsByWorkspace(businessId: String, branchId: String): Flow<List<IntakeRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntakeRecord(record: IntakeRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntakeRecords(records: List<IntakeRecordEntity>)

    // Credit Customers — Strictly Partitioned by (businessId, branchId)
    @Query("SELECT * FROM credit_customers WHERE businessId = :businessId AND branchId = :branchId ORDER BY outstandingBalanceNaira DESC")
    fun observeCreditCustomersByWorkspace(businessId: String, branchId: String): Flow<List<CreditCustomerEntity>>

    @Query("SELECT * FROM credit_customers WHERE businessId = :businessId AND branchId = :branchId AND id = :customerId LIMIT 1")
    suspend fun getCreditCustomerByIdInWorkspace(
        businessId: String,
        branchId: String,
        customerId: String
    ): CreditCustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditCustomers(customers: List<CreditCustomerEntity>)

    @Update
    suspend fun updateCreditCustomer(customer: CreditCustomerEntity)

    // Credit Transactions — Strictly Partitioned by (businessId, branchId)
    @Query("SELECT * FROM credit_transactions WHERE businessId = :businessId AND branchId = :branchId ORDER BY timestampMs DESC LIMIT 60")
    fun observeCreditTransactionsByWorkspace(businessId: String, branchId: String): Flow<List<CreditTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransaction(tx: CreditTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransactions(txs: List<CreditTransactionEntity>)

    // Sync Queue — Partitioned by (businessId, branchId)
    @Query(
        """
        SELECT 
            (SELECT COUNT(*) FROM stock_ledger WHERE businessId = :businessId AND branchId = :branchId AND synced = 0) +
            (SELECT COUNT(*) FROM audit_logs WHERE businessId = :businessId AND branchId = :branchId AND synced = 0) +
            (SELECT COUNT(*) FROM intake_records WHERE businessId = :businessId AND branchId = :branchId AND synced = 0) +
            (SELECT COUNT(*) FROM credit_transactions WHERE businessId = :businessId AND branchId = :branchId AND synced = 0)
        """
    )
    fun observePendingSyncCountByWorkspace(businessId: String, branchId: String): Flow<Int>

    @Query("UPDATE stock_ledger SET synced = 1 WHERE id = :id")
    suspend fun markLedgerEntrySynced(id: String)

    @Query("UPDATE audit_logs SET synced = 1, auditChainStatus = CASE WHEN varianceUnits != 0 THEN 'Variance-Flagged' ELSE 'Verified' END WHERE id = :id")
    suspend fun markAuditSynced(id: String)

    @Query("UPDATE intake_records SET synced = 1 WHERE id = :id")
    suspend fun markIntakeSynced(id: String)

    @Query("UPDATE credit_transactions SET synced = 1 WHERE id = :id")
    suspend fun markCreditTxSyncedById(id: String)

    @Query("SELECT * FROM skus WHERE businessId = :businessId AND branchId = :branchId")
    suspend fun getSkusOnceByWorkspace(businessId: String, branchId: String): List<SkuEntity>

    @Query("SELECT * FROM credit_customers WHERE businessId = :businessId AND branchId = :branchId")
    suspend fun getCreditCustomersOnceByWorkspace(businessId: String, branchId: String): List<CreditCustomerEntity>

    @Query("SELECT * FROM audit_logs WHERE businessId = :businessId AND branchId = :branchId AND synced = 0")
    suspend fun getUnsyncedAuditsByWorkspace(businessId: String, branchId: String): List<AuditLogEntity>

    @Query("SELECT * FROM intake_records WHERE businessId = :businessId AND branchId = :branchId AND synced = 0")
    suspend fun getUnsyncedIntakesByWorkspace(businessId: String, branchId: String): List<IntakeRecordEntity>

    @Query("SELECT * FROM stock_ledger WHERE businessId = :businessId AND branchId = :branchId AND synced = 0")
    suspend fun getUnsyncedLedgerByWorkspace(businessId: String, branchId: String): List<StockLedgerEntity>

    @Query("SELECT * FROM credit_transactions WHERE businessId = :businessId AND branchId = :branchId AND synced = 0")
    suspend fun getUnsyncedCreditTransactionsByWorkspace(businessId: String, branchId: String): List<CreditTransactionEntity>

    @Query("DELETE FROM businesses")
    suspend fun clearBusinesses()

    @Query("DELETE FROM branches")
    suspend fun clearBranches()

    @Query("DELETE FROM skus")
    suspend fun clearSkus()

    @Query("DELETE FROM stock_ledger")
    suspend fun clearLedger()

    @Query("DELETE FROM audit_logs")
    suspend fun clearAudits()

    @Query("DELETE FROM intake_records")
    suspend fun clearIntakes()

    @Query("DELETE FROM credit_customers")
    suspend fun clearCreditCustomers()

    @Query("DELETE FROM credit_transactions")
    suspend fun clearCreditTransactions()

    @Transaction
    suspend fun resetAllWithSeed(
        businesses: List<BusinessEntity>,
        branches: List<BranchEntity>,
        skus: List<SkuEntity>,
        ledger: List<StockLedgerEntity>,
        audits: List<AuditLogEntity>,
        intakes: List<IntakeRecordEntity>,
        customers: List<CreditCustomerEntity>,
        creditTxs: List<CreditTransactionEntity>
    ) {
        clearBusinesses()
        clearBranches()
        clearSkus()
        clearLedger()
        clearAudits()
        clearIntakes()
        clearCreditCustomers()
        clearCreditTransactions()
        insertBusinesses(businesses)
        insertBranches(branches)
        insertSkus(skus)
        insertLedgerEntries(ledger)
        insertAuditLogs(audits)
        insertIntakeRecords(intakes)
        insertCreditCustomers(customers)
        insertCreditTransactions(creditTxs)
    }
}
