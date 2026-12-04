package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.CategoryTotal
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface TransactionStatsRepository {
    fun observeTotalByType(type: TransactionType, startAt: Instant, endAt: Instant): Flow<Money>
    fun observeCategoryTotals(
        type: TransactionType,
        startAt: Instant,
        endAt: Instant,
    ): Flow<List<CategoryTotal>>
}
