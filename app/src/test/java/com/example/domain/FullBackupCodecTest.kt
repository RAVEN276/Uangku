package com.example.domain

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.model.TransferSource
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullBackupCodecTest {

    @Test
    fun roundTripV3PreservesAllTablesAndSettings() {
        val input = FullBackupData(
            accounts = listOf(
                Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 150_000.0, isConfirmed = true),
                Account(id = 2, name = "BCA", type = AccountType.BANK, providerKey = "bca", initialBalance = 2_000_000.0, isConfirmed = false),
            ),
            transfers = listOf(
                Transfer(id = 10, fromAccountId = 2, toAccountId = 1, amount = 200_000.0, fee = 2_500.0, timestamp = 1_700_000_000_000L, note = "Tarik tunai", source = TransferSource.MANUAL),
            ),
            transactions = listOf(
                Transaction(id = 5, title = "Nasi uduk", amount = 25_000.0, type = "EXPENSE", category = "Makanan", timestamp = 1_700_000_010_000L, bankSource = null, accountId = 1),
            ),
            budgets = listOf(
                Budget(category = "Makanan", limitAmount = 500_000.0, alertThresholdPercent = 85),
            ),
            goals = listOf(
                SavingGoal(id = 3, title = "Dana darurat", targetAmount = 10_000_000.0, currentAmount = 2_000_000.0, targetDate = "Des 2027", category = "Dana Darurat"),
            ),
            bills = listOf(
                RecurringBill(id = 7, title = "Internet", amount = 350_000.0, category = "Sewa", billingCycle = "Bulanan", dueDate = "10 Des 2026", lastClaimedTimestamp = 0L),
            ),
            pendingEvents = listOf(
                PendingEvent(id = 11, packageName = "com.bca", title = "Info BCA", body = "Debet Rp50.000", postTime = 1_700_000_020_000L, suggestedKind = "EXPENSE", suggestedAmount = 50_000.0, confidence = 65, status = PendingStatus.OPEN),
                PendingEvent(id = 12, packageName = "com.gojek.gopay", title = "Promo", body = "Diskon", postTime = 1_700_000_030_000L, suggestedKind = null, suggestedAmount = null, confidence = 10, status = PendingStatus.DISMISSED),
            ),
            settings = BackupSettings(
                userName = "Lin",
                isOnboarded = true,
                themeDark = true,
                dynamicColorEnabled = false,
                languageMode = "id",
                selectedCurrency = "USD",
                usdToIdrRate = 16_250.0,
                bankNotificationEnabled = true,
                autoRecordNotificationEnabled = false,
                reviewNotificationEnabled = true,
                mutedPackages = setOf("com.ovo.android", "com.bca"),
                goalAccountLinks = mapOf(3 to 2),
                goalTargetMillis = mapOf(3 to 1_828_000_000_000L),
                goalReminderEnabled = mapOf(3 to true),
                billReminderEnabled = mapOf(7 to false),
            ),
            exportedAt = 1_700_000_099_000L,
        )

        val json = FullBackupCodec.encode(input)
        val root = JSONObject(json)
        assertEquals(FullBackupCodec.VERSION, root.getInt("backupVersion"))
        assertFalse(json.contains("pin_hash"))
        assertFalse(json.contains("pin_salt"))

        val decoded = FullBackupCodec.decode(json)
        assertEquals(2, decoded.accounts.size)
        assertTrue(decoded.accounts[0].isConfirmed)
        assertFalse(decoded.accounts[1].isConfirmed)
        assertEquals(1, decoded.transfers.size)
        assertEquals(2_500.0, decoded.transfers[0].fee, 0.01)
        assertEquals(1, decoded.transactions.size)
        assertEquals(1, decoded.budgets.size)
        assertEquals(85, decoded.budgets[0].alertThresholdPercent)
        assertEquals(1, decoded.goals.size)
        assertEquals(1, decoded.bills.size)
        assertEquals(2, decoded.pendingEvents.size)
        assertEquals(PendingStatus.DISMISSED, decoded.pendingEvents[1].status)

        val settings = decoded.settings
        assertNotNull(settings)
        assertEquals("Lin", settings!!.userName)
        assertEquals(true, settings.isOnboarded)
        assertEquals(true, settings.themeDark)
        assertEquals(false, settings.dynamicColorEnabled)
        assertEquals("id", settings.languageMode)
        assertEquals("USD", settings.selectedCurrency)
        assertEquals(16_250.0, settings.usdToIdrRate!!, 0.01)
        assertEquals(true, settings.bankNotificationEnabled)
        assertEquals(false, settings.autoRecordNotificationEnabled)
        assertEquals(true, settings.reviewNotificationEnabled)
        assertEquals(setOf("com.bca", "com.ovo.android"), settings.mutedPackages)
        assertEquals(mapOf(3 to 2), settings.goalAccountLinks)
        assertEquals(mapOf(3 to 1_828_000_000_000L), settings.goalTargetMillis)
        assertEquals(mapOf(3 to true), settings.goalReminderEnabled)
        assertEquals(mapOf(7 to false), settings.billReminderEnabled)
    }

    @Test
    fun decodeSupportsLegacyV1AndV2Backups() {
        val v1 = """
            {
              "app": "uangku",
              "backupVersion": 1,
              "transactions": [
                {"id": 1, "title": "Kopi", "amount": 18000, "type": "EXPENSE", "category": "Makanan", "timestamp": 1000, "bankSource": null}
              ],
              "budgets": [],
              "savingGoals": [],
              "recurringBills": []
            }
        """.trimIndent()

        val decodedV1 = FullBackupCodec.decode(v1)
        assertEquals(1, decodedV1.transactions.size)
        assertEquals(1, decodedV1.transactions[0].accountId)
        assertTrue(decodedV1.accounts.isEmpty())
        assertTrue(decodedV1.pendingEvents.isEmpty())
        assertNull(decodedV1.settings)

        val v2 = """
            {
              "app": "uangku",
              "backupVersion": 2,
              "transactions": [],
              "accounts": [
                {"id": 2, "name": "BCA", "type": "BANK", "providerKey": "bca", "initialBalance": 500000, "isArchived": false, "createdAt": 1000}
              ],
              "transfers": [],
              "budgets": [],
              "savingGoals": [],
              "recurringBills": []
            }
        """.trimIndent()

        val decodedV2 = FullBackupCodec.decode(v2)
        assertEquals(1, decodedV2.accounts.size)
        assertTrue(decodedV2.accounts[0].isConfirmed)
        assertNull(decodedV2.settings)
    }

    @Test
    fun decodeSanitizesSettingsAndIgnoresUnexpectedPinKeys() {
        val json = """
            {
              "app": "uangku",
              "backupVersion": 3,
              "transactions": [],
              "budgets": [],
              "savingGoals": [],
              "recurringBills": [],
              "settings": {
                "userName": "  Budi\n\u0000  ",
                "selectedCurrency": "EUR",
                "usdToIdrRate": -50,
                "languageMode": "id",
                "mutedPackages": ["com.bca", "BAD PKG!!", "a"],
                "pin_hash": "should_be_ignored",
                "pin_salt": "should_be_ignored"
              }
            }
        """.trimIndent()

        val settings = FullBackupCodec.decode(json).settings!!
        assertEquals("Budi", settings.userName)
        assertNull(settings.selectedCurrency)
        assertNull(settings.usdToIdrRate)
        assertEquals("id", settings.languageMode)
        assertEquals(setOf("com.bca"), settings.mutedPackages)
    }

    @Test(expected = IllegalArgumentException::class)
    fun decodeRejectsInvalidAppId() {
        FullBackupCodec.decode("""{"app":"other","backupVersion":3,"transactions":[],"budgets":[],"savingGoals":[],"recurringBills":[]}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun decodeRejectsUnknownVersion() {
        FullBackupCodec.decode("""{"app":"uangku","backupVersion":99,"transactions":[],"budgets":[],"savingGoals":[],"recurringBills":[]}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun decodeRejectsNegativeTransactionAmount() {
        FullBackupCodec.decode("""{"app":"uangku","backupVersion":3,"transactions":[{"id":1,"title":"X","amount":-10,"type":"EXPENSE","category":"Makanan","timestamp":1,"bankSource":null}],"budgets":[],"savingGoals":[],"recurringBills":[]}""")
    }
}
