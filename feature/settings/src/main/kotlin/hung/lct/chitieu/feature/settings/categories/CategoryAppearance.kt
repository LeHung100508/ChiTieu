package hung.lct.chitieu.feature.settings.categories

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import hung.lct.chitieu.core.model.Category
import hung.lct.chitieu.core.ui.category.CategoryNameResources
import hung.lct.chitieu.feature.settings.R

private const val COLOR_JADE = 0xFF1B6B4AL
private const val COLOR_BLUE = 0xFF1565C0L
private const val COLOR_ORANGE = 0xFFE65100L
private const val COLOR_TEAL = 0xFF00897BL
private const val COLOR_AMBER = 0xFFF9A825L
private const val COLOR_PURPLE = 0xFF7B1FA2L
private const val COLOR_PINK = 0xFFC2185BL
private const val COLOR_RED = 0xFFD32F2FL

internal data class CategoryIconOption(
    val key: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

internal data class CategoryColorOption(
    val colorLong: Long,
    @param:StringRes val labelRes: Int,
)

internal val categoryIconOptions: List<CategoryIconOption> = listOf(
    CategoryIconOption("restaurant", R.string.categories_icon_restaurant, Icons.Default.Restaurant),
    CategoryIconOption("shopping_cart", R.string.categories_icon_shopping_cart, Icons.Default.ShoppingCart),
    CategoryIconOption("directions_car", R.string.categories_icon_directions_car, Icons.Default.DirectionsCar),
    CategoryIconOption("shopping_bag", R.string.categories_icon_shopping_bag, Icons.Default.ShoppingBag),
    CategoryIconOption("receipt_long", R.string.categories_icon_receipt_long, Icons.AutoMirrored.Filled.ReceiptLong),
    CategoryIconOption("home", R.string.categories_icon_home, Icons.Default.Home),
    CategoryIconOption("movie", R.string.categories_icon_movie, Icons.Default.Movie),
    CategoryIconOption("medical_services", R.string.categories_icon_medical_services, Icons.Default.MedicalServices),
    CategoryIconOption("school", R.string.categories_icon_school, Icons.Default.School),
    CategoryIconOption("family_restroom", R.string.categories_icon_family_restroom, Icons.Default.FamilyRestroom),
    CategoryIconOption("pets", R.string.categories_icon_pets, Icons.Default.Pets),
    CategoryIconOption("face", R.string.categories_icon_face, Icons.Default.Face),
    CategoryIconOption("more_horiz", R.string.categories_icon_more_horiz, Icons.Default.MoreHoriz),
    CategoryIconOption("payments", R.string.categories_icon_payments, Icons.Default.Payments),
    CategoryIconOption("card_giftcard", R.string.categories_icon_card_giftcard, Icons.Default.CardGiftcard),
    CategoryIconOption("redeem", R.string.categories_icon_redeem, Icons.Default.Redeem),
    CategoryIconOption("trending_up", R.string.categories_icon_trending_up, Icons.AutoMirrored.Filled.TrendingUp),
    CategoryIconOption("attach_money", R.string.categories_icon_attach_money, Icons.Default.AttachMoney),
)

internal val categoryColorOptions: List<CategoryColorOption> = listOf(
    CategoryColorOption(DEFAULT_CATEGORY_COLOR, R.string.categories_color_slate),
    CategoryColorOption(COLOR_JADE, R.string.wallets_color_green),
    CategoryColorOption(COLOR_BLUE, R.string.wallets_color_blue),
    CategoryColorOption(COLOR_ORANGE, R.string.categories_color_orange),
    CategoryColorOption(COLOR_TEAL, R.string.categories_color_teal),
    CategoryColorOption(COLOR_AMBER, R.string.wallets_color_amber),
    CategoryColorOption(COLOR_PURPLE, R.string.wallets_color_purple),
    CategoryColorOption(COLOR_PINK, R.string.categories_color_pink),
    CategoryColorOption(COLOR_RED, R.string.wallets_color_red),
)

internal fun categoryIconVector(
    iconKey: String,
): ImageVector = categoryIconOptions.firstOrNull { it.key == iconKey }?.icon ?: Icons.Default.MoreHoriz

@Composable
internal fun resolveCategoryName(category: Category): String {
    val nameRes = category.seedKey?.let { CategoryNameResources.nameResFor(it) }
    return if (nameRes != null) stringResource(nameRes) else category.name.orEmpty()
}
