package hung.lct.chitieu.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.CategoryType
import kotlinx.coroutines.flow.first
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
class KeywordRuleDaoTest {

    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var keywordRuleDao: KeywordRuleDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        categoryDao = db.categoryDao()
        keywordRuleDao = db.keywordRuleDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun upsertByKeyword_incrementsHitCountAndResetsOnCategoryChange() = runTest {
        val cat1 = categoryDao.insert(
            CategoryEntity(name = "Cà phê", type = CategoryType.EXPENSE, icon = "c", color = 1L),
        )
        val cat2 = categoryDao.insert(
            CategoryEntity(name = "Ăn sáng", type = CategoryType.EXPENSE, icon = "b", color = 1L),
        )
        val wallet1 = walletDao.upsert(
            WalletEntity(name = "MoMo", initialBalance = 0L, icon = "m", color = 1L),
        )
        val wallet2 = walletDao.upsert(
            WalletEntity(name = "Tiền mặt", initialBalance = 0L, icon = "c", color = 1L),
        )

        keywordRuleDao.upsertByKeyword("cà phê", cat1, wallet1)
        assertEquals(1, keywordRuleDao.findByKeyword("cà phê")?.hitCount)
        assertTrue(keywordRuleDao.observeEffectiveRules(2).first().isEmpty())

        keywordRuleDao.upsertByKeyword("cà phê", cat1, null)
        val updatedRule = keywordRuleDao.findByKeyword("cà phê")
        assertEquals(wallet1, updatedRule?.walletId)
        assertEquals(2, updatedRule?.hitCount)
        assertEquals(1, keywordRuleDao.observeEffectiveRules(2).first().size)
        keywordRuleDao.upsertByKeyword("cà phê", cat2, wallet2)
        val resetRule = keywordRuleDao.findByKeyword("cà phê")
        assertEquals(cat2, resetRule?.categoryId)
        assertEquals(1, resetRule?.hitCount)
    }

    @Test
    fun deleteWalletAndCategory_appliesSetNullAndCascade() = runTest {
        val wId = walletDao.upsert(
            WalletEntity(name = "Ví phụ", initialBalance = 0L, icon = "w", color = 1L),
        )
        val cId = categoryDao.insert(
            CategoryEntity(name = "Khác", type = CategoryType.EXPENSE, icon = "o", color = 1L),
        )
        keywordRuleDao.upsertByKeyword("trà sữa", cId, wId)

        db.openHelper.writableDatabase.execSQL("DELETE FROM wallets WHERE id = ?", arrayOf(wId))
        assertNull(keywordRuleDao.findByKeyword("trà sữa")?.walletId)

        categoryDao.deleteById(cId)
        assertNull(keywordRuleDao.findByKeyword("trà sữa"))
    }
}
