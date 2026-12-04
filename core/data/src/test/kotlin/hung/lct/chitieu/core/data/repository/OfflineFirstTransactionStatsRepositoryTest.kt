package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.database.dao.TransactionDao
import hung.lct.chitieu.core.database.dao.WalletDao
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.CategoryTotal
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

private const val DIRECT_PARENT_AMOUNT = 100_000L
private const val CHILD_COFFEE_AMOUNT = 45_000L
private const val CHILD_TEA_AMOUNT = 55_000L
private const val SHOPPING_AMOUNT = 150_000L
private const val UNASSIGNED_AMOUNT = 300_000L
private const val DELETED_EXPENSE_AMOUNT = 90_000L
private const val INCOME_AMOUNT = 500_000L
private const val EXPECTED_FOOD_TOTAL = 200_000L

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineFirstTransactionStatsRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var repository: OfflineFirstTransactionStatsRepository
    private var walletId = 0L

    @Before
    fun setup() = runTest(testDispatcher) {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        categoryDao = db.categoryDao()
        transactionDao = db.transactionDao()
        repository = OfflineFirstTransactionStatsRepository(
            transactionStatsDao = db.transactionStatsDao(),
            categoryDao = categoryDao,
            defaultDispatcher = testDispatcher,
        )
        walletId = walletDao.upsert(
            WalletEntity(name = "Tiền mặt", initialBalance = 0L, icon = "w", color = 1L),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeTotalByType_excludesSoftDeletedAndOtherTypes() = runTest(testDispatcher) {
        val start = Instant.parse("2026-11-01T00:00:00Z")
        val mid = Instant.parse("2026-11-15T10:00:00Z")
        val end = Instant.parse("2026-12-01T00:00:00Z")

        transactionDao.insert(sampleTx(TransactionType.EXPENSE, DIRECT_PARENT_AMOUNT, null, mid))
        transactionDao.insert(sampleTx(TransactionType.INCOME, INCOME_AMOUNT, null, mid))
        val deletedId = transactionDao.insert(
            sampleTx(TransactionType.EXPENSE, DELETED_EXPENSE_AMOUNT, null, mid),
        )
        transactionDao.markDeleted(deletedId, mid)

        repository.observeTotalByType(TransactionType.EXPENSE, start, end).test {
            assertEquals(Money(DIRECT_PARENT_AMOUNT), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeCategoryTotals_rollsUpChildren_andSortsWithUnassigned() = runTest(testDispatcher) {
        val start = Instant.parse("2026-11-01T00:00:00Z")
        val mid = Instant.parse("2026-11-15T10:00:00Z")
        val end = Instant.parse("2026-12-01T00:00:00Z")

        val foodId = categoryDao.insert(
            CategoryEntity(name = "Ăn uống", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )
        val coffeeId = categoryDao.insert(
            CategoryEntity(
                name = "Cà phê",
                type = CategoryType.EXPENSE,
                icon = "c",
                color = 1L,
                parentId = foodId,
            ),
        )
        val teaId = categoryDao.insert(
            CategoryEntity(
                name = "Trà sữa",
                type = CategoryType.EXPENSE,
                icon = "t",
                color = 1L,
                parentId = foodId,
            ),
        )
        val shoppingId = categoryDao.insert(
            CategoryEntity(name = "Mua sắm", type = CategoryType.EXPENSE, icon = "s", color = 1L),
        )
        categoryDao.insert(
            CategoryEntity(name = "Trống", type = CategoryType.EXPENSE, icon = "e", color = 1L),
        )

        transactionDao.insert(sampleTx(TransactionType.EXPENSE, DIRECT_PARENT_AMOUNT, foodId, mid))
        transactionDao.insert(sampleTx(TransactionType.EXPENSE, CHILD_COFFEE_AMOUNT, coffeeId, mid))
        transactionDao.insert(sampleTx(TransactionType.EXPENSE, CHILD_TEA_AMOUNT, teaId, mid))
        transactionDao.insert(sampleTx(TransactionType.EXPENSE, SHOPPING_AMOUNT, shoppingId, mid))
        transactionDao.insert(sampleTx(TransactionType.EXPENSE, UNASSIGNED_AMOUNT, null, mid))
        val deletedId = transactionDao.insert(
            sampleTx(TransactionType.EXPENSE, DELETED_EXPENSE_AMOUNT, coffeeId, mid),
        )
        transactionDao.markDeleted(deletedId, mid)

        repository.observeCategoryTotals(TransactionType.EXPENSE, start, end).test {
            assertEquals(
                listOf(
                    CategoryTotal(categoryId = null, total = Money(UNASSIGNED_AMOUNT)),
                    CategoryTotal(categoryId = foodId, total = Money(EXPECTED_FOOD_TOTAL)),
                    CategoryTotal(categoryId = shoppingId, total = Money(SHOPPING_AMOUNT)),
                ),
                awaitItem(),
            )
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
