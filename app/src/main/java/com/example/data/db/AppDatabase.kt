package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Account
import com.example.data.model.PendingEvent
import com.example.data.model.Transfer
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.SavingGoal
import com.example.data.model.RecurringBill

@Database(
    entities = [
        Transaction::class, Budget::class, Account::class, Transfer::class,
        PendingEvent::class, SavingGoal::class, RecurringBill::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Ensure saving_goals table exists
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saving_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `title` TEXT NOT NULL, 
                        `targetAmount` REAL NOT NULL, 
                        `currentAmount` REAL NOT NULL, 
                        `targetDate` TEXT NOT NULL, 
                        `category` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                // Ensure recurring_bills table exists
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_bills` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `title` TEXT NOT NULL, 
                        `amount` REAL NOT NULL, 
                        `category` TEXT NOT NULL, 
                        `billingCycle` TEXT NOT NULL, 
                        `dueDate` TEXT NOT NULL, 
                        `lastClaimedTimestamp` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                // Ensure bankSource column and timestamp index are present
                try {
                    db.execSQL("ALTER TABLE `transactions` ADD COLUMN `bankSource` TEXT DEFAULT NULL")
                } catch (_: Exception) {
                    // Column already present in existing schema
                }
                try {
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_timestamp` ON `transactions` (`timestamp`)")
                } catch (_: Exception) {
                    // Index already present
                }
            }
        }

        /**
         * v3: rekening, transfer, dan antrean notifikasi yang perlu dikonfirmasi.
         * Semua transaksi lama masuk ke rekening bawaan "Dompet" (id 1).
         * Simulasi "koneksi bank" dari v2 dibuang beserta transaksi contohnya.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `providerKey` TEXT, `initialBalance` REAL NOT NULL, `isArchived` INTEGER NOT NULL DEFAULT 0, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `accounts` (`id`, `name`, `type`, `providerKey`, `initialBalance`, `isArchived`, `createdAt`) " +
                        "VALUES (1, 'Dompet', 'CASH', NULL, 0.0, 0, ${System.currentTimeMillis()})"
                )

                db.execSQL("DELETE FROM `transactions` WHERE `bankSource` LIKE '% Sandbox'")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `accountId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transfers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fromAccountId` INTEGER NOT NULL, `toAccountId` INTEGER NOT NULL, `amount` REAL NOT NULL, `fee` REAL NOT NULL, `timestamp` INTEGER NOT NULL, `note` TEXT NOT NULL, `source` TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_timestamp` ON `transfers` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_fromAccountId` ON `transfers` (`fromAccountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_toAccountId` ON `transfers` (`toAccountId`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `packageName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `postTime` INTEGER NOT NULL, `suggestedKind` TEXT, `suggestedAmount` REAL, `confidence` INTEGER NOT NULL, `status` TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_events_postTime` ON `pending_events` (`postTime`)")

                db.execSQL("DROP TABLE IF EXISTS `bank_connections`")
            }
        }

        /**
         * v4: tambah kolom isConfirmed pada accounts agar rekening yang dibuat otomatis
         * dari notifikasi menunggu konfirmasi pengguna sebelum dihitung ke total saldo.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `isConfirmed` INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "uangku_database"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigrationOnDowngrade(false)
                .build().also { INSTANCE = it }
            }
        }
    }
}
