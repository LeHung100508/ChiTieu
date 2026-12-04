package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.CategoryRepository
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeCategoryRepository : CategoryRepository {

    private val categoriesFlow = MutableStateFlow<List<Category>>(emptyList())
    private val usedCategoryIds = mutableSetOf<Long>()
    private var nextId = 1L

    override fun observeActiveCategories(): Flow<List<Category>> = categoriesFlow.map { list ->
        list.filter { !it.isHidden }.sortedWith(compareBy(Category::sortOrder, Category::id))
    }

    override fun observeAllCategories(): Flow<List<Category>> = categoriesFlow.map { list ->
        list.sortedWith(compareBy(Category::sortOrder, Category::id))
    }

    override fun observeCategoryTree(): Flow<List<CategoryNode>> = categoriesFlow.map { list ->
        val sorted = list.sortedWith(compareBy(Category::sortOrder, Category::id))
        val childrenByParent = sorted.filter { it.parentId != null }.groupBy { it.parentId }
        sorted
            .filter { it.parentId == null }
            .map { parent ->
                CategoryNode(
                    category = parent,
                    children = childrenByParent[parent.id].orEmpty(),
                )
            }
    }

    override suspend fun insertCategory(category: Category): Long {
        val assignedId = if (category.id == 0L) nextId++ else category.id
        val saved = category.copy(id = assignedId)
        categoriesFlow.update { it + saved }
        return assignedId
    }

    override suspend fun updateCategory(category: Category): Int {
        var updatedCount = 0
        categoriesFlow.update { current ->
            current.map { existing ->
                if (existing.id == category.id) {
                    updatedCount = 1
                    category
                } else {
                    existing
                }
            }
        }
        return updatedCount
    }

    override suspend fun setCategoryHidden(id: Long, hidden: Boolean) {
        categoriesFlow.update { current ->
            current.map { category ->
                if (category.id == id) category.copy(isHidden = hidden) else category
            }
        }
    }

    override suspend fun deleteCategoryIfUnused(id: Long): Boolean {
        val current = categoriesFlow.value
        if (id in usedCategoryIds || current.any { it.parentId == id }) {
            return false
        }
        categoriesFlow.update { list -> list.filterNot { it.id == id } }
        return true
    }

    fun markCategoryUsed(categoryId: Long) {
        usedCategoryIds.add(categoryId)
    }
}
