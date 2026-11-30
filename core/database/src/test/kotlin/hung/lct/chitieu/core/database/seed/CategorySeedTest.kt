package hung.lct.chitieu.core.database.seed

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.model.CategoryType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val EXPECTED_TOTAL_COUNT = 18
private const val EXPECTED_EXPENSE_COUNT = 13
private const val EXPECTED_INCOME_COUNT = 5
private const val CUSTOM_COLOR = 0xFF123456L

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CategorySeedTest {

    private lateinit var context: Context
    private lateinit var db: ChiTieuDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var seeder: CategorySeeder

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(
            context,
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        categoryDao = db.categoryDao()
        seeder = CategorySeeder(categoryDao)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun defaultCategories_hasExpectedCountsUniqueKeysAndResources() {
        val entities = DefaultCategories.entities
        assertEquals(EXPECTED_EXPENSE_COUNT, entities.count { it.type == CategoryType.EXPENSE })
        assertEquals(EXPECTED_INCOME_COUNT, entities.count { it.type == CategoryType.INCOME })
        assertEquals(EXPECTED_TOTAL_COUNT, entities.size)

        val keys = entities.map { it.seedKey }
        keys.forEach { key -> assertTrue(!key.isNullOrBlank()) }
        entities.forEach { entity ->
            assertNull(entity.name)
            val resId = DefaultCategories.nameResFor(requireNotNull(entity.seedKey))
            assertNotNull(resId)
        }

        assertNull(DefaultCategories.nameResFor("unknown_key"))
        assertEquals(EXPECTED_TOTAL_COUNT, keys.distinct().size)
        assertNull(DefaultCategories.nameResFor(null))
    }

    @Test
    fun seedIfNeeded_isIdempotent_andDoesNotDuplicateOnRepeat() = runTest {
        val firstInserted = seeder.seedIfNeeded()
        val secondInserted = seeder.seedIfNeeded()
        val stored = categoryDao.observeAllCategories().first()

        assertEquals(EXPECTED_TOTAL_COUNT, firstInserted)
        assertEquals(0, secondInserted)
        assertEquals(EXPECTED_TOTAL_COUNT, stored.size)
    }

    @Test
    fun seedIfNeeded_preservesUserCustomizations() = runTest {
        seeder.seedIfNeeded()
        val target =
            categoryDao.observeAllCategories().first().first { it.seedKey == "food_dining" }

        categoryDao.update(target.copy(color = CUSTOM_COLOR))
        categoryDao.setHidden(target.id, true)

        val repeatInserted = seeder.seedIfNeeded()
        val reloaded =
            categoryDao.observeAllCategories().first().first { it.seedKey == "food_dining" }

        assertEquals(0, repeatInserted)
        assertEquals(target.id, reloaded.id)
        assertEquals(CUSTOM_COLOR, reloaded.color)
        assertTrue(reloaded.isHidden)
    }

    @Test
    @Config(qualifiers = "vi")
    fun nameResources_resolveVietnameseFallback() {
        DefaultCategories.entities.forEach { entity ->
            val resId = requireNotNull(DefaultCategories.nameResFor(entity.seedKey))
            assertTrue(context.getString(resId).isNotBlank())
        }
        assertEquals(
            "Ăn uống",
            context.getString(requireNotNull(DefaultCategories.nameResFor("food_dining"))),
        )
        assertEquals(
            "Tiền lương",
            context.getString(requireNotNull(DefaultCategories.nameResFor("income_salary"))),
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun nameResources_resolveEnglishStrings() {
        DefaultCategories.entities.forEach { entity ->
            val resId = requireNotNull(DefaultCategories.nameResFor(entity.seedKey))
            assertTrue(context.getString(resId).isNotBlank())
        }
        assertEquals(
            "Food & Dining",
            context.getString(requireNotNull(DefaultCategories.nameResFor("food_dining"))),
        )
        assertEquals(
            "Salary",
            context.getString(requireNotNull(DefaultCategories.nameResFor("income_salary"))),
        )
    }
}
