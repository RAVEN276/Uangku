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
    fun navSettings(lang: String) = if (en(lang)) "Settings" else "Pengaturan"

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

    // Beranda
    fun homeToday(lang: String) = if (en(lang)) "Today" else "Hari ini"
    fun incomeShort(lang: String) = if (en(lang)) "In" else "Masuk"
    fun expenseShort(lang: String) = if (en(lang)) "Out" else "Keluar"
    fun homeRecent(lang: String) = if (en(lang)) "Latest entries" else "Catatan terbaru"
    fun homeOpenBook(lang: String) = if (en(lang)) "Open all in Ledger" else "Buka semua di Buku"
    fun homeEmpty(lang: String) =
        if (en(lang)) "No entries yet. Record your first expense, or turn on notification reading in Settings."
        else "Belum ada catatan. Catat pengeluaran pertama Anda, atau aktifkan pembacaan notifikasi di Pengaturan."
    fun homeOpenSettings(lang: String) = if (en(lang)) "Open settings" else "Buka pengaturan"
    fun settingsLabel(lang: String) = if (en(lang)) "Settings" else "Pengaturan"

    fun spokenKind(lang: String, kind: com.example.domain.AmountKind) = when (kind) {
        com.example.domain.AmountKind.INCOME -> if (en(lang)) "Income" else "Pemasukan"
        com.example.domain.AmountKind.EXPENSE -> if (en(lang)) "Expense" else "Pengeluaran"
        com.example.domain.AmountKind.TRANSFER -> if (en(lang)) "Transfer" else "Transfer"
        com.example.domain.AmountKind.BALANCE -> spokenBalance(lang)
    }

    fun transferTitle(lang: String, from: String, to: String) = if (en(lang)) "$from to $to" else "$from ke $to"
    fun automatic(lang: String) = if (en(lang)) "Automatic" else "Otomatis"
    fun feeNote(lang: String, amount: String) = if (en(lang)) "fee $amount" else "biaya $amount"

    // Lembar Catat
    fun recordTitle(lang: String) = if (en(lang)) "Record" else "Catat"
    fun kindLabel(lang: String, kind: com.example.domain.RecordKind) = when (kind) {
        com.example.domain.RecordKind.EXPENSE -> if (en(lang)) "Out" else "Keluar"
        com.example.domain.RecordKind.INCOME -> if (en(lang)) "In" else "Masuk"
        com.example.domain.RecordKind.TRANSFER -> if (en(lang)) "Move" else "Pindah"
    }
    fun fieldAmount(lang: String) = if (en(lang)) "Amount" else "Nominal"
    fun fieldAccount(lang: String) = if (en(lang)) "Account" else "Rekening"
    fun fieldFrom(lang: String) = if (en(lang)) "From account" else "Dari rekening"
    fun fieldTo(lang: String) = if (en(lang)) "To account" else "Ke rekening"
    fun fieldCategory(lang: String) = if (en(lang)) "Category" else "Kategori"
    fun fieldTitleOptional(lang: String) = if (en(lang)) "Title (optional)" else "Judul (opsional)"
    fun fieldNoteOptional(lang: String) = if (en(lang)) "Note (optional)" else "Catatan (opsional)"
    fun titleHint(lang: String) =
        if (en(lang)) "Left empty, the category name is used." else "Jika kosong, nama kategori dipakai."
    fun fieldFee(lang: String) = if (en(lang)) "Fee (optional)" else "Biaya (opsional)"
    fun recordSave(lang: String) = if (en(lang)) "Record" else "Catat"
    fun problemText(lang: String, p: com.example.domain.RecordProblem) = when (p) {
        com.example.domain.RecordProblem.AMOUNT_MISSING ->
            if (en(lang)) "Enter an amount above zero." else "Isi nominal lebih dari nol."
        com.example.domain.RecordProblem.NEED_TWO_ACCOUNTS ->
            if (en(lang)) "Moving money needs two accounts. Add one in Accounts." else "Pemindahan butuh dua rekening. Tambahkan rekening di Dompet."
        com.example.domain.RecordProblem.SAME_ACCOUNT ->
            if (en(lang)) "Choose two different accounts." else "Pilih dua rekening yang berbeda."
    }

    // Buku
    fun bookTitle(lang: String) = if (en(lang)) "Ledger" else "Buku"
    fun editTitle(lang: String) = if (en(lang)) "Edit entry" else "Ubah catatan"
    fun saveChanges(lang: String) = if (en(lang)) "Save changes" else "Simpan"
    fun deleteEntry(lang: String) = if (en(lang)) "Delete entry" else "Hapus catatan"
    fun deleted(lang: String) = if (en(lang)) "Entry deleted." else "Catatan dihapus."
    fun undo(lang: String) = if (en(lang)) "Undo" else "Batalkan"
    fun searchLabel(lang: String) = if (en(lang)) "Search entries" else "Cari catatan"
    fun filterAll(lang: String) = if (en(lang)) "All" else "Semua"
    fun filterAccount(lang: String) = if (en(lang)) "Account" else "Rekening"
    fun filterKind(lang: String) = if (en(lang)) "Type" else "Jenis"
    fun filterCategory(lang: String) = if (en(lang)) "Category" else "Kategori"
    fun removeFilter(lang: String, name: String) = if (en(lang)) "Remove filter: $name" else "Lepas saringan: $name"
    fun bookEmpty(lang: String) = if (en(lang)) "No entries yet" else "Belum ada catatan"
    fun bookEmptyBody(lang: String) =
        if (en(lang)) "Record an expense or income and it will appear here, grouped by day."
        else "Catat pengeluaran atau pemasukan, lalu catatan muncul di sini per hari."
    fun bookNoMatch(lang: String) = if (en(lang)) "Nothing matches the filters" else "Tidak ada yang cocok dengan saringan"
    fun bookNoMatchBody(lang: String) =
        if (en(lang)) "Clear the filters or change the search text to see your entries."
        else "Hapus saringan atau ubah kata pencarian untuk melihat catatan Anda."
    fun clearFilters(lang: String) = if (en(lang)) "Clear filters" else "Hapus saringan"
    fun bookLoading(lang: String) = if (en(lang)) "Loading entries" else "Memuat catatan"
    fun bookFailed(lang: String) = if (en(lang)) "Entries could not be read" else "Catatan tidak bisa dibaca"
    fun bookFailedBody(lang: String, cause: String) =
        if (en(lang)) "The local database returned an error: $cause." else "Database di perangkat mengembalikan galat: $cause."
    fun retry(lang: String) = if (en(lang)) "Try again" else "Coba lagi"
    fun dayNetShort(lang: String) = if (en(lang)) "Net" else "Selisih"
    fun dayNet(lang: String, signed: String) = if (en(lang)) "Day total $signed" else "Selisih hari ini $signed"
    fun kindName(lang: String, kind: com.example.domain.AmountKind) = spokenKind(lang, kind)
}
