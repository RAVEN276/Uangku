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
        AccountType.SAVINGS -> if (en(lang)) "Savings target" else "Tabungan target"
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

    // Rencana
    fun planTitle(lang: String) = if (en(lang)) "Plan" else "Rencana"
    fun planLoading(lang: String) = if (en(lang)) "Loading plans" else "Memuat rencana"
    fun planFailed(lang: String) = if (en(lang)) "Plans could not be read" else "Rencana tidak bisa dibaca"

    fun budgetSection(lang: String) = if (en(lang)) "Budgets this month" else "Anggaran bulan ini"
    fun budgetAdd(lang: String) = if (en(lang)) "Add budget" else "Tambah anggaran"
    fun budgetEdit(lang: String) = if (en(lang)) "Edit budget" else "Ubah anggaran"
    fun budgetEmpty(lang: String) =
        if (en(lang)) "No budget yet. Set a spending limit to see how much is left."
        else "Belum ada anggaran. Tetapkan batas belanja untuk melihat sisanya."
    fun budgetName(lang: String, category: String) = when (category) {
        "ALL" -> if (en(lang)) "All spending" else "Semua pengeluaran"
        "DAILY" -> if (en(lang)) "Daily, today" else "Harian, hari ini"
        else -> category
    }
    fun budgetScope(lang: String) = if (en(lang)) "Applies to" else "Berlaku untuk"
    fun budgetLimit(lang: String) = if (en(lang)) "Limit" else "Batas"
    fun budgetLeft(lang: String, left: String, limit: String) =
        if (en(lang)) "$left left of $limit" else "Sisa $left dari $limit"
    fun budgetOver(lang: String, over: String) = if (en(lang)) "Over by $over." else "Lewat $over."
    fun budgetLimitIs(lang: String, limit: String) = if (en(lang)) "Limit $limit" else "Batas $limit"
    fun budgetAllTaken(lang: String) =
        if (en(lang)) "Every scope already has a budget." else "Semua cakupan sudah punya anggaran."
    fun budgetNear(lang: String, percent: Int) =
        if (en(lang)) "$percent% or more is used." else "Sudah terpakai $percent% atau lebih."
    fun budgetDeleted(lang: String) = if (en(lang)) "Budget deleted." else "Anggaran dihapus."
    fun deleteBudget(lang: String) = if (en(lang)) "Delete budget" else "Hapus anggaran"

    fun goalSection(lang: String) = if (en(lang)) "Savings targets" else "Target menabung"
    fun goalAdd(lang: String) = if (en(lang)) "Add target" else "Tambah target"
    fun goalEmpty(lang: String) =
        if (en(lang)) "No target yet. Each target gets its own account, so saving is a transfer, not spending."
        else "Belum ada target. Tiap target punya rekening sendiri, jadi menabung tercatat sebagai pemindahan, bukan pengeluaran."
    fun goalName(lang: String) = if (en(lang)) "Target name" else "Nama target"
    fun goalAmount(lang: String) = if (en(lang)) "Target amount" else "Jumlah target"
    fun goalDate(lang: String) = if (en(lang)) "Target date (optional)" else "Tenggat (opsional)"
    fun goalOpening(lang: String) = if (en(lang)) "Already saved (optional)" else "Sudah terkumpul (opsional)"
    fun goalOpeningHint(lang: String) =
        if (en(lang)) "Fill in only if this money is not counted in another account. It adds to your total balance."
        else "Isi hanya bila uang ini belum tercatat di rekening lain. Jumlahnya menambah total saldo."
    fun goalProgress(lang: String, saved: String, target: String) =
        if (en(lang)) "$saved of $target" else "$saved dari $target"
    fun goalRemaining(lang: String, left: String) = if (en(lang)) "$left to go." else "Kurang $left."
    fun goalDeadline(lang: String, date: String) = if (en(lang)) "Target date: $date." else "Tenggat: $date."
    fun goalReached(lang: String) = if (en(lang)) "Target reached." else "Target tercapai."
    fun goalDeposit(lang: String) = if (en(lang)) "Save" else "Setor"
    fun goalWithdraw(lang: String) = if (en(lang)) "Take out" else "Tarik"
    fun goalDepositTo(lang: String, name: String) = if (en(lang)) "Save to $name" else "Setor ke $name"
    fun goalWithdrawFrom(lang: String, name: String) = if (en(lang)) "Take out of $name" else "Tarik dari $name"
    fun goalDepositNote(lang: String, name: String) = if (en(lang)) "Save to $name" else "Setor ke $name"
    fun goalWithdrawNote(lang: String, name: String) = if (en(lang)) "Take out of $name" else "Tarik dari $name"
    fun goalNoSource(lang: String) =
        if (en(lang)) "Add another account in Accounts first." else "Tambahkan rekening lain di Dompet lebih dulu."
    fun goalLegacy(lang: String, amount: String) =
        if (en(lang)) "$amount was recorded in the old version and has no account yet."
        else "$amount tercatat di versi lama dan belum punya rekening."
    fun goalAttach(lang: String) = if (en(lang)) "Create savings account" else "Buat rekening tabungan"
    fun goalAttachBody(lang: String) =
        if (en(lang)) "The opening balance below is added to your total balance. Enter 0 if the money is not there."
        else "Saldo awal di bawah ini menambah total saldo Anda. Isi 0 bila uangnya sudah tidak ada."
    fun openingBalance(lang: String) = if (en(lang)) "Opening balance" else "Saldo awal"
    fun goalDeleted(lang: String) = if (en(lang)) "Target deleted." else "Target dihapus."
    fun deleteGoal(lang: String) = if (en(lang)) "Delete target" else "Hapus target"
    fun deleteGoalHint(lang: String) =
        if (en(lang)) "An account that still holds money stays in Accounts."
        else "Rekening yang masih berisi uang tetap ada di Dompet."

    fun billSection(lang: String) = if (en(lang)) "Recurring bills" else "Tagihan rutin"
    fun billAdd(lang: String) = if (en(lang)) "Add bill" else "Tambah tagihan"
    fun billEdit(lang: String) = if (en(lang)) "Edit bill" else "Ubah tagihan"
    fun billEmpty(lang: String) =
        if (en(lang)) "No recurring bill yet. Add rent, electricity, or a subscription."
        else "Belum ada tagihan rutin. Tambahkan sewa, listrik, atau langganan."
    fun billName(lang: String) = if (en(lang)) "Bill name" else "Nama tagihan"
    fun billCycleLabel(lang: String) = if (en(lang)) "Repeats" else "Berulang"
    fun billCycle(lang: String, cycle: String) = when (cycle) {
        "Mingguan" -> if (en(lang)) "Weekly" else "Mingguan"
        "Tahunan" -> if (en(lang)) "Yearly" else "Tahunan"
        else -> if (en(lang)) "Monthly" else "Bulanan"
    }
    fun billDueDay(lang: String) = if (en(lang)) "Due day of month (1 to 31)" else "Tanggal jatuh tempo (1 sampai 31)"
    fun billDueText(lang: String) = if (en(lang)) "Due (optional)" else "Jatuh tempo (opsional)"
    fun billPaid(lang: String, cycle: String) = when (cycle) {
        "Mingguan" -> if (en(lang)) "Paid this week." else "Sudah dibayar minggu ini."
        "Tahunan" -> if (en(lang)) "Paid this year." else "Sudah dibayar tahun ini."
        else -> if (en(lang)) "Paid this month." else "Sudah dibayar bulan ini."
    }
    fun billUnpaid(lang: String, cycle: String) = when (cycle) {
        "Mingguan" -> if (en(lang)) "Not paid this week." else "Belum dibayar minggu ini."
        "Tahunan" -> if (en(lang)) "Not paid this year." else "Belum dibayar tahun ini."
        else -> if (en(lang)) "Not paid this month." else "Belum dibayar bulan ini."
    }
    fun billOverdue(lang: String) = if (en(lang)) "Past the due date." else "Lewat jatuh tempo."
    fun billPay(lang: String) = if (en(lang)) "Paid" else "Sudah bayar"
    fun billPayNamed(lang: String, name: String) = if (en(lang)) "Mark $name paid" else "Sudah bayar $name"
    fun billPayFrom(lang: String) = if (en(lang)) "Paid from" else "Dibayar dari"
    fun billPayNote(lang: String, name: String) = if (en(lang)) "Bill: $name" else "Bayar tagihan: $name"
    fun billRecorded(lang: String) = if (en(lang)) "Payment recorded." else "Pembayaran dicatat."
    fun billDeleted(lang: String) = if (en(lang)) "Bill deleted." else "Tagihan dihapus."
    fun deleteBill(lang: String) = if (en(lang)) "Delete bill" else "Hapus tagihan"
    fun editNamed(lang: String, name: String) = if (en(lang)) "Edit $name" else "Ubah $name"
    fun edit(lang: String) = if (en(lang)) "Edit" else "Ubah"
    fun needAmount(lang: String) = if (en(lang)) "Enter an amount above zero." else "Isi nominal lebih dari nol."
    fun needName(lang: String) = if (en(lang)) "Enter a name." else "Isi nama."
    fun needDay(lang: String) = if (en(lang)) "Enter a day from 1 to 31." else "Isi tanggal 1 sampai 31."
}
