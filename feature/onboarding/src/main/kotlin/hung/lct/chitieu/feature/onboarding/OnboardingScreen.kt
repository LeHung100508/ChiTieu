package hung.lct.chitieu.feature.onboarding

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hung.lct.chitieu.core.designsystem.theme.ChiTieuTheme
import hung.lct.chitieu.core.parser.ParsedAmount
import hung.lct.chitieu.core.parser.ParsedCategory
import hung.lct.chitieu.core.parser.ParsedClause
import hung.lct.chitieu.core.parser.ParsedDateTime
import java.time.LocalDateTime

private const val STEP_WELCOME = 0
private const val STEP_WALLET = 1
private const val STEP_SAMPLE = 2
private const val TOTAL_STEPS = 3

@Composable
fun OnboardingRoute(
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultWalletName = stringResource(R.string.onboarding_wallet_default_name)

    LaunchedEffect(Unit) {
        if (uiState.walletName.isEmpty()) {
            viewModel.onWalletNameChange(defaultWalletName)
        }
    }

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) {
            onCompleted()
        }
    }

    OnboardingScreen(
        uiState = uiState,
        onNextStep = viewModel::onNextStep,
        onPreviousStep = viewModel::onPreviousStep,
        onSkip = viewModel::skipOnboarding,
        onWalletNameChange = viewModel::onWalletNameChange,
        onInitialBalanceChange = viewModel::onInitialBalanceChange,
        onSampleInputChange = viewModel::onSampleInputChange,
        onComplete = viewModel::completeOnboarding,
        modifier = modifier,
    )
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUIState,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onSkip: () -> Unit,
    onWalletNameChange: (String) -> Unit,
    onInitialBalanceChange: (String) -> Unit,
    onSampleInputChange: (String) -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            // 1. Hàng trên: nút "Bỏ qua" căn phải, chạm >= 48.dp
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onSkip,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(R.string.onboarding_skip))
                }
            }

            // 2. Phần giữa: nội dung từng bước (cuộn được khi màn nhỏ / font 200%)
            AnimatedContent(
                targetState = uiState.currentStep,
                label = "onboarding_step",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (step) {
                        STEP_WELCOME -> WelcomeStepContent()

                        STEP_WALLET -> WalletStepContent(
                            walletName = uiState.walletName,
                            initialBalance = uiState.initialBalance,
                            walletNameError = uiState.walletNameError,
                            onWalletNameChange = onWalletNameChange,
                            onInitialBalanceChange = onInitialBalanceChange,
                        )

                        else -> SampleStepContent(
                            sampleInput = uiState.sampleInput,
                            previewClauses = uiState.previewClauses,
                            onSampleInputChange = onSampleInputChange,
                        )
                    }
                }
            }

            // 3. Lỗi lưu (nếu có) + 3 chấm chỉ báo bước + hàng nút điều hướng đáy
            if (uiState.saveError) {
                Text(
                    text = stringResource(R.string.onboarding_save_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            StepIndicator(
                currentStep = uiState.currentStep,
                totalSteps = TOTAL_STEPS,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 16.dp),
            )

            OnboardingBottomActions(
                currentStep = uiState.currentStep,
                isSaving = uiState.isSaving,
                onPreviousStep = onPreviousStep,
                onNextStep = onNextStep,
                onComplete = onComplete,
            )
        }
    }
}

@Composable
private fun OnboardingBottomActions(
    currentStep: Int,
    isSaving: Boolean,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryLabelRes = when {
        isSaving -> R.string.onboarding_saving
        currentStep == STEP_WELCOME -> R.string.onboarding_start
        currentStep == STEP_WALLET -> R.string.onboarding_next
        else -> R.string.onboarding_finish
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (currentStep > STEP_WELCOME) {
            OutlinedButton(
                onClick = onPreviousStep,
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.onboarding_back))
            }
        }
        Button(
            onClick = if (currentStep == STEP_SAMPLE) onComplete else onNextStep,
            enabled = !isSaving,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
        ) {
            Text(text = stringResource(primaryLabelRes))
        }
    }
}

@Composable
private fun StepIndicator(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        R.string.onboarding_step_indicator_content_description,
        currentStep + 1,
        totalSteps,
    )
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalSteps) { index ->
            val isSelected = index == currentStep
            Box(
                modifier = Modifier
                    .size(if (isSelected) 10.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
            )
        }
    }
}

@Preview(name = "Onboarding Sample - Light", showBackground = true)
@Composable
private fun OnboardingSampleLightPreview() {
    ChiTieuTheme(darkTheme = false) {
        OnboardingSamplePreviewContent()
    }
}

@Preview(
    name = "Onboarding Sample - Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
private fun OnboardingSampleDarkPreview() {
    ChiTieuTheme(darkTheme = true) {
        OnboardingSamplePreviewContent()
    }
}

@Composable
private fun OnboardingSamplePreviewContent() {
    val sampleText = "phở 45k, cafe 29k"
    val previewDateTime = LocalDateTime.parse("2026-10-10T03:00:00")

    val clauses = listOf(
        ParsedClause(
            amount = ParsedAmount(value = 45000L, startIndex = 4, endIndex = 7, tokenRange = 1..1),
            dateTime = ParsedDateTime(
                localDateTime = previewDateTime,
                startIndex = -1,
                endIndex = -1,
                tokenRange = null,
            ),
            category = ParsedCategory(
                categoryKey = "food_dining",
                confidence = 1.0,
                matchedKeyword = "phở",
                tokenRange = 0..0,
            ),
            note = "phở",
            tokenRange = 0..1,
        ),
        ParsedClause(
            amount = ParsedAmount(value = 29000L, startIndex = 14, endIndex = 17, tokenRange = 3..3),
            dateTime = ParsedDateTime(
                localDateTime = previewDateTime,
                startIndex = -1,
                endIndex = -1,
                tokenRange = null,
            ),
            category = ParsedCategory(
                categoryKey = "food_dining",
                confidence = 1.0,
                matchedKeyword = "cafe",
                tokenRange = 2..2,
            ),
            note = "cafe",
            tokenRange = 2..3,
        ),
    )

    OnboardingScreen(
        uiState = OnboardingUIState(
            currentStep = STEP_SAMPLE,
            sampleInput = sampleText,
            previewClauses = clauses,
        ),
        onNextStep = {},
        onPreviousStep = {},
        onSkip = {},
        onWalletNameChange = {},
        onInitialBalanceChange = {},
        onSampleInputChange = {},
        onComplete = {},
    )
}
