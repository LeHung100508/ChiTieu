package hung.lct.chitieu.feature.settings.wallets

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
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
    WalletIconOption(DEFAULT_WALLET_ICON, R.string.wallets_icon_wallet, Icons.Default.AccountBox),
    WalletIconOption("bank", R.string.wallets_icon_bank, Icons.Default.Home),
    WalletIconOption("card", R.string.wallets_icon_card, Icons.Default.Star),
    WalletIconOption("shopping", R.string.wallets_icon_shopping, Icons.Default.ShoppingCart),
    WalletIconOption("savings", R.string.wallets_icon_savings, Icons.Default.Favorite),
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
): ImageVector = walletIconOptions.firstOrNull { it.key == iconKey }?.icon ?: Icons.Default.AccountBox
