package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.model.BudgetPeriod
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.model.Money
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TOTAL_BUDGET_INITIAL = 5_000_000L
private const val TOTAL_BUDGET_UPDATED = 6_000_000L
private const val CATEGORY_BUDGET_AMOUNT = 1_500_000L

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineFirstBudgetRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var repository: OfflineFirstBudgetRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        categoryDao = db.categoryDao()
        repository = OfflineFirstBudgetRepository(
            budgetDao = db.budgetDao(),
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun upsertBudgets_updatesWithoutDuplicates_andDeletesCleanly() = runTest(testDispatcher) {
        val catId = categoryDao.insert(
            CategoryEntity(name = "Ăn uống", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )

        repository.upsertTotalBudget(Money(TOTAL_BUDGET_INITIAL), BudgetPeriod.MONTHLY)
        repository.upsertTotalBudget(Money(TOTAL_BUDGET_UPDATED), BudgetPeriod.MONTHLY)
        repository.upsertCategoryBudget(catId, Money(CATEGORY_BUDGET_AMOUNT), BudgetPeriod.MONTHLY)

        val total = repository.observeTotalBudget(BudgetPeriod.MONTHLY).first()
        assertEquals(Money(TOTAL_BUDGET_UPDATED), total?.amount)
        assertEquals(2, repository.observeAll().first().size)

        repository.deleteById(requireNotNull(total).id)
        assertNull(repository.observeTotalBudget(BudgetPeriod.MONTHLY).first())
    }
}
