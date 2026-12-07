package hung.lct.chitieu

import app.cash.turbine.test
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import hung.lct.chitieu.core.testing.repository.FakeUserDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userDataRepository: FakeUserDataRepository
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        userDataRepository = FakeUserDataRepository()
        viewModel = MainViewModel(userDataRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState starts in Loading then emits Ready with default preferences`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            assertEquals(MainUiState.Loading, awaitItem())
            advanceUntilIdle()
            val readyState = awaitItem() as MainUiState.Ready
            assertEquals(UserPreferences(), readyState.userPreferences)
            assertFalse(readyState.userPreferences.onboardingCompleted)
            assertEquals(ThemeMode.SYSTEM, readyState.userPreferences.themeMode)
            assertFalse(readyState.userPreferences.useDynamicColor)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `uiState updates reactively when userPreferences change`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            assertEquals(MainUiState.Loading, awaitItem())
            advanceUntilIdle()
            val initialReady = awaitItem() as MainUiState.Ready
            assertEquals(UserPreferences(), initialReady.userPreferences)

            userDataRepository.setOnboardingCompleted(true)
            val state1 = awaitItem() as MainUiState.Ready
            assertTrue(state1.userPreferences.onboardingCompleted)

            userDataRepository.setThemeMode(ThemeMode.DARK)
            val state2 = awaitItem() as MainUiState.Ready
            assertEquals(ThemeMode.DARK, state2.userPreferences.themeMode)

            userDataRepository.setUseDynamicColor(true)
            val state3 = awaitItem() as MainUiState.Ready
            assertTrue(state3.userPreferences.useDynamicColor)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
