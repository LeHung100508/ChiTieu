package hung.lct.chitieu.feature.settings.wallets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private const val STOP_TIMEOUT_MS = 5_000L
private const val MAX_BALANCE_DIGITS = 15

@HiltViewModel
class WalletsViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    private data class LocalUiState(
        val editorState: WalletEditorState? = null,
        val actionError: Boolean = false,
    )

    private val localState = MutableStateFlow(LocalUiState())

    val uiState: StateFlow<WalletsUiState> = combine(
        walletRepository.observeWalletsWithBalance(includeArchived = true),
        userDataRepository.userPreferences,
        localState,
    ) { wallets, prefs, local ->
        WalletsUiState.Ready(
            activeWallets = wallets.filter { !it.wallet.isArchived },
            archivedWallets = wallets.filter { it.wallet.isArchived },
            defaultWalletId = prefs.defaultWalletId,
            editorState = local.editorState,
            actionError = local.actionError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = WalletsUiState.Loading,
    )

    fun onAction(action: WalletsAction) {
        when (action) {
            WalletsAction.OpenCreate -> localState.update {
                it.copy(editorState = WalletEditorState(), actionError = false)
            }

            is WalletsAction.OpenEdit -> openEdit(action.wallet)

            WalletsAction.DismissEditor -> localState.update { it.copy(editorState = null) }

            is WalletsAction.UpdateName -> updateEditor {
                it.copy(name = action.name, nameError = false, saveError = false)
            }

            is WalletsAction.UpdateInitialBalance -> updateEditor {
                val digits = action.input.filter { ch -> ch.isDigit() }.take(MAX_BALANCE_DIGITS)
                it.copy(initialBalanceInput = digits, saveError = false)
            }

            is WalletsAction.SelectIcon -> updateEditor { it.copy(icon = action.icon) }

            is WalletsAction.SelectColor -> updateEditor { it.copy(color = action.color) }

            is WalletsAction.UpdateAliasDraft -> updateEditor {
                it.copy(aliasDraft = action.text, aliasError = false)
            }

            WalletsAction.AddAlias -> addDraftAlias()

            is WalletsAction.RemoveAlias -> updateEditor {
                it.copy(aliases = it.aliases.filterNot { item -> item == action.alias })
            }

            WalletsAction.SaveWallet -> saveWallet()

            is WalletsAction.SetDefaultWallet -> setDefaultWallet(action.walletId)

            is WalletsAction.SetWalletArchived -> setWalletArchived(
                action.walletId,
                action.archived,
            )
        }
    }

    private fun openEdit(wallet: Wallet) {
        localState.update {
            it.copy(
                editorState = WalletEditorState(
                    editingWalletId = wallet.id,
                    isArchived = wallet.isArchived,
                    name = wallet.name,
                    initialBalanceInput = if (wallet.initialBalance.amount > 0L) {
                        wallet.initialBalance.amount.toString()
                    } else {
                        ""
                    },
                    icon = wallet.icon,
                    color = wallet.color,
                    aliases = wallet.aliases,
                ),
                actionError = false,
            )
        }
    }

    private fun updateEditor(transform: (WalletEditorState) -> WalletEditorState) {
        localState.update { state ->
            state.editorState?.let { editorState ->
                state.copy(editorState = transform(editorState))
            } ?: state
        }
    }

    private fun addDraftAlias() {
        // Kiểm tra nhanh trên danh sách đang hiển thị; lúc lưu sẽ kiểm tra lại với repository.
        val wallets = (uiState.value as? WalletsUiState.Ready)
            ?.let { it.activeWallets + it.archivedWallets }
            .orEmpty()
            .map { it.wallet }
        updateEditor { state ->
            val draft = state.aliasDraft.trim()
            val isOwnDuplicate = state.aliases.any { it.equals(draft, ignoreCase = true) }
            val isTakenByOther = draft.normalizedAlias() in takenAliases(wallets, state.editingWalletId)
            when {
                draft.isBlank() || isOwnDuplicate -> state.copy(aliasDraft = "")
                isTakenByOther -> state.copy(aliasError = true)
                else -> state.copy(aliases = state.aliases + draft, aliasDraft = "")
            }
        }
    }

    private fun saveWallet() {
        val editor = localState.value.editorState?.takeIf { !it.isSaving } ?: return
        val name = editor.name.trim()
        if (name.isBlank()) {
            updateEditor { it.copy(nameError = true) }
            return
        }

        updateEditor { it.copy(isSaving = true, saveError = false) }

        viewModelScope.launch {
            try {
                val aliases = mergeDraftAlias(editor.aliases, editor.aliasDraft)
                val allWallets = walletRepository.observeWalletsWithBalance(includeArchived = true)
                    .first()
                    .map { it.wallet }
                val taken = takenAliases(allWallets, editor.editingWalletId)
                if (aliases.any { it.normalizedAlias() in taken }) {
                    updateEditor { it.copy(isSaving = false, aliasError = true) }
                    return@launch
                }

                val wallet = Wallet(
                    id = editor.editingWalletId ?: 0L,
                    name = name,
                    initialBalance = Money(editor.initialBalanceInput.toLongOrNull() ?: 0L),
                    icon = editor.icon,
                    color = editor.color,
                    isArchived = editor.isArchived,
                    aliases = aliases,
                )
                val savedId = walletRepository.upsertWallet(wallet)

                val defaultWalletId = userDataRepository.userPreferences.first().defaultWalletId
                if (defaultWalletId == null && !wallet.isArchived) {
                    userDataRepository.setDefaultWalletId(savedId)
                }

                localState.update { it.copy(editorState = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateEditor { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    private fun setDefaultWallet(walletId: Long) {
        launchAction {
            val wallets =
                walletRepository.observeWalletsWithBalance(includeArchived = false).first()
            if (wallets.any { it.wallet.id == walletId }) {
                userDataRepository.setDefaultWalletId(walletId)
            }
        }
    }

    private fun setWalletArchived(walletId: Long, archived: Boolean) {
        launchAction {
            if (archived) archiveWallet(walletId) else unarchiveWallet(walletId)
        }
    }

    /**
     * Luôn giữ ít nhất một ví hoạt động: nhập nhanh ở S2 cần ví mặc định,
     * và `Transaction.walletId` không được null.
     */
    private suspend fun archiveWallet(walletId: Long) {
        val otherActiveIds = walletRepository.observeWalletsWithBalance(includeArchived = false)
            .first()
            .map { it.wallet.id }
            .filter { it != walletId }
        if (otherActiveIds.isEmpty()) return

        walletRepository.setWalletArchived(walletId, archived = true)
        val defaultWalletId = userDataRepository.userPreferences.first().defaultWalletId
        if (defaultWalletId == null || defaultWalletId == walletId) {
            userDataRepository.setDefaultWalletId(otherActiveIds.first())
        }
    }

    private suspend fun unarchiveWallet(walletId: Long) {
        walletRepository.setWalletArchived(walletId, archived = false)
        // defaultWalletId vẫn có thể null, ví dụ khi đọc DataStore lỗi.
        if (userDataRepository.userPreferences.first().defaultWalletId == null) {
            userDataRepository.setDefaultWalletId(walletId)
        }
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            localState.update { it.copy(actionError = false) }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                localState.update { it.copy(actionError = true) }
            }
        }
    }
}

private fun String.normalizedAlias(): String = trim().lowercase()

/** Tên và bí danh của các ví khác ví đang sửa, đã chuẩn hóa để so sánh. */
private fun takenAliases(wallets: List<Wallet>, editingWalletId: Long?): Set<String> = wallets
    .filter { it.id != editingWalletId }
    .flatMap { it.aliases + it.name }
    .map { it.normalizedAlias() }
    .toSet()

private fun mergeDraftAlias(aliases: List<String>, aliasDraft: String): List<String> {
    val draft = aliasDraft.trim()
    val isNew = draft.isNotBlank() && aliases.none { it.equals(draft, ignoreCase = true) }
    return if (isNew) aliases + draft else aliases
}
