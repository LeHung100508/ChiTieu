package hung.lct.chitieu.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.model.CategoryType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BudgetDaoTest {

    private lateinit var db: ChiTieuDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var budgetDao: BudgetDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        categoryDao = db.categoryDao()
        budgetDao = db.budgetDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun upsertTotalBudget_updatesWithoutDuplicating() = runTest {
        budgetDao.upsertTotalBudget(5_000_000L)
        budgetDao.upsertTotalBudget(7_000_000L)

        budgetDao.observeAll().test {
            val list = awaitItem()
            assertEquals(1, list.size)
            assertNull(list.first().categoryId)
            assertEquals(7_000_000L, list.first().amount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun upsertCategoryBudget_updatesWithoutDuplicating() = runTest {
        val catId = categoryDao.insert(
            CategoryEntity(name = "Ăn", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )
        budgetDao.upsertCategoryBudget(catId, 2_000_000L)
        budgetDao.upsertCategoryBudget(catId, 3_500_000L)

        budgetDao.observeAll().test {
            val list = awaitItem()
            assertEquals(1, list.size)
            assertEquals(catId, list.first().categoryId)
            assertEquals(3_500_000L, list.first().amount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteCategory_cascadesCategoryBudget() = runTest {
        val catId = categoryDao.insert(
            CategoryEntity(name = "Ăn", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )
        budgetDao.upsertCategoryBudget(catId, 1_000_000L)
        categoryDao.deleteById(catId)

        budgetDao.observeAll().test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
