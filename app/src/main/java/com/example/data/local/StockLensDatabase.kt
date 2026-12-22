package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BusinessEntity::class,
        BranchEntity::class,
        SkuEntity::class,
        StockLedgerEntity::class,
        AuditLogEntity::class,
        IntakeRecordEntity::class,
        CreditCustomerEntity::class,
        CreditTransactionEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class StockLensDatabase : RoomDatabase() {
    abstract fun dao(): StockLensDao

    companion object {
        @Volatile
        private var INSTANCE: StockLensDatabase? = null

        fun getInstance(context: Context): StockLensDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StockLensDatabase::class.java,
                    "stocklens_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
