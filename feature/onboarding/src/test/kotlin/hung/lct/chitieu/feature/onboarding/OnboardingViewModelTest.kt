package hung.lct.chitieu.feature.onboarding

import app.cash.turbine.test
import hung.lct.chitieu.core.data.repository.DefaultWalletManager
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance
import hung.lct.chitieu.core.testing.repository.FakeUserDataRepository
import hung.lct.chitieu.core.testing.repository.FakeWalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

private const val PHO_AMOUNT = 45_000L
private const val CAFE_AMOUNT = 29_000L
private const val INITIAL_BALANCE = 500_000L
private const val MAX_BALANCE_DIGITS = 15
private const val EXCEEDED_BALANCE_DIGITS = 20
private const val DEFAULT_WALLET_NAME = "Tiền mặt"

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock = Clock.fixed(
        Instant.parse("2026-10-10T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh"),
    )

    private lateinit var walletRepository: FakeWalletRepository
    private lateinit var userDataRepository: FakeUserDataRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        walletRepository = FakeWalletRepository()
        userDataRepository = FakeUserDataRepository()
        viewModel = createViewModel()
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `step navigation validates wallet name before advancing and supports back`() = runTest {
        viewModel.uiState.test {
            assertEquals(OnboardingStep.WELCOME, awaitItem().currentStep)

            viewModel.onNextStep()
            assertEquals(OnboardingStep.WALLET, awaitItem().currentStep)

            viewModel.onWalletNameChange("   ")
            assertEquals("   ", awaitItem().walletName)
            viewModel.onNextStep()
            val errorState = awaitItem()
            assertEquals(OnboardingStep.WALLET, errorState.currentStep)
            assertTrue(errorState.walletNameError)

            viewModel.onWalletNameChange(DEFAULT_WALLET_NAME)
            assertFalse(awaitItem().walletNameError)
            viewModel.onNextStep()
            assertEquals(OnboardingStep.SAMPLE, awaitItem().currentStep)

            viewModel.onPreviousStep()
            assertEquals(OnboardingStep.WALLET, awaitItem().currentStep)
        }
    }

    @Test
    fun `onPreviousStep on welcome step stays on welcome`() {
        viewModel.onPreviousStep()
        assertEquals(OnboardingStep.WELCOME, viewModel.uiState.value.currentStep)
    }

    @Test
    fun `onInitialBalanceChange keeps digits only and caps length`() {
        viewModel.onInitialBalanceChange("500k abc")
        assertEquals("500", viewModel.uiState.value.initialBalance)

        viewModel.onInitialBalanceChange("9".repeat(EXCEEDED_BALANCE_DIGITS))
        assertEquals(MAX_BALANCE_DIGITS, viewModel.uiState.value.initialBalance.length)
    }

    @Test
    fun `onSampleInputChange parses clauses for preview without persisting`() = runTest {
        viewModel.onSampleInputChange("phở 45k, cafe 29k")
        val state = viewModel.uiState.value
        assertEquals("phở 45k, cafe 29k", state.sampleInput)
        assertEquals(listOf(PHO_AMOUNT, CAFE_AMOUNT), state.previewClauses.map { it.amount.value })
        assertTrue(walletRepository.observeWalletsWithBalance().first().isEmpty())

        viewModel.onSampleInputChange("   ")
        assertTrue(viewModel.uiState.value.previewClauses.isEmpty())
    }

    @Test
    fun `completeOnboarding saves wallet updates preferences and completes`() = runTest {
        viewModel.onWalletNameChange("  Ví chính  ")
        viewModel.onInitialBalanceChange(INITIAL_BALANCE.toString())
        viewModel.completeOnboarding()

        assertTrue(viewModel.uiState.value.isCompleted)
        assertFalse(viewModel.uiState.value.isSaving)

        val wallets = walletRepository.observeWalletsWithBalance().first()
        assertEquals(1, wallets.size)
        assertEquals("Ví chính", wallets.first().wallet.name)
        assertEquals(Money(INITIAL_BALANCE), wallets.first().wallet.initialBalance)

        val prefs = userDataRepository.userPreferences.first()
        assertEquals(wallets.first().wallet.id, prefs.defaultWalletId)
        assertTrue(prefs.onboardingCompleted)
    }

    @Test
    fun `skipOnboarding creates default wallet and sets it as default`() = runTest {
        viewModel.skipOnboarding(DEFAULT_WALLET_NAME)

        assertTrue(viewModel.uiState.value.isCompleted)
        assertFalse(viewModel.uiState.value.isSaving)

        val wallets = walletRepository.observeWalletsWithBalance().first()
        assertEquals(1, wallets.size)
        assertEquals(DEFAULT_WALLET_NAME, wallets.first().wallet.name)
        assertEquals(Money.ZERO, wallets.first().wallet.initialBalance)

        val prefs = userDataRepository.userPreferences.first()
        assertEquals(wallets.first().wallet.id, prefs.defaultWalletId)
        assertTrue(prefs.onboardingCompleted)
    }

    @Test
    fun `completeOnboarding sets saveError when repository fails`() = runTest {
        val failingWalletRepo = object : WalletRepository {
            override fun observeWalletsWithBalance(
                includeArchived: Boolean,
            ): Flow<List<WalletWithBalance>> = flowOf(emptyList())

            override fun observeWalletById(id: Long): Flow<Wallet?> = flowOf(null)
            override suspend fun upsertWallet(wallet: Wallet): Long = error("Write failed")
            override suspend fun setWalletArchived(id: Long, archived: Boolean) = Unit
        }
        val failingViewModel = createViewModel(walletRepo = failingWalletRepo)

        failingViewModel.onWalletNameChange(DEFAULT_WALLET_NAME)
        failingViewModel.completeOnboarding()

        assertFalse(failingViewModel.uiState.value.isSaving)
        assertTrue(failingViewModel.uiState.value.saveError)
        assertFalse(failingViewModel.uiState.value.isCompleted)
    }

    @Test
    fun `retry after preferences failure reuses created wallet`() = runTest {
        val flakyUserData = FailOnceUserDataRepository(FakeUserDataRepository())
        val retryViewModel = createViewModel(userData = flakyUserData)
        retryViewModel.onWalletNameChange(DEFAULT_WALLET_NAME)

        retryViewModel.completeOnboarding()
        assertTrue(retryViewModel.uiState.value.saveError)

        retryViewModel.completeOnboarding()
        assertTrue(retryViewModel.uiState.value.isCompleted)

        val wallets = walletRepository.observeWalletsWithBalance().first()
        assertEquals(1, wallets.size)
        assertEquals(wallets.first().wallet.id, flakyUserData.userPreferences.first().defaultWalletId)
    }

    private fun createViewModel(
        walletRepo: WalletRepository = walletRepository,
        userData: UserDataRepository = userDataRepository,
    ) = OnboardingViewModel(
        walletRepository = walletRepo,
        userDataRepository = userData,
        defaultWalletManager = DefaultWalletManager(walletRepo, userData),
        clock = fixedClock,
        defaultDispatcher = testDispatcher,
    )

    /** Lần gọi `setDefaultWalletId` đầu tiên ném lỗi, các lần sau chạy bình thường. */
    private class FailOnceUserDataRepository(
        private val delegate: FakeUserDataRepository,
    ) : UserDataRepository by delegate {
        private var hasFailed = false

        override suspend fun setDefaultWalletId(walletId: Long?) {
            if (!hasFailed) {
                hasFailed = true
                error("DataStore write failed")
            }
            delegate.setDefaultWalletId(walletId)
        }
    }
}
