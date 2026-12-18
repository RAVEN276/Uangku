package com.example.domain

import com.example.data.model.PendingEvent
import com.example.data.model.Transaction
import java.util.Locale
import kotlin.math.abs

enum class NotificationOutcome {
    RECORD_AUTO,
    NEEDS_REVIEW,
    DISMISS,
}

data class NotificationDecision(
    val outcome: NotificationOutcome,
    val bankSource: String,
    val providerKey: String,
    val suggestedKind: String? = null, // "INCOME", "EXPENSE", "TRANSFER", or null
    val amount: Double? = null,
    val title: String = "",
    val category: String = "Lainnya",
    val confidence: Int = 0, // 0..100
    val isWallet: Boolean = false,
)

data class TransferMatchCandidate(
    val fromAccountId: Int,
    val toAccountId: Int,
    val amount: Double,
    val fee: Double,
    val matchedPendingEvent: PendingEvent? = null,
    val matchedTransaction: Transaction? = null,
)

/**
 * Mesin klasifikasi konservatif tiga jalur untuk notifikasi bank dan dompet digital.
 * Ragu tidak boleh diam-diam dicatat ke laporan dan tidak boleh dibuang:
 * - RECORD_AUTO: nominal dan arah jelas tanpa sinyal transfer yang ambigu.
 * - NEEDS_REVIEW: nominal valid tetapi arah bertentangan, ambigu, atau berbau transfer.
 * - DISMISS: promo, OTP, info saldo, gagal/batal, atau tanpa penanda nominal/aksi transaksi.
 */
object NotificationDecisionEngine {

    const val MAX_TRANSACTION_AMOUNT = 500_000_000_000.0
    const val TRANSFER_MATCH_WINDOW_MS = 5 * 60 * 1000L
    const val MAX_TRANSFER_FEE_DIFF = 10_000.0

    val OFFICIAL_EWALLET_NAMES = setOf("GoPay", "OVO", "DANA", "ShopeePay", "LinkAja")

    val OFFICIAL_FINANCIAL_PACKAGES: Map<String, String> = mapOf(
        // Official Indonesian Banks
        "com.bca" to "BCA",
        "com.bca.mybca.omni.android" to "BCA",
        "id.co.bankmandiri.livin" to "Mandiri",
        "com.bankmandiri.mandirionline" to "Mandiri",
        "src.com.bni" to "BNI",
        "id.co.bni.wondr" to "BNI",
        "com.bri.brimo" to "BRI",
        "id.co.bri.brimo" to "BRI",
        "com.bsm.activity2" to "BSI",
        "com.cimbniaga.mobile.android" to "CIMB Niaga",
        "id.co.cimbniaga.mobile.android" to "CIMB Niaga",
        "com.jago.digitalbanking" to "Bank Jago",
        "id.co.seabank.seabankid" to "SeaBank",
        "com.seabank.seabankid" to "SeaBank",
        "com.bcadigital.blu" to "blu by BCA",
        "com.bnc.finance" to "Neobank",
        "com.btpn.dc" to "Jenius",
        "com.allobank.app" to "Allo Bank",
        "net.myinfosys.permatamobilex" to "Permata",
        "com.danamon.dbank" to "Danamon",
        "com.ocbcnisp.onemobileapp" to "OCBC",
        "com.bankmega.msmile" to "Bank Mega",
        // Official Indonesian E-Wallets
        "com.gojek.app" to "GoPay",
        "com.gojek.gopay" to "GoPay",
        "ovo.id" to "OVO",
        "id.dana" to "DANA",
        "com.shopee.id" to "ShopeePay",
        "com.shopeepay.id" to "ShopeePay",
        "com.telkom.mwallet" to "LinkAja",
    )

    private val CURRENCY_PREFIX_REGEX = Regex("\\b(?:rp|idr)\\.?\\s*[0-9]", RegexOption.IGNORE_CASE)
    private val NEGATIVE_CURRENCY_REGEX = Regex(
        "(?:^|[\\s(\\[])-(?:\\s*(?:rp|idr)\\.?)?\\s*[0-9]+|(?:rp|idr)\\.?\\s*-\\s*[0-9]+",
        RegexOption.IGNORE_CASE,
    )
    private val CURRENCY_AMOUNT_REGEX = Regex("\\b(?:rp|idr)\\.?\\s*([0-9][0-9.,]*)", RegexOption.IGNORE_CASE)
    private val LABELED_AMOUNT_REGEX = Regex(
        "\\b(?:nominal|sebesar|jumlah)\\s*:?\\s*(?:rp|idr)?\\.?\\s*([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{1,2})?)",
        RegexOption.IGNORE_CASE,
    )

