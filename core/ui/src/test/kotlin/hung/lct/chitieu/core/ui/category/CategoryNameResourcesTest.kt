package hung.lct.chitieu.core.ui.category

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import hung.lct.chitieu.core.database.seed.DefaultCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val EXPECTED_SEED_COUNT = 18

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CategoryNameResourcesTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun nameResFor_coversAllSeedKeys_andReturnsNullForUnknown() {
        assertEquals(EXPECTED_SEED_COUNT, CategoryNameResources.allSeedKeys.size)
        CategoryNameResources.allSeedKeys.forEach { key ->
            assertNotNull(CategoryNameResources.nameResFor(key))
        }
        assertNull(CategoryNameResources.nameResFor(null))
        assertNull(CategoryNameResources.nameResFor("unknown_key"))
        assertEquals(
            DefaultCategories.entities.mapNotNull { it.seedKey }.toSet(),
            CategoryNameResources.allSeedKeys,
        )
    }

    @Test
    @Config(qualifiers = "vi")
    fun nameResources_resolveVietnameseFallback() {
        CategoryNameResources.allSeedKeys.forEach { seedKey ->
            val resId = requireNotNull(CategoryNameResources.nameResFor(seedKey))
            assertTrue(context.getString(resId).isNotBlank())
        }
        val foodDiningResId = requireNotNull(CategoryNameResources.nameResFor("food_dining"))
        val otherResId = requireNotNull(CategoryNameResources.nameResFor("other_expense"))
        val salaryResId = requireNotNull(CategoryNameResources.nameResFor("income_salary"))
        assertEquals("Ăn uống", context.getString(foodDiningResId))
        assertEquals("Khác", context.getString(otherResId))
        assertEquals("Tiền lương", context.getString(salaryResId))
    }

    @Test
    @Config(qualifiers = "en")
    fun nameResources_resolveEnglishStrings() {
        CategoryNameResources.allSeedKeys.forEach { seedKey ->
            val resId = requireNotNull(CategoryNameResources.nameResFor(seedKey))
            assertTrue(context.getString(resId).isNotBlank())
        }
        val foodDiningResId = requireNotNull(CategoryNameResources.nameResFor("food_dining"))
        val otherResId = requireNotNull(CategoryNameResources.nameResFor("other_expense"))
        val salaryResId = requireNotNull(CategoryNameResources.nameResFor("income_salary"))
        assertEquals("Food & Dining", context.getString(foodDiningResId))
        assertEquals("Other", context.getString(otherResId))
        assertEquals("Salary", context.getString(salaryResId))
    }
}
