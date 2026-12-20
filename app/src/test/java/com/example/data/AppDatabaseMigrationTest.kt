package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Membuat database v2 persis dari skema yang diekspor Room (schemas/.../2.json), mengisinya,
 * lalu membukanya dengan database v3 asli. Room memvalidasi skema hasil migrasi saat dibuka,
 * jadi migrasi yang tidak cocok dengan entitas akan gagal di sini.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `v2 to v3 keeps real data, files it under Dompet, and drops the fake bank data`() {
        createV2Database {
            execSQL("INSERT INTO transactions (title, amount, type, category, timestamp, bankSource) VALUES ('Makan siang', 25000, 'EXPENSE', 'Makanan', 1000, NULL)")
            execSQL("INSERT INTO transactions (title, amount, type, category, timestamp, bankSource) VALUES ('Dana Masuk BCA', 100000, 'INCOME', 'Lainnya', 2000, 'BCA')")
            execSQL("INSERT INTO transactions (title, amount, type, category, timestamp, bankSource) VALUES ('Gaji Bulanan PT Telkom', 8500000, 'INCOME', 'Gaji', 3000, 'BCA Sandbox')")
            execSQL("INSERT INTO bank_connections (bankId, bankName, accountNumber, balance, isConnected, lastSyncTime) VALUES ('bca', 'BCA Sandbox', '8023-4412-11', 15450000, 1, 0)")
            execSQL("INSERT INTO budgets (category, limitAmount, alertThresholdPercent) VALUES ('ALL', 1000000, 80)")
        }

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val db = room.openHelper.writableDatabase // memicu migrasi dan validasi skema

            db.query("SELECT title, accountId FROM transactions ORDER BY timestamp").use { c ->
                assertEquals(2, c.count)
                c.moveToFirst()
                assertEquals("Makan siang", c.getString(0))
                assertEquals(1, c.getInt(1))
                c.moveToNext()
                assertEquals("Dana Masuk BCA", c.getString(0))
                assertEquals(1, c.getInt(1))
            }
            db.query("SELECT id, name, type, isArchived FROM accounts").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(1, c.getInt(0))
                assertEquals("Dompet", c.getString(1))
                assertEquals("CASH", c.getString(2))
                assertEquals(0, c.getInt(3))
            }
            db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'bank_connections'").use { c ->
                assertFalse(c.moveToFirst())
            }
            db.query("SELECT COUNT(*) FROM budgets").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM transfers").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
        } finally {
            room.close()
        }
    }

    @Test
    fun `v3 to v4 keeps saving goals and leaves them without an account`() {
        createDatabase(3) {
            execSQL("INSERT INTO saving_goals (title, targetAmount, currentAmount, targetDate, category) VALUES ('Liburan', 3000000, 500000, 'Desember', 'Liburan')")
        }

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB)
            .addMigrations(AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            room.openHelper.writableDatabase.query("SELECT title, currentAmount, accountId FROM saving_goals").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Liburan", c.getString(0))
                assertEquals(500000.0, c.getDouble(1), 0.0)
                assertTrue(c.isNull(2))
            }
        } finally {
            room.close()
        }
    }

    private fun createV2Database(fill: SupportSQLiteDatabase.() -> Unit) = createDatabase(2, fill)

    private fun createDatabase(version: Int, fill: SupportSQLiteDatabase.() -> Unit) {
        context.deleteDatabase(TEST_DB)
        val json = JSONObject(File("schemas/com.example.data.db.AppDatabase/$version.json").readText())
        val schema = json.getJSONObject("database")

        val callback = object : SupportSQLiteOpenHelper.Callback(version) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                val entities = schema.getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    val table = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                    val indices = entity.optJSONArray("indices")
                    if (indices != null) {
                        for (j in 0 until indices.length()) {
                            db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                        }
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(TEST_DB).callback(callback).build()
        )
        helper.writableDatabase.apply {
            fill()
            close()
        }
        helper.close()
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
