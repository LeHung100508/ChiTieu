package hung.lct.chitieu.core.database.seed

import hung.lct.chitieu.core.database.dao.CategoryDao

private const val ROW_IGNORED = -1L

class CategorySeeder(
    private val categoryDao: CategoryDao,
) {
    /**
     * Nạp bộ danh mục mặc định nếu chưa tồn tại và trả về số danh mục vừa được thêm mới.
     */
    suspend fun seedIfNeeded(): Int {
        val insertedRow = categoryDao.insertAllIfAbsent(DefaultCategories.entities)
        return insertedRow.count { it != ROW_IGNORED }
    }
}
