package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.BudgetRepository
import hung.lct.chitieu.core.model.Budget
import hung.lct.chitieu.core.model.BudgetPeriod
import hung.lct.chitieu.core.model.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeBudgetRepository : BudgetRepository {

    private val budgetsFlow = MutableStateFlow<List<Budget>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<Budget>> = budgetsFlow.map { budgets ->
        budgets.sortedWith(compareBy<Budget> { it.categoryId ?: Long.MIN_VALUE }.thenBy { it.id })
    }

    override fun observeTotalBudget(period: BudgetPeriod): Flow<Budget?> = budgetsFlow.map { budgets ->
        budgets.firstOrNull { it.categoryId == null && it.period == period }
    }

    override suspend fun upsertTotalBudget(amount: Money, period: BudgetPeriod) {
        upsertBudget(categoryId = null, amount = amount, period = period)
    }

    override suspend fun upsertCategoryBudget(
        categoryId: Long,
        amount: Money,
        period: BudgetPeriod,
    ) {
        upsertBudget(categoryId = categoryId, amount = amount, period = period)
    }

    override suspend fun deleteById(id: Long) {
        budgetsFlow.update { current -> current.filterNot { it.id == id } }
    }

    private fun upsertBudget(
        categoryId: Long?,
        amount: Money,
        period: BudgetPeriod,
    ) {
        budgetsFlow.update { current ->
            val existing = current.firstOrNull {
                it.categoryId == categoryId && it.period == period
            }
            if (existing != null) {
                current.map { budget ->
                    if (budget.id == existing.id) budget.copy(amount = amount) else budget
                }
            } else {
                current + Budget(
                    id = nextId++,
                    categoryId = categoryId,
                    amount = amount,
                    period = period,
                )
            }
        }
    }
}
