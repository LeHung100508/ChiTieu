package hung.lct.chitieu.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences

@Composable
internal fun SettingsDialogHost(
    uiState: SettingsUiState.Ready,
    onAction: (SettingsAction) -> Unit,
) {
    when (uiState.activeDialog) {
        null -> Unit

        SettingsDialog.LANGUAGE -> RadioChoiceDialog(
            title = stringResource(R.string.settings_language_dialog_title),
            options = AppLanguage.entries,
            selectedOption = uiState.selectedLanguage,
            optionLabel = { stringResource(languageLabelRes(it)) },
            onSelect = { onAction(SettingsAction.SelectLanguage(it)) },
            onDismiss = { onAction(SettingsAction.DismissDialog) },
        )

        SettingsDialog.THEME -> RadioChoiceDialog(
            title = stringResource(R.string.settings_theme_dialog_title),
            options = ThemeMode.entries,
            selectedOption = uiState.themeMode,
            optionLabel = { stringResource(themeLabelRes(it)) },
            onSelect = { onAction(SettingsAction.SelectThemeMode(it)) },
            onDismiss = { onAction(SettingsAction.DismissDialog) },
        )

        SettingsDialog.MONTH_START_DAY -> MonthStartDayDialog(
            selectedDay = uiState.monthStartDay,
            onSelectDay = { onAction(SettingsAction.SelectMonthStartDay(it)) },
            onDismiss = { onAction(SettingsAction.DismissDialog) },
        )

        SettingsDialog.DEFAULT_WALLET -> {
            if (uiState.activeWallets.isEmpty()) {
                AlertDialog(
                    onDismissRequest = { onAction(SettingsAction.DismissDialog) },
                    title = { Text(stringResource(R.string.settings_default_wallet_dialog_title)) },
                    text = { Text(stringResource(R.string.settings_default_wallet_empty)) },
                    confirmButton = {
                        TextButton(onClick = { onAction(SettingsAction.DismissDialog) }) {
                            Text(stringResource(R.string.settings_dialog_cancel))
                        }
                    },
                )
            } else {
                RadioChoiceDialog(
                    title = stringResource(R.string.settings_default_wallet_dialog_title),
                    options = uiState.activeWallets,
                    selectedOption = uiState.defaultWallet,
                    optionLabel = { it.name },
                    onSelect = { onAction(SettingsAction.SelectDefaultWallet(it.id)) },
                    onDismiss = { onAction(SettingsAction.DismissDialog) },
                )
            }
        }
    }
}

@Composable
private fun <T> RadioChoiceDialog(
    title: String,
    options: List<T>,
    selectedOption: T?,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                options.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = option == selectedOption,
                                role = Role.RadioButton,
                                onClick = { onSelect(option) },
                            )
                            .padding(horizontal = 4.dp),
                    ) {
                        RadioButton(selected = option == selectedOption, onClick = null)
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_dialog_cancel))
            }
        },
    )
}

@Composable
private fun MonthStartDayDialog(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_month_start_dialog_title)) },
        text = {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (day in UserPreferences.MIN_MONTH_START_DAY..UserPreferences.MAX_MONTH_START_DAY) {
                    val isSelected = day == selectedDay
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                            )
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelectDay(day) },
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_dialog_cancel))
            }
        },
    )
}

@StringRes
internal fun languageLabelRes(language: AppLanguage): Int = when (language) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.VIETNAMESE -> R.string.settings_language_vi
    AppLanguage.ENGLISH -> R.string.settings_language_en
}

@StringRes
internal fun themeLabelRes(themeMode: ThemeMode): Int = when (themeMode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}
