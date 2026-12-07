package hung.lct.chitieu.feature.settings

import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.Wallet

enum class SettingsDialog {
    LANGUAGE,
    THEME,
    MONTH_START_DAY,
    DEFAULT_WALLET,
}

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Ready(
        val selectedLanguage: AppLanguage,
        val themeMode: ThemeMode,
        val useDynamicColor: Boolean,
        val monthStartDay: Int,
        val activeWallets: List<Wallet>,
        val defaultWallet: Wallet?,
        val activeDialog: SettingsDialog? = null,
        val saveError: Boolean = false,
    ) : SettingsUiState
}

sealed interface SettingsAction {
    data class OpenDialog(val dialog: SettingsDialog) : SettingsAction
    data object DismissDialog : SettingsAction
    data class SelectLanguage(val language: AppLanguage) : SettingsAction
    data class SelectThemeMode(val themeMode: ThemeMode) : SettingsAction
    data class ToggleDynamicColor(val enabled: Boolean) : SettingsAction
    data class SelectMonthStartDay(val day: Int) : SettingsAction
    data class SelectDefaultWallet(val walletId: Long) : SettingsAction
    data object RefreshLanguage : SettingsAction
    data object DismissError : SettingsAction
}
