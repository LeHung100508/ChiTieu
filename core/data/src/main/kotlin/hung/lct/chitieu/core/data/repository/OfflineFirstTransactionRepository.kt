package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.database.dao.TransactionDao
import hung.lct.chitieu.core.database.model.TransactionUpdate
import hung.lct.chitieu.core.database.model.asEntity
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.Transaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

class OfflineFirstTransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao,
    @param:Dispatcher(ChiTieuDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : TransactionRepository {

    override fun observeByDateRange(
        startAt: Instant,
        endAt: Instant,
    ): Flow<List<Transaction>> = transactionDao.observeByDateRange(startAt, endAt)
        .map { list -> list.map { it.asExternalModel() } }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> = transactionDao.observeRecent(limit)
        .map { list -> list.map { it.asExternalModel() } }

    override fun observeById(id: Long): Flow<Transaction?> = transactionDao.observeById(id)
        .map { it?.asExternalModel() }

    override suspend fun insert(transaction: Transaction): Long = withContext(ioDispatcher) {
        transactionDao.insert(transaction.asEntity())
    }

    override suspend fun insertAll(transactions: List<Transaction>): List<Long> = withContext(ioDispatcher) {
        transactionDao.insertAll(transactions.map { it.asEntity() })
    }

    override suspend fun update(transaction: Transaction): Int = withContext(ioDispatcher) {
        val updateTransaction = TransactionUpdate(
            id = transaction.id,
            type = transaction.type,
            amount = transaction.amount.amount,
            occurredAt = transaction.occurredAt,
            note = transaction.note,
            categoryId = transaction.categoryId,
            walletId = transaction.walletId,
            toWalletId = transaction.toWalletId,
            updatedAt = transaction.updatedAt,
        )
        transactionDao.update(updateTransaction)
    }

    override suspend fun markDeleted(id: Long, deletedAt: Instant) = withContext(ioDispatcher) {
        transactionDao.markDeleted(id, deletedAt)
    }

    override suspend fun restore(id: Long) = withContext(ioDispatcher) {
        transactionDao.restore(id)
    }

    override suspend fun hardDeleteById(id: Long) = withContext(ioDispatcher) {
        transactionDao.hardDeleteById(id)
    }

    override suspend fun purgeDeletedBefore(cutoff: Instant) = withContext(ioDispatcher) {
        transactionDao.purgeDeletedBefore(cutoff)
    }
}
