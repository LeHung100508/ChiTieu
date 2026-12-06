package hung.lct.chitieu.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import hung.lct.chitieu.core.designsystem.component.AmountText
import hung.lct.chitieu.core.designsystem.component.AmountType
import hung.lct.chitieu.core.designsystem.component.ChiTieuChip
import hung.lct.chitieu.core.parser.ParsedClause
import hung.lct.chitieu.core.ui.category.CategoryNameResources
import kotlin.collections.forEach

@Composable
internal fun SampleStepContent(
    sampleInput: String,
    previewClauses: List<ParsedClause>,
    onSampleInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sampleChips = listOf(
        stringResource(R.string.onboarding_sample_chip_1),
        stringResource(R.string.onboarding_sample_chip_2),
        stringResource(R.string.onboarding_sample_chip_3),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_sample_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.onboarding_sample_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = sampleInput,
            onValueChange = onSampleInputChange,
            label = { Text(stringResource(R.string.onboarding_sample_input_label)) },
            placeholder = { Text(stringResource(R.string.onboarding_sample_input_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sampleChips.forEach { sample ->
                ChiTieuChip(
                    label = sample,
                    isHighlighted = sampleInput == sample,
                    onClick = { onSampleInputChange(sample) },
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (previewClauses.isEmpty()) {
                    Text(
                        text = stringResource(R.string.onboarding_sample_preview_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.onboarding_sample_preview_title, previewClauses.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    previewClauses.forEach { clause ->
                        DraftClauseRow(clause = clause)
                    }
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.onboarding_sample_preview_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftClauseRow(clause: ParsedClause, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AmountText(
            amount = clause.amount.value,
            type = AmountType.EXPENSE,
            includePrefix = true,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = clause.note.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        CategoryNameResources.nameResFor(clause.category.categoryKey)?.let { categoryRes ->
            ChiTieuChip(
                label = stringResource(categoryRes),
                onClick = {},
            )
        }
    }
}

@Composable
internal fun WalletStepContent(
    walletName: String,
    initialBalance: String,
    walletNameError: Boolean,
    onWalletNameChange: (String) -> Unit,
    onInitialBalanceChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_wallet_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.onboarding_wallet_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = walletName,
            onValueChange = onWalletNameChange,
            label = { Text(stringResource(R.string.onboarding_wallet_name_label)) },
            placeholder = { Text(stringResource(R.string.onboarding_wallet_name_placeholder)) },
            isError = walletNameError,
            supportingText = if (walletNameError) {
                { Text(stringResource(R.string.onboarding_wallet_name_error)) }
            } else {
                null
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = initialBalance,
            onValueChange = onInitialBalanceChange,
            label = { Text(stringResource(R.string.onboarding_wallet_balance_label)) },
            placeholder = { Text(stringResource(R.string.onboarding_wallet_balance_placeholder)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun WelcomeStepContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            modifier = Modifier.size(96.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(
                        R.string.onboarding_welcome_illustration_content_description,
                    ),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.onboarding_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
