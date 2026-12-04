package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.database.dao.WalletDao
import hung.lct.chitieu.core.database.model.asEntity
import hung.lct.chitieu.core.database.model.asExternalModel
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class OfflineFirstWalletRepository @Inject constructor(
    private val walletDao: WalletDao,
    @param:Dispatcher(ChiTieuDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : WalletRepository {

    override fun observeWalletsWithBalance(
        includeArchived: Boolean,
    ): Flow<List<WalletWithBalance>> = walletDao.observeWalletsWithBalance(includeArchived)
        .map { rows -> rows.map { it.asExternalModel() } }

    override fun observeWalletById(id: Long): Flow<Wallet?> = walletDao.observeWalletById(id)
        .map { it?.asExternalModel() }

    override suspend fun upsertWallet(wallet: Wallet): Long = withContext(ioDispatcher) {
        val rowId = walletDao.upsert(wallet.asEntity())
        if (wallet.id == 0L) rowId else wallet.id
    }

    override suspend fun setWalletArchived(id: Long, archived: Boolean) = withContext(ioDispatcher) {
        walletDao.setArchived(id, archived)
    }
}
