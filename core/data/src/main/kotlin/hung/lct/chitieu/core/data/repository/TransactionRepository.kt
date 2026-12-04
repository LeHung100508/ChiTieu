package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface TransactionRepository {
    fun observeByDateRange(startAt: Instant, endAt: Instant): Flow<List<Transaction>>
    fun observeRecent(limit: Int): Flow<List<Transaction>>
    fun observeById(id: Long): Flow<Transaction?>
    suspend fun insert(transaction: Transaction): Long
    suspend fun insertAll(transactions: List<Transaction>): List<Long>
    suspend fun update(transaction: Transaction): Int
    suspend fun markDeleted(id: Long, deletedAt: Instant)
    suspend fun restore(id: Long)
    suspend fun hardDeleteById(id: Long)
    suspend fun purgeDeletedBefore(cutoff: Instant)
}
