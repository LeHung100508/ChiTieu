package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance
import kotlinx.coroutines.flow.Flow

interface WalletRepository {
    fun observeWalletsWithBalance(includeArchived: Boolean = false): Flow<List<WalletWithBalance>>
    fun observeWalletById(id: Long): Flow<Wallet?>
    suspend fun upsertWallet(wallet: Wallet): Long
    suspend fun setWalletArchived(id: Long, archived: Boolean)
}
