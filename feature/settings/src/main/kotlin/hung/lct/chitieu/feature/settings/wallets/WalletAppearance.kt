package hung.lct.chitieu.feature.settings.wallets

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import hung.lct.chitieu.feature.settings.R

private const val COLOR_BLUE = 0xFF1565C0L
private const val COLOR_AMBER = 0xFFF9A825L
private const val COLOR_PURPLE = 0xFF7B1FA2L
private const val COLOR_RED = 0xFFD32F2FL

internal data class WalletIconOption(
    val key: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

internal data class WalletColorOption(
    val colorLong: Long,
    @param:StringRes val labelRes: Int,
)

internal val walletIconOptions: List<WalletIconOption> = listOf(
    WalletIconOption(DEFAULT_WALLET_ICON, R.string.wallets_icon_wallet, Icons.Default.AccountBalanceWallet),
    WalletIconOption("bank", R.string.wallets_icon_bank, Icons.Default.AccountBalance),
    WalletIconOption("card", R.string.wallets_icon_card, Icons.Default.CreditCard),
    WalletIconOption("shopping", R.string.wallets_icon_shopping, Icons.Default.ShoppingCart),
    WalletIconOption("savings", R.string.wallets_icon_savings, Icons.Default.Savings),
)

internal val walletColorOptions: List<WalletColorOption> = listOf(
    WalletColorOption(DEFAULT_WALLET_COLOR, R.string.wallets_color_green),
    WalletColorOption(COLOR_BLUE, R.string.wallets_color_blue),
    WalletColorOption(COLOR_AMBER, R.string.wallets_color_amber),
    WalletColorOption(COLOR_PURPLE, R.string.wallets_color_purple),
    WalletColorOption(COLOR_RED, R.string.wallets_color_red),
)

internal fun walletIconVector(
    iconKey: String,
): ImageVector = walletIconOptions.firstOrNull { it.key == iconKey }?.icon ?: Icons.Default.AccountBalanceWallet
