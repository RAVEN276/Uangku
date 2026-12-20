package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Id rekening bawaan "Dompet". Transaksi dari v2 dan catatan tanpa rekening masuk ke sini. */
const val DEFAULT_ACCOUNT_ID = 1

object AccountType {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val EWALLET = "EWALLET"
    /** Rekening milik satu target menabung. Saldonya adalah jumlah terkumpul. */
    const val SAVINGS = "SAVINGS"
}

/** Tempat uang disimpan: dompet tunai, rekening bank, atau e-wallet. */
@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // AccountType.*
    val providerKey: String? = null, // mis. "bca", "shopeepay"; dipakai mencocokkan notifikasi
    val initialBalance: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["timestamp"]), Index(value = ["accountId"])]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val amount: Double,
    val type: String, // "INCOME" or "EXPENSE"
    val category: String, // "Makanan", "Sewa", "Transportasi", "Gaji", "Investasi", "Belanja", "Koneksi Bank", "Lainnya"
    val timestamp: Long = System.currentTimeMillis(),
    val bankSource: String? = null, // nama sumber notifikasi, mis. "BCA"
    @ColumnInfo(defaultValue = "1") val accountId: Int = DEFAULT_ACCOUNT_ID
)

/**
 * Pemindahan dana antar-rekening milik sendiri (mis. ShopeePay ke BCA).
 * Bukan pemasukan atau pengeluaran, jadi tidak masuk total pemasukan/pengeluaran.
 * [fee] ditanggung rekening asal.
 */
@Entity(
    tableName = "transfers",
    indices = [Index(value = ["timestamp"]), Index(value = ["fromAccountId"]), Index(value = ["toAccountId"])]
)
data class Transfer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fromAccountId: Int,
    val toAccountId: Int,
    val amount: Double,
    val fee: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = "",
    val source: String = TransferSource.MANUAL
)

object TransferSource {
    const val MANUAL = "MANUAL"
    const val NOTIFICATION = "NOTIFICATION"
}

/**
 * Notifikasi yang belum bisa dipastikan jenisnya. Menunggu konfirmasi pengguna
 * supaya tidak mengotori laporan dan tidak hilang diam-diam.
 */
@Entity(tableName = "pending_events", indices = [Index(value = ["postTime"])])
data class PendingEvent(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val title: String,
    val body: String,
    val postTime: Long,
    val suggestedKind: String? = null, // INCOME / EXPENSE / TRANSFER; null = tidak ada saran
    val suggestedAmount: Double? = null,
    val confidence: Int = 0, // 0-100
    val status: String = PendingStatus.OPEN
)

object PendingStatus {
    const val OPEN = "OPEN"
    const val CONFIRMED = "CONFIRMED"
    const val DISMISSED = "DISMISSED"
}

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey val category: String, // "ALL" or specific categories
    val limitAmount: Double,
    val alertThresholdPercent: Int = 80 // alert trigger percentage (e.g. 80%)
)

@Entity(tableName = "saving_goals")
data class SavingGoal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val targetDate: String, // e.g. "Desember 2026"
    val category: String, // "Liburan", "Gawai", "Dana Darurat", "Kendaraan", "Lainnya"
    /**
     * Rekening tempat uang target ini disimpan. Null untuk target dari versi lama:
     * jumlahnya masih di [currentAmount] sampai pengguna membuatkan rekening.
     */
    val accountId: Int? = null
)

@Entity(tableName = "recurring_bills")
data class RecurringBill(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val amount: Double,
    val category: String, // "Makanan", "Hiburan", "Sewa", "Transportasi", "Lainnya"
    val billingCycle: String, // "Bulanan", "Mingguan", "Tahunan"
    val dueDate: String, // "Tanggal 10" atau "Setiap tanggal 5"
    val lastClaimedTimestamp: Long = 0
)

fun Transaction.getCleanTitle(): String {
    return this.title
        .replace(" (BCA)", "")
        .replace(" (Mandiri)", "")
        .replace(" (BNI)", "")
        .replace(" (BRI)", "")
        .replace(" (OVO)", "")
        .replace(" (GoPay)", "")
        .replace(" (ShopeePay)", "")
        .replace(" (Bank Notifikasi)", "")
}

data class SavingChallenge(
    val id: String,
    val title: String,
    val description: String,
    val targetAmount: Double,
    val amountPerCheckIn: Double,
    val currentProgress: Int, // Jumlah check-in yang selesai
    val targetProgress: Int,  // Target jumlah check-in (misal 10)
    val scheduleText: String, // misal "Setiap hari Jumat"
    val status: String = "ACTIVE" // "ACTIVE", "COMPLETED"
)

data class VirtualBadge(
    val id: String,
    val name: String,
    val description: String,
    val icon: String, // kunci ikon: "shield", "target", "trophy", "crown", "star" (dipetakan ke ikon Material di UI)
    val isUnlocked: Boolean = false,
    val unlockProgressText: String = ""
)

