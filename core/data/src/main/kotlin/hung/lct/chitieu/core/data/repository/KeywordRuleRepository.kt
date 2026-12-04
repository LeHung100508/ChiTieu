package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.KeywordRule
import kotlinx.coroutines.flow.Flow

interface KeywordRuleRepository {
    fun observeAll(): Flow<List<KeywordRule>>
    fun observeEffectiveRules(): Flow<List<KeywordRule>>
    suspend fun findByKeyword(keyword: String): KeywordRule?
    suspend fun upsertByKeyword(keyword: String, categoryId: Long, walletId: Long?)
    suspend fun deleteById(id: Long)
}
