package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.database.model.asEntity
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class OfflineFirstCategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao,
    @param:Dispatcher(ChiTieuDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : CategoryRepository {

    override fun observeActiveCategories(): Flow<List<Category>> = categoryDao.observeActiveCategories()
        .map { list -> list.map { it.asExternalModel() } }

    override fun observeAllCategories(): Flow<List<Category>> = categoryDao.observeAllCategories()
        .map { list -> list.map { it.asExternalModel() } }

    override fun observeCategoryTree(): Flow<List<CategoryNode>> = categoryDao.observeCategoryTree()
        .map { list -> list.map { it.asExternalModel() } }

    override suspend fun insertCategory(category: Category): Long = withContext(ioDispatcher) {
        categoryDao.insert(category.asEntity())
    }

    override suspend fun updateCategory(category: Category): Int = withContext(ioDispatcher) {
        categoryDao.update(category.asEntity())
    }

    override suspend fun setCategoryHidden(id: Long, hidden: Boolean) = withContext(ioDispatcher) {
        categoryDao.setHidden(id, hidden)
    }

    override suspend fun deleteCategoryIfUnused(id: Long): Boolean = withContext(ioDispatcher) {
        if (categoryDao.hasTransactions(id)) return@withContext false
        val categories = categoryDao.observeAllCategories().first()
        if (categories.any { it.parentId == id }) return@withContext false
        categoryDao.deleteById(id)
        return@withContext true
    }
}
