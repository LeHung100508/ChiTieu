package hung.lct.chitieu.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hung.lct.chitieu.core.data.di.ChiTieuDispatchers
import hung.lct.chitieu.core.data.di.Dispatcher
import hung.lct.chitieu.core.data.repository.DefaultWalletManager
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.parser.ParsedClause
import hung.lct.chitieu.core.parser.TransactionParser
import hung.lct.chitieu.core.parser.VietnameseNormalizer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private const val MAX_BALANCE_DIGITS = 15
private const val DEFAULT_WALLET_ICON = "account_balance_wallet"
private const val DEFAULT_WALLET_COLOR = 0xFF1B6B4AL

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val userDataRepository: UserDataRepository,
    private val defaultWalletManager: DefaultWalletManager,
    private val clock: Clock,
    @param:Dispatcher(ChiTieuDispatchers.Default) private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUIState())
    val uiState: StateFlow<OnboardingUIState> = _uiState.asStateFlow()

    private var parseJob: Job? = null

    /** Id ví đã tạo ở lần lưu trước, để lần thử lại cập nhật ví đó thay vì tạo ví mới. */
    private var createdWalletId: Long? = null

    fun onNextStep() {
        _uiState.update { state ->
            when (state.currentStep) {
                OnboardingStep.WELCOME -> state.copy(currentStep = OnboardingStep.WALLET, saveError = false)

                OnboardingStep.WALLET -> if (state.walletName.isBlank()) {
                    state.copy(walletNameError = true)
                } else {
                    state.copy(
                        currentStep = OnboardingStep.SAMPLE,
                        walletNameError = false,
                        saveError = false,
                    )
                }

                OnboardingStep.SAMPLE -> state
            }
        }
    }

    fun onPreviousStep() {
        _uiState.update { state ->
            val previous = OnboardingStep.entries.getOrNull(state.currentStep.ordinal - 1)
            if (state.isSaving || previous == null) {
                state
            } else {
                state.copy(currentStep = previous, saveError = false)
            }
        }
    }

    fun onWalletNameChange(name: String) {
        _uiState.update {
            it.copy(walletName = name, walletNameError = false, saveError = false)
        }
    }

    fun onInitialBalanceChange(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(MAX_BALANCE_DIGITS)
        _uiState.update { it.copy(initialBalance = digitsOnly, saveError = false) }
    }

    fun onSampleInputChange(input: String) {
        _uiState.update { it.copy(sampleInput = input) }
        parseJob?.cancel()
        parseJob = viewModelScope.launch {
            val clauses = if (input.isBlank()) emptyList() else parseOffMainThread(input)
            _uiState.update { it.copy(previewClauses = clauses) }
        }
    }

    fun completeOnboarding() {
        val current = _uiState.value
        val trimmedName = current.walletName.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(currentStep = OnboardingStep.WALLET, walletNameError = true) }
            return
        }
        saveWalletAndFinish(
            walletName = trimmedName,
            initialBalance = current.initialBalance.toLongOrNull() ?: 0L,
        )
    }

    /** Bỏ qua vẫn tạo một ví [defaultWalletName] số dư 0, để luôn có ví mặc định khi ghi giao dịch. */
    fun skipOnboarding(defaultWalletName: String) {
        saveWalletAndFinish(walletName = defaultWalletName.trim(), initialBalance = 0L)
    }

    private suspend fun parseOffMainThread(input: String): List<ParsedClause> = withContext(defaultDispatcher) {
        TransactionParser.parse(sentence = VietnameseNormalizer.normalize(input), clock = clock)
    }

    private fun saveWalletAndFinish(walletName: String, initialBalance: Long) {
        val current = _uiState.value
        if (current.isSaving || current.isCompleted) return
        _uiState.update { it.copy(isSaving = true, saveError = false) }

        viewModelScope.launch {
            try {
                val wallet = Wallet(
                    id = createdWalletId ?: 0L,
                    name = walletName,
                    initialBalance = Money(initialBalance),
                    icon = DEFAULT_WALLET_ICON,
                    color = DEFAULT_WALLET_COLOR,
                )
                val walletId = walletRepository.upsertWallet(wallet)
                createdWalletId = walletId
                defaultWalletManager.setDefaultWallet(walletId)
                userDataRepository.setOnboardingCompleted(true)
                _uiState.update { it.copy(isSaving = false, isCompleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, saveError = true) }
            }
        }
    }
}
