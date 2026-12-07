package hung.lct.chitieu.feature.settings

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hung.lct.chitieu.core.designsystem.theme.ChiTieuTheme
import hung.lct.chitieu.core.model.ThemeMode

@Composable
fun SettingsRoute(
    onNavigateBack: () -> Unit,
    onNavigateToWallets: () -> Unit,
    onNavigateToCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAction(SettingsAction.RefreshLanguage)
    }
    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onNavigateToWallets = onNavigateToWallets,
        onNavigateToCategories = onNavigateToCategories,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToWallets: () -> Unit,
    onNavigateToCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(
                                R.string.settings_navigate_back_content_description,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when (uiState) {
            SettingsUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is SettingsUiState.Ready -> {
                SettingsReadyContent(
                    uiState = uiState,
                    onAction = onAction,
                    onNavigateToWallets = onNavigateToWallets,
                    onNavigateToCategories = onNavigateToCategories,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                )
                SettingsDialogHost(uiState = uiState, onAction = onAction)
            }
        }
    }
}

@Composable
private fun SettingsReadyContent(
    uiState: SettingsUiState.Ready,
    onAction: (SettingsAction) -> Unit,
    onNavigateToWallets: () -> Unit,
    onNavigateToCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        if (uiState.saveError) {
            item(key = "error") {
                SettingsErrorBanner(onDismiss = { onAction(SettingsAction.DismissError) })
            }
        }

        item(key = "section_general") {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_general))
        }

        item(key = "language") {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_language_title)) },
                supportingContent = { Text(stringResource(languageLabelRes(uiState.selectedLanguage))) },
                modifier = Modifier.clickable { onAction(SettingsAction.OpenDialog(SettingsDialog.LANGUAGE)) },
            )
        }

        item(key = "theme") {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_theme_title)) },
                supportingContent = { Text(stringResource(themeLabelRes(uiState.themeMode))) },
                modifier = Modifier.clickable { onAction(SettingsAction.OpenDialog(SettingsDialog.THEME)) },
            )
        }

        item(key = "dynamic_color") {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_dynamic_color_title)) },
                supportingContent = {
                    Text(
                        stringResource(
                            if (dynamicColorSupported) {
                                R.string.settings_dynamic_color_subtitle
                            } else {
                                R.string.settings_dynamic_color_unsupported
                            },
                        ),
                    )
                },
                trailingContent = {
                    Switch(
                        checked = uiState.useDynamicColor,
                        onCheckedChange = null,
                        enabled = dynamicColorSupported,
                    )
                },
                modifier = Modifier.toggleable(
                    value = uiState.useDynamicColor,
                    enabled = dynamicColorSupported,
                    role = Role.Switch,
                    onValueChange = { onAction(SettingsAction.ToggleDynamicColor(it)) },
                ),
            )
        }

        item(key = "month_start_day") {
            val cycleText = if (uiState.monthStartDay == 1) {
                stringResource(R.string.settings_month_start_cycle_first)
            } else {
                stringResource(
                    R.string.settings_month_start_cycle_custom,
                    uiState.monthStartDay,
                    uiState.monthStartDay - 1,
                )
            }
            val valueText = stringResource(R.string.settings_month_start_value, uiState.monthStartDay)
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_month_start_title)) },
                supportingContent = {
                    Text(stringResource(R.string.settings_month_start_summary, valueText, cycleText))
                },
                modifier = Modifier.clickable { onAction(SettingsAction.OpenDialog(SettingsDialog.MONTH_START_DAY)) },
            )
        }

        item(key = "default_wallet") {
            val walletName = uiState.defaultWallet?.name ?: stringResource(R.string.settings_default_wallet_none)
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_default_wallet_title)) },
                supportingContent = { Text(walletName) },
                modifier = Modifier.clickable { onAction(SettingsAction.OpenDialog(SettingsDialog.DEFAULT_WALLET)) },
            )
        }

        item(key = "divider") { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }

        item(key = "section_manage") {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_manage))
        }

        item(key = "manage_wallets") {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_wallets_title)) },
                supportingContent = { Text(stringResource(R.string.settings_wallets_subtitle)) },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable { onNavigateToWallets() },
            )
        }

        item(key = "manage_categories") {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_categories_title)) },
                supportingContent = { Text(stringResource(R.string.settings_categories_subtitle)) },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable { onNavigateToCategories() },
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun SettingsErrorBanner(onDismiss: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_error_save_failed),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.settings_dismiss_error_content_description),
                )
            }
        }
    }
}

@Preview(name = "Settings - Light", showBackground = true)
@Composable
private fun SettingsLightPreview() {
    ChiTieuTheme(darkTheme = false) { SettingsPreviewContent() }
}

@Preview(name = "Settings - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun SettingsDarkPreview() {
    ChiTieuTheme(darkTheme = true) { SettingsPreviewContent() }
}

@Composable
private fun SettingsPreviewContent() {
    SettingsScreen(
        uiState = SettingsUiState.Ready(
            selectedLanguage = AppLanguage.VIETNAMESE,
            themeMode = ThemeMode.SYSTEM,
            useDynamicColor = true,
            monthStartDay = 5,
            activeWallets = emptyList(),
            defaultWallet = null,
        ),
        onAction = {},
        onNavigateBack = {},
        onNavigateToWallets = {},
        onNavigateToCategories = {},
    )
}
