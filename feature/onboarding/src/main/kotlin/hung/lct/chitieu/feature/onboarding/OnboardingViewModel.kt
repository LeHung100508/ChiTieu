package hung.lct.chitieu.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.parser.TransactionParser
import hung.lct.chitieu.core.parser.VietnameseNormalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private const val STEP_WELCOME = 0
private const val STEP_WALLET = 1
private const val STEP_SAMPLE = 2
private const val MAX_BALANCE_DIGITS = 15
private const val DEFAULT_WALLET_ICON = "account_balance_wallet"
private const val DEFAULT_WALLET_COLOR = 0xFF1B6B4AL

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val userDataRepository: UserDataRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUIState())
    val uiState: StateFlow<OnboardingUIState> = _uiState.asStateFlow()

    fun onNextStep() {
        _uiState.update { state ->
            when (state.currentStep) {
                STEP_WELCOME -> state.copy(currentStep = STEP_WALLET, saveError = false)

                STEP_WALLET -> {
                    if (state.walletName.isBlank()) {
                        state.copy(walletNameError = true)
                    } else {
                        state.copy(
                            currentStep = STEP_SAMPLE,
                            walletNameError = false,
                            saveError = false,
                        )
                    }
                }

                else -> state
            }
        }
    }

    fun onPreviousStep() {
        _uiState.update { state ->
            if (state.isSaving || state.currentStep <= STEP_WELCOME) {
                state
            } else {
                state.copy(currentStep = state.currentStep - 1, saveError = false)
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
        val clauses = if (input.isNotBlank()) {
            val normalized = VietnameseNormalizer.normalize(input)
            TransactionParser.parse(sentence = normalized, clock = clock)
        } else {
            emptyList()
        }
        _uiState.update { it.copy(sampleInput = input, previewClauses = clauses) }
    }

    fun completeOnboarding() {
        val current = _uiState.value
        if (current.isSaving || current.isCompleted) return
        val trimmedName = current.walletName.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(currentStep = STEP_WALLET, walletNameError = true) }
            return
        }
        val balanceAmount = current.initialBalance.toLongOrNull() ?: 0L

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = false) }
            try {
                val wallet = Wallet(
                    name = trimmedName,
                    initialBalance = Money(balanceAmount),
                    icon = DEFAULT_WALLET_ICON,
                    color = DEFAULT_WALLET_COLOR,
                )
                val walletId = walletRepository.upsertWallet(wallet)
                userDataRepository.setDefaultWalletId(walletId)
                userDataRepository.setOnboardingCompleted(true)
                _uiState.update { it.copy(isSaving = false, isCompleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    fun skipOnboarding() {
        val current = _uiState.value
        if (current.isSaving || current.isCompleted) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = false) }
            try {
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
