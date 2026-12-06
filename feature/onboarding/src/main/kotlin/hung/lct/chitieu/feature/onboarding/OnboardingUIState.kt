package hung.lct.chitieu.feature.onboarding

import hung.lct.chitieu.core.parser.ParsedClause

enum class OnboardingStep {
    WELCOME,
    WALLET,
    SAMPLE,
}

data class OnboardingUIState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val walletName: String = "",
    val initialBalance: String = "",
    val walletNameError: Boolean = false,
    val sampleInput: String = "",
    val previewClauses: List<ParsedClause> = emptyList(),
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false,
    val saveError: Boolean = false,
)