    private val NON_TRANSACTION_BLACKLIST = listOf(
        "promo", "diskon", "discount", "hadiah", "voucher", "gratis", "hemat",
        "undian", "untung", "bonus", "yuk", "dapatkan", "nikmati", "kupon",
        "spesial", "special", "terbatas", "murah", "buruan", "mulai dari",
        "menangkan", "kesempatan", "klaim", "ajak", "s.d", "s/d", "penawaran",
        "pinjaman", "ajukan", "butuh dana", "otp", "kode otp", "kode verifikasi",
        "pin transaksi", "token", "keamanan", "waspada", "penipu", "hati-hati",
        "verifikasi", "verification", "login", "masuk ke akun", "perangkat baru",
        "call center", "syarat", "ketentuan", "s&k", "jatuh tempo", "reminder",
        "pengingat", "aktifkan", "aktivasi", "upgrade", "minimal", "minimum",
        "sisa saldo", "saldo akhir", "saldo efektif", "saldo tersedia", "cek saldo",
        "saldo anda saat ini", "saldo minimum", "informasi saldo", "info saldo",
        "limit kredit", "limit harian", "belum dibayar", "menunggu pembayaran",
        "selesaikan pembayaran", "bayar sebelum", "kode pembayaran", "tagihan bulan",
        "kadaluarsa", "expired", "pemberitahuan login", "password", "kata sandi",
        "blokir", "buka blokir", "tidak cukup", "saldo kurang", "gagal", "failed",
        "ditolak", "declined", "batal", "cancelled", "canceled", "dibatalkan",
        "bukan transaksi",
    )

    private val TRANSACTION_ACTION_REGEX = Regex(
        "\\b(?:transfer|debet|debit|kredit|masuk|keluar|pemasukan|pengeluaran|pembelian|pembayaran|berhasil|sukses|success|paid|diterima|dibayar|bayar|top\\s?up|isi\\s+saldo|pengisian\\s+saldo|tarik\\s+tunai|qris|belanja|terpotong|autodebet|pencairan|cashback\\s+diterima|pindah\\s+dana)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val EXPENSE_INTENT_REGEX = Regex(
        "\\b(?:pembayaran|pembelian|bayar|dibayar|belanja|qris|tarik\\s+tunai|debet|debit|uang\\s+keluar|dana\\s+keluar|transfer\\s+ke|transfer\\s+keluar|terpotong|autodebet|pengeluaran|expense|biaya\\s+admin)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val INCOME_INTENT_REGEX = Regex(
        "\\b(?:dana\\s+masuk|transfer\\s+masuk|uang\\s+masuk|saldo\\s+masuk|kredit\\s+ke\\s+rekening|kredit|telah\\s+diterima|diterima|menerima\\s+transfer|menerima\\s+dana|pembayaran\\s+diterima|cashback\\s+diterima|pencairan|top\\s?up\\s+(?:berhasil|sukses|masuk)|isi\\s+saldo\\s+(?:berhasil|sukses|masuk)|pengisian\\s+saldo|bunga\\s+rekening|pemasukan|income|masuk\\s+ke\\s+rekening|dikredit)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val TRANSFER_AMBIGUITY_REGEX = Regex(
        "\\b(?:transfer\\s+ke|transfer\\s+keluar|kirim\\s+uang|kirim\\s+dana|pindah\\s+dana|tarik\\s+tunai)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val STRONG_INCOME_OVERRIDE_REGEX = Regex(
        "\\b(?:dana\\s+masuk|transfer\\s+masuk|uang\\s+masuk|pembayaran\\s+diterima|pencairan|top\\s?up\\s+(?:berhasil|sukses|masuk))\\b",
        RegexOption.IGNORE_CASE,
    )

