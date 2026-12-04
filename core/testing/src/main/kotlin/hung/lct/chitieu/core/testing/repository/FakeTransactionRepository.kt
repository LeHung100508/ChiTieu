package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.TransactionRepository
import hung.lct.chitieu.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant

class FakeTransactionRepository : TransactionRepository {

    private data class StoredTransaction(
        val transaction: Transaction,
        val deletedAt: Instant? = null,
    )

    private val recordsFlow = MutableStateFlow<List<StoredTransaction>>(emptyList())
    private var nextId = 1L

    val activeTransactions: Flow<List<Transaction>> = recordsFlow.map { records ->
        records
            .asSequence()
            .filter { it.deletedAt == null }
            .map { it.transaction }
            .sortedWith(compareByDescending<Transaction> { it.occurredAt }.thenByDescending { it.id })
            .toList()
    }

    override fun observeByDateRange(
        startAt: Instant,
        endAt: Instant,
    ): Flow<List<Transaction>> = activeTransactions.map { list ->
        list.filter { !it.occurredAt.isBefore(startAt) && it.occurredAt.isBefore(endAt) }
    }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> = activeTransactions.map { list ->
        list.take(limit)
    }

    override fun observeById(id: Long): Flow<Transaction?> = activeTransactions.map { list ->
        list.firstOrNull { it.id == id }
    }

    override suspend fun insert(transaction: Transaction): Long {
        val assignedId = if (transaction.id == 0L) nextId++ else transaction.id
        val saved = transaction.copy(id = assignedId)
        recordsFlow.update { it + StoredTransaction(transaction = saved) }
        return assignedId
    }

    override suspend fun insertAll(
        transactions: List<Transaction>,
    ): List<Long> = transactions.map { insert(it) }

    override suspend fun update(transaction: Transaction): Int {
        var updatedCount = 0
        recordsFlow.update { records ->
            records.map { record ->
                if (record.transaction.id == transaction.id) {
                    updatedCount = 1
                    record.copy(
                        transaction = transaction.copy(createdAt = record.transaction.createdAt),
                    )
                } else {
                    record
                }
            }
        }
        return updatedCount
    }

    override suspend fun markDeleted(id: Long, deletedAt: Instant) {
        recordsFlow.update { records ->
            records.map { record ->
                if (record.transaction.id == id && record.deletedAt == null) {
                    record.copy(deletedAt = deletedAt)
                } else {
                    record
                }
            }
        }
    }

    override suspend fun restore(id: Long) {
        recordsFlow.update { records ->
            records.map { record ->
                if (record.transaction.id == id) record.copy(deletedAt = null) else record
            }
        }
    }

    override suspend fun hardDeleteById(id: Long) {
        recordsFlow.update { records -> records.filterNot { it.transaction.id == id } }
    }

    override suspend fun purgeDeletedBefore(cutoff: Instant) {
        recordsFlow.update { records ->
            records.filterNot { record ->
                record.deletedAt != null && !record.deletedAt.isAfter(cutoff)
            }
        }
    }
}
