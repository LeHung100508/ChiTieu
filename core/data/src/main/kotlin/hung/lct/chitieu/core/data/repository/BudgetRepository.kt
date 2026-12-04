package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.Budget
import hung.lct.chitieu.core.model.BudgetPeriod
import hung.lct.chitieu.core.model.Money
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeAll(): Flow<List<Budget>>
    fun observeTotalBudget(period: BudgetPeriod = BudgetPeriod.MONTHLY): Flow<Budget?>
    suspend fun upsertTotalBudget(amount: Money, period: BudgetPeriod = BudgetPeriod.MONTHLY)
    suspend fun upsertCategoryBudget(categoryId: Long, amount: Money, period: BudgetPeriod = BudgetPeriod.MONTHLY)
    suspend fun deleteById(id: Long)
}
