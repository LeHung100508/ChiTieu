package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.database.dao.TransactionStatsDao
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.CategoryTotal
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

class OfflineFirstTransactionStatsRepository @Inject constructor(
    private val transactionStatsDao: TransactionStatsDao,
    private val categoryDao: CategoryDao,
    @param:Dispatcher(ChiTieuDispatchers.Default) private val defaultDispatcher: CoroutineDispatcher,
) : TransactionStatsRepository {

    override fun observeTotalByType(
        type: TransactionType,
        startAt: Instant,
        endAt: Instant,
    ): Flow<Money> = transactionStatsDao.observeTotalByType(type, startAt, endAt).map(::Money)

    override fun observeCategoryTotals(
        type: TransactionType,
        startAt: Instant,
        endAt: Instant,
    ): Flow<List<CategoryTotal>> = combine(
        categoryDao.observeCategoryTree(),
        transactionStatsDao.observeTotalByCategory(type, startAt, endAt),
    ) { tree, rows ->
        rollUpCategoryTotals(
            tree = tree.map { it.asExternalModel() },
            directByCategory = rows.associate { it.categoryId to it.total },
        )
    }.flowOn(defaultDispatcher)
}
