package com.example.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LedgerDatePickerTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun datePickerShowsReminderSwitchOnlyWhenContextProvidesIt() {
        var reminderEnabled by mutableStateOf(true)
        var pickedUtc: Long? = null
        var cleared = false
        val initialUtc = LedgerDatePickerUtils.utcMidnight(2026, Calendar.MAY, 20)

        rule.setContent {
            MyApplicationTheme {
                LedgerDatePickerField(
                    language = "id",
                    label = "Tanggal catatan",
                    displayValue = "20 Mei 2026",
                    selectedUtcMillis = initialUtc,
                    onDatePicked = { pickedUtc = it },
                    reminderConfig = null,
                    fieldTag = "no_notif_picker",
                    reminderTag = "no_notif_switch",
                )
                LedgerDatePickerField(
                    language = "id",
                    label = "Tanggal jatuh tempo",
                    displayValue = "Tanggal 20",
                    selectedUtcMillis = initialUtc,
                    optional = true,
                    onDatePicked = { pickedUtc = it },
                    onClearDate = { cleared = true },
                    reminderConfig = DateReminderConfig(
                        enabled = reminderEnabled,
                        title = "Ingatkan sebelum jatuh tempo",
                        subtitle = "Kirim notifikasi lokal",
                        onToggle = { reminderEnabled = it },
                    ),
                    fieldTag = "bill_picker",
                    reminderTag = "bill_switch",
                )
            }
        }

        rule.onNodeWithTag("no_notif_switch").assertDoesNotExist()
        rule.onNodeWithTag("bill_switch").assertIsDisplayed().performClick()
        assertFalse(reminderEnabled)

        rule.onNodeWithTag("bill_picker_clear").performClick()
        assertTrue(cleared)

        rule.onNodeWithTag("bill_picker").performClick()
        rule.onNodeWithTag("bill_picker_confirm").assertIsDisplayed().performClick()
        assertNotNull(pickedUtc)
        rule.onNodeWithText("Tanggal 20").assertIsDisplayed()
    }
}
