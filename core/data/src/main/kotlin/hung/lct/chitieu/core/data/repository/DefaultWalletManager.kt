package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.Wallet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Quản lý tập trung quy tắc "luôn có một ví mặc định đang hoạt động" giữa
 * [WalletRepository] và [UserDataRepository].
 */
@Singleton
class DefaultWalletManager @Inject constructor(
    private val walletRepository: WalletRepository,
    private val userDataRepository: UserDataRepository,
) {

    fun observeEffectiveDefaultWallet(): Flow<Wallet?> = combine(
        walletRepository.observeWalletsWithBalance(includeArchived = false),
        userDataRepository.userPreferences,
    ) { activeWallets, prefs ->
        val wallets = activeWallets.map { it.wallet }
        wallets.firstOrNull { it.id == prefs.defaultWalletId } ?: wallets.firstOrNull()
    }

    /** Đặt [walletId] làm mặc định nếu ví này đang hoạt động; trả về `false` nếu không hợp lệ. */
    suspend fun setDefaultWallet(walletId: Long): Boolean {
        val activeWallets = walletRepository.observeWalletsWithBalance(includeArchived = false).first()
        if (activeWallets.none { it.wallet.id == walletId }) return false
        userDataRepository.setDefaultWalletId(walletId)
        return true
    }

    /**
     * Đảm bảo luôn có một ví mặc định hợp lệ sau khi tạo mới hoặc bỏ lưu trữ ví.
     * Ưu tiên giữ mặc định hiện tại nếu vẫn đang hoạt động, ngược lại chọn [preferredWalletId]
     * hoặc ví hoạt động đầu tiên.
     */
    suspend fun ensureDefaultWallet(preferredWalletId: Long? = null) {
        val activeIds = walletRepository.observeWalletsWithBalance(includeArchived = false)
            .first()
            .map { it.wallet.id }
        if (activeIds.isEmpty()) return

        val currentDefaultId = userDataRepository.userPreferences.first().defaultWalletId
        if (currentDefaultId != null && currentDefaultId in activeIds) return

        val nextDefaultId = preferredWalletId?.takeIf { it in activeIds } ?: activeIds.first()
        userDataRepository.setDefaultWalletId(nextDefaultId)
    }

    /**
     * Lưu trữ ví nếu vẫn còn ít nhất một ví hoạt động khác, đồng thời chuyển ví mặc định
     * sang ví hoạt động khác khi cần. Trả về `false` nếu đây là ví hoạt động cuối cùng.
     */
    suspend fun archiveWallet(walletId: Long): Boolean {
        val otherActiveIds = walletRepository.observeWalletsWithBalance(includeArchived = false)
            .first()
            .map { it.wallet.id }
            .filter { it != walletId }
        if (otherActiveIds.isEmpty()) return false

        walletRepository.setWalletArchived(walletId, archived = true)
        val currentDefaultId = userDataRepository.userPreferences.first().defaultWalletId
        if (currentDefaultId == null || currentDefaultId !in otherActiveIds) {
            userDataRepository.setDefaultWalletId(otherActiveIds.first())
        }
        return true
    }

    /** Bỏ lưu trữ ví và khôi phục làm mặc định nếu hiện chưa có ví mặc định hợp lệ. */
    suspend fun unarchiveWallet(walletId: Long) {
        walletRepository.setWalletArchived(walletId, archived = false)
        ensureDefaultWallet(preferredWalletId = walletId)
    }
}
