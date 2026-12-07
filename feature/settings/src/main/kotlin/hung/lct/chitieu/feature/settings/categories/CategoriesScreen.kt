package hung.lct.chitieu.feature.settings.categories

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hung.lct.chitieu.core.designsystem.component.CategoryIcon
import hung.lct.chitieu.core.designsystem.theme.ChiTieuTheme
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.feature.settings.R

private const val CONTAINER_ALPHA = 0.16f
private const val HIDDEN_ALPHA = 0.6f
private const val HIDDEN_SURFACE_ALPHA = 0.8f
private const val PREVIEW_PARENT_ID = 1L
private const val PREVIEW_CHILD_ID = 2L
private const val PREVIEW_HIDDEN_ID = 3L

@Composable
fun CategoriesRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CategoriesScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    uiState: CategoriesUiState,
    onAction: (CategoriesAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.categories_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(
                                R.string.categories_navigate_back_content_description,
                            ),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState is CategoriesUiState.Ready) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(CategoriesAction.OpenCreate(parentId = null)) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.categories_add)) },
                )
            }
        },
    ) { innerPadding ->
        when (uiState) {
            CategoriesUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is CategoriesUiState.Ready -> {
                Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        CategoryType.entries.forEachIndexed { index, type ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = CategoryType.entries.size,
                                ),
                                onClick = { onAction(CategoriesAction.SelectType(type)) },
                                selected = uiState.selectedType == type,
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

                    if (uiState.error != null) {
                        val errorMsgRes = if (uiState.error == CategoriesError.DELETE_HAS_DEPENDENCIES) {
                            R.string.categories_error_delete_in_use
                        } else {
                            R.string.categories_error_action_failed
                        }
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
                                    text = stringResource(errorMsgRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onAction(CategoriesAction.DismissError) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(
                                            R.string.categories_dismiss_error_content_description,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.visibleNodes.isEmpty()) {
                        CategoriesEmptyState(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 88.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            uiState.visibleNodes.forEach { node ->
                                item(key = node.category.id) {
                                    CategoryRowCard(
                                        category = node.category,
                                        isChild = false,
                                        onAction = onAction,
                                    )
                                }
                                items(items = node.children, key = { it.id }) { child ->
                                    CategoryRowCard(
                                        category = child,
                                        isChild = true,
                                        onAction = onAction,
                                        modifier = Modifier.padding(start = 32.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.editorState?.let { editorState ->
                    CategoryEditorSheet(editorState = editorState, onAction = onAction)
                }

                uiState.pendingDeleteCategory?.let { target ->
                    CategoryDeleteConfirmDialog(
                        category = target,
                        onConfirm = { onAction(CategoriesAction.ConfirmDelete) },
                        onDismiss = { onAction(CategoriesAction.DismissDeleteDialog) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryRowCard(
    category: Category,
    isChild: Boolean,
    onAction: (CategoriesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = resolveCategoryName(category)
    val categoryColor = Color(category.color)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (category.isHidden) HIDDEN_ALPHA else 1f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CategoryIcon(
                    icon = categoryIconVector(category.icon),
                    contentDescription = stringResource(R.string.categories_icon_content_description, displayName),
                    containerColor = categoryColor.copy(alpha = CONTAINER_ALPHA),
                    contentColor = categoryColor,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (category.isHidden) {
                        Spacer(modifier = Modifier.padding(top = 4.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.alpha(HIDDEN_SURFACE_ALPHA),
                        ) {
                            Text(
                                text = stringResource(R.string.categories_hidden_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                IconButton(onClick = { onAction(CategoriesAction.OpenEdit(category, displayName)) }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.categories_edit_content_description, displayName),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isChild && !category.isHidden) {
                    TextButton(onClick = { onAction(CategoriesAction.OpenCreate(parentId = category.id)) }) {
                        Text(stringResource(R.string.categories_action_add_child))
                    }
                }
                TextButton(
                    onClick = { onAction(CategoriesAction.SetCategoryHidden(category.id, !category.isHidden)) },
                ) {
                    Text(
                        stringResource(
                            if (category.isHidden) {
                                R.string.categories_action_show
                            } else {
                                R.string.categories_action_hide
                            },
                        ),
                    )
                }
                TextButton(onClick = { onAction(CategoriesAction.RequestDelete(category)) }) {
                    Text(stringResource(R.string.categories_action_delete))
                }
            }
        }
    }
}

@Composable
private fun CategoryDeleteConfirmDialog(
    category: Category,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val displayName = resolveCategoryName(category)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.categories_delete_dialog_title)) },
        text = { Text(stringResource(R.string.categories_delete_dialog_message, displayName)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.categories_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.categories_delete_cancel))
            }
        },
    )
}

@Composable
private fun CategoriesEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.categories_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.padding(top = 8.dp))
        Text(
            text = stringResource(R.string.categories_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Categories - Light", showBackground = true)
@Composable
private fun CategoriesLightPreview() {
    ChiTieuTheme(darkTheme = false) { CategoriesPreviewContent() }
}

@Preview(name = "Categories - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun CategoriesDarkPreview() {
    ChiTieuTheme(darkTheme = true) { CategoriesPreviewContent() }
}

@Composable
private fun CategoriesPreviewContent() {
    val foodParent = Category(
        id = PREVIEW_PARENT_ID,
        seedKey = "food_dining",
        type = CategoryType.EXPENSE,
        icon = "restaurant",
        color = categoryColorOptions[3].colorLong,
    )
    val coffeeChild = Category(
        id = PREVIEW_CHILD_ID,
        name = "Cà phê",
        type = CategoryType.EXPENSE,
        icon = "face",
        color = categoryColorOptions[4].colorLong,
        parentId = PREVIEW_PARENT_ID,
    )
    val hiddenCat = Category(
        id = PREVIEW_HIDDEN_ID,
        seedKey = "pets",
        type = CategoryType.EXPENSE,
        icon = "pets",
        color = categoryColorOptions[0].colorLong,
        isHidden = true,
    )
    CategoriesScreen(
        uiState = CategoriesUiState.Ready(
            selectedType = CategoryType.EXPENSE,
            visibleNodes = listOf(
                CategoryNode(category = foodParent, children = listOf(coffeeChild)),
                CategoryNode(category = hiddenCat, children = emptyList()),
            ),
        ),
        onAction = {},
        onNavigateBack = {},
    )
}
