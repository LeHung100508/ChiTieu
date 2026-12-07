package hung.lct.chitieu.feature.settings.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hung.lct.chitieu.core.data.repository.CategoryRepository
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import hung.lct.chitieu.core.model.CategoryType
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
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private data class LocalUiState(
        val selectedType: CategoryType = CategoryType.EXPENSE,
        val editorState: CategoryEditorState? = null,
        val pendingDeleteCategory: Category? = null,
        val error: CategoriesError? = null,
    )

    private val localState = MutableStateFlow(LocalUiState())

    val uiState: StateFlow<CategoriesUiState> = combine(
        categoryRepository.observeCategoryTree(),
        localState,
    ) { nodes, local ->
        val editor = local.editorState?.let { currentEditor ->
            val hasChildren = currentEditor.editingCategoryId != null &&
                nodes.any { it.category.id == currentEditor.editingCategoryId && it.children.isNotEmpty() }
            val parents = if (hasChildren) {
                emptyList()
            } else {
                nodes
                    .map { it.category }
                    .filter { it.type == currentEditor.type && it.id != currentEditor.editingCategoryId }
            }
            currentEditor.copy(hasChildren = hasChildren, availableParents = parents)
        }
        CategoriesUiState.Ready(
            selectedType = local.selectedType,
            visibleNodes = nodes.filter { it.category.type == local.selectedType },
            editorState = editor,
            pendingDeleteCategory = local.pendingDeleteCategory,
            error = local.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = CategoriesUiState.Loading,
    )

    @Suppress("CyclomaticComplexMethod")
    fun onAction(action: CategoriesAction) {
        when (action) {
            is CategoriesAction.SelectType -> localState.update {
                it.copy(selectedType = action.type, error = null)
            }

            is CategoriesAction.OpenCreate -> openCreate(action.parentId)

            is CategoriesAction.OpenEdit -> openEdit(action.category, action.currentDisplayName)

            CategoriesAction.DismissEditor -> localState.update { it.copy(editorState = null) }

            CategoriesAction.DismissError -> localState.update { it.copy(error = null) }

            is CategoriesAction.UpdateName -> updateEditor {
                it.copy(name = action.name, nameError = false, saveError = false)
            }

            is CategoriesAction.SelectEditorType -> selectEditorType(action.type)

            is CategoriesAction.SelectParent -> selectParent(action.parentId)

            is CategoriesAction.SelectIcon -> updateEditor { it.copy(icon = action.icon) }

            is CategoriesAction.SelectColor -> updateEditor { it.copy(color = action.color) }

            CategoriesAction.SaveCategory -> saveCategory()

            is CategoriesAction.SetCategoryHidden -> launchAction {
                categoryRepository.setCategoryHidden(action.categoryId, action.hidden)
            }

            is CategoriesAction.RequestDelete -> localState.update {
                it.copy(pendingDeleteCategory = action.category, error = null)
            }

            CategoriesAction.ConfirmDelete -> confirmDelete()

            CategoriesAction.DismissDeleteDialog -> localState.update {
                it.copy(pendingDeleteCategory = null)
            }
        }
    }

    private fun openCreate(parentId: Long?) {
        localState.update {
            it.copy(
                editorState = CategoryEditorState(
                    type = it.selectedType,
                    parentId = parentId,
                ),
                error = null,
            )
        }
    }

    private fun openEdit(category: Category, currentDisplayName: String) {
        val currentNodes = (uiState.value as? CategoriesUiState.Ready)?.visibleNodes.orEmpty()
        val hasChildren = currentNodes.any { it.category.id == category.id && it.children.isNotEmpty() }
        localState.update {
            it.copy(
                editorState = CategoryEditorState(
                    editingCategoryId = category.id,
                    editingSeedKey = category.seedKey,
                    initialSeedDisplayName = if (category.seedKey != null) currentDisplayName else "",
                    initialColor = category.color,
                    hasChildren = hasChildren,
                    name = currentDisplayName,
                    type = category.type,
                    icon = category.icon,
                    color = category.color,
                    parentId = if (hasChildren) null else category.parentId,
                    isHidden = category.isHidden,
                    sortOrder = category.sortOrder,
                ),
                error = null,
            )
        }
    }

    private fun updateEditor(transform: (CategoryEditorState) -> CategoryEditorState) {
        localState.update { state ->
            state.editorState?.let { editor -> state.copy(editorState = transform(editor)) } ?: state
        }
    }

    private fun selectParent(parentId: Long?) {
        val readyEditor = (uiState.value as? CategoriesUiState.Ready)?.editorState ?: return
        val isValidParent = parentId == null || readyEditor.availableParents.any { it.id == parentId }
        if (!readyEditor.hasChildren && isValidParent) {
            updateEditor { it.copy(parentId = parentId) }
        }
    }

    private fun selectEditorType(newType: CategoryType) {
        updateEditor { editor ->
            if (editor.isTypeLocked || editor.type == newType) {
                editor
            } else {
                editor.copy(type = newType, parentId = null)
            }
        }
    }

    private fun saveCategory() {
        val editor = localState.value.editorState?.takeIf { !it.isSaving } ?: return
        val trimmedName = editor.name.trim()
        if (trimmedName.isEmpty()) {
            updateEditor { it.copy(nameError = true) }
            return
        }

        val finalSeedKey = if (editor.editingSeedKey != null && trimmedName == editor.initialSeedDisplayName) {
            editor.editingSeedKey
        } else {
            null
        }
        val finalName = if (finalSeedKey != null) null else trimmedName

        val category = Category(
            id = editor.editingCategoryId ?: 0L,
            seedKey = finalSeedKey,
            name = finalName,
            type = editor.type,
            icon = editor.icon,
            color = editor.color,
            parentId = if (editor.hasChildren) null else editor.parentId,
            isHidden = editor.isHidden,
            sortOrder = editor.sortOrder,
        )

        updateEditor { it.copy(isSaving = true, saveError = false) }

        viewModelScope.launch {
            try {
                if (editor.editingCategoryId == null) {
                    categoryRepository.insertCategory(category)
                } else {
                    categoryRepository.updateCategory(category)
                }
                localState.update { it.copy(editorState = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateEditor { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    private fun confirmDelete() {
        val target = localState.value.pendingDeleteCategory ?: return
        localState.update { it.copy(pendingDeleteCategory = null) }
        deleteCategory(target.id)
    }

    private fun deleteCategory(categoryId: Long) {
        launchAction {
            val deleted = categoryRepository.deleteCategoryIfUnused(categoryId)
            if (!deleted) {
                localState.update { it.copy(error = CategoriesError.DELETE_HAS_DEPENDENCIES) }
            }
        }
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            localState.update { it.copy(error = null) }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                localState.update { it.copy(error = CategoriesError.ACTION_FAILED) }
            }
        }
    }
}
