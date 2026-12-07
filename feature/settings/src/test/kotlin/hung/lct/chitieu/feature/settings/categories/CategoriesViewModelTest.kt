package hung.lct.chitieu.feature.settings.categories

import app.cash.turbine.test
import hung.lct.chitieu.core.data.repository.CategoryRepository
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.model.CategoryNode
import hung.lct.chitieu.core.model.CategoryType
import hung.lct.chitieu.core.testing.repository.FakeCategoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var viewModel: CategoriesViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = FakeCategoryRepository()
        viewModel = CategoriesViewModel(categoryRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `select type filters visible nodes and create trims name and validates blank`() = runTest {
        addCategory(name = "Ăn uống", type = CategoryType.EXPENSE)
        addCategory(name = "Lương", type = CategoryType.INCOME)

        viewModel.uiState.test {
            advanceUntilIdle()
            val initialState = currentReadyState()
            assertEquals(CategoryType.EXPENSE, initialState.selectedType)
            assertEquals(1, initialState.visibleNodes.size)

            viewModel.onAction(CategoriesAction.SelectType(CategoryType.INCOME))
            advanceUntilIdle()
            val incomeState = currentReadyState()
            assertEquals(CategoryType.INCOME, incomeState.selectedType)
            assertEquals(1, incomeState.visibleNodes.size)

            viewModel.onAction(CategoriesAction.OpenCreate(parentId = null))
            advanceUntilIdle()
            val createState = currentReadyState()
            assertTrue(createState.editorState != null)
            assertEquals(CategoryType.INCOME, createState.editorState?.type)

            viewModel.onAction(CategoriesAction.UpdateName("   "))
            viewModel.onAction(CategoriesAction.SaveCategory)
            advanceUntilIdle()
            assertTrue(currentReadyState().editorState?.nameError == true)

            viewModel.onAction(CategoriesAction.UpdateName("  Thưởng  "))
            viewModel.onAction(CategoriesAction.SelectIcon("redeem"))
            viewModel.onAction(CategoriesAction.SelectColor(0xFF1565C0L))
            viewModel.onAction(CategoriesAction.SaveCategory)
            advanceUntilIdle()

            val finalState = currentReadyState()
            assertNull(finalState.editorState)
            assertEquals(2, finalState.visibleNodes.size)

            val newlySaved = finalState.visibleNodes.first { it.category.name == "Thưởng" }.category
            assertEquals("Thưởng", newlySaved.name)
            assertNull(newlySaved.seedKey)
            assertEquals("redeem", newlySaved.icon)
            assertEquals(0xFF1565C0L, newlySaved.color)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `edit seeded category preserves seedKey when name unchanged and clears when renamed`() = runTest {
        val seedId = categoryRepository.insertCategory(
            Category(
                seedKey = "food_dining",
                name = null,
                type = CategoryType.EXPENSE,
                icon = "restaurant",
                color = 0L,
            ),
        )

        viewModel.uiState.test {
            advanceUntilIdle()

            val seededNode = currentReadyState().visibleNodes.first { it.category.id == seedId }
            viewModel.onAction(
                CategoriesAction.OpenEdit(
                    seededNode.category,
                    currentDisplayName = "Ăn uống",
                ),
            )
            advanceUntilIdle()
            val editState = currentReadyState().editorState!!
            assertTrue(editState.isTypeLocked)
            assertEquals(0L, editState.initialColor)

            viewModel.onAction(CategoriesAction.SelectEditorType(CategoryType.INCOME))
            advanceUntilIdle()
            assertEquals(CategoryType.EXPENSE, currentReadyState().editorState!!.type)

            viewModel.onAction(CategoriesAction.SelectIcon("movie"))
            viewModel.onAction(CategoriesAction.SaveCategory)
            advanceUntilIdle()

            val savedNode1 =
                currentReadyState().visibleNodes.first { it.category.id == seedId }.category
            assertEquals("food_dining", savedNode1.seedKey)
            assertNull(savedNode1.name)
            assertEquals("movie", savedNode1.icon)

            viewModel.onAction(
                CategoriesAction.OpenEdit(
                    savedNode1,
                    currentDisplayName = "Ăn uống",
                ),
            )
            advanceUntilIdle()

            viewModel.onAction(CategoriesAction.UpdateName("  Đồ ăn ngoài  "))
            viewModel.onAction(CategoriesAction.SaveCategory)
            advanceUntilIdle()

            val savedNode2 =
                currentReadyState().visibleNodes.first { it.category.id == seedId }.category
            assertNull(savedNode2.seedKey)
            assertEquals("Đồ ăn ngoài", savedNode2.name)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `one level hierarchy locks parent with children`() = runTest {
        val parent1Id = addCategory("Parent 1")
        val child1Id = addCategory("Child 1", parentId = parent1Id)
        val parent2Id = addCategory("Parent 2")
        val incomeParentId = addCategory("Income", type = CategoryType.INCOME)

        viewModel.uiState.test {
            advanceUntilIdle()

            viewModel.onAction(CategoriesAction.OpenCreate(parentId = parent1Id))
            advanceUntilIdle()
            val createEditor1 = currentReadyState().editorState!!
            val parentIds1 = createEditor1.availableParents.map { it.id }
            assertTrue(parentIds1.contains(parent1Id))
            assertTrue(parentIds1.contains(parent2Id))
            assertFalse(parentIds1.contains(child1Id))
            assertFalse(parentIds1.contains(incomeParentId))

            viewModel.onAction(CategoriesAction.SelectParent(child1Id))
            advanceUntilIdle()
            val createEditor2 = currentReadyState().editorState!!
            assertEquals(parent1Id, createEditor2.parentId)

            viewModel.onAction(CategoriesAction.SelectEditorType(CategoryType.INCOME))
            advanceUntilIdle()
            val createEditor3 = currentReadyState().editorState!!
            assertEquals(CategoryType.INCOME, createEditor3.type)
            assertNull(createEditor3.parentId)

            val parentIds3 = createEditor3.availableParents.map { it.id }
            assertTrue(parentIds3.contains(incomeParentId))
            assertFalse(parentIds3.contains(parent1Id))

            val parent1Category =
                currentReadyState().visibleNodes.first { it.category.id == parent1Id }.category
            viewModel.onAction(CategoriesAction.OpenEdit(parent1Category, "Parent 1"))
            advanceUntilIdle()
            val editEditor1 = currentReadyState().editorState!!

            assertTrue(editEditor1.hasChildren)
            assertTrue(editEditor1.availableParents.isEmpty())

            viewModel.onAction(CategoriesAction.SelectEditorType(CategoryType.INCOME))
            advanceUntilIdle()
            assertEquals(CategoryType.EXPENSE, currentReadyState().editorState!!.type)

            viewModel.onAction(CategoriesAction.SelectParent(parent2Id))
            advanceUntilIdle()
            assertNull(currentReadyState().editorState!!.parentId)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `hide and show category toggles isHidden`() = runTest {
        val catId = addCategory(name = "Cat1", type = CategoryType.EXPENSE)

        viewModel.uiState.test {
            advanceUntilIdle()

            viewModel.onAction(CategoriesAction.SetCategoryHidden(catId, true))
            advanceUntilIdle()
            val hiddenCat =
                currentReadyState().visibleNodes.first { it.category.id == catId }.category
            assertTrue(hiddenCat.isHidden)

            viewModel.onAction(CategoriesAction.SetCategoryHidden(catId, false))
            advanceUntilIdle()
            val shownCat =
                currentReadyState().visibleNodes.first { it.category.id == catId }.category
            assertFalse(shownCat.isHidden)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `delete unused category removes it and used category emits dependency error`() = runTest {
        val usedId = addCategory(name = "Used", type = CategoryType.EXPENSE)
        val unusedId = addCategory(name = "Unused", type = CategoryType.EXPENSE)
        categoryRepository.markCategoryUsed(usedId)

        viewModel.uiState.test {
            advanceUntilIdle()
            val usedCategory =
                currentReadyState().visibleNodes.first { it.category.id == usedId }.category
            val unusedCategory =
                currentReadyState().visibleNodes.first { it.category.id == unusedId }.category

            viewModel.onAction(CategoriesAction.RequestDelete(unusedCategory))
            advanceUntilIdle()
            assertEquals(unusedCategory, currentReadyState().pendingDeleteCategory)

            viewModel.onAction(CategoriesAction.DismissDeleteDialog)
            advanceUntilIdle()
            assertNull(currentReadyState().pendingDeleteCategory)
            assertTrue(currentReadyState().visibleNodes.any { it.category.id == unusedId })

            viewModel.onAction(CategoriesAction.RequestDelete(usedCategory))
            viewModel.onAction(CategoriesAction.ConfirmDelete)
            advanceUntilIdle()
            assertNull(currentReadyState().pendingDeleteCategory)
            assertEquals(CategoriesError.DELETE_HAS_DEPENDENCIES, currentReadyState().error)
            assertTrue(currentReadyState().visibleNodes.any { it.category.id == usedId })

            viewModel.onAction(CategoriesAction.DismissError)
            advanceUntilIdle()
            assertNull(currentReadyState().error)

            viewModel.onAction(CategoriesAction.RequestDelete(unusedCategory))
            viewModel.onAction(CategoriesAction.ConfirmDelete)
            advanceUntilIdle()
            assertNull(currentReadyState().error)
            assertFalse(currentReadyState().visibleNodes.any { it.category.id == unusedId })

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `repository failures emit saveError on save and ACTION_FAILED on hide or delete`() = runTest {
        val failingRepository = object : CategoryRepository {
            override fun observeActiveCategories() = flowOf(emptyList<Category>())
            override fun observeAllCategories() = flowOf(emptyList<Category>())
            override fun observeCategoryTree() = flowOf(emptyList<CategoryNode>())
            override suspend fun insertCategory(category: Category): Long = throw IOException("save fail")

            override suspend fun updateCategory(category: Category): Int = throw IOException("update fail")

            override suspend fun setCategoryHidden(id: Long, hidden: Boolean): Unit = throw IOException("hide fail")

            override suspend fun deleteCategoryIfUnused(id: Long): Boolean = throw IOException("delete fail")
        }
        val failingViewModel = CategoriesViewModel(failingRepository)

        failingViewModel.uiState.test {
            advanceUntilIdle()

            failingViewModel.onAction(CategoriesAction.OpenCreate(null))
            failingViewModel.onAction(CategoriesAction.UpdateName("Test"))
            failingViewModel.onAction(CategoriesAction.SaveCategory)
            advanceUntilIdle()

            val failingReady1 = failingViewModel.uiState.value as CategoriesUiState.Ready
            assertTrue(failingReady1.editorState != null)
            assertTrue(failingReady1.editorState?.saveError == true)
            assertFalse(failingReady1.editorState?.isSaving == true)

            failingViewModel.onAction(CategoriesAction.DismissEditor)
            failingViewModel.onAction(CategoriesAction.SetCategoryHidden(1L, true))
            advanceUntilIdle()

            val failingReady2 = failingViewModel.uiState.value as CategoriesUiState.Ready
            assertEquals(CategoriesError.ACTION_FAILED, failingReady2.error)

            val dummyCategory = Category(
                id = 1L,
                name = "Dummy",
                type = CategoryType.EXPENSE,
                icon = DEFAULT_CATEGORY_ICON,
                color = DEFAULT_CATEGORY_COLOR,
            )
            failingViewModel.onAction(CategoriesAction.DismissError)
            failingViewModel.onAction(CategoriesAction.RequestDelete(dummyCategory))
            failingViewModel.onAction(CategoriesAction.ConfirmDelete)
            advanceUntilIdle()

            val failingReady3 = failingViewModel.uiState.value as CategoriesUiState.Ready
            assertEquals(CategoriesError.ACTION_FAILED, failingReady3.error)

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun currentReadyState(): CategoriesUiState.Ready = viewModel.uiState.value as CategoriesUiState.Ready

    private suspend fun addCategory(
        name: String,
        type: CategoryType = CategoryType.EXPENSE,
        parentId: Long? = null,
    ): Long = categoryRepository.insertCategory(
        Category(
            name = name,
            type = type,
            icon = DEFAULT_CATEGORY_ICON,
            color = DEFAULT_CATEGORY_COLOR,
            parentId = parentId,
        ),
    )
}
