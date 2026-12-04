package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.KeywordRuleRepository
import hung.lct.chitieu.core.model.KeywordRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private const val EFFECTIVE_RULE_MIN_HITS = 2

class FakeKeywordRuleRepository : KeywordRuleRepository {

    private val rulesFlow = MutableStateFlow<List<KeywordRule>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<KeywordRule>> = rulesFlow.map { rules ->
        rules.sortedWith(compareByDescending<KeywordRule> { it.hitCount }.thenBy { it.id })
    }

    override fun observeEffectiveRules(): Flow<List<KeywordRule>> = observeAll().map { rules ->
        rules.filter { it.hitCount >= EFFECTIVE_RULE_MIN_HITS }
    }

    override suspend fun findByKeyword(
        keyword: String,
    ): KeywordRule? = rulesFlow.value.firstOrNull { it.keyword == keyword }

    override suspend fun upsertByKeyword(
        keyword: String,
        categoryId: Long,
        walletId: Long?,
    ) {
        rulesFlow.update { current ->
            val existing = current.firstOrNull { it.keyword == keyword }
            when {
                existing == null -> current + KeywordRule(
                    id = nextId++,
                    keyword = keyword,
                    categoryId = categoryId,
                    walletId = walletId,
                    hitCount = 1,
                )

                existing.categoryId == categoryId -> current.map { rule ->
                    if (rule.id == existing.id) {
                        rule.copy(
                            hitCount = rule.hitCount + 1,
                            walletId = walletId ?: rule.walletId,
                        )
                    } else {
                        rule
                    }
                }

                else -> current.map { rule ->
                    if (rule.id == existing.id) {
                        rule.copy(categoryId = categoryId, walletId = walletId, hitCount = 1)
                    } else {
                        rule
                    }
                }
            }
        }
    }

    override suspend fun deleteById(id: Long) {
        rulesFlow.update { current -> current.filterNot { it.id == id } }
    }
}
