package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.database.dao.KeywordRuleDao
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.KeywordRule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val EFFECTIVE_RULE_MIN_HITS = 2

class OfflineFirstKeywordRuleRepository @Inject constructor(
    private val keywordRuleDao: KeywordRuleDao,
    @param:Dispatcher(ChiTieuDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : KeywordRuleRepository {
    override fun observeAll(): Flow<List<KeywordRule>> = keywordRuleDao.observeAll()
        .map { list -> list.map { it.asExternalModel() } }

    override fun observeEffectiveRules(): Flow<List<KeywordRule>> {
        val rules = keywordRuleDao.observeEffectiveRules(EFFECTIVE_RULE_MIN_HITS)
        return rules.map { list -> list.map { it.asExternalModel() } }
    }

    override suspend fun findByKeyword(keyword: String): KeywordRule? = withContext(ioDispatcher) {
        keywordRuleDao.findByKeyword(keyword)?.asExternalModel()
    }

    override suspend fun upsertByKeyword(
        keyword: String,
        categoryId: Long,
        walletId: Long?,
    ) = withContext(ioDispatcher) {
        keywordRuleDao.upsertByKeyword(keyword, categoryId, walletId)
    }

    override suspend fun deleteById(id: Long) = withContext(ioDispatcher) {
        keywordRuleDao.deleteById(id)
    }
}
