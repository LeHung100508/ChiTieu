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
import java.util.concurrent.CancellationException
import javax.inject.Inject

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

            is WalletsAction.UpdateAliasDraft -> updateEditor { it.copy(aliasDraft = action.text) }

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
        updateEditor { state ->
            val draft = state.aliasDraft.trim()
            if (draft.isBlank()) {
                return@updateEditor state.copy(aliasDraft = "")
            }
            if (state.aliases.any { it.equals(draft, ignoreCase = true) }) {
                return@updateEditor state.copy(aliasDraft = "")
            }
            state.copy(
                aliases = state.aliases + draft,
                aliasDraft = "",
            )
        }
    }

    private fun saveWallet() {
        val currentState = localState.value.editorState?.takeIf { !it.isSaving } ?: return
        val name = currentState.name.trim()
        if (name.isBlank()) {
            updateEditor { it.copy(nameError = true) }
            return
        }

        updateEditor { it.copy(isSaving = true, saveError = false) }

        viewModelScope.launch {
            try {
                val draft = currentState.aliasDraft.trim()
                val aliases = if (draft.isNotBlank() && currentState.aliases.none {
                        it.equals(
                            draft,
                            ignoreCase = true,
                        )
                    }
                ) {
                    currentState.aliases + draft
                } else {
                    currentState.aliases
                }

                val balance = currentState.initialBalanceInput.toLongOrNull() ?: 0L

                val wallet = Wallet(
                    id = currentState.editingWalletId ?: 0L,
                    name = name,
                    initialBalance = Money(balance),
                    icon = currentState.icon,
                    color = currentState.color,
                    isArchived = currentState.isArchived,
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
            walletRepository.setWalletArchived(walletId, archived)
            val defaultWalletId = userDataRepository.userPreferences.first().defaultWalletId

            if (archived && defaultWalletId == walletId) {
                val activeWallets =
                    walletRepository.observeWalletsWithBalance(includeArchived = false).first()
                val nextDefault =
                    activeWallets.firstOrNull { it.wallet.id != walletId }?.wallet?.id
                userDataRepository.setDefaultWalletId(nextDefault)
            } else if (!archived && defaultWalletId == null) {
                userDataRepository.setDefaultWalletId(walletId)
            }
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
