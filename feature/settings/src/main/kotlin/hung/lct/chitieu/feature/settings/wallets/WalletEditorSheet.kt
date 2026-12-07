package hung.lct.chitieu.feature.settings.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import hung.lct.chitieu.feature.settings.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WalletEditorSheet(
    editorState: WalletEditorState,
    onAction: (WalletsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onAction(WalletsAction.DismissEditor) },
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val titleRes = if (editorState.editingWalletId == null) {
                R.string.wallets_editor_create_title
            } else {
                R.string.wallets_editor_edit_title
            }
            Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = editorState.name,
                onValueChange = { onAction(WalletsAction.UpdateName(it)) },
                label = { Text(stringResource(R.string.wallets_editor_name_label)) },
                isError = editorState.nameError,
                supportingText = if (editorState.nameError) {
                    { Text(stringResource(R.string.wallets_editor_name_error)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = editorState.initialBalanceInput,
                onValueChange = { onAction(WalletsAction.UpdateInitialBalance(it)) },
                label = { Text(stringResource(R.string.wallets_editor_initial_balance_label)) },
                placeholder = { Text(stringResource(R.string.wallets_editor_initial_balance_placeholder)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            WalletAppearanceSection(
                selectedIcon = editorState.icon,
                selectedColor = editorState.color,
                onAction = onAction,
            )

            WalletAliasesSection(
                aliases = editorState.aliases,
                aliasDraft = editorState.aliasDraft,
                aliasError = editorState.aliasError,
                onAction = onAction,
            )

            if (editorState.saveError) {
                Text(
                    text = stringResource(R.string.wallets_editor_save_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { onAction(WalletsAction.DismissEditor) },
                    enabled = !editorState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(R.string.wallets_editor_cancel))
                }
                Button(
                    onClick = { onAction(WalletsAction.SaveWallet) },
                    enabled = !editorState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (editorState.isSaving) R.string.wallets_editor_saving else R.string.wallets_editor_save,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletAppearanceSection(
    selectedIcon: String,
    selectedColor: Long,
    onAction: (WalletsAction) -> Unit,
) {
    Text(
        text = stringResource(R.string.wallets_editor_icon_label),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        walletIconOptions.forEach { option ->
            val iconDescription = stringResource(
                R.string.wallets_editor_icon_option_content_description,
                stringResource(option.labelRes),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onAction(WalletsAction.SelectIcon(option.key)) }
                    .border(
                        width = if (selectedIcon == option.key) 2.dp else 1.dp,
                        color = if (selectedIcon == option.key) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .semantics { contentDescription = iconDescription },
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (selectedIcon == option.key) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }

    Text(
        text = stringResource(R.string.wallets_editor_color_label),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        walletColorOptions.forEach { option ->
            val colorDescription = stringResource(
                R.string.wallets_editor_color_option_content_description,
                stringResource(option.labelRes),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(option.colorLong))
                    .clickable { onAction(WalletsAction.SelectColor(option.colorLong)) }
                    .semantics { contentDescription = colorDescription },
            ) {
                if (selectedColor == option.colorLong) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletAliasesSection(
    aliases: List<String>,
    aliasDraft: String,
    aliasError: Boolean,
    onAction: (WalletsAction) -> Unit,
) {
    Text(
        text = stringResource(R.string.wallets_editor_aliases_label),
        style = MaterialTheme.typography.labelLarge,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = aliasDraft,
            onValueChange = { onAction(WalletsAction.UpdateAliasDraft(it)) },
            placeholder = { Text(stringResource(R.string.wallets_editor_alias_placeholder)) },
            isError = aliasError,
            supportingText = if (aliasError) {
                { Text(stringResource(R.string.wallets_editor_alias_taken_error)) }
            } else {
                null
            },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(
            onClick = { onAction(WalletsAction.AddAlias) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(text = stringResource(R.string.wallets_editor_alias_add))
        }
    }

    if (aliases.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            aliases.forEach { alias ->
                InputChip(
                    selected = false,
                    onClick = { onAction(WalletsAction.RemoveAlias(alias)) },
                    label = { Text(alias) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(
                                R.string.wallets_editor_alias_remove_content_description,
                                alias,
                            ),
                        )
                    },
                )
            }
        }
    }
}
