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

    // Pindai struk
    fun scanReceipt(lang: String) = if (en(lang)) "Scan receipt" else "Pindai struk"
    fun scanReceiptSubtitle(lang: String) =
        if (en(lang)) "Take a photo or choose a receipt image. Text is read on this device for you to review before saving."
        else "Potret atau pilih foto struk belanja. Teks dibaca di perangkat ini untuk Anda periksa sebelum disimpan."
    fun scanTargetAccount(lang: String, name: String) =
        if (en(lang)) "Recorded to account: $name" else "Dicatat ke rekening: $name"
    fun scanEmptyHint(lang: String) =
        if (en(lang)) "Place the receipt so the merchant name and total amount are clearly legible."
        else "Siapkan struk dengan nama toko dan total nominal yang terbaca jelas."
    fun scanTakePhoto(lang: String) = if (en(lang)) "Take photo" else "Ambil foto"
    fun scanPickGallery(lang: String) = if (en(lang)) "Choose from gallery" else "Pilih dari galeri"
    fun scanSwitchManual(lang: String) = if (en(lang)) "Enter manually instead" else "Catat manual saja"
    fun scanProcessing(lang: String) =
        if (en(lang)) "Reading receipt text on device..." else "Membaca teks struk di perangkat..."
    fun scanResultReady(lang: String) =
        if (en(lang)) "Extracted details are ready for review." else "Hasil pembacaan siap Anda periksa."
    fun scanResultMissingAmount(lang: String) =
        if (en(lang)) "Text was read, but total amount was not found. Enter the amount below."
        else "Teks terbaca, tetapi total nominal belum ditemukan. Silakan isi nominal di bawah."
    fun scanFailedTitle(lang: String) =
        if (en(lang)) "Receipt text could not be read" else "Teks struk belum bisa dibaca"
    fun scanFailedBody(lang: String, cause: String) =
        if (en(lang)) "Local recognition failed ($cause). Retake the photo or fill in details below."
        else "Pembacaan lokal gagal ($cause). Foto ulang atau isi rincian di bawah."
    fun scanMerchantLabel(lang: String) = if (en(lang)) "Title or merchant" else "Judul atau nama toko"
    fun scanMerchantPlaceholder(lang: String) =
        if (en(lang)) "For example: Corner Store, Cafe" else "Contoh: Indomaret, Warung Makan"
    fun scanAmountLabel(lang: String, currencyCode: String) =
        if (en(lang)) "Amount ($currencyCode)" else "Nominal ($currencyCode)"
    fun scanItemsHeading(lang: String, count: Int) =
        if (en(lang)) "Detected items ($count)" else "Rincian terbaca ($count)"
    fun scanRawToggle(lang: String) = if (en(lang)) "View raw receipt text" else "Lihat teks asli struk"
    fun scanRawHint(lang: String) =
        if (en(lang)) "Tap a line to copy it into amount or title."
        else "Ketuk baris untuk menyalin ke nominal atau judul."
    fun scanRawCopiedAmount(lang: String, digits: String) =
        if (en(lang)) "Amount set to $digits." else "Nominal diset ke $digits."
    fun scanRawCopiedMerchant(lang: String, text: String) =
        if (en(lang)) "Title set to $text." else "Judul diset ke $text."
    fun scanRetake(lang: String) = if (en(lang)) "Retake photo" else "Foto ulang"
    fun scanSave(lang: String) = if (en(lang)) "Save entry" else "Simpan catatan"
    fun scanSavedToast(lang: String) = if (en(lang)) "Receipt entry saved." else "Catatan struk disimpan."
    fun scanInvalidAmount(lang: String) = if (en(lang)) "Enter an amount above zero." else "Isi nominal lebih dari nol."
    fun scanCameraDenied(lang: String) =
        if (en(lang)) "Camera permission is needed to photograph receipts."
        else "Izin kamera diperlukan untuk memotret struk."
    fun scanGalleryError(lang: String) =
        if (en(lang)) "Selected image could not be read." else "Foto dari galeri belum bisa dibaca."
    fun scanDefaultTitle(lang: String) = if (en(lang)) "Receipt purchase" else "Belanja struk"
    fun scanPreviewDescription(lang: String) = if (en(lang)) "Receipt preview" else "Pratinjau foto struk"

    // Peringatan anggaran satu baris di Beranda
    fun homeBudgetWarning(lang: String, warning: com.example.domain.BudgetWarning, money: com.example.domain.MoneyFormat): String {
        val spentStr = money.magnitude(warning.spent)
        val limitStr = money.magnitude(warning.limit)
        val targetName = when (warning.category) {
            "ALL" -> if (en(lang)) "Monthly budget" else "Anggaran bulan ini"
            "DAILY" -> if (en(lang)) "Today's budget" else "Anggaran hari ini"
            else -> if (en(lang)) "${com.example.ui.util.AppStrings.translateCategory(warning.category, "en")} budget"
            else "Anggaran ${warning.category}"
        }
        return if (warning.exceeded) {
            if (en(lang)) "$targetName exceeded (${warning.percent}%): $spentStr of $limitStr."
            else "$targetName lewat batas (${warning.percent}%): $spentStr dari $limitStr."
        } else {
            if (en(lang)) "$targetName reached ${warning.percent}%: $spentStr of $limitStr."
            else "$targetName terpakai ${warning.percent}%: $spentStr dari $limitStr."
        }
    }

    // Laporan
    fun navReports(lang: String) = if (en(lang)) "Reports" else "Laporan"
    fun openReports(lang: String) = if (en(lang)) "View reports" else "Lihat laporan"
    fun backLabel(lang: String) = if (en(lang)) "Back" else "Kembali"
    fun reportsLoading(lang: String) = if (en(lang)) "Loading report" else "Memuat laporan"
    fun reportsFailed(lang: String) = if (en(lang)) "Report could not be read" else "Laporan belum bisa dibaca"
    fun reportsEmptyTitle(lang: String) = if (en(lang)) "No entries to summarize yet" else "Belum ada catatan untuk dirangkum"
    fun reportsEmptyBody(lang: String) =
        if (en(lang)) "Record your expenses or income so monthly comparisons, category shares, and 7-day estimates appear here."
        else "Catat pemasukan atau pengeluaran Anda agar ringkasan bulanan, porsi kategori, dan perkiraan 7 hari muncul di sini."
    fun reportsTransferFootnote(lang: String) =
        if (en(lang)) "Transfers between your own accounts are not counted as income or expense."
        else "Transfer antar rekening sendiri tidak dihitung sebagai pemasukan atau pengeluaran."

    fun reportMonthQuestion(lang: String) =
        if (en(lang)) "What came in and went out this month?"
        else "Berapa pemasukan dan pengeluaran bulan ini?"
    fun reportSavingsRate(lang: String, pct: Int) =
        if (en(lang)) "Saved rate: $pct% of income" else "Sisa bersih: $pct% dari pemasukan"

    fun reportFourMonthQuestion(lang: String) =
        if (en(lang)) "How do income and expenses compare over the last 4 months?"
        else "Bagaimana pemasukan dan pengeluaran 4 bulan terakhir?"
    fun reportFourMonthAvgOut(lang: String) = if (en(lang)) "4-month avg out" else "Rata-rata keluar 4 bulan"
    fun reportFourMonthAvgIn(lang: String) = if (en(lang)) "4-month avg in" else "Rata-rata masuk 4 bulan"
    fun reportHighestMonth(lang: String) = if (en(lang)) "Highest spending month" else "Bulan keluar terbesar"
    fun reportMonthTopCategory(lang: String, category: String, amount: String) =
        if (en(lang)) "Largest: $category ($amount)" else "Terbesar: $category ($amount)"

    fun reportCategoryQuestion(lang: String) =
        if (en(lang)) "Expenses by category, this month"
        else "Pengeluaran per kategori, bulan ini"
    fun reportNoMonthExpense(lang: String) =
        if (en(lang)) "No expenses recorded in this month yet."
        else "Belum ada pengeluaran yang dicatat pada bulan ini."

    fun reportForecastQuestion(lang: String) =
        if (en(lang)) "What is the 7-day spending estimate?"
        else "Berapa perkiraan pengeluaran 7 hari ke depan?"
    fun reportForecastBasis(lang: String) =
        if (en(lang)) "Estimate from your own entries (Holt smoothing)"
        else "Perkiraan dari catatan Anda"
    fun reportDailyBurn(lang: String) = if (en(lang)) "Recent daily pace" else "Rata-rata keluar harian"
    fun reportHealthScoreTitle(lang: String) = if (en(lang)) "Entry health score" else "Skor kesehatan catatan"
    fun reportHealthScoreValue(lang: String, score: Int) = "$score / 100"
    fun reportHealthLabel(lang: String, score: Int): String = when {
        score >= 85 -> if (en(lang)) "Controlled" else "Terkendali"
        score >= 70 -> if (en(lang)) "Steady" else "Stabil"
        score >= 50 -> if (en(lang)) "Needs attention" else "Perlu perhatian"
        else -> if (en(lang)) "Spending exceeds income" else "Keluar melampaui masuk"
    }

    // Pengaturan v3
    fun settingsProfileSection(lang: String) = if (en(lang)) "Profile" else "Profil"
    fun settingsDisplayName(lang: String) = if (en(lang)) "Nickname" else "Nama panggilan"
    fun settingsEditNameTitle(lang: String) = if (en(lang)) "Change nickname" else "Ubah nama panggilan"
    fun settingsNameEmpty(lang: String) = if (en(lang)) "Enter your nickname." else "Isi nama panggilan Anda."
    fun settingsNameSaved(lang: String, name: String) = if (en(lang)) "Nickname updated to $name." else "Nama diubah menjadi $name."
    fun settingsSaveAction(lang: String) = if (en(lang)) "Save" else "Simpan"

    fun settingsSecuritySection(lang: String) = if (en(lang)) "Security" else "Keamanan"
    fun settingsPinTitle(lang: String) = if (en(lang)) "PIN lock" else "Kunci PIN"
    fun settingsPinSubtitle(lang: String) =
        if (en(lang)) "Require a 4-digit PIN when opening the app."
        else "Minta PIN 4 digit setiap kali Anda membuka aplikasi."
    fun settingsPinHonestNote(lang: String) =
        if (en(lang)) "A PIN locks the app screen; it does not encrypt data on your device."
        else "PIN mengunci layar aplikasi, bukan mengenkripsi data di perangkat."
    fun settingsPinDialogTitle(lang: String) = if (en(lang)) "Set 4-digit PIN" else "Atur PIN 4 digit"
    fun settingsPinFieldLabel(lang: String) = if (en(lang)) "4-digit PIN" else "PIN 4 digit"
    fun settingsPinInvalid(lang: String) = if (en(lang)) "Enter 4 numbers." else "Isi 4 angka."
    fun settingsPinSaved(lang: String) = if (en(lang)) "PIN saved." else "PIN tersimpan."
    fun settingsChangePin(lang: String) = if (en(lang)) "Change PIN" else "Ubah PIN"
    fun settingsBiometricTitle(lang: String) = if (en(lang)) "Fingerprint unlock" else "Buka dengan sidik jari"
    fun settingsBiometricReady(lang: String) =
        if (en(lang)) "Use the fingerprint sensor after enabling a PIN."
        else "Gunakan sensor sidik jari perangkat setelah PIN aktif."
    fun settingsBiometricNeedPin(lang: String) =
        if (en(lang)) "Turn on PIN lock first to use fingerprint."
        else "Nyalakan kunci PIN terlebih dahulu untuk memakai sidik jari."
    fun settingsBiometricUnavailable(lang: String) =
        if (en(lang)) "No strong fingerprint sensor is registered on this device."
        else "Sensor sidik jari belum tersedia atau belum didaftarkan di perangkat ini."
    fun settingsLockNow(lang: String) = if (en(lang)) "Lock app now" else "Kunci aplikasi sekarang"
    fun settingsLockNowAction(lang: String) = if (en(lang)) "Lock" else "Kunci"

    fun settingsNotifSection(lang: String) = if (en(lang)) "Notifications" else "Notifikasi"
    fun settingsNotifAccessStatus(lang: String) = if (en(lang)) "Access status" else "Status akses"
    fun settingsNotifStatusActive(lang: String) = if (en(lang)) "Active" else "Aktif"
    fun settingsNotifStatusNeedsPermission(lang: String) = if (en(lang)) "Permission needed" else "Izin diperlukan"
    fun settingsNotifStatusPaused(lang: String) = if (en(lang)) "Off" else "Nonaktif"
    fun settingsNotifToggleTitle(lang: String) = if (en(lang)) "Read bank and e-wallet notifications" else "Baca notifikasi bank dan dompet digital"
    fun settingsNotifToggleSubtitle(lang: String) =
        if (en(lang)) "Inspect only official apps on your list; OTP and promo messages are skipped."
        else "Hanya memeriksa aplikasi resmi di daftar; OTP dan promo dilewati."
    fun autoNotifChannelName(lang: String) =
        if (en(lang)) "Auto-recorded entries" else "Catatan otomatis"
    fun autoNotifChannelDesc(lang: String) =
        if (en(lang)) "Local alerts for auto-recorded transactions, transfers, and items waiting for your decision."
        else "Notifikasi lokal saat transaksi atau pemindahan dana tercatat otomatis dan saat ada item Perlu dicek."
    fun settingsAutoRecordNotifTitle(lang: String) =
        if (en(lang)) "Notify when auto-recorded" else "Beri tahu saat ada catatan otomatis"
    fun settingsAutoRecordNotifSubtitle(lang: String) =
        if (en(lang)) "Show a local notification for auto-recorded income, expenses, and transfers. Amounts stay hidden on the lock screen."
        else "Tampilkan notifikasi lokal untuk pemasukan, pengeluaran, dan pemindahan dana otomatis. Nominal disembunyikan di layar kunci."
    fun settingsReviewNotifTitle(lang: String) =
        if (en(lang)) "Notify when items need review" else "Beri tahu saat ada yang perlu dicek"
    fun settingsReviewNotifSubtitle(lang: String) =
        if (en(lang)) "Show one summary alert with the open count only, without amounts or account names."
        else "Tampilkan satu notifikasi berisi jumlah antrean saja, tanpa nominal atau nama rekening."
    fun settingsPostNotifDeniedNote(lang: String) =
        if (en(lang)) "Android notification permission is off. Auto-recording still runs in the background. To show alerts, open App settings > Notifications and allow notifications."
        else "Izin notifikasi Android belum aktif. Pencatatan otomatis tetap berjalan. Untuk menampilkan notifikasi, buka Pengaturan aplikasi > Notifikasi lalu izinkan notifikasi."
    fun settingsPostNotifOpenAction(lang: String) =
        if (en(lang)) "Open notification settings" else "Buka pengaturan notifikasi"
    fun settingsPostNotifOpenFailed(lang: String) =
        if (en(lang)) "Could not open app notification settings."
        else "Pengaturan notifikasi aplikasi tidak dapat dibuka di perangkat ini."
    fun settingsNotifSystemTitle(lang: String) = if (en(lang)) "System notification access" else "Izin akses notifikasi Android"
    fun settingsNotifSystemSubtitle(lang: String) =
        if (en(lang)) "Open Android settings to allow notification reading."
        else "Buka pengaturan Android untuk mengizinkan pembacaan notifikasi."
    fun settingsNotifSystemOpenFailed(lang: String) =
        if (en(lang)) "Could not open Android notification access settings."
        else "Pengaturan akses notifikasi Android tidak dapat dibuka di perangkat ini."
    fun settingsNotifAppsTitle(lang: String) = if (en(lang)) "Apps read" else "Aplikasi yang dibaca"
    fun settingsNotifAppsCount(lang: String, enabled: Int, total: Int) =
        if (en(lang)) "$enabled of $total official apps active"
        else "$enabled dari $total aplikasi resmi aktif"
    fun settingsNotifAppsSheetNote(lang: String) =
        if (en(lang)) "Only notifications from active official apps are checked. OTP, promos, and balance info are ignored."
        else "Hanya notifikasi dari aplikasi resmi yang aktif di sini yang diperiksa. OTP, promo, dan info saldo diabaikan."
    fun settingsAppGroupBank(lang: String) = if (en(lang)) "Banks" else "Bank"
    fun settingsAppGroupWallet(lang: String) = if (en(lang)) "E-wallets" else "Dompet digital"
    fun settingsDismissedTitle(lang: String) = if (en(lang)) "Ignored (7 days)" else "Diabaikan (7 hari)"
    fun settingsDismissedEmptyShort(lang: String) = if (en(lang)) "None" else "Tidak ada"
    fun settingsDismissedCount(lang: String, count: Int) =
        if (en(lang)) "$count ignored notifications" else "$count notifikasi diabaikan"
    fun settingsDismissedEmptyTitle(lang: String) =
        if (en(lang)) "No ignored notifications in the last 7 days."
        else "Belum ada notifikasi yang diabaikan dalam 7 hari terakhir."
    fun settingsDismissedEmptyBody(lang: String) =
        if (en(lang)) "Notifications you mark as not a transaction stay here for 7 days so you can recover mistakes."
        else "Notifikasi yang Anda tandai bukan transaksi disimpan selama 7 hari agar salah buang bisa dipulihkan."
    fun settingsRestoreAction(lang: String) = if (en(lang)) "Restore" else "Pulihkan"
    fun settingsRestoredMessage(lang: String) =
        if (en(lang)) "Moved back to Needs review."
        else "Dikembalikan ke daftar Perlu dicek."

    fun settingsAccountsSection(lang: String) = if (en(lang)) "Accounts" else "Rekening"
    fun settingsArchivedTag(lang: String) = if (en(lang)) "Archived" else "Diarsipkan"
    fun settingsArchiveAccount(lang: String) = if (en(lang)) "Archive account" else "Arsipkan rekening"
    fun settingsUnarchiveAccount(lang: String) = if (en(lang)) "Restore account" else "Aktifkan kembali"
    fun settingsDefaultAccountLockedNote(lang: String) =
        if (en(lang)) "Default cash account cannot be archived because older entries depend on it."
        else "Rekening bawaan tidak dapat diarsipkan karena dipakai catatan lama."
    fun settingsEditAccountTitle(lang: String) = if (en(lang)) "Edit account" else "Ubah rekening"
    fun settingsAccountArchivedMessage(lang: String, name: String) =
        if (en(lang)) "$name archived." else "$name diarsipkan."
    fun settingsAccountUnarchivedMessage(lang: String, name: String) =
        if (en(lang)) "$name restored." else "$name diaktifkan kembali."

    fun settingsLanguageCurrencySection(lang: String) =
        if (en(lang)) "Language and currency" else "Bahasa dan mata uang"
    fun settingsLanguageLabel(lang: String) = if (en(lang)) "Language" else "Bahasa"
    fun settingsLanguageSystem(lang: String) = if (en(lang)) "Follow device" else "Ikuti perangkat"
    fun settingsLanguageSystemShort(lang: String) = if (en(lang)) "System" else "Sistem"
    fun settingsLanguageFollowingNote(lang: String, resolvedLang: String): String {
        val activeName = if (en(resolvedLang)) "English" else "Indonesia"
        return if (en(lang)) "Following device language ($activeName)."
        else "Mengikuti bahasa perangkat ($activeName)."
    }
    fun settingsCurrencyLabel(lang: String) = if (en(lang)) "Currency" else "Mata uang"
    fun settingsUsdRateLabel(lang: String) = if (en(lang)) "USD rate" else "Kurs acuan USD"
    fun settingsChangeRate(lang: String) = if (en(lang)) "Edit rate" else "Ubah kurs"
    fun settingsEditRateTitle(lang: String) = if (en(lang)) "USD to IDR rate" else "Kurs 1 USD ke Rupiah"
    fun settingsRateHint(lang: String) =
        if (en(lang)) "Enter a positive integer for 1 USD in Rupiah."
        else "Masukkan nilai 1 USD dalam Rupiah."
    fun settingsRateInvalid(lang: String) = if (en(lang)) "Enter a rate above zero." else "Isi nilai kurs lebih dari nol."
    fun settingsRateUpdated(lang: String, rateFormatted: String) =
        if (en(lang)) "Rate updated: 1 USD = $rateFormatted."
        else "Kurs diperbarui: 1 USD = $rateFormatted."

    fun settingsBackupSection(lang: String) = if (en(lang)) "Backup" else "Cadangan"
    fun settingsBackupJsonTitle(lang: String) = if (en(lang)) "Back up to JSON" else "Cadangkan (JSON)"
    fun settingsBackupJsonSubtitle(lang: String) =
        if (en(lang)) "Save all records, review queue, and app settings to Downloads. PIN lock stays on this device."
        else "Simpan seluruh data, antrean notifikasi, dan pengaturan ke folder Download. Kunci PIN tetap di perangkat."
    fun settingsRestoreJsonTitle(lang: String) = if (en(lang)) "Restore from JSON" else "Pulihkan dari JSON"
    fun settingsRestoreJsonSubtitle(lang: String) =
        if (en(lang)) "Replace local records and settings from a backup file. Supports older v1 and v2 backups; PIN is not overwritten."
        else "Ganti seluruh data dan pengaturan dari berkas cadangan. Mendukung format lama v1/v2; kunci PIN tidak ditimpa."
    fun settingsRestoreSummary(lang: String, txCount: Int, accountCount: Int, withSettings: Boolean): String = when {
        withSettings && en(lang) -> "Restored $txCount entries, $accountCount accounts, and app settings. PIN lock was kept unchanged."
        withSettings -> "Berhasil memulihkan $txCount transaksi, $accountCount rekening, dan pengaturan. Kunci PIN tidak diubah."
        en(lang) -> "Restored $txCount entries and $accountCount accounts."
        else -> "Berhasil memulihkan $txCount transaksi dan $accountCount rekening."
    }
    fun settingsExportCsvTitle(lang: String) = if (en(lang)) "Export CSV" else "Ekspor CSV"
    fun settingsExportCsvSubtitle(lang: String) =
        if (en(lang)) "Save entries and transfers as a CSV table in Downloads."
        else "Simpan catatan dan transfer sebagai berkas CSV di folder Download."
    fun settingsExportPdfTitle(lang: String) = if (en(lang)) "Export PDF" else "Ekspor PDF"
    fun settingsExportPdfSubtitle(lang: String) =
        if (en(lang)) "Generate a ledger PDF statement in Downloads, ready to preview or share."
        else "Buat laporan buku kas PDF di folder Download untuk dilihat atau dibagikan."
    fun settingsCsvSaved(lang: String, path: String) =
        if (en(lang)) "CSV saved to $path." else "CSV disimpan di $path."
    fun settingsPdfSaved(lang: String, path: String) =
        if (en(lang)) "PDF saved to $path." else "PDF disimpan di $path."
    fun settingsPdfPreviewTitle(lang: String) = if (en(lang)) "Ledger PDF statement" else "Pratinjau laporan PDF"
    fun settingsPdfShareAction(lang: String) = if (en(lang)) "Share PDF" else "Bagikan PDF"
    fun settingsShareFailed(lang: String) =
        if (en(lang)) "No app on this device can share the PDF." else "Tidak ada aplikasi di perangkat ini untuk membagikan PDF."

    fun settingsAppearanceSection(lang: String) = if (en(lang)) "Appearance" else "Tampilan"
    fun settingsDarkThemeTitle(lang: String) = if (en(lang)) "Dark theme" else "Tema gelap"
    fun settingsDarkThemeSubtitle(lang: String) =
        if (en(lang)) "Deep ink paper surface for night use." else "Kertas gelap untuk pemakaian malam hari."
    fun settingsDynamicColorTitle(lang: String) = if (en(lang)) "Dynamic colors" else "Warna dinamis"
    fun settingsDynamicColorSubtitle(lang: String) =
        if (en(lang)) "Follow system wallpaper colors on Android 12 and newer."
        else "Ikuti warna latar perangkat pada Android 12 ke atas."

    fun settingsAboutSection(lang: String) = if (en(lang)) "About" else "Tentang"
    fun settingsVersionLabel(lang: String) = if (en(lang)) "Version" else "Versi"
    fun settingsStorageNoteTitle(lang: String) = if (en(lang)) "Local storage and backups" else "Penyimpanan lokal"
    fun settingsStorageNoteBody(lang: String) =
        if (en(lang)) "Data stays on this device in an unencrypted Room database. This app works offline without network permission, and system backup is turned off."
        else "Data hanya tersimpan di perangkat ini dalam database Room yang tidak dienkripsi. Aplikasi berjalan offline tanpa izin internet, dan cadangan sistem dimatikan."
    fun settingsCloseAction(lang: String) = if (en(lang)) "Close" else "Tutup"

    // Rencana v3
    fun planTitle(lang: String) = if (en(lang)) "Plans" else "Rencana"
    fun planFilterAll(lang: String) = if (en(lang)) "All" else "Semua"
    fun planSectionBudgets(lang: String) = if (en(lang)) "Budgets" else "Anggaran"
    fun planSectionGoals(lang: String) = if (en(lang)) "Saving goals" else "Target menabung"
    fun planSectionBills(lang: String) = if (en(lang)) "Recurring bills" else "Tagihan rutin"
    fun planLoading(lang: String) = if (en(lang)) "Loading plans" else "Memuat rencana"
    fun planFailed(lang: String) = if (en(lang)) "Plans could not be read" else "Rencana belum bisa dibaca"

    fun planAddBudget(lang: String) = if (en(lang)) "Set budget" else "Atur anggaran"
    fun planBudgetEmpty(lang: String) =
        if (en(lang)) "Set a monthly, daily, or category limit to watch your spending."
        else "Atur batas pengeluaran bulanan, harian, atau per kategori agar tetap terkendali."
    fun planBudgetMonthlyLabel(lang: String) = if (en(lang)) "All this month" else "Semua bulan ini"
    fun planBudgetDailyLabel(lang: String) = if (en(lang)) "Daily limit" else "Batas harian"
    fun planBudgetWithinText(lang: String, remaining: String, limit: String, percent: Int) =
        if (en(lang)) "$remaining left of $limit ($percent%)"
        else "Sisa $remaining dari $limit ($percent%)"
    fun planBudgetOverText(lang: String, overBy: String, limit: String, percent: Int) =
        if (en(lang)) "Over by $overBy of $limit ($percent%)"
        else "Lewat $overBy dari $limit ($percent%)"
    fun planBudgetThresholdLabel(lang: String) = if (en(lang)) "Warning at (%)" else "Peringatan di (%)"
    fun planBudgetDeleted(lang: String) = if (en(lang)) "Budget removed." else "Anggaran dihapus."
    fun planEditBudgetTitle(lang: String) = if (en(lang)) "Edit budget" else "Ubah anggaran"

    fun planAddGoal(lang: String) = if (en(lang)) "Add goal" else "Tambah target"
    fun planGoalEmpty(lang: String) =
        if (en(lang)) "Create a saving goal with its own savings account. Deposits are recorded as transfers, not income."
        else "Buat target menabung beserta rekeningnya. Setoran dicatat sebagai transfer, bukan pemasukan."
    fun planGoalTitleLabel(lang: String) = if (en(lang)) "Goal name" else "Nama target"
    fun planGoalTitleHint(lang: String) = if (en(lang)) "For example: Emergency fund" else "Contoh: Dana darurat"
    fun planGoalTargetLabel(lang: String) = if (en(lang)) "Target amount" else "Target nominal"
    fun planGoalDateLabel(lang: String) = if (en(lang)) "Target date (optional)" else "Target waktu (opsional)"
    fun planGoalDateHint(lang: String) = if (en(lang)) "For example: Dec 2026" else "Contoh: Des 2026"
    fun planGoalAccountOptionNew(lang: String) = if (en(lang)) "Create new savings account" else "Buat rekening tabungan baru"
    fun planGoalCreateAccount(lang: String) = if (en(lang)) "Create savings account" else "Buat rekening tabungan"
    fun planGoalLegacyNote(lang: String) =
        if (en(lang)) "Older goal without a linked savings account."
        else "Target lama belum terhubung ke rekening tabungan."
    fun planGoalLinkedAccount(lang: String, accountName: String) =
        if (en(lang)) "Savings account: $accountName"
        else "Rekening tabungan: $accountName"
    fun planGoalDeposit(lang: String) = if (en(lang)) "Deposit" else "Setor"
    fun planGoalWithdraw(lang: String) = if (en(lang)) "Withdraw" else "Tarik"
    fun planGoalTransferTitle(lang: String, isDeposit: Boolean, goalTitle: String) =
        if (isDeposit) {
            if (en(lang)) "Deposit to $goalTitle" else "Setor ke $goalTitle"
        } else {
            if (en(lang)) "Withdraw from $goalTitle" else "Tarik dari $goalTitle"
        }
    fun planGoalTransferAction(lang: String, isDeposit: Boolean) =
        if (isDeposit) {
            if (en(lang)) "Record deposit transfer" else "Catat setoran"
        } else {
            if (en(lang)) "Record withdrawal transfer" else "Catat penarikan"
        }
    fun planGoalTransferRecorded(lang: String, isDeposit: Boolean) =
        if (isDeposit) {
            if (en(lang)) "Deposit transfer recorded." else "Setoran dicatat sebagai transfer."
        } else {
            if (en(lang)) "Withdrawal transfer recorded." else "Penarikan dicatat sebagai transfer."
        }
    fun planGoalNeedSourceAccount(lang: String) =
        if (en(lang)) "Add another account first so you can transfer to or from this goal."
        else "Tambahkan rekening lain terlebih dahulu untuk memindahkan dana ke target ini."
    fun planGoalProgress(lang: String, saved: String, target: String, percent: Int) =
        if (en(lang)) "$saved of $target ($percent%)"
        else "Terkumpul $saved dari $target ($percent%)"
    fun planGoalDeleted(lang: String) = if (en(lang)) "Saving goal removed." else "Target menabung dihapus."

    fun planAddBill(lang: String) = if (en(lang)) "Add bill" else "Tambah tagihan"
    fun planBillEmpty(lang: String) =
        if (en(lang)) "Add recurring bills so you can record payment in one tap."
        else "Tambahkan tagihan rutin agar pembayaran bisa dicatat sebagai pengeluaran dengan satu ketukan."
    fun planBillNameLabel(lang: String) = if (en(lang)) "Bill name" else "Nama tagihan"
    fun planBillNameHint(lang: String) = if (en(lang)) "For example: Home internet" else "Contoh: Internet rumah"
    fun planBillDueLabel(lang: String) = if (en(lang)) "Due date" else "Tanggal jatuh tempo"
    fun planBillDueHint(lang: String) = if (en(lang)) "Day of month, e.g. 10" else "Tanggal tiap bulan, mis. 10"
    fun planBillCycleLabel(lang: String) = if (en(lang)) "Cycle" else "Siklus"
    fun planBillCycleMonthly(lang: String) = if (en(lang)) "Monthly" else "Bulanan"
    fun planBillCycleWeekly(lang: String) = if (en(lang)) "Weekly" else "Mingguan"
    fun planBillCycleYearly(lang: String) = if (en(lang)) "Yearly" else "Tahunan"
    fun planBillMarkPaid(lang: String) = if (en(lang)) "Mark paid" else "Sudah bayar"
    fun planBillPayAgain(lang: String) = if (en(lang)) "Record again" else "Catat lagi"
    fun planBillPaidStatus(lang: String) = if (en(lang)) "Paid this period" else "Sudah dibayar periode ini"
    fun planBillPaidConfirmTitle(lang: String) = if (en(lang)) "Record bill payment" else "Catat pembayaran tagihan"
    fun planBillPaidMessage(lang: String, billTitle: String) =
        if (en(lang)) "Recorded expense for $billTitle."
        else "Pengeluaran untuk $billTitle dicatat."
    fun planBillDeleted(lang: String) = if (en(lang)) "Recurring bill removed." else "Tagihan rutin dihapus."

    // Pemilih tanggal (Date Picker) & pengingat kontekstual
    fun datePickAction(lang: String) = if (en(lang)) "Choose date" else "Pilih tanggal"
    fun dateConfirmAction(lang: String) = if (en(lang)) "Confirm date" else "Pilih"
    fun dateClearAction(lang: String) = if (en(lang)) "Clear date" else "Hapus tanggal"
    fun dateRecordLabel(lang: String) = if (en(lang)) "Entry date" else "Tanggal catatan"
    fun dateBillPrefix(lang: String, day: Int) = if (en(lang)) "Day $day" else "Tanggal $day"
    fun planGoalReminderTitle(lang: String) =
        if (en(lang)) "Remind before target date" else "Ingatkan mendekati target"
    fun planGoalReminderBody(lang: String) =
        if (en(lang)) "Send local notifications 3 days before, 1 day before, and on the target date."
        else "Kirim notifikasi lokal 3 hari sebelum, 1 hari sebelum, dan pada tanggal target."
    fun planBillReminderTitle(lang: String) =
        if (en(lang)) "Remind before due date" else "Ingatkan sebelum jatuh tempo"
    fun planBillReminderBody(lang: String) =
        if (en(lang)) "Send local notifications 3 days before, 1 day before, and on the due date."
        else "Kirim notifikasi lokal 3 hari sebelum, 1 hari sebelum, dan pada hari jatuh tempo."
    fun planNotificationChannelName(lang: String) =
        if (en(lang)) "Plan reminders" else "Pengingat rencana"
    fun planNotificationChannelDesc(lang: String) =
        if (en(lang)) "Local reminders for recurring bills and saving goal target dates"
        else "Pengingat lokal untuk tagihan rutin dan target tanggal menabung"
    fun planNotificationDenied(lang: String) =
        if (en(lang)) "Notification permission is turned off. Enable it in Settings to receive reminders."
        else "Izin notifikasi belum aktif. Aktifkan di pengaturan perangkat agar pengingat muncul."

    // Onboarding v3 (Alur 1)
    fun onboardingStepLabel(lang: String, stepNumber: Int, totalSteps: Int = 3) =
        if (en(lang)) "Step $stepNumber of $totalSteps" else "Langkah $stepNumber dari $totalSteps"

    fun onboardingStep1Title(lang: String) = if (en(lang)) "Meet Uangku" else "Kenalan dulu"
    fun onboardingStep1Subtitle(lang: String) =
        if (en(lang)) "Keep your personal ledger offline. All records stay on this device and are not sent to any server."
        else "Catat uang Anda di buku kas offline. Semua data tersimpan di perangkat ini dan tidak dikirim ke server."
    fun onboardingNicknameLabel(lang: String) = if (en(lang)) "Nickname" else "Nama panggilan"
    fun onboardingNicknamePlaceholder(lang: String) = if (en(lang)) "For example: Alex" else "Contoh: Budi"
    fun onboardingNicknameRequired(lang: String) =
        if (en(lang)) "Enter your nickname first." else "Isi nama panggilan Anda terlebih dahulu."
    fun onboardingLockSectionTitle(lang: String) = if (en(lang)) "Screen lock (optional)" else "Kunci layar (opsional)"
    fun onboardingPinToggleTitle(lang: String) = if (en(lang)) "Lock with a 4-digit PIN" else "Kunci dengan PIN 4 digit"
    fun onboardingPinHonestNote(lang: String) =
        if (en(lang)) "A PIN locks the app screen; it does not encrypt data."
        else "PIN mengunci layar aplikasi, tidak mengenkripsi data."
    fun onboardingPinFieldLabel(lang: String) = if (en(lang)) "4-digit PIN" else "PIN 4 digit"
    fun onboardingPinFieldPlaceholder(lang: String) = if (en(lang)) "Enter 4 numbers" else "Masukkan 4 angka"
    fun onboardingPinError(lang: String) = if (en(lang)) "PIN must be 4 numbers." else "PIN harus terdiri dari 4 angka."
    fun onboardingBiometricToggle(lang: String) =
        if (en(lang)) "Also unlock with fingerprint" else "Buka juga dengan sidik jari"
    fun onboardingBiometricHint(lang: String) =
        if (en(lang)) "Available after entering a 4-digit PIN." else "Aktif setelah Anda mengisi PIN 4 digit."
    fun onboardingBiometricUnavailable(lang: String) =
        if (en(lang)) "No fingerprint sensor is registered or available on this device."
        else "Sensor sidik jari belum terdaftar atau tidak tersedia di perangkat ini."
    fun onboardingStep1Action(lang: String) = if (en(lang)) "Save & choose accounts" else "Simpan & pilih rekening"

    fun onboardingStep2Title(lang: String) = if (en(lang)) "Choose your accounts" else "Pilih rekening Anda"
    fun onboardingStep2Subtitle(lang: String) =
        if (en(lang)) "Select where you keep money. Opening balances are optional and can be filled in later."
        else "Pilih tempat Anda menyimpan uang. Saldo awal bersifat opsional dan dapat diisi nanti."
    fun onboardingAccountTunai(lang: String) = if (en(lang)) "Cash" else "Tunai"
    fun onboardingAccountOther(lang: String) = if (en(lang)) "Other" else "Lainnya"
    fun onboardingCustomSectionTitle(lang: String) = if (en(lang)) "Add another account" else "Tambah rekening lain"
    fun onboardingCustomNameLabel(lang: String) = if (en(lang)) "Bank or wallet name" else "Nama bank atau dompet"
    fun onboardingCustomNameHint(lang: String) = if (en(lang)) "For example: SeaBank" else "Contoh: SeaBank"
    fun onboardingCustomAddAction(lang: String) = if (en(lang)) "Add to list" else "Tambah ke daftar"
    fun onboardingOpeningOptionalHint(lang: String) =
        if (en(lang)) "Leave empty to fill in later (Rp0)." else "Kosongkan jika ingin diisi nanti (Rp0)."
    fun onboardingFillLaterChip(lang: String) = if (en(lang)) "Fill later" else "Isi nanti"
    fun onboardingNoAccountNote(lang: String) =
        if (en(lang)) "If no account is selected, the app keeps the default Cash account starting at zero."
        else "Jika belum memilih rekening, aplikasi memakai rekening bawaan Dompet dengan saldo Rp0."
    fun onboardingStep2PrimaryAction(lang: String) = if (en(lang)) "Save selected accounts" else "Simpan pilihan rekening"
    fun onboardingStep2SkipAction(lang: String) = if (en(lang)) "Fill later" else "Isi nanti"

    fun onboardingStep3Title(lang: String) = if (en(lang)) "Notification reading" else "Pembacaan notifikasi"
    fun onboardingStep3Subtitle(lang: String) =
        if (en(lang)) "Optional. The app can read bank and e-wallet transaction alerts so you do not have to type them again."
        else "Opsional. Aplikasi bisa membaca notifikasi transaksi bank dan dompet digital agar Anda tidak perlu mengetik ulang."
    fun onboardingNotifStatusLabel(lang: String) = if (en(lang)) "Current access status" else "Status akses saat ini"
    fun onboardingNotifStatusOn(lang: String) = if (en(lang)) "Active" else "Aktif"
    fun onboardingNotifStatusOff(lang: String) = if (en(lang)) "Not active" else "Belum aktif"
    fun onboardingNotifReadTitle(lang: String) = if (en(lang)) "What is read" else "Yang dibaca"
    fun onboardingNotifReadBody(lang: String) =
        if (en(lang)) "Only alerts from official banking and e-wallet apps on the allowlist (BCA, Mandiri, BNI, BRI, GoPay, OVO, DANA, ShopeePay, and LinkAja)."
        else "Hanya notifikasi dari aplikasi bank dan dompet digital di daftar resmi (BCA, Mandiri, BNI, BRI, GoPay, OVO, DANA, ShopeePay, dan LinkAja)."
    fun onboardingNotifSkipTitle(lang: String) = if (en(lang)) "What is skipped" else "Yang tidak dibaca"
    fun onboardingNotifSkipBody(lang: String) =
        if (en(lang)) "OTP codes, promos, balance notices, personal chats, and other apps are ignored."
        else "Kode OTP, pesan promo, info saldo, pesan pribadi, dan notifikasi aplikasi lain dilewati."
    fun onboardingNotifHonestNote(lang: String) =
        if (en(lang)) "Not every bank sends full transaction alerts. You can always record entries manually or scan receipts."
        else "Tidak semua aplikasi bank mengirim notifikasi transaksi lengkap. Anda tetap bisa mencatat manual atau memindai struk."
    fun onboardingOpenNotifSettings(lang: String) =
        if (en(lang)) "Open notification access settings" else "Buka pengaturan akses notifikasi"
    fun onboardingManualOnly(lang: String) = if (en(lang)) "Record manually instead" else "Catat manual saja"
    fun onboardingEnterApp(lang: String) = if (en(lang)) "Open Home" else "Masuk ke Beranda"
    fun onboardingSavingSetup(lang: String) = if (en(lang)) "Preparing your ledger..." else "Menyiapkan buku kas Anda..."

    // Perlu dicek (Tahap 5)
    fun navReview(lang: String) = if (en(lang)) "Needs review" else "Perlu dicek"
    fun reviewQueueRow(lang: String, count: Int) =
        if (en(lang)) "Needs review ($count)" else "Perlu dicek ($count)"
    fun reviewQueueSubtitle(lang: String) =
        if (en(lang)) "Notifications and new accounts waiting for your confirmation."
        else "Notifikasi dan rekening baru yang menunggu konfirmasi Anda."
    fun reviewEmptyTitle(lang: String) =
        if (en(lang)) "Everything has been reviewed." else "Semuanya sudah dicek."
    fun reviewEmptyBody(lang: String) =
        if (en(lang)) "Uncertain bank or e-wallet notifications will appear here so nothing is recorded or dropped silently."
        else "Notifikasi bank atau dompet digital yang belum pasti akan muncul di sini agar tidak tercatat atau hilang diam-diam."
    fun reviewConfirmAccountsSection(lang: String) =
        if (en(lang)) "New accounts from notifications" else "Rekening baru dari notifikasi"
    fun reviewNotificationsSection(lang: String) =
        if (en(lang)) "Notifications to check" else "Notifikasi perlu dicek"
    fun reviewAccountPrompt(lang: String, name: String, openingFormatted: String) =
        if (en(lang)) "A notification from $name was read. Create the $name account with opening balance $openingFormatted?"
        else "Notifikasi dari $name terbaca. Buat rekening $name dengan saldo awal $openingFormatted?"
    fun reviewAccountCreate(lang: String) = if (en(lang)) "Create account" else "Buat rekening"
    fun reviewAccountEditOpening(lang: String) = if (en(lang)) "Edit opening balance" else "Ubah saldo awal"
    fun reviewAccountIgnoreApp(lang: String) = if (en(lang)) "Ignore this app" else "Abaikan aplikasi ini"
    fun reviewAccountConfirmedMessage(lang: String, name: String) =
        if (en(lang)) "$name is now confirmed and counted in your total balance."
        else "Rekening $name dikonfirmasi dan dihitung ke total saldo."
    fun reviewAccountIgnoredMessage(lang: String, name: String) =
        if (en(lang)) "$name notifications were muted."
        else "Notifikasi dari $name dinonaktifkan."
    fun walletUnconfirmedLabel(lang: String) =
        if (en(lang)) "Not confirmed yet (excluded from total)" else "Belum dikonfirmasi (belum dihitung)"
    fun reviewSuggestionExpense(lang: String, amountFormatted: String, source: String) =
        if (en(lang)) "Money out $amountFormatted from $source"
        else "Uang keluar $amountFormatted dari $source"
    fun reviewSuggestionIncome(lang: String, amountFormatted: String, source: String) =
        if (en(lang)) "Money in $amountFormatted to $source"
        else "Uang masuk $amountFormatted ke $source"
    fun reviewSuggestionTransfer(lang: String, amountFormatted: String, source: String) =
        if (en(lang)) "Money out $amountFormatted from $source. Is this spending, or a move to another account?"
        else "Uang keluar $amountFormatted dari $source. Apakah ini belanja, atau dipindahkan ke rekening lain?"
    fun reviewSuggestionUnknown(lang: String, source: String) =
        if (en(lang)) "Direction is unclear from $source. Check before recording."
        else "Arah transaksi dari $source belum jelas. Periksa sebelum dicatat."
    fun reviewActionCorrect(lang: String) = if (en(lang)) "Correct" else "Benar"
    fun reviewActionEdit(lang: String) = if (en(lang)) "Edit" else "Ubah"
    fun reviewActionNotTx(lang: String) = if (en(lang)) "Not a transaction" else "Bukan transaksi"
    fun reviewActionExpense(lang: String) = if (en(lang)) "Spending" else "Belanja"
    fun reviewActionMoveToAccount(lang: String) =
        if (en(lang)) "Move to another account" else "Pindah ke rekening lain"
    fun reviewRecordedMessage(lang: String) = if (en(lang)) "Recorded." else "Tercatat."
    fun reviewDismissedMessage(lang: String) =
        if (en(lang)) "Moved to Ignored (7 days)." else "Dipindahkan ke Diabaikan (7 hari)."
    fun reviewTransferDialogTitle(lang: String, source: String) =
        if (en(lang)) "Move from $source" else "Pindah dari $source"
    fun reviewTransferSave(lang: String) = if (en(lang)) "Record transfer" else "Catat transfer"
    fun reviewOpeningBalanceDialogTitle(lang: String, name: String) =
        if (en(lang)) "Opening balance for $name" else "Saldo awal $name"

    // Status muat dan galat untuk Beranda, Dompet, dan Perlu dicek
    fun homeLoading(lang: String) =
        if (en(lang)) "Loading balance and entries" else "Memuat saldo dan catatan"
    fun homeFailed(lang: String) =
        if (en(lang)) "Home data could not be read" else "Data Beranda belum bisa dibaca"
    fun walletLoading(lang: String) =
        if (en(lang)) "Loading accounts" else "Memuat rekening"
    fun walletFailed(lang: String) =
        if (en(lang)) "Accounts could not be read" else "Daftar rekening belum bisa dibaca"
    fun reviewLoading(lang: String) =
        if (en(lang)) "Loading review queue" else "Memuat antrean Perlu dicek"
    fun reviewFailed(lang: String) =
        if (en(lang)) "Review queue could not be read" else "Antrean Perlu dicek belum bisa dibaca"
}