    fun providerKeyFor(bankSource: String): String =
        bankSource.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "")

    fun classify(packageName: String, title: String, text: String): NotificationDecision {
        val normalizedPkg = packageName.trim().lowercase(Locale.ROOT)
        val bankSource = OFFICIAL_FINANCIAL_PACKAGES[normalizedPkg]
            ?: return NotificationDecision(
                outcome = NotificationOutcome.DISMISS,
                bankSource = "",
                providerKey = "",
            )

        val providerKey = providerKeyFor(bankSource)
        val isWallet = bankSource in OFFICIAL_EWALLET_NAMES
        val rawContent = "$title $text".trim()
        if (rawContent.isEmpty()) {
            return NotificationDecision(NotificationOutcome.DISMISS, bankSource, providerKey, isWallet = isWallet)
        }
        val content = rawContent.lowercase(Locale.ROOT)

        val hitBlacklist = NON_TRANSACTION_BLACKLIST.any { keyword ->
            if (keyword.contains(" ") || keyword.contains("&") || keyword.contains(".") || keyword.contains("/")) {
                content.contains(keyword)
            } else {
                Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(content)
            }
        }
        if (hitBlacklist) {
            return NotificationDecision(NotificationOutcome.DISMISS, bankSource, providerKey, isWallet = isWallet)
        }

        val hasCurrencyMarker = CURRENCY_PREFIX_REGEX.containsMatchIn(content) ||
            LABELED_AMOUNT_REGEX.containsMatchIn(content)
        if (!hasCurrencyMarker || NEGATIVE_CURRENCY_REGEX.containsMatchIn(content)) {
            return NotificationDecision(NotificationOutcome.DISMISS, bankSource, providerKey, isWallet = isWallet)
        }

        if (!TRANSACTION_ACTION_REGEX.containsMatchIn(content)) {
            return NotificationDecision(NotificationOutcome.DISMISS, bankSource, providerKey, isWallet = isWallet)
        }

        val amount = extractAmount(content)
        if (amount == null || amount <= 0.0 || amount > MAX_TRANSACTION_AMOUNT || amount.isNaN() || amount.isInfinite()) {
            return NotificationDecision(NotificationOutcome.DISMISS, bankSource, providerKey, isWallet = isWallet)
        }

        val intentContent = content
            .replace(Regex("\\bterima\\s+kasih\\b"), " ")
            .replace(Regex("\\bthank\\s+you\\b"), " ")

        val hasExpenseSignal = EXPENSE_INTENT_REGEX.containsMatchIn(intentContent)
        val hasIncomeSignal = INCOME_INTENT_REGEX.containsMatchIn(intentContent)
        val hasTransferAmbiguity = TRANSFER_AMBIGUITY_REGEX.containsMatchIn(intentContent) &&
            !STRONG_INCOME_OVERRIDE_REGEX.containsMatchIn(intentContent)

        val isMerchantPurchase = content.contains("qris") ||
            content.contains("gofood") ||
            content.contains("grabfood") ||
            content.contains("tokopedia") ||
            content.contains("shopee ") && content.contains("belanja")

        val outcome: NotificationOutcome
        val suggestedKind: String?
        val confidence: Int

        when {
            hasIncomeSignal && hasExpenseSignal -> {
                outcome = NotificationOutcome.NEEDS_REVIEW
                suggestedKind = if (STRONG_INCOME_OVERRIDE_REGEX.containsMatchIn(intentContent)) "INCOME" else "EXPENSE"
                confidence = 55
            }
            !hasIncomeSignal && !hasExpenseSignal -> {
                outcome = NotificationOutcome.NEEDS_REVIEW
                suggestedKind = if (hasTransferAmbiguity) "TRANSFER" else null
                confidence = 40
            }
            hasTransferAmbiguity && !isMerchantPurchase -> {
                outcome = NotificationOutcome.NEEDS_REVIEW
                suggestedKind = "TRANSFER"
                confidence = 65
            }
            hasIncomeSignal -> {
                outcome = NotificationOutcome.RECORD_AUTO
                suggestedKind = "INCOME"
                confidence = 90
            }
            else -> {
                outcome = NotificationOutcome.RECORD_AUTO
                suggestedKind = "EXPENSE"
                confidence = 90
            }
        }

        val isIncomeSuggestion = suggestedKind == "INCOME"
        val category = inferCategory(content, isIncomeSuggestion)
        val displayTitle = inferTitle(content, bankSource, isIncomeSuggestion)

        return NotificationDecision(
            outcome = outcome,
            bankSource = bankSource,
            providerKey = providerKey,
            suggestedKind = suggestedKind,
            amount = amount,
            title = displayTitle,
            category = category,
            confidence = confidence,
            isWallet = isWallet,
        )
    }

    fun inferCategory(content: String, isIncome: Boolean): String = when {
        isIncome && (content.contains("gaji") || content.contains("payroll") || content.contains("salary")) -> "Gaji"
        isIncome && (content.contains("bunga") || content.contains("dividen") || content.contains("deposito")) -> "Investasi"
        content.contains("food") || content.contains("makan") || content.contains("kuliner") || content.contains("warung") || content.contains("resto") -> "Makanan"
        content.contains("grab") || content.contains("gojek") || content.contains("ojek") || content.contains("mrt") || content.contains("krl") || content.contains("tiket") || content.contains("bensin") || content.contains("pertamina") -> "Transportasi"
        content.contains("pln") || content.contains("listrik") || content.contains("wifi") || content.contains("indihome") || content.contains("sewa") || content.contains("kontrakan") || content.contains("pdam") -> "Tagihan"
        !isIncome && (content.contains("belanja") || content.contains("tokopedia") || content.contains("shopee") || content.contains("lazada") || content.contains("pembelian") || content.contains("qris")) -> "Belanja"
        content.contains("reksa") || content.contains("saham") || content.contains("bibit") || content.contains("investasi") -> "Investasi"
        else -> "Lainnya"
    }

    fun inferTitle(content: String, bankSource: String, isIncome: Boolean): String = when {
        content.contains("gofood") -> "GoFood Delivery"
        content.contains("grabfood") -> "GrabFood Order"
        content.contains("tokopedia") -> "Belanja Tokopedia"
        content.contains("shopee") -> if (isIncome) "Top Up ShopeePay" else "Belanja Shopee"
        content.contains("pln") || content.contains("listrik") -> "Tagihan Listrik PLN"
        content.contains("qris") -> "Pembayaran QRIS $bankSource"
        isIncome && (content.contains("gaji") || content.contains("payroll")) -> "Gaji Bulanan"
        isIncome && (content.contains("top up") || content.contains("topup") || content.contains("isi saldo") || content.contains("pengisian saldo")) -> "Top Up $bankSource"
        isIncome -> "Dana Masuk $bankSource"
        else -> "Transaksi $bankSource"
    }

    fun extractAmount(text: String): Double? {
        val clean = text.lowercase(Locale.ROOT).replace(",-", "")
        val currencyMatch = CURRENCY_AMOUNT_REGEX.find(clean)
        if (currencyMatch != null) {
            val parsed = parseFormattedNumber(currencyMatch.groupValues[1])
            if (parsed != null && parsed > 0.0) return parsed
        }
        val labeledMatch = LABELED_AMOUNT_REGEX.find(clean)
        if (labeledMatch != null) {
            val parsed = parseFormattedNumber(labeledMatch.groupValues[1])
            if (parsed != null && parsed > 0.0) return parsed
        }
        return null
    }

    private fun parseFormattedNumber(numStr: String): Double? {
        var s = numStr.trim().removeSuffix(",").removeSuffix(".")
        if (s.isEmpty()) return null

        if (s.contains(".") && s.contains(",")) {
            val lastDotIdx = s.lastIndexOf('.')
            val lastCommaIdx = s.lastIndexOf(',')
            if (lastDotIdx > lastCommaIdx) {
                val centsPart = s.substring(lastDotIdx + 1)
                val mainPart = s.substring(0, lastDotIdx).replace(",", "")
                s = if (centsPart == "00") mainPart else "$mainPart.$centsPart"
            } else {
                val centsPart = s.substring(lastCommaIdx + 1)
                val mainPart = s.substring(0, lastCommaIdx).replace(".", "")
                s = if (centsPart == "00") mainPart else "$mainPart.$centsPart"
            }
        } else if (s.contains(",")) {
            val lastCommaIdx = s.lastIndexOf(',')
            val afterComma = s.substring(lastCommaIdx + 1)
            val commaCount = s.count { it == ',' }
            s = if (commaCount > 1 || afterComma.length == 3 || afterComma.length > 2) {
                s.replace(",", "")
            } else if (afterComma == "00") {
                s.substring(0, lastCommaIdx)
            } else {
                s.substring(0, lastCommaIdx) + "." + afterComma
            }
        } else if (s.contains(".")) {
            val lastDotIdx = s.lastIndexOf('.')
            val afterDot = s.substring(lastDotIdx + 1)
            val dotCount = s.count { it == '.' }
            s = if (dotCount > 1 || afterDot.length == 3 || afterDot.length > 2) {
                s.replace(".", "")
            } else if (afterDot == "00") {
                s.substring(0, lastDotIdx)
            } else {
                s.substring(0, lastDotIdx) + "." + afterDot
            }
        }

        val value = s.toDoubleOrNull() ?: return null
        return if (value > 0.0 && value.isFinite()) value else null
    }
}

