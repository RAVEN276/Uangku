package com.example.ui.util

import com.example.data.model.AccountType

/**
 * Teks layar 3.0. Bahasa Indonesia formal (sapaan "Anda"), bahasa Inggris lugas.
 * Kalimat pendek, pelaku jelas, tanpa kosakata kosong (lihat DESIGN.md).
 */
object V3Strings {
    private fun en(lang: String) = AppStrings.isEn(lang)

    // Navigasi
    fun navHome(lang: String) = if (en(lang)) "Home" else "Beranda"
    fun navBook(lang: String) = if (en(lang)) "Ledger" else "Buku"
    fun navPlan(lang: String) = if (en(lang)) "Plans" else "Rencana"
    fun navWallet(lang: String) = if (en(lang)) "Accounts" else "Dompet"
    // "Setelan" muat di lima tujuan pada 360dp; judul layarnya tetap "Pengaturan".
    fun navSettings(lang: String) = if (en(lang)) "Settings" else "Setelan"

    // Dompet
    fun walletTitle(lang: String) = if (en(lang)) "Accounts" else "Dompet"
    fun walletTotal(lang: String) = if (en(lang)) "Total balance" else "Total saldo"
    fun walletTotalNote(lang: String) =
        if (en(lang)) "Sum of all accounts that are not archived." else "Jumlah seluruh rekening yang tidak diarsipkan."
    fun walletAdd(lang: String) = if (en(lang)) "Add account" else "Tambah rekening"
    fun walletEmptyTitle(lang: String) = if (en(lang)) "No accounts yet" else "Belum ada rekening"
    fun walletEmptyBody(lang: String) =
        if (en(lang)) "Add the places where you keep money, such as cash, a bank, or an e-wallet."
        else "Tambahkan tempat Anda menyimpan uang, misalnya tunai, bank, atau dompet digital."

    fun accountTypeLabel(lang: String, type: String) = when (type) {
        AccountType.CASH -> if (en(lang)) "Cash" else "Tunai"
        AccountType.BANK -> if (en(lang)) "Bank" else "Bank"
        AccountType.EWALLET -> if (en(lang)) "E-wallet" else "Dompet digital"
        else -> type
    }

    fun negativeBalanceNote(lang: String) =
        if (en(lang)) "Balance is below zero. Check the opening balance or entries not yet recorded."
        else "Saldo di bawah nol. Periksa saldo awal atau catatan yang belum masuk."

    // Dialog tambah rekening
    fun addAccountTitle(lang: String) = if (en(lang)) "New account" else "Rekening baru"
    fun fieldName(lang: String) = if (en(lang)) "Account name" else "Nama rekening"
    fun fieldNameHint(lang: String) = if (en(lang)) "For example: BCA" else "Contoh: BCA"
    fun fieldType(lang: String) = if (en(lang)) "Type" else "Jenis"
    fun fieldOpening(lang: String) = if (en(lang)) "Opening balance" else "Saldo awal"
    fun fieldOpeningHint(lang: String) =
        if (en(lang)) "Leave empty to start at zero." else "Kosongkan untuk mulai dari nol."
    fun nameRequired(lang: String) =
        if (en(lang)) "Enter an account name." else "Isi nama rekening."
    fun save(lang: String) = if (en(lang)) "Save account" else "Simpan rekening"
    fun cancel(lang: String) = if (en(lang)) "Cancel" else "Batal"

    // Pembacaan layar untuk jenis nominal
    fun spokenBalance(lang: String) = if (en(lang)) "Balance" else "Saldo"
}
