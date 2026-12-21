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
    @Query("SELECT * FROM skus WHERE templateId = :templateId ORDER BY name ASC")
    fun observeSkus(templateId: String): Flow<List<SkuEntity>>

    @Query("SELECT * FROM skus WHERE id = :skuId LIMIT 1")
    suspend fun getSkuById(skuId: String): SkuEntity?

    @Query("SELECT COUNT(*) FROM skus")
    suspend fun countSkus(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkus(skus: List<SkuEntity>)

    @Update
    suspend fun updateSku(sku: SkuEntity)

    @Query("SELECT * FROM stock_ledger WHERE templateId = :templateId ORDER BY timestampMs DESC LIMIT 100")
    fun observeLedger(templateId: String): Flow<List<StockLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntry(entry: StockLedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<StockLedgerEntity>)

    @Query("SELECT * FROM audit_logs WHERE templateId = :templateId ORDER BY timestampMs DESC")
    fun observeAuditLogs(templateId: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(audit: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(audits: List<AuditLogEntity>)

    @Query("SELECT * FROM intake_records WHERE templateId = :templateId ORDER BY timestampMs DESC")
    fun observeIntakeRecords(templateId: String): Flow<List<IntakeRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntakeRecord(record: IntakeRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntakeRecords(records: List<IntakeRecordEntity>)

    @Query("SELECT * FROM credit_customers WHERE templateId = :templateId ORDER BY outstandingBalanceNaira DESC")
    fun observeCreditCustomers(templateId: String): Flow<List<CreditCustomerEntity>>

    @Query("SELECT * FROM credit_customers WHERE id = :customerId LIMIT 1")
    suspend fun getCreditCustomerById(customerId: String): CreditCustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditCustomers(customers: List<CreditCustomerEntity>)

    @Update
    suspend fun updateCreditCustomer(customer: CreditCustomerEntity)

    @Query("SELECT * FROM credit_transactions WHERE templateId = :templateId ORDER BY timestampMs DESC LIMIT 50")
    fun observeCreditTransactions(templateId: String): Flow<List<CreditTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransaction(tx: CreditTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransactions(txs: List<CreditTransactionEntity>)

    @Query(
        """
        SELECT 
            (SELECT COUNT(*) FROM stock_ledger WHERE synced = 0) +
            (SELECT COUNT(*) FROM audit_logs WHERE synced = 0) +
            (SELECT COUNT(*) FROM intake_records WHERE synced = 0) +
            (SELECT COUNT(*) FROM credit_transactions WHERE synced = 0)
        """
    )
    fun observePendingSyncCount(): Flow<Int>

    @Query("UPDATE stock_ledger SET synced = 1 WHERE synced = 0")
    suspend fun markLedgerSynced()

    @Query("UPDATE stock_ledger SET synced = 1 WHERE id = :id")
    suspend fun markLedgerEntrySynced(id: String)

    @Query("UPDATE audit_logs SET synced = 1 WHERE synced = 0")
    suspend fun markAuditsSynced()

    @Query("UPDATE audit_logs SET synced = 1 WHERE id = :id")
    suspend fun markAuditSynced(id: String)

    @Query("UPDATE intake_records SET synced = 1 WHERE synced = 0")
    suspend fun markIntakesSynced()

    @Query("UPDATE intake_records SET synced = 1 WHERE id = :id")
    suspend fun markIntakeSynced(id: String)

    @Query("UPDATE credit_transactions SET synced = 1 WHERE synced = 0")
    suspend fun markCreditTxSynced()

    @Query("UPDATE credit_transactions SET synced = 1 WHERE id = :id")
    suspend fun markCreditTxSyncedById(id: String)

    @Query("SELECT * FROM skus")
    suspend fun getAllSkusOnce(): List<SkuEntity>

    @Query("SELECT * FROM credit_customers")
    suspend fun getAllCreditCustomersOnce(): List<CreditCustomerEntity>

    @Query("SELECT * FROM audit_logs WHERE synced = 0")
    suspend fun getUnsyncedAudits(): List<AuditLogEntity>

    @Query("SELECT * FROM intake_records WHERE synced = 0")
    suspend fun getUnsyncedIntakes(): List<IntakeRecordEntity>

    @Query("SELECT * FROM stock_ledger WHERE synced = 0")
    suspend fun getUnsyncedLedger(): List<StockLedgerEntity>

    @Query("SELECT * FROM credit_transactions WHERE synced = 0")
    suspend fun getUnsyncedCreditTransactions(): List<CreditTransactionEntity>

    @Transaction
    suspend fun markAllSynced() {
        markLedgerSynced()
        markAuditsSynced()
        markIntakesSynced()
        markCreditTxSynced()
    }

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
        skus: List<SkuEntity>,
        ledger: List<StockLedgerEntity>,
        audits: List<AuditLogEntity>,
        intakes: List<IntakeRecordEntity>,
        customers: List<CreditCustomerEntity>,
        creditTxs: List<CreditTransactionEntity>
    ) {
        clearSkus()
        clearLedger()
        clearAudits()
        clearIntakes()
        clearCreditCustomers()
        clearCreditTransactions()
        insertSkus(skus)
        insertLedgerEntries(ledger)
        insertAuditLogs(audits)
        insertIntakeRecords(intakes)
        insertCreditCustomers(customers)
        insertCreditTransactions(creditTxs)
    }
}
