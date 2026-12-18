package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfExportResult(
    val savedLocation: String,
    val previewText: String,
    val shareUri: Uri?,
)

/**
 * Ekspor CSV dan PDF Buku Kas v3.
 * Memisahkan transfer antar-rekening dari pemasukan/pengeluaran agar angka total selalu jujur.
 */
object LedgerExports {

    fun buildCsvContent(
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        accounts: List<Account>,
        language: String,
    ): String {
        val en = language.equals("en", ignoreCase = true)
        val entries = LedgerEntries.build(transactions, transfers, accounts)
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.append(
            if (en) "Date,Time,Type,Description,Account,ToAccount,Category,Amount,Fee,Source\n"
            else "Tanggal,Waktu,Jenis,Uraian,Rekening,RekeningTujuan,Kategori,Nominal,Biaya,Sumber\n"
        )
        entries.forEach { e ->
            val d = Date(e.timestamp)
            val kindText = when (e.kind) {
                AmountKind.INCOME -> if (en) "INCOME" else "PEMASUKAN"
                AmountKind.EXPENSE -> if (en) "EXPENSE" else "PENGELUARAN"
                AmountKind.TRANSFER -> "TRANSFER"
                AmountKind.BALANCE -> if (en) "BALANCE" else "SALDO"
            }
            val desc = if (e.kind == AmountKind.TRANSFER) e.note.ifBlank { e.title } else e.title
            val sourceText = if (e.automatic) (if (en) "Automatic" else "Otomatis") else "Manual"
            sb.append(csvCell(dateFmt.format(d))).append(',')
            sb.append(csvCell(timeFmt.format(d))).append(',')
            sb.append(csvCell(kindText)).append(',')
            sb.append(csvCell(desc)).append(',')
            sb.append(csvCell(e.accountName)).append(',')
            sb.append(csvCell(e.toAccountName.orEmpty())).append(',')
            sb.append(csvCell(e.category)).append(',')
            sb.append(formatPlainNumber(e.amount)).append(',')
            sb.append(formatPlainNumber(e.fee)).append(',')
            sb.append(csvCell(sourceText)).append('\n')
        }
        return sb.toString()
    }

    fun buildPdfSummaryText(
        userName: String,
        accounts: List<Account>,
        balances: Map<Int, Double>,
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        budgets: List<Budget>,
        money: MoneyFormat,
        language: String,
        now: Long = System.currentTimeMillis(),
    ): String {
        val en = language.equals("en", ignoreCase = true)
        val locale = if (en) Locale.US else Locale.forLanguageTag("id-ID")
        val dateStr = SimpleDateFormat("dd MMM yyyy HH:mm", locale).format(Date(now))
        val entryDateFmt = SimpleDateFormat("dd/MM HH:mm", locale)
        val totalIncome = transactions.filter { it.type == "INCOME" && it.amount > 0.0 }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }.sumOf { it.amount }
        val totalBalance = AccountBalances.total(accounts, balances)
        val visibleAccounts = accounts.filter { !it.isArchived }
        val entries = LedgerEntries.build(transactions, transfers, accounts)

