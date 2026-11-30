package hung.lct.chitieu.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseSchemaTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ChiTieuDatabase::class.java,
    )

    @Test
    fun createDatabase_version1_createsAllTables() {
        helper.createDatabase("migration-test", 1).use { db ->
            db.query("SELECT name FROM sqlite_master WHERE type IN ('table')").use { cursor ->
                val tableNames = mutableSetOf<String>()
                while (cursor.moveToNext()) {
                    tableNames.add(cursor.getString(0))
                }
                assertTrue(
                    tableNames.containsAll(
                        listOf(
                            "wallets",
                            "categories",
                            "transactions",
                            "transactions_fts",
                            "budgets",
                            "keyword_rules",
                        ),
                    ),
                )
            }
        }
    }
}
