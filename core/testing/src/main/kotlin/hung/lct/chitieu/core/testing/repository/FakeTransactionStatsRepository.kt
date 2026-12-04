package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.TransactionStatsRepository
import hung.lct.chitieu.core.data.repository.rollUpCategoryTotals
import hung.lct.chitieu.core.model.CategoryTotal
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Transaction
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant

class FakeTransactionStatsRepository(
    private val transactionRepository: FakeTransactionRepository = FakeTransactionRepository(),
    private val categoryRepository: FakeCategoryRepository = FakeCategoryRepository(),
) : TransactionStatsRepository {

    override fun observeTotalByType(
        type: TransactionType,
        startAt: Instant,
        endAt: Instant,
    ): Flow<Money> = transactionsInRange(type, startAt, endAt).map { list ->
        Money(list.sumOf { it.amount.amount })
    }

    override fun observeCategoryTotals(
        type: TransactionType,
        startAt: Instant,
        endAt: Instant,
    ): Flow<List<CategoryTotal>> = combine(
        categoryRepository.observeCategoryTree(),
        transactionsInRange(type, startAt, endAt),
    ) { tree, transactions ->
        val directByCategory = transactions
            .groupBy { it.categoryId }
            .mapValues { (_, items) -> items.sumOf { it.amount.amount } }
        rollUpCategoryTotals(tree = tree, directByCategory = directByCategory)
    }

    private fun transactionsInRange(
        type: TransactionType,
        startAt: Instant,
        endAt: Instant,
    ): Flow<List<Transaction>> = transactionRepository.observeByDateRange(startAt, endAt)
        .map { list -> list.filter { it.type == type } }
}
