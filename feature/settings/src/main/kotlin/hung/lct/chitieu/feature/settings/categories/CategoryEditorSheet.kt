package hung.lct.chitieu.feature.settings.categories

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.feature.settings.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryEditorSheet(
    editorState: CategoryEditorState,
    onAction: (CategoriesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onAction(CategoriesAction.DismissEditor) },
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
            val titleRes = if (editorState.editingCategoryId == null) {
                R.string.categories_editor_create_title
            } else {
                R.string.categories_editor_edit_title
            }
            Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = editorState.name,
                onValueChange = { onAction(CategoriesAction.UpdateName(it)) },
                label = { Text(stringResource(R.string.categories_editor_name_label)) },
                isError = editorState.nameError,
                supportingText = if (editorState.nameError) {
                    { Text(stringResource(R.string.categories_editor_name_error)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.categories_editor_type_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CategoryType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = CategoryType.entries.size),
                            onClick = { onAction(CategoriesAction.SelectEditorType(type)) },
                            selected = editorState.type == type,
                            enabled = !editorState.isTypeLocked,
                        ) {
                            val textRes = if (type == CategoryType.EXPENSE) {
                                R.string.categories_type_expense
                            } else {
                                R.string.categories_type_income
                            }
                            Text(stringResource(textRes))
                        }
                    }
                }
                if (editorState.isTypeLocked) {
                    val lockedNoteRes = if (editorState.hasChildren) {
                        R.string.categories_editor_type_locked_note
                    } else {
                        R.string.categories_editor_type_locked_existing_note
                    }
                    Text(
                        text = stringResource(lockedNoteRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            CategoryParentSection(editorState = editorState, onAction = onAction)
            CategoryAppearanceSection(
                selectedIcon = editorState.icon,
                selectedColor = editorState.color,
                initialColor = editorState.initialColor,
                onAction = onAction,
            )

            if (editorState.saveError) {
                Text(
                    text = stringResource(R.string.categories_editor_save_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { onAction(CategoriesAction.DismissEditor) },
                    enabled = !editorState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(R.string.categories_editor_cancel))
                }
                Button(
                    onClick = { onAction(CategoriesAction.SaveCategory) },
                    enabled = !editorState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (editorState.isSaving) {
                                R.string.categories_editor_saving
                            } else {
                                R.string.categories_editor_save
                            },
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryParentSection(
    editorState: CategoryEditorState,
    onAction: (CategoriesAction) -> Unit,
) {
    Text(
        text = stringResource(R.string.categories_editor_parent_label),
        style = MaterialTheme.typography.labelLarge,
    )
    if (editorState.hasChildren) {
        Text(
            text = stringResource(R.string.categories_editor_parent_locked_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = editorState.parentId == null,
                onClick = { onAction(CategoriesAction.SelectParent(null)) },
                label = { Text(stringResource(R.string.categories_editor_parent_none)) },
            )
            editorState.availableParents.forEach { parent ->
                FilterChip(
                    selected = editorState.parentId == parent.id,
                    onClick = { onAction(CategoriesAction.SelectParent(parent.id)) },
                    label = { Text(resolveCategoryName(parent)) },
                )
            }
        }
    }
}

@Composable
private fun CategoryAppearanceSection(
    selectedIcon: String,
    selectedColor: Long,
    initialColor: Long?,
    onAction: (CategoriesAction) -> Unit,
) {
    Text(
        text = stringResource(R.string.categories_editor_icon_label),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        categoryIconOptions.forEach { option ->
            val iconDescription = stringResource(
                R.string.categories_editor_icon_option_content_description,
                stringResource(option.labelRes),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onAction(CategoriesAction.SelectIcon(option.key)) }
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
        text = stringResource(R.string.categories_editor_color_label),
        style = MaterialTheme.typography.labelLarge,
    )
    val colorOptions = if (initialColor != null && categoryColorOptions.none { it.colorLong == initialColor }) {
        listOf(CategoryColorOption(initialColor, R.string.categories_color_current)) + categoryColorOptions
    } else {
        categoryColorOptions
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        colorOptions.forEach { option ->
            val colorDescription = stringResource(
                R.string.categories_editor_color_option_content_description,
                stringResource(option.labelRes),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(option.colorLong))
                    .clickable { onAction(CategoriesAction.SelectColor(option.colorLong)) }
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
