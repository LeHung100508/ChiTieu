package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.database.dao.WalletDao
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.CategoryType
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineFirstKeywordRuleRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var walletDao: WalletDao
    private lateinit var repository: OfflineFirstKeywordRuleRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        categoryDao = db.categoryDao()
        walletDao = db.walletDao()
        repository = OfflineFirstKeywordRuleRepository(
            keywordRuleDao = db.keywordRuleDao(),
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeEffectiveRules_requiresMinTwoHits_andResetsOnChange() = runTest(testDispatcher) {
        val cat1 = categoryDao.insert(
            CategoryEntity(name = "Cà phê", type = CategoryType.EXPENSE, icon = "c", color = 1L),
        )
        val cat2 = categoryDao.insert(
            CategoryEntity(name = "Ăn uống", type = CategoryType.EXPENSE, icon = "f", color = 1L),
        )
        val wallet1 = walletDao.upsert(
            WalletEntity(name = "MoMo", initialBalance = 0L, icon = "m", color = 1L),
        )

        repository.upsertByKeyword("cf", cat1, wallet1)
        repository.observeEffectiveRules().test {
            assertEquals(0, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }

        repository.upsertByKeyword("cf", cat1, null)
        repository.observeEffectiveRules().test {
            val rules = awaitItem()
            assertEquals(1, rules.size)
            assertEquals(2, rules.first().hitCount)
            assertEquals(wallet1, rules.first().walletId)
            cancelAndIgnoreRemainingEvents()
        }

        repository.upsertByKeyword("cf", cat2, null)
        val reset = repository.findByKeyword("cf")
        assertEquals(cat2, reset?.categoryId)
        assertEquals(1, reset?.hitCount)
        repository.observeEffectiveRules().test {
            assertEquals(0, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }

        repository.deleteById(requireNotNull(reset).id)
        assertNull(repository.findByKeyword("cf"))
    }
}