        return buildString {
            appendLine(if (en) "UANGKU LEDGER STATEMENT" else "LAPORAN BUKU KAS UANGKU")
            appendLine(if (en) "Owner   : ${userName.ifBlank { "-" }}" else "Pemilik : ${userName.ifBlank { "-" }}")
            appendLine(if (en) "Created : $dateStr" else "Dibuat  : $dateStr")
            appendLine("----------------------------------------")
            appendLine(if (en) "Total balance : ${money.magnitude(totalBalance)}" else "Total saldo   : ${money.magnitude(totalBalance)}")
            appendLine(if (en) "Total income  : ${money.signed(totalIncome, AmountKind.INCOME)}" else "Total masuk   : ${money.signed(totalIncome, AmountKind.INCOME)}")
            appendLine(if (en) "Total expense : ${money.signed(totalExpense, AmountKind.EXPENSE)}" else "Total keluar  : ${money.signed(totalExpense, AmountKind.EXPENSE)}")
            appendLine(
                if (en) "Note: transfers between own accounts are not counted in income or expense."
                else "Catatan: transfer antar rekening sendiri tidak dihitung dalam pemasukan atau pengeluaran."
            )
            appendLine()
            appendLine(if (en) "ACCOUNTS:" else "REKENING:")
            if (visibleAccounts.isEmpty()) {
                appendLine(if (en) "- No active accounts" else "- Belum ada rekening aktif")
            } else {
                visibleAccounts.forEach { acc ->
                    val bal = balances[acc.id] ?: acc.initialBalance
                    appendLine("- ${acc.name}: ${money.magnitude(bal)}")
                }
            }
            if (budgets.isNotEmpty()) {
                appendLine()
                appendLine(if (en) "BUDGETS:" else "ANGGARAN:")
                budgets.forEach { b ->
                    val label = when (b.category) {
                        "ALL" -> if (en) "Monthly total" else "Semua bulan ini"
                        "DAILY" -> if (en) "Daily limit" else "Batas harian"
                        else -> b.category
                    }
                    appendLine("- $label: ${money.magnitude(b.limitAmount)}")
                }
            }
            appendLine()
            appendLine(if (en) "LATEST ENTRIES (${minOf(entries.size, 25)} of ${entries.size}):" else "CATATAN TERBARU (${minOf(entries.size, 25)} dari ${entries.size}):")
            if (entries.isEmpty()) {
                appendLine(if (en) "- No entries recorded." else "- Belum ada catatan.")
            } else {
                entries.take(25).forEach { e ->
                    val title = if (e.kind == AmountKind.TRANSFER) "${e.accountName} -> ${e.toAccountName.orEmpty()}" else e.title
                    val amt = money.signed(e.amount, e.kind)
                    appendLine("${entryDateFmt.format(Date(e.timestamp))} | $title | $amt")
                }
            }
        }
    }

    fun buildPdfDocumentBytes(
        userName: String,
        accounts: List<Account>,
        balances: Map<Int, Double>,
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        budgets: List<Budget>,
        money: MoneyFormat,
        language: String,
        now: Long = System.currentTimeMillis(),
    ): ByteArray {
        val en = language.equals("en", ignoreCase = true)
        val locale = if (en) Locale.US else Locale.forLanguageTag("id-ID")
        val dateStr = SimpleDateFormat("dd MMMM yyyy, HH:mm", locale).format(Date(now))
        val entryDateFmt = SimpleDateFormat("dd/MM/yy HH:mm", locale)

        val totalIncome = transactions.filter { it.type == "INCOME" && it.amount > 0.0 }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }.sumOf { it.amount }
        val totalBalance = AccountBalances.total(accounts, balances)
        val visibleAccounts = accounts.filter { !it.isArchived }
        val entries = LedgerEntries.build(transactions, transfers, accounts)

        val nativeBytes = runCatching {
            val pdf = PdfDocument()
            var pageIndex = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageIndex).create())
            var canvas = page.canvas

            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(27, 36, 32)
                textSize = 10f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(27, 36, 32)
                textSize = 10f
                isFakeBoldText = true
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(80, 91, 84)
                textSize = 8.5f
            }
            val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(21, 106, 70)
                textSize = 10f
                isFakeBoldText = true
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(27, 36, 32)
                textSize = 16f
                isFakeBoldText = true
            }
            val rulePaint = Paint().apply {
                color = Color.rgb(216, 210, 194)
                strokeWidth = 1f
            }
            val accentRulePaint = Paint().apply {
                color = Color.rgb(21, 106, 70)
                strokeWidth = 2.5f
            }

            fun drawFooter(c: Canvas, num: Int) {
                c.drawLine(40f, 804f, 555f, 804f, rulePaint)
                val leftText = if (en) "Generated offline on your device by Uangku" else "Dibuat langsung di perangkat oleh Uangku"
                val rightText = if (en) "Page $num" else "Halaman $num"
                c.drawText(leftText, 40f, 818f, mutedPaint)
                val rightW = mutedPaint.measureText(rightText)
                c.drawText(rightText, 555f - rightW, 818f, mutedPaint)
            }

            fun ensureSpace(y: Float, needed: Float): Float {
                if (y + needed <= 785f) return y
                drawFooter(canvas, pageIndex)
                pdf.finishPage(page)
                pageIndex += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageIndex).create())
                canvas = page.canvas
                return 52f
            }

            fun drawLeaderRow(c: Canvas, y: Float, label: String, value: String, valuePaint: Paint = inkPaint) {
                val clippedLabel = clipToWidth(label, inkPaint, 330f)
                c.drawText(clippedLabel, 40f, y, inkPaint)
                val valW = valuePaint.measureText(value)
                c.drawText(value, 555f - valW, y, valuePaint)
            }

            var y = 44f
            canvas.drawLine(40f, y, 555f, y, accentRulePaint)
            y += 24f
            canvas.drawText(if (en) "Uangku Ledger Statement" else "Laporan Buku Kas Uangku", 40f, y, titlePaint)
            y += 16f
            val ownerLine = if (en) "Owner: ${userName.ifBlank { "-" }}  |  $dateStr" else "Pemilik: ${userName.ifBlank { "-" }}  |  $dateStr"
            canvas.drawText(ownerLine, 40f, y, mutedPaint)
            y += 14f
            canvas.drawLine(40f, y, 555f, y, rulePaint)

            y += 22f
            canvas.drawText(if (en) "SUMMARY" else "RINGKASAN", 40f, y, greenPaint)
            y += 16f
            drawLeaderRow(canvas, y, if (en) "Total balance across accounts" else "Total saldo seluruh rekening", money.magnitude(totalBalance), boldPaint)
            y += 16f
            drawLeaderRow(canvas, y, if (en) "Total income" else "Total pemasukan", money.signed(totalIncome, AmountKind.INCOME), greenPaint)
            y += 16f
            drawLeaderRow(canvas, y, if (en) "Total expense" else "Total pengeluaran", money.signed(totalExpense, AmountKind.EXPENSE), inkPaint)
            y += 14f
            canvas.drawText(
                if (en) "Transfers between your own accounts are excluded from income and expense."
                else "Transfer antar rekening sendiri tidak dihitung dalam pemasukan atau pengeluaran.",
                40f,
                y,
                mutedPaint,
            )

            y += 22f
            canvas.drawLine(40f, y, 555f, y, rulePaint)
            y += 20f
            canvas.drawText(if (en) "ACCOUNTS" else "REKENING", 40f, y, greenPaint)
            y += 16f
            if (visibleAccounts.isEmpty()) {
                canvas.drawText(if (en) "No active accounts." else "Belum ada rekening aktif.", 40f, y, mutedPaint)
                y += 16f
            } else {
                visibleAccounts.forEach { acc ->
                    y = ensureSpace(y, 18f)
                    val bal = balances[acc.id] ?: acc.initialBalance
                    drawLeaderRow(canvas, y, acc.name, money.magnitude(bal), inkPaint)
                    y += 16f
                }
            }

            if (budgets.isNotEmpty()) {
                y = ensureSpace(y, 40f)
                y += 8f
                canvas.drawLine(40f, y, 555f, y, rulePaint)
                y += 20f
                canvas.drawText(if (en) "BUDGET LIMITS" else "BATAS ANGGARAN", 40f, y, greenPaint)
                y += 16f
                budgets.forEach { b ->
                    y = ensureSpace(y, 18f)
                    val label = when (b.category) {
                        "ALL" -> if (en) "Monthly total" else "Semua bulan ini"
                        "DAILY" -> if (en) "Daily limit" else "Batas harian"
                        else -> b.category
                    }
                    drawLeaderRow(canvas, y, label, money.magnitude(b.limitAmount), inkPaint)
                    y += 16f
                }
            }

            y = ensureSpace(y, 48f)
            y += 8f
            canvas.drawLine(40f, y, 555f, y, rulePaint)
            y += 20f
            canvas.drawText(if (en) "ENTRIES" else "DAFTAR CATATAN", 40f, y, greenPaint)
            y += 16f
            if (entries.isEmpty()) {
                canvas.drawText(if (en) "No entries recorded." else "Belum ada catatan.", 40f, y, mutedPaint)
            } else {
                entries.take(120).forEach { entry ->
                    y = ensureSpace(y, 28f)
                    val title = if (entry.kind == AmountKind.TRANSFER) {
                        "${entry.accountName} -> ${entry.toAccountName.orEmpty()}"
                    } else {
                        entry.title
                    }
                    val value = money.signed(entry.amount, entry.kind)
                    val valuePaint = when (entry.kind) {
                        AmountKind.INCOME -> greenPaint
                        AmountKind.TRANSFER -> mutedPaint
                        else -> inkPaint
                    }
                    drawLeaderRow(canvas, y, title, value, valuePaint)
                    y += 12f
                    val meta = buildString {
                        append(entryDateFmt.format(Date(entry.timestamp)))
                        if (entry.kind != AmountKind.TRANSFER) {
                            append("  |  ").append(entry.accountName)
                            if (entry.category.isNotBlank()) append("  |  ").append(entry.category)
                        } else if (entry.fee > 0) {
                            append("  |  ").append(if (en) "Fee " else "Biaya ").append(money.magnitude(entry.fee))
                        }
                    }
                    canvas.drawText(clipToWidth(meta, mutedPaint, 480f), 40f, y, mutedPaint)
                    y += 15f
                }
            }

            drawFooter(canvas, pageIndex)
            pdf.finishPage(page)

            ByteArrayOutputStream().use { out ->
                pdf.writeTo(out)
                pdf.close()
                out.toByteArray()
            }
        }
        return nativeBytes.getOrElse {
            val summary = buildPdfSummaryText(
                userName = userName,
                accounts = accounts,
                balances = balances,
                transactions = transactions,
                transfers = transfers,
                budgets = budgets,
                money = money,
                language = language,
                now = now,
            )
            buildPlainTextPdfBytes(summary.lines())
        }
    }

    private fun buildPlainTextPdfBytes(lines: List<String>): ByteArray {
        val stream = buildString {
            appendLine("BT")
            appendLine("/F1 10 Tf")
            appendLine("40 800 Td")
            appendLine("14 TL")
            lines.take(52).forEach { raw ->
                val clean = raw
                    .replace(MoneyFormat.MINUS, "-")
                    .replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)")
                    .filter { it.code in 32..126 }
                append('(').append(clean).appendLine(") Tj T*")
            }
            appendLine("ET")
        }
        val streamBytes = stream.toByteArray(Charsets.US_ASCII)
        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$stream\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
        )
        val out = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets += out.length
            out.append(obj)
        }
        val xrefPos = out.length
        out.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { off ->
            out.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        out.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return out.toString().toByteArray(Charsets.US_ASCII)
    }

    fun saveBytesToDownloadFolder(
        context: Context,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = runCatching { resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues) }.getOrNull()
            if (uri != null) {
                val wrote = runCatching {
                    resolver.openOutputStream(uri)?.use { it.write(bytes) } != null
                }.getOrDefault(false)
                if (wrote) return "Download/$fileName"
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val ok = runCatching {
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                file.absolutePath
            }.getOrNull()
            if (ok != null) return ok
        }
        return runCatching {
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val fallback = File(dir, fileName)
            FileOutputStream(fallback).use { it.write(bytes) }
            fallback.absolutePath
        }.getOrNull()
    }

    fun writeShareableFile(context: Context, fileName: String, bytes: ByteArray): Uri? {
        return runCatching {
            val dir = File(context.filesDir, "exports").apply {
                mkdirs()
                listFiles()?.forEach { old -> if (old.name != fileName) old.delete() }
            }
            val target = File(dir, fileName)
            FileOutputStream(target).use { it.write(bytes) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        }.getOrNull()
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun formatPlainNumber(value: Double): String {
        val rounded = value.toLong()
        return if (value == rounded.toDouble()) rounded.toString() else value.toString()
    }

    private fun clipToWidth(text: String, paint: Paint, maxWidthPx: Float): String {
        if (paint.measureText(text) <= maxWidthPx) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "...") > maxWidthPx) {
            end -= 1
        }
        return text.substring(0, end) + "..."
    }
}
