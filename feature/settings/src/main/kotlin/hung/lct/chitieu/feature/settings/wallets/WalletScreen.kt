package hung.lct.chitieu.feature.settings.wallets

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hung.lct.chitieu.core.designsystem.component.AmountText
import hung.lct.chitieu.core.designsystem.component.AmountType
import hung.lct.chitieu.core.designsystem.component.CategoryIcon
import hung.lct.chitieu.core.designsystem.theme.ChiTieuTheme
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance
import hung.lct.chitieu.feature.settings.R

private const val CONTAINER_ALPHA = 0.16f
private const val ARCHIVED_ALPHA = 0.65f
private const val PREVIEW_CASH_ID = 1L
private const val PREVIEW_VCB_ID = 2L
private const val PREVIEW_OLD_ID = 3L
private const val PREVIEW_MOMO_ID = 4L
private const val PREVIEW_CASH_BALANCE = 820_000L
private const val PREVIEW_VCB_BALANCE = 12_400_000L
private const val PREVIEW_MOMO_BALANCE = -350_000L

@Composable
fun WalletsRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WalletsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WalletsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    uiState: WalletsUiState,
    onAction: (WalletsAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.wallets_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.wallets_navigate_back_content_description),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState is WalletsUiState.Ready) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(WalletsAction.OpenCreate) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.wallets_add)) },
                )
            }
        },
    ) { innerPadding ->
        when (uiState) {
            WalletsUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is WalletsUiState.Ready -> {
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                ) {
                    if (uiState.actionError) {
                        Text(
                            text = stringResource(R.string.wallets_action_error),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp),
                        )
                    }

                    if (uiState.activeWallets.isEmpty() && uiState.archivedWallets.isEmpty()) {
                        WalletsEmptyState(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                top = 16.dp,
                                start = 16.dp,
                                end = 16.dp,
                                bottom = 88.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            // Luôn giữ ít nhất một ví hoạt động để nhập nhanh có ví mặc định.
                            val canArchiveActive = uiState.activeWallets.size > 1
                            items(items = uiState.activeWallets, key = { it.wallet.id }) { item ->
                                WalletRowCard(
                                    item = item,
                                    isDefault = item.wallet.id == uiState.defaultWalletId,
                                    canToggleArchive = canArchiveActive,
                                    onAction = onAction,
                                )
                            }
                            if (uiState.archivedWallets.isNotEmpty()) {
                                item(key = "archived_header") {
                                    Text(
                                        text = stringResource(R.string.wallets_archived_section_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                                    )
                                }
                                items(
                                    items = uiState.archivedWallets,
                                    key = { it.wallet.id },
                                ) { item ->
                                    WalletRowCard(
                                        item = item,
                                        isDefault = item.wallet.id == uiState.defaultWalletId,
                                        canToggleArchive = true,
                                        onAction = onAction,
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.editorState?.let { editorState ->
                    WalletEditorSheet(editorState = editorState, onAction = onAction)
                }
            }
        }
    }
}

@Composable
private fun WalletRowCard(
    item: WalletWithBalance,
    isDefault: Boolean,
    canToggleArchive: Boolean,
    onAction: (WalletsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wallet = item.wallet
    val cardAlpha = if (wallet.isArchived) ARCHIVED_ALPHA else 1f
    val walletColor = Color(wallet.color)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryIcon(
                    icon = walletIconVector(wallet.icon),
                    contentDescription = stringResource(
                        R.string.wallets_icon_content_description,
                        wallet.name,
                    ),
                    containerColor = walletColor.copy(alpha = CONTAINER_ALPHA),
                    contentColor = walletColor,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isDefault) {
                            Spacer(modifier = Modifier.width(8.dp))
                            DefaultWalletBadge()
                        }
                    }
                    if (wallet.aliases.isNotEmpty()) {
                        Text(
                            text = wallet.aliases.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val isNegative = item.balance.amount < 0L
                AmountText(
                    amount = item.balance.amount,
                    type = if (isNegative) AmountType.EXPENSE else AmountType.INCOME,
                    style = MaterialTheme.typography.titleMedium,
                    // formatVnd lấy trị tuyệt đối, nên số dư âm phải bật dấu trừ.
                    includePrefix = isNegative,
                )

                IconButton(onClick = { onAction(WalletsAction.OpenEdit(wallet)) }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(
                            R.string.wallets_edit_content_description,
                            wallet.name,
                        ),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!wallet.isArchived && !isDefault) {
                    TextButton(onClick = { onAction(WalletsAction.SetDefaultWallet(wallet.id)) }) {
                        Text(stringResource(R.string.wallets_action_set_default))
                    }
                }
                if (canToggleArchive) {
                    TextButton(
                        onClick = {
                            onAction(
                                WalletsAction.SetWalletArchived(
                                    wallet.id,
                                    !wallet.isArchived,
                                ),
                            )
                        },
                    ) {
                        Text(
                            stringResource(
                                if (wallet.isArchived) {
                                    R.string.wallets_action_unarchive
                                } else {
                                    R.string.wallets_action_archive
                                },
                            ),
                        )
                    }
                }
            }
            if (!canToggleArchive) {
                Text(
                    text = stringResource(R.string.wallets_archive_last_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Huy hiệu chỉ để hiển thị: không bấm được, nên TalkBack không đọc như một nút bị tắt. */
@Composable
private fun DefaultWalletBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.wallets_default_badge),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun WalletsEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.wallets_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.wallets_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Wallets - Light", showBackground = true)
@Composable
private fun WalletsLightPreview() {
    ChiTieuTheme(darkTheme = false) { WalletsPreviewContent() }
}

@Preview(name = "Wallets - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun WalletsDarkPreview() {
    ChiTieuTheme(darkTheme = true) { WalletsPreviewContent() }
}

@Composable
private fun WalletsPreviewContent() {
    val cash = WalletWithBalance(
        wallet = Wallet(
            id = PREVIEW_CASH_ID,
            name = "Tiền mặt",
            initialBalance = Money(PREVIEW_CASH_BALANCE),
            icon = DEFAULT_WALLET_ICON,
            color = DEFAULT_WALLET_COLOR,
        ),
        balance = Money(PREVIEW_CASH_BALANCE),
    )
    val vcb = WalletWithBalance(
        wallet = Wallet(
            id = PREVIEW_VCB_ID,
            name = "VCB",
            icon = "bank",
            color = walletColorOptions[1].colorLong,
            aliases = listOf("vcb", "thẻ"),
        ),
        balance = Money(PREVIEW_VCB_BALANCE),
    )
    val momo = WalletWithBalance(
        wallet = Wallet(
            id = PREVIEW_MOMO_ID,
            name = "MoMo",
            icon = "card",
            color = walletColorOptions[3].colorLong,
            aliases = listOf("momo"),
        ),
        balance = Money(PREVIEW_MOMO_BALANCE),
    )
    val old = WalletWithBalance(
        wallet = Wallet(
            id = PREVIEW_OLD_ID,
            name = "Ví cũ",
            icon = "card",
            color = walletColorOptions[2].colorLong,
            isArchived = true,
        ),
        balance = Money.ZERO,
    )
    WalletsScreen(
        uiState = WalletsUiState.Ready(
            activeWallets = listOf(cash, vcb, momo),
            archivedWallets = listOf(old),
            defaultWalletId = PREVIEW_CASH_ID,
        ),
        onAction = {},
        onNavigateBack = {},
    )
}
