package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeActiveCategories(): Flow<List<Category>>
    fun observeAllCategories(): Flow<List<Category>>
    fun observeCategoryTree(): Flow<List<CategoryNode>>
    suspend fun insertCategory(category: Category): Long
    suspend fun updateCategory(category: Category): Int
    suspend fun setCategoryHidden(id: Long, hidden: Boolean)
    suspend fun deleteCategoryIfUnused(id: Long): Boolean
}
