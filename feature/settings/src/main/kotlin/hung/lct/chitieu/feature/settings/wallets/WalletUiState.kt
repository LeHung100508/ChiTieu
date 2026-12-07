package hung.lct.chitieu.feature.settings.wallets

import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance

const val DEFAULT_WALLET_ICON = "account_balance_wallet"
const val DEFAULT_WALLET_COLOR = 0xFF1B6B4AL

sealed interface WalletsUiState {
    data object Loading : WalletsUiState

    data class Ready(
        val activeWallets: List<WalletWithBalance>,
        val archivedWallets: List<WalletWithBalance>,
        val defaultWalletId: Long?,
        val editorState: WalletEditorState? = null,
        val actionError: Boolean = false,
    ) : WalletsUiState
}

data class WalletEditorState(
    val editingWalletId: Long? = null,
    val isArchived: Boolean = false,
    val name: String = "",
    val initialBalanceInput: String = "",
    val icon: String = DEFAULT_WALLET_ICON,
    val color: Long = DEFAULT_WALLET_COLOR,
    val aliases: List<String> = emptyList(),
    val aliasDraft: String = "",
    /** Bí danh trùng tên hoặc bí danh của ví khác: parser ở S2-08 sẽ không biết chọn ví nào. */
    val aliasError: Boolean = false,
    val nameError: Boolean = false,
    val isSaving: Boolean = false,
    val saveError: Boolean = false,
)

sealed interface WalletsAction {
    data object OpenCreate : WalletsAction
    data class OpenEdit(val wallet: Wallet) : WalletsAction
    data object DismissEditor : WalletsAction
    data class UpdateName(val name: String) : WalletsAction
    data class UpdateInitialBalance(val input: String) : WalletsAction
    data class SelectIcon(val icon: String) : WalletsAction
    data class SelectColor(val color: Long) : WalletsAction
    data class UpdateAliasDraft(val text: String) : WalletsAction
    data object AddAlias : WalletsAction
    data class RemoveAlias(val alias: String) : WalletsAction
    data object SaveWallet : WalletsAction
    data class SetDefaultWallet(val walletId: Long) : WalletsAction
    data class SetWalletArchived(val walletId: Long, val archived: Boolean) : WalletsAction
}
