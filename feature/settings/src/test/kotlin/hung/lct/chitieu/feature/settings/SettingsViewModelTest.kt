package hung.lct.chitieu.feature.settings

import app.cash.turbine.test
import hung.lct.chitieu.core.data.repository.DefaultWalletManager
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.testing.repository.FakeUserDataRepository
import hung.lct.chitieu.core.testing.repository.FakeWalletRepository
import hung.lct.chitieu.feature.settings.wallets.DEFAULT_WALLET_COLOR
import hung.lct.chitieu.feature.settings.wallets.DEFAULT_WALLET_ICON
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
class SettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var userDataRepository: FakeUserDataRepository
    private lateinit var walletRepository: FakeWalletRepository
    private lateinit var appLanguageManager: FakeAppLanguageManager
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        userDataRepository = FakeUserDataRepository()
        walletRepository = FakeWalletRepository()
        appLanguageManager = FakeAppLanguageManager(initial = AppLanguage.VIETNAMESE)
        viewModel = SettingsViewModel(
            userDataRepository = userDataRepository,
            walletRepository = walletRepository,
            defaultWalletManager = DefaultWalletManager(walletRepository, userDataRepository),
            appLanguageManager = appLanguageManager,
        )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state filters active wallets resolves default and reads language`() = runTest {
        val activeId = addWallet("Tiền mặt")
        val archivedId = addWallet("Ví cũ", archived = true)
        userDataRepository.setDefaultWalletId(activeId)

        viewModel.uiState.test {
            advanceUntilIdle()
            val state1 = currentReadyState()
            assertEquals(AppLanguage.VIETNAMESE, state1.selectedLanguage)
            assertEquals(1, state1.activeWallets.size)
            assertEquals(activeId, state1.activeWallets.first().id)
            assertEquals(activeId, state1.defaultWallet?.id)

            userDataRepository.setDefaultWalletId(archivedId)
            advanceUntilIdle()
            val state2 = currentReadyState()
            assertNull(state2.defaultWallet)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `language theme dynamic color and month start day update preferences`() = runTest {
        viewModel.uiState.test {
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.OpenDialog(SettingsDialog.LANGUAGE))
            advanceUntilIdle()
            assertEquals(SettingsDialog.LANGUAGE, currentReadyState().activeDialog)

            viewModel.onAction(SettingsAction.SelectLanguage(AppLanguage.ENGLISH))
            advanceUntilIdle()
            val state1 = currentReadyState()
            assertNull(state1.activeDialog)
            assertEquals(AppLanguage.ENGLISH, state1.selectedLanguage)
            assertEquals(AppLanguage.ENGLISH, appLanguageManager.lastSetLanguage)

            viewModel.onAction(SettingsAction.SelectThemeMode(ThemeMode.DARK))
            advanceUntilIdle()
            assertEquals(ThemeMode.DARK, currentReadyState().themeMode)

            viewModel.onAction(SettingsAction.ToggleDynamicColor(true))
            advanceUntilIdle()
            assertTrue(currentReadyState().useDynamicColor)

            viewModel.onAction(SettingsAction.SelectMonthStartDay(25))
            advanceUntilIdle()
            assertEquals(25, currentReadyState().monthStartDay)

            viewModel.onAction(SettingsAction.SelectMonthStartDay(0))
            advanceUntilIdle()
            assertEquals(25, currentReadyState().monthStartDay)

            viewModel.onAction(SettingsAction.SelectMonthStartDay(29))
            advanceUntilIdle()
            assertEquals(25, currentReadyState().monthStartDay)

            appLanguageManager.current = AppLanguage.SYSTEM
            viewModel.onAction(SettingsAction.RefreshLanguage)
            advanceUntilIdle()
            assertEquals(AppLanguage.SYSTEM, currentReadyState().selectedLanguage)

            appLanguageManager.current = AppLanguage.VIETNAMESE
            viewModel.onAction(SettingsAction.OpenDialog(SettingsDialog.LANGUAGE))
            advanceUntilIdle()
            assertEquals(AppLanguage.VIETNAMESE, currentReadyState().selectedLanguage)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `select default wallet accepts active wallet and ignores archived or unknown`() = runTest {
        addWallet("Tiền mặt")
        val active2 = addWallet("VCB")
        val archived = addWallet("Cũ", archived = true)

        viewModel.uiState.test {
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.OpenDialog(SettingsDialog.DEFAULT_WALLET))
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.SelectDefaultWallet(active2))
            advanceUntilIdle()
            val state1 = currentReadyState()
            assertEquals(active2, state1.defaultWallet?.id)
            assertNull(state1.activeDialog)

            viewModel.onAction(SettingsAction.SelectDefaultWallet(archived))
            advanceUntilIdle()
            assertEquals(active2, currentReadyState().defaultWallet?.id)

            viewModel.onAction(SettingsAction.SelectDefaultWallet(999L))
            advanceUntilIdle()
            assertEquals(active2, currentReadyState().defaultWallet?.id)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `repository failure sets saveError and dismiss clears it`() = runTest {
        val failingRepository = object : UserDataRepository {
            override val userPreferences = flowOf(UserPreferences())
            override suspend fun setDefaultWalletId(walletId: Long?): Unit = throw IOException("save fail")
            override suspend fun setMonthStartDay(day: Int): Unit = throw IOException("save fail")
            override suspend fun setThemeMode(themeMode: ThemeMode): Unit = throw IOException("save fail")
            override suspend fun setUseDynamicColor(enabled: Boolean): Unit = throw IOException("save fail")
            override suspend fun setOnboardingCompleted(completed: Boolean): Unit = throw IOException("save fail")
        }
        val failingViewModel = SettingsViewModel(
            userDataRepository = failingRepository,
            walletRepository = walletRepository,
            defaultWalletManager = DefaultWalletManager(walletRepository, failingRepository),
            appLanguageManager = appLanguageManager,
        )

        failingViewModel.uiState.test {
            advanceUntilIdle()

            failingViewModel.onAction(SettingsAction.ToggleDynamicColor(true))
            advanceUntilIdle()

            val state1 = failingViewModel.uiState.value as SettingsUiState.Ready
            assertTrue(state1.saveError)

            failingViewModel.onAction(SettingsAction.DismissError)
            advanceUntilIdle()

            val state2 = failingViewModel.uiState.value as SettingsUiState.Ready
            assertFalse(state2.saveError)

            cancelAndIgnoreRemainingEvents()
        }
    }

    private suspend fun addWallet(
        name: String,
        archived: Boolean = false,
    ): Long = walletRepository.upsertWallet(
        Wallet(
            name = name,
            icon = DEFAULT_WALLET_ICON,
            color = DEFAULT_WALLET_COLOR,
            isArchived = archived,
        ),
    )

    private fun currentReadyState(): SettingsUiState.Ready = viewModel.uiState.value as SettingsUiState.Ready

    private class FakeAppLanguageManager(
        initial: AppLanguage = AppLanguage.SYSTEM,
    ) : AppLanguageManager {
        var current: AppLanguage = initial
        var lastSetLanguage: AppLanguage? = null

        override fun getCurrentLanguage(): AppLanguage = current

        override fun setLanguage(language: AppLanguage) {
            current = language
            lastSetLanguage = language
        }
    }
}
