package com.example.ui.design

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.util.V3Strings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pengaturan notifikasi kontekstual untuk pemilih tanggal.
 * Hanya muncul bila tanggal memang relevan menjadi pengingat (mis. tagihan atau target waktu).
 */
data class DateReminderConfig(
    val enabled: Boolean,
    val title: String,
    val subtitle: String,
    val onToggle: (Boolean) -> Unit,
)

/** Pemformatan dan penguraian tanggal UTC (selaras dengan Material 3 DatePicker). */
object LedgerDatePickerUtils {
    private val utc: TimeZone get() = TimeZone.getTimeZone("UTC")
    private val idLocale = Locale.forLanguageTag("id-ID")

    fun todayUtcMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return utcMidnight(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun utcMidnight(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }.timeInMillis

    fun dayOfMonthUtc(utcMillis: Long): Int =
        Calendar.getInstance(utc).apply { timeInMillis = utcMillis }.get(Calendar.DAY_OF_MONTH)

    fun formatPickedDate(utcMillis: Long, language: String): String {
        val pattern = if (language.equals("en", ignoreCase = true)) "MMM d, yyyy" else "d MMM yyyy"
        val locale = if (language.equals("en", ignoreCase = true)) Locale.US else idLocale
        return SimpleDateFormat(pattern, locale).apply { timeZone = utc }.format(Date(utcMillis))
    }

    fun formatBillDueDate(utcMillis: Long, cycle: String, language: String): String =
        formatPickedDate(utcMillis, language)

    /**
     * Menampilkan tanggal jatuh tempo lengkap (tanggal, bulan, tahun).
     * Bila data lama hanya menyimpan angka hari (mis. "Tanggal 1"), dihitung tanggal bulan aktif
     * atau bulan berikutnya bila sudah lewat atau sudah dibayar pada siklus ini.
     */
    fun resolveBillDisplayDate(
        rawDueDate: String,
        cycle: String,
        isPaidThisCycle: Boolean,
        language: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val trimmed = rawDueDate.trim()
        if (trimmed.isEmpty()) return rawDueDate

        val fullDatePatterns = listOf("d MMM yyyy", "dd MMM yyyy", "d MMMM yyyy", "MMM d, yyyy", "MMMM d, yyyy", "yyyy-MM-dd")
        val locales = listOf(idLocale, Locale.US)
        for (pattern in fullDatePatterns) {
            for (locale in locales) {
                val fmt = SimpleDateFormat(pattern, locale).apply {
                    timeZone = utc
                    isLenient = false
                }
                val parsed = runCatching { fmt.parse(trimmed) }.getOrNull()
                if (parsed != null) return formatPickedDate(parsed.time, language)
            }
        }

        val dayOnly = Regex("""\b([1-9]|[12][0-9]|3[01])\b""").find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
            ?: return rawDueDate
        val localNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val target = Calendar.getInstance(utc).apply {
            clear()
            set(Calendar.YEAR, localNow.get(Calendar.YEAR))
            set(Calendar.MONTH, localNow.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val todayDay = localNow.get(Calendar.DAY_OF_MONTH)
        val advanceMonth = cycle.contains("bulan", ignoreCase = true) && (isPaidThisCycle || dayOnly < todayDay)
        val advanceYear = cycle.contains("tahun", ignoreCase = true) && isPaidThisCycle
        if (advanceMonth) target.add(Calendar.MONTH, 1)
        if (advanceYear) target.add(Calendar.YEAR, 1)
        val maxDay = target.getActualMaximum(Calendar.DAY_OF_MONTH)
        target.set(Calendar.DAY_OF_MONTH, dayOnly.coerceAtMost(maxDay))
        return formatPickedDate(target.timeInMillis, language)
    }

    fun applyPickedDateToTimestamp(pickedUtcMillis: Long, baseLocalMillis: Long): Long {
        val pickedCal = Calendar.getInstance(utc).apply { timeInMillis = pickedUtcMillis }
        return Calendar.getInstance().apply {
            timeInMillis = baseLocalMillis
            set(Calendar.YEAR, pickedCal.get(Calendar.YEAR))
            set(Calendar.MONTH, pickedCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, pickedCal.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun localTimestampToUtcMidnight(localMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
        return utcMidnight(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun parseExistingDateMillis(raw: String, nowMillis: Long = System.currentTimeMillis()): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val patterns = listOf("d MMM yyyy", "dd MMM yyyy", "d MMMM yyyy", "MMMM yyyy", "MMM yyyy", "yyyy-MM-dd")
        val locales = listOf(idLocale, Locale.US)
        for (pattern in patterns) {
            for (locale in locales) {
                val fmt = SimpleDateFormat(pattern, locale).apply {
                    timeZone = utc
                    isLenient = false
                }
                val parsed = runCatching { fmt.parse(trimmed) }.getOrNull()
                if (parsed != null) return parsed.time
            }
        }

        val dayOnly = Regex("""\b([1-9]|[12][0-9]|3[01])\b""").find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
        if (dayOnly != null) {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            return utcMidnight(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                dayOnly.coerceAtMost(maxDay),
            )
        }
        return null
    }
}

/**
 * Bidang pemilih tanggal bergaya Buku Kas menggunakan Material 3 DatePickerDialog (bukan TextField).
 * Dapat menyertakan sakelar notifikasi pengingat tergantung konteks pemakaian.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDatePickerField(
    language: String,
    label: String,
    displayValue: String?,
    selectedUtcMillis: Long?,
    onDatePicked: (Long) -> Unit,
    modifier: Modifier = Modifier,
    optional: Boolean = false,
    onClearDate: (() -> Unit)? = null,
    reminderConfig: DateReminderConfig? = null,
    fieldTag: String = "ledger_date_picker_field",
    reminderTag: String = "ledger_date_reminder_switch",
) {
    val colors = Ledger.colors
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            reminderConfig?.onToggle?.invoke(true)
        } else {
            reminderConfig?.onToggle?.invoke(false)
            Toast.makeText(context, V3Strings.planNotificationDenied(language), Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
    ) {
        Surface(
            shape = LedgerShapes.field,
            color = colors.paper,
            border = BorderStroke(LedgerStroke.border, colors.ink),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LedgerSpace.rowMinHeight)
                .clickable(role = Role.Button) { showPicker = true }
                .testTag(fieldTag),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LedgerSpace.md, vertical = LedgerSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.hairline),
                ) {
                    Text(
                        text = label,
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                    val shown = displayValue?.takeIf { it.isNotBlank() }
                    Text(
                        text = shown ?: V3Strings.datePickAction(language),
                        style = LedgerType.rowTitle,
                        color = if (shown != null) colors.ink else colors.inkMuted,
                    )
                }

                if (optional && !displayValue.isNullOrBlank() && onClearDate != null) {
                    IconButton(
                        onClick = onClearDate,
                        modifier = Modifier
                            .size(LedgerSpace.touchTarget)
                            .testTag("${fieldTag}_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = V3Strings.dateClearAction(language),
                            tint = colors.inkMuted,
                        )
                    }
                }

                Spacer(Modifier.width(LedgerSpace.xs))
                Icon(
                    imageVector = LedgerIcons.CalendarMonth,
                    contentDescription = V3Strings.datePickAction(language),
                    tint = colors.cobalt,
                )
            }
        }

        if (reminderConfig != null && !displayValue.isNullOrBlank()) {
            Surface(
                shape = LedgerShapes.field,
                color = colors.paper,
                border = BorderStroke(LedgerStroke.border, colors.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LedgerSpace.touchTarget),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.md, vertical = LedgerSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.hairline),
                    ) {
                        Text(
                            text = reminderConfig.title,
                            style = LedgerType.rowMeta,
                            color = colors.ink,
                        )
                        Text(
                            text = reminderConfig.subtitle,
                            style = LedgerType.navLabel,
                            color = colors.inkMuted,
                        )
                    }
                    Switch(
                        checked = reminderConfig.enabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                reminderConfig.onToggle(false)
                            } else if (Build.VERSION.SDK_INT >= 33) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    reminderConfig.onToggle(true)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                reminderConfig.onToggle(true)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onCobalt,
                            checkedTrackColor = colors.cobalt,
                            uncheckedThumbColor = colors.ink,
                            uncheckedTrackColor = colors.card,
                            uncheckedBorderColor = colors.ink,
                        ),
                        modifier = Modifier
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag(reminderTag),
                    )
                }
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selectedUtcMillis ?: LedgerDatePickerUtils.todayUtcMidnight(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let(onDatePicked)
                        showPicker = false
                    },
                    enabled = state.selectedDateMillis != null,
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("${fieldTag}_confirm"),
                ) {
                    Text(V3Strings.dateConfirmAction(language), color = colors.cobalt)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPicker = false },
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(V3Strings.cancel(language), color = colors.inkMuted)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = colors.card),
            shape = LedgerShapes.card,
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.card,
                    titleContentColor = colors.inkMuted,
                    headlineContentColor = colors.ink,
                    weekdayContentColor = colors.inkMuted,
                    subheadContentColor = colors.inkMuted,
                    navigationContentColor = colors.ink,
                    yearContentColor = colors.ink,
                    currentYearContentColor = colors.cobalt,
                    selectedYearContainerColor = colors.cobalt,
                    selectedYearContentColor = colors.onCobalt,
                    dayContentColor = colors.ink,
                    selectedDayContainerColor = colors.cobalt,
                    selectedDayContentColor = colors.onCobalt,
                    todayDateBorderColor = colors.cobalt,
                    todayContentColor = colors.cobalt,
                ),
            )
        }
    }
}
