package hung.lct.chitieu.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TransactionStatsDaoTest {

    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var statsDao: TransactionStatsDao
    private var walletId: Long = 0L

    @Before
    fun setup() = runTest {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        categoryDao = db.categoryDao()
        transactionDao = db.transactionDao()
        statsDao = db.transactionStatsDao()
        walletId = walletDao.upsert(
            WalletEntity(name = "Ví chính", initialBalance = 0L, icon = "w", color = 1L),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeTotalByType_returnsZeroWhenEmpty_andIgnoresSoftDeleted() = runTest {
        val start = Instant.parse("2026-11-01T00:00:00Z")
        val mid = Instant.parse("2026-11-15T10:00:00Z")
        val end = Instant.parse("2026-12-01T00:00:00Z")

        statsDao.observeTotalByType(TransactionType.EXPENSE, start, end).test {
            assertEquals(0L, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        transactionDao.insert(sampleTx(TransactionType.EXPENSE, 100_000L, null, mid))
        transactionDao.insert(sampleTx(TransactionType.EXPENSE, 200_000L, null, mid))
        transactionDao.insert(sampleTx(TransactionType.INCOME, 500_000L, null, mid))
        val deletedId = transactionDao.insert(
            sampleTx(TransactionType.EXPENSE, 50_000L, null, mid),
        )
        transactionDao.markDeleted(deletedId, mid)

        statsDao.observeTotalByType(TransactionType.EXPENSE, start, end).test {
            assertEquals(300_000L, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeTotalByCategory_groupsAndSortsDescending() = runTest {
        val start = Instant.parse("2026-11-01T00:00:00Z")
        val mid = Instant.parse("2026-11-15T10:00:00Z")
        val end = Instant.parse("2026-12-01T00:00:00Z")
        val catA = categoryDao.insert(
            CategoryEntity(name = "Ăn", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )
        val catB = categoryDao.insert(
            CategoryEntity(name = "Nhà", type = CategoryType.EXPENSE, icon = "h", color = 1L),
        )
        transactionDao.insertAll(
            listOf(
                sampleTx(TransactionType.EXPENSE, 40_000L, catA, mid),
                sampleTx(TransactionType.EXPENSE, 60_000L, catA, mid),
                sampleTx(TransactionType.EXPENSE, 300_000L, catB, mid),
            ),
        )

        statsDao.observeTotalByCategory(TransactionType.EXPENSE, start, end).test {
            val rows = awaitItem()
            assertEquals(2, rows.size)
            assertEquals(catB, rows[0].categoryId)
            assertEquals(300_000L, rows[0].total)
            assertEquals(catA, rows[1].categoryId)
            assertEquals(100_000L, rows[1].total)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun sampleTx(
        type: TransactionType,
        amount: Long,
        categoryId: Long?,
        occurredAt: Instant,
    ) = TransactionEntity(
        type = type,
        amount = amount,
        occurredAt = occurredAt,
        categoryId = categoryId,
        walletId = walletId,
        source = TransactionSource.MANUAL,
        createdAt = occurredAt,
        updatedAt = occurredAt,
    )
}