/**
 * Pencocokan pasangan transfer sederhana berbasis nominal dan jendela waktu.
 * Jika ada uang keluar dari A dan uang masuk ke B (rekening berbeda) dalam 5 menit
 * dengan selisih biaya kecil (0..Rp10.000), gabungkan menjadi satu baris Transfer.
 */
object TransferMatcher {

    fun findMatch(
        accountId: Int,
        direction: String, // "INCOME", "EXPENSE", or "TRANSFER" (treated as outgoing)
        amount: Double,
        postTime: Long,
        openPendingEvents: List<PendingEvent>,
        recentTransactions: List<Transaction>,
        resolveAccountIdForPackage: (String) -> Int?,
        windowMs: Long = NotificationDecisionEngine.TRANSFER_MATCH_WINDOW_MS,
        maxFeeDiff: Double = NotificationDecisionEngine.MAX_TRANSFER_FEE_DIFF,
    ): TransferMatchCandidate? {
        if (amount <= 0.0) return null
        val isOutgoing = direction == "EXPENSE" || direction == "TRANSFER"

        // 1. Cari pasangan di antrean Perlu dicek lebih dulu
        for (event in openPendingEvents) {
            if (abs(postTime - event.postTime) > windowMs) continue
            val otherAmount = event.suggestedAmount ?: continue
            val otherAccountId = resolveAccountIdForPackage(event.packageName) ?: continue
            if (otherAccountId == accountId) continue

            val otherIsOutgoing = event.suggestedKind == "EXPENSE" || event.suggestedKind == "TRANSFER"
            val otherIsIncoming = event.suggestedKind == "INCOME"

            if (isOutgoing && otherIsIncoming && amount >= otherAmount && (amount - otherAmount) <= maxFeeDiff) {
                return TransferMatchCandidate(
                    fromAccountId = accountId,
                    toAccountId = otherAccountId,
                    amount = otherAmount,
                    fee = amount - otherAmount,
                    matchedPendingEvent = event,
                )
            }
            if (!isOutgoing && otherIsOutgoing && otherAmount >= amount && (otherAmount - amount) <= maxFeeDiff) {
                return TransferMatchCandidate(
                    fromAccountId = otherAccountId,
                    toAccountId = accountId,
                    amount = amount,
                    fee = otherAmount - amount,
                    matchedPendingEvent = event,
                )
            }
        }

        // 2. Cari pasangan di transaksi otomatis terbaru (bankSource != null)
        for (tx in recentTransactions) {
            if (tx.bankSource.isNullOrBlank()) continue
            if (abs(postTime - tx.timestamp) > windowMs) continue
            if (tx.accountId == accountId) continue

            if (isOutgoing && tx.type == "INCOME" && amount >= tx.amount && (amount - tx.amount) <= maxFeeDiff) {
                return TransferMatchCandidate(
                    fromAccountId = accountId,
                    toAccountId = tx.accountId,
                    amount = tx.amount,
                    fee = amount - tx.amount,
                    matchedTransaction = tx,
                )
            }
            if (!isOutgoing && tx.type == "EXPENSE" && tx.amount >= amount && (tx.amount - amount) <= maxFeeDiff) {
                return TransferMatchCandidate(
                    fromAccountId = tx.accountId,
                    toAccountId = accountId,
                    amount = amount,
                    fee = tx.amount - amount,
                    matchedTransaction = tx,
                )
            }
        }

        return null
    }
}
