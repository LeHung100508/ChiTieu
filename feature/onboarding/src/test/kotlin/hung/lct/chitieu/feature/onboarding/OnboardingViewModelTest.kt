package hung.lct.chitieu.feature.onboarding

import app.cash.turbine.test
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

private const val STEP_WELCOME = 0
private const val STEP_WALLET = 1
private const val STEP_SAMPLE = 2
private const val PHO_AMOUNT = 45_000L
private const val CAFE_AMOUNT = 29_000L
private const val INITIAL_BALANCE = 500_000L
private const val MAX_BALANCE_DIGITS = 15
private const val EXCEEDED_BALANCE_DIGITS = 20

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
        viewModel = OnboardingViewModel(
            walletRepository = walletRepository,
            userDataRepository = userDataRepository,
            clock = fixedClock,
        )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `step navigation validates wallet name before advancing and supports back`() = runTest {
        viewModel.uiState.test {
            assertEquals(STEP_WELCOME, awaitItem().currentStep)

            viewModel.onNextStep()
            assertEquals(STEP_WALLET, awaitItem().currentStep)

            // Tên ví trống/khoảng trắng -> giữ nguyên bước và bật lỗi
            viewModel.onWalletNameChange("   ")
            assertEquals("   ", awaitItem().walletName)
            viewModel.onNextStep()
            val errorState = awaitItem()
            assertEquals(STEP_WALLET, errorState.currentStep)
            assertTrue(errorState.walletNameError)

            // Nhập tên hợp lệ -> xóa lỗi và đi tiếp, rồi quay lại
            viewModel.onWalletNameChange("Tiền mặt")
            assertFalse(awaitItem().walletNameError)
            viewModel.onNextStep()
            assertEquals(STEP_SAMPLE, awaitItem().currentStep)

            viewModel.onPreviousStep()
            assertEquals(STEP_WALLET, awaitItem().currentStep)
        }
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
        val clauses = viewModel.uiState.value.previewClauses
        assertEquals(listOf(PHO_AMOUNT, CAFE_AMOUNT), clauses.map { it.amount.value })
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

        val wallet = walletRepository.observeWalletsWithBalance().first()
        assertEquals(1, wallet.size)
        assertEquals("Ví chính", wallet.first().wallet.name)
        assertEquals(Money(INITIAL_BALANCE), wallet.first().wallet.initialBalance)

        val prefs = userDataRepository.userPreferences.first()
        assertEquals(wallet.first().wallet.id, prefs.defaultWalletId)
        assertTrue(prefs.onboardingCompleted)
    }

    @Test
    fun `skipOnboarding marks completed without creating wallet`() = runTest {
        viewModel.skipOnboarding()

        assertTrue(viewModel.uiState.value.isCompleted)
        assertFalse(viewModel.uiState.value.isSaving)

        val wallet = walletRepository.observeWalletsWithBalance().first()
        assertTrue(wallet.isEmpty())

        val prefs = userDataRepository.userPreferences.first()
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
        val failingViewModel = OnboardingViewModel(
            walletRepository = failingWalletRepo,
            userDataRepository = userDataRepository,
            clock = fixedClock,
        )

        failingViewModel.onWalletNameChange("Tiền mặt")
        failingViewModel.completeOnboarding()

        assertFalse(failingViewModel.uiState.value.isSaving)
        assertTrue(failingViewModel.uiState.value.saveError)
        assertFalse(failingViewModel.uiState.value.isCompleted)
    }
}
