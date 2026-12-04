package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.CategoryNode
import hung.lct.chitieu.core.model.CategoryTotal
import hung.lct.chitieu.core.model.Money

fun rollUpCategoryTotals(
    tree: List<CategoryNode>,
    directByCategory: Map<Long?, Long>,
): List<CategoryTotal> {
    val rolledUp = tree.mapNotNull { node ->
        val parentId = node.category.id
        val sum = (
            directByCategory[parentId]
                ?: 0L
            ) + node.children.sumOf { child -> directByCategory[child.id] ?: 0L }
        if (sum > 0L) CategoryTotal(categoryId = parentId, total = Money(sum)) else null
    }
    val unassigned = directByCategory[null] ?: 0L
    val allTotals =
        if (unassigned > 0) rolledUp + CategoryTotal(null, Money(unassigned)) else rolledUp
    return allTotals.sortedByDescending { it.total.amount }
}
