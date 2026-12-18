package com.example.domain

/** Jenis catatan yang bisa dibuat dari lembar Catat. */
enum class RecordKind { EXPENSE, INCOME, TRANSFER }

/**
 * Kategori disimpan sebagai teks Indonesia di database (dipakai anggaran dan grafik),
 * jadi daftar ini tidak diterjemahkan.
 */
object RecordCategories {
    val expense = listOf("Makanan", "Belanja", "Transportasi", "Tagihan", "Hiburan", "Kesehatan", "Sewa", "Lainnya")
    val income = listOf("Gaji", "Bonus", "Investasi", "Penjualan", "Hadiah", "Lainnya")

    fun forKind(kind: RecordKind): List<String> = when (kind) {
        RecordKind.INCOME -> income
        else -> expense
    }

    fun defaultFor(kind: RecordKind): String = forKind(kind).first()
}

enum class RecordProblem { AMOUNT_MISSING, NEED_TWO_ACCOUNTS, SAME_ACCOUNT }

/** Isian lembar Catat. Tanpa dependensi Android supaya aturannya bisa diuji langsung. */
data class RecordDraft(
    val kind: RecordKind,
    val amount: Double,
    val fromAccountId: Int,
    val toAccountId: Int? = null,
    val category: String = RecordCategories.defaultFor(kind),
    val title: String = "",
    val fee: Double = 0.0,
    val timestamp: Long? = null,
) {
    /** Masalah pertama yang menghalangi penyimpanan, atau null bila siap. */
    fun problem(accountCount: Int): RecordProblem? {
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) return RecordProblem.AMOUNT_MISSING
        if (kind == RecordKind.TRANSFER) {
            if (accountCount < 2) return RecordProblem.NEED_TWO_ACCOUNTS
            if (toAccountId == null || toAccountId == fromAccountId) return RecordProblem.SAME_ACCOUNT
        }
        return null
    }

    /** Judul kosong memakai nama kategori, supaya catatan cepat tetap terbaca di Buku. */
    fun effectiveTitle(): String = title.trim().ifBlank { category }
}
