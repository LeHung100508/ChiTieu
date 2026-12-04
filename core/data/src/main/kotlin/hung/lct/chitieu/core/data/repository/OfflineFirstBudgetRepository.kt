package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.database.dao.BudgetDao
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.Budget
import hung.lct.chitieu.core.model.BudgetPeriod
import hung.lct.chitieu.core.model.Money
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class OfflineFirstBudgetRepository @Inject constructor(
    private val budgetDao: BudgetDao,
    @param:Dispatcher(ChiTieuDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : BudgetRepository {
    override fun observeAll(): Flow<List<Budget>> = budgetDao.observeAll()
        .map { list -> list.map { it.asExternalModel() } }

    override fun observeTotalBudget(period: BudgetPeriod): Flow<Budget?> = budgetDao.observeTotalBudget(period)
        .map { it?.asExternalModel() }

    override suspend fun upsertTotalBudget(
        amount: Money,
        period: BudgetPeriod,
    ) = withContext(ioDispatcher) {
        budgetDao.upsertTotalBudget(amount.amount, period)
    }

    override suspend fun upsertCategoryBudget(
        categoryId: Long,
        amount: Money,
        period: BudgetPeriod,
    ) = withContext(ioDispatcher) {
        budgetDao.upsertCategoryBudget(categoryId, amount.amount, period)
    }

    override suspend fun deleteById(id: Long) = withContext(ioDispatcher) {
        budgetDao.deleteById(id)
    }
}
