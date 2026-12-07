package hung.lct.chitieu.feature.settings.categories

import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import hung.lct.chitieu.core.model.CategoryType

const val DEFAULT_CATEGORY_ICON = "more_horiz"
const val DEFAULT_CATEGORY_COLOR = 0xFF546E7AL

enum class CategoriesError {
    DELETE_HAS_DEPENDENCIES,
    ACTION_FAILED,
}

sealed interface CategoriesUiState {
    data object Loading : CategoriesUiState

    data class Ready(
        val selectedType: CategoryType,
        val visibleNodes: List<CategoryNode>,
        val editorState: CategoryEditorState? = null,
        val pendingDeleteCategory: Category? = null,
        val error: CategoriesError? = null,
    ) : CategoriesUiState
}

data class CategoryEditorState(
    val editingCategoryId: Long? = null,
    val editingSeedKey: String? = null,
    val initialSeedDisplayName: String = "",
    val initialColor: Long? = null,
    val hasChildren: Boolean = false,
    val sortOrder: Int = 0,
    val isHidden: Boolean = false,
    val type: CategoryType = CategoryType.EXPENSE,
    val parentId: Long? = null,
    val availableParents: List<Category> = emptyList(),
    val name: String = "",
    val icon: String = DEFAULT_CATEGORY_ICON,
    val color: Long = DEFAULT_CATEGORY_COLOR,
    val nameError: Boolean = false,
    val isSaving: Boolean = false,
    val saveError: Boolean = false,
) {
    val isTypeLocked: Boolean
        get() = editingCategoryId != null || hasChildren
}

sealed interface CategoriesAction {
    data class SelectType(val type: CategoryType) : CategoriesAction
    data class OpenCreate(val parentId: Long? = null) : CategoriesAction
    data class OpenEdit(val category: Category, val currentDisplayName: String) : CategoriesAction
    data object DismissEditor : CategoriesAction
    data object DismissError : CategoriesAction
    data class UpdateName(val name: String) : CategoriesAction
    data class SelectEditorType(val type: CategoryType) : CategoriesAction
    data class SelectParent(val parentId: Long?) : CategoriesAction
    data class SelectIcon(val icon: String) : CategoriesAction
    data class SelectColor(val color: Long) : CategoriesAction
    data object SaveCategory : CategoriesAction
    data class SetCategoryHidden(val categoryId: Long, val hidden: Boolean) : CategoriesAction
    data class RequestDelete(val category: Category) : CategoriesAction
    data object ConfirmDelete : CategoriesAction
    data object DismissDeleteDialog : CategoriesAction
}
