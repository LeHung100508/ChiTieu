package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import hung.lct.chitieu.core.model.CategoryTotal
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PARENT_ID = 1L
private const val CHILD_A_ID = 2L
private const val CHILD_B_ID = 3L
private const val CHILD_A_AMOUNT = 30_000L
private const val CHILD_B_AMOUNT = 20_000L
private const val EXPECTED_PARENT_TOTAL = 50_000L
private const val UNASSIGNED_AMOUNT = 120_000L

class CategoryTotalRollupTest {

    @Test
    fun childHasAmount_whenParentDirectIsZero_rollsUpToParent() {
        val tree = listOf(
            CategoryNode(
                category = sampleCategory(id = PARENT_ID),
                children = listOf(
                    sampleCategory(id = CHILD_A_ID, parentId = PARENT_ID),
                    sampleCategory(id = CHILD_B_ID, parentId = PARENT_ID),
                ),
            ),
        )
        val directByCategory = mapOf<Long?, Long>(
            CHILD_A_ID to CHILD_A_AMOUNT,
            CHILD_B_ID to CHILD_B_AMOUNT,
        )

        val result = rollUpCategoryTotals(tree, directByCategory)
        assertEquals(listOf(CategoryTotal(PARENT_ID, Money(EXPECTED_PARENT_TOTAL))), result)
    }

    @Test
    fun allTotalsAreZero_returnsEmptyList() {
        val tree = listOf(
            CategoryNode(
                category = sampleCategory(id = PARENT_ID),
                children = listOf(sampleCategory(id = CHILD_A_ID, parentId = PARENT_ID)),
            ),
        )
        val result = rollUpCategoryTotals(tree, mapOf(PARENT_ID to 0L, null to 0L))
        assertTrue(result.isEmpty())
    }

    @Test
    fun onlyUnassignedTransactions_returnsSingleNullCategoryTotal() {
        val tree = listOf(
            CategoryNode(category = sampleCategory(id = PARENT_ID), children = emptyList()),
        )
        val result = rollUpCategoryTotals(tree, mapOf(null to UNASSIGNED_AMOUNT))
        assertEquals(
            listOf(
                CategoryTotal(categoryId = null, total = Money(UNASSIGNED_AMOUNT)),
            ),
            result,
        )
    }

    private fun sampleCategory(
        id: Long,
        parentId: Long? = null,
    ) = Category(
        id = id,
        name = "Cat $id",
        type = CategoryType.EXPENSE,
        icon = "i",
        color = 1L,
        parentId = parentId,
    )
}
