package hung.lct.chitieu.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hung.lct.chitieu.core.data.repository.DefaultWalletManager
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val walletRepository: WalletRepository,
    private val defaultWalletManager: DefaultWalletManager,
    private val appLanguageManager: AppLanguageManager,
) : ViewModel() {

    private data class LocalUiState(
        val selectedLanguage: AppLanguage,
        val activeDialog: SettingsDialog? = null,
        val saveError: Boolean = false,
    )

    private val localState = MutableStateFlow(
        LocalUiState(selectedLanguage = appLanguageManager.getCurrentLanguage()),
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        userDataRepository.userPreferences,
        walletRepository.observeWalletsWithBalance(includeArchived = false),
        localState,
    ) { prefs, walletsWithBalance, local ->
        val activeWallets = walletsWithBalance.map { it.wallet }
        val defaultWallet = activeWallets.firstOrNull { it.id == prefs.defaultWalletId }

        SettingsUiState.Ready(
            selectedLanguage = local.selectedLanguage,
            themeMode = prefs.themeMode,
            useDynamicColor = prefs.useDynamicColor,
            monthStartDay = prefs.monthStartDay,
            activeWallets = activeWallets,
            defaultWallet = defaultWallet,
            activeDialog = local.activeDialog,
            saveError = local.saveError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SettingsUiState.Loading,
    )

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OpenDialog -> localState.update {
                it.copy(
                    selectedLanguage = appLanguageManager.getCurrentLanguage(),
                    activeDialog = action.dialog,
                    saveError = false,
                )
            }

            SettingsAction.DismissDialog -> localState.update {
                it.copy(activeDialog = null)
            }

            is SettingsAction.SelectLanguage -> selectLanguage(action.language)

            is SettingsAction.SelectThemeMode -> launchSave {
                localState.update { it.copy(activeDialog = null) }
                userDataRepository.setThemeMode(action.themeMode)
            }

            is SettingsAction.ToggleDynamicColor -> launchSave {
                userDataRepository.setUseDynamicColor(action.enabled)
            }

            is SettingsAction.SelectMonthStartDay -> selectMonthStartDay(action.day)

            is SettingsAction.SelectDefaultWallet -> selectDefaultWallet(action.walletId)

            SettingsAction.RefreshLanguage -> localState.update {
                it.copy(selectedLanguage = appLanguageManager.getCurrentLanguage())
            }

            SettingsAction.DismissError -> localState.update {
                it.copy(saveError = false)
            }
        }
    }

    private fun selectLanguage(language: AppLanguage) {
        localState.update {
            it.copy(
                selectedLanguage = language,
                activeDialog = null,
                saveError = false,
            )
        }
        appLanguageManager.setLanguage(language)
    }

    private fun selectMonthStartDay(day: Int) {
        if (day !in UserPreferences.MIN_MONTH_START_DAY..UserPreferences.MAX_MONTH_START_DAY) return

        launchSave {
            localState.update { it.copy(activeDialog = null) }
            userDataRepository.setMonthStartDay(day)
        }
    }

    private fun selectDefaultWallet(walletId: Long) {
        launchSave {
            if (defaultWalletManager.setDefaultWallet(walletId)) {
                localState.update { it.copy(activeDialog = null) }
            }
        }
    }

    private fun launchSave(block: suspend () -> Unit) {
        viewModelScope.launch {
            localState.update { it.copy(saveError = false) }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                localState.update { it.copy(saveError = true) }
            }
        }
    }
}
