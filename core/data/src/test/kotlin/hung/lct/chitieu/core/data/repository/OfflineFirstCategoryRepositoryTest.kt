package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.TransactionDao
import hung.lct.chitieu.core.database.dao.WalletDao
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

private const val SAMPLE_AMOUNT = 50_000L

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineFirstCategoryRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var repository: OfflineFirstCategoryRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        transactionDao = db.transactionDao()
        repository = OfflineFirstCategoryRepository(
            categoryDao = db.categoryDao(),
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun deleteCategoryIfUnused_returnsFalseWhenSoftDeletedTransactionExists() = runTest(testDispatcher) {
        val walletId = walletDao.upsert(
            WalletEntity(name = "Ví", initialBalance = 0L, icon = "w", color = 1L),
        )
        val categoryId = repository.insertCategory(
            Category(name = "Cà phê", type = CategoryType.EXPENSE, icon = "c", color = 1L),
        )
        val now = Instant.parse("2026-11-15T10:00:00Z")
        val txId = transactionDao.insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = SAMPLE_AMOUNT,
                occurredAt = now,
                categoryId = categoryId,
                walletId = walletId,
                source = TransactionSource.MANUAL,
                createdAt = now,
                updatedAt = now,
            ),
        )
        transactionDao.markDeleted(txId, now)

        assertFalse(repository.deleteCategoryIfUnused(categoryId))
        assertEquals(1, repository.observeAllCategories().first().size)

        transactionDao.hardDeleteById(txId)
        assertTrue(repository.deleteCategoryIfUnused(categoryId))
        assertTrue(repository.observeAllCategories().first().isEmpty())
    }

    @Test
    fun deleteCategoryIfUnused_blocksWhenChildExists_allowsWhenEmpty() = runTest(testDispatcher) {
        val parentId = repository.insertCategory(
            Category(name = "Ăn uống", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )
        val childId = repository.insertCategory(
            Category(
                name = "Ăn sáng",
                type = CategoryType.EXPENSE,
                icon = "b",
                color = 1L,
                parentId = parentId,
            ),
        )

        assertFalse(repository.deleteCategoryIfUnused(parentId))
        assertTrue(repository.deleteCategoryIfUnused(childId))
        assertTrue(repository.deleteCategoryIfUnused(parentId))
    }

    @Test
    fun observeActiveCategories_andTree_reflectHiddenAndHierarchy() = runTest(testDispatcher) {
        val parentId = repository.insertCategory(
            Category(name = "Chi", type = CategoryType.EXPENSE, icon = "f", color = 1L, sortOrder = 1),
        )
        val childId = repository.insertCategory(
            Category(
                name = "Con",
                type = CategoryType.EXPENSE,
                icon = "c",
                color = 1L,
                parentId = parentId,
                sortOrder = 1,
            ),
        )

        repository.setCategoryHidden(childId, true)

        repository.observeActiveCategories().test {
            val active = awaitItem()
            assertEquals(listOf(parentId), active.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }

        repository.observeCategoryTree().test {
            val tree = awaitItem()
            assertEquals(1, tree.size)
            assertEquals(parentId, tree.first().category.id)
            assertEquals(listOf(childId), tree.first().children.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }
}
