package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeWalletRepository : WalletRepository {

    private val walletsFlow = MutableStateFlow<List<Wallet>>(emptyList())
    private val balancesFlow = MutableStateFlow<Map<Long, Money>>(emptyMap())
    private var nextId = 1L

    override fun observeWalletsWithBalance(
        includeArchived: Boolean,
    ): Flow<List<WalletWithBalance>> = combine(
        walletsFlow,
        balancesFlow,
    ) { wallets, balances ->
        wallets
            .filter { includeArchived || !it.isArchived }
            .sortedBy { it.id }
            .map { wallet ->
                WalletWithBalance(
                    wallet = wallet,
                    balance = balances[wallet.id] ?: wallet.initialBalance,
                )
            }
    }

    override fun observeWalletById(id: Long): Flow<Wallet?> = walletsFlow.map { wallets ->
        wallets.firstOrNull { it.id == id }
    }

    override suspend fun upsertWallet(wallet: Wallet): Long {
        val assignedId = if (wallet.id == 0L) nextId++ else wallet.id
        val saved = wallet.copy(id = assignedId)
        walletsFlow.update { current ->
            val index = current.indexOfFirst { it.id == assignedId }
            if (index >= 0) {
                current.toMutableList().apply { set(index, saved) }
            } else {
                current + saved
            }
        }
        return assignedId
    }

    override suspend fun setWalletArchived(id: Long, archived: Boolean) {
        walletsFlow.update { current ->
            current.map { wallet ->
                if (wallet.id == id) wallet.copy(isArchived = archived) else wallet
            }
        }
    }

    fun setBalance(walletId: Long, balance: Money) {
        balancesFlow.update { it + (walletId to balance) }
    }
}
