package hung.lct.chitieu.core.database.dao

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CategoryDaoTest {

    private lateinit var db: ChiTieuDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var walletDao: WalletDao
    private lateinit var transactionDao: TransactionDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        categoryDao = db.categoryDao()
        walletDao = db.walletDao()
        transactionDao = db.transactionDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeCategoryTree_returnsParentWithSortedChildren() = runTest {
        val parentId = categoryDao.insert(
            CategoryEntity(
                seedKey = "food",
                type = CategoryType.EXPENSE,
                icon = "food",
                color = 0xFF1B6B4AL,
            ),
        )
        categoryDao.insertAllIfAbsent(
            listOf(
                CategoryEntity(
                    name = "Cà phê",
                    type = CategoryType.EXPENSE,
                    icon = "c",
                    color = 1L,
                    parentId = parentId,
                    sortOrder = 2,
                ),
                CategoryEntity(
                    name = "Ăn sáng",
                    type = CategoryType.EXPENSE,
                    icon = "b",
                    color = 1L,
                    parentId = parentId,
                    sortOrder = 1,
                ),
            ),
        )

        categoryDao.observeCategoryTree().test {
            val tree = awaitItem()
            assertEquals(
                listOf("Ăn sáng", "Cà phê"),
                tree.single().asExternalModel().children.map { it.name },
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun insertAllIfAbsent_ignoresDuplicateSeedKey() = runTest {
        val seed = CategoryEntity(
            seedKey = "food_dining",
            type = CategoryType.EXPENSE,
            icon = "food",
            color = 1L,
        )
        categoryDao.insertAllIfAbsent(listOf(seed))
        categoryDao.insertAllIfAbsent(listOf(seed))

        categoryDao.observeAllCategories().test {
            assertTrue(awaitItem().size == 1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteById_withTransactions_throwsConstraintException() = runTest {
        val walletId = walletDao.upsert(
            WalletEntity(
                name = "Tiền mặt",
                initialBalance = 0L,
                icon = "w",
                color = 1L,
            ),
        )
        val catId = categoryDao.insert(
            CategoryEntity(
                name = "Ăn",
                type = CategoryType.EXPENSE,
                icon = "f",
                color = 1L,
            ),
        )
        val now = Instant.parse("2026-11-26T10:00:00Z")
        val txId = transactionDao.insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 50_000L,
                occurredAt = now,
                categoryId = catId,
                walletId = walletId,
                source = TransactionSource.MANUAL,
                createdAt = now,
                updatedAt = now,
            ),
        )

        assertTrue(categoryDao.hasTransactions(catId))
        try {
            categoryDao.deleteById(catId)
            fail("Phải bị RESTRICT chặn")
        } catch (_: SQLiteConstraintException) {
        }
        transactionDao.markDeleted(txId, now)
        assertTrue(categoryDao.hasTransactions(catId))
        try {
            categoryDao.deleteById(catId)
            fail("Vẫn bị RESTRICT chặn")
        } catch (_: SQLiteConstraintException) {
        }
    }

    @Test
    fun deleteById_withoutTransactions_succeeds() = runTest {
        val catId = categoryDao.insert(
            CategoryEntity(
                name = "Rỗng",
                type = CategoryType.EXPENSE,
                icon = "f",
                color = 1L,
            ),
        )
        assertFalse(categoryDao.hasTransactions(catId))
        categoryDao.deleteById(catId)
        categoryDao.observeAllCategories().test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
