package hung.lct.chitieu.core.database.seed

import androidx.annotation.StringRes
import hung.lct.chitieu.core.database.R
import hung.lct.chitieu.core.database.model.CategoryEntity
import hung.lct.chitieu.core.model.CategoryType

private const val COLOR_FOOD_DINING = 0xFFE65100L
private const val COLOR_GROCERIES = 0xFF2E7D32L
private const val COLOR_TRANSPORTATION = 0xFF1565C0L
private const val COLOR_SHOPPING = 0xFFC2185BL
private const val COLOR_BILLS = 0xFFF9A825L
private const val COLOR_HOUSING = 0xFF5D4037L
private const val COLOR_ENTERTAINMENT = 0xFF7B1FA2L
private const val COLOR_HEALTH = 0xFFD32F2FL
private const val COLOR_EDUCATION = 0xFF00838FL
private const val COLOR_FAMILY = 0xFFAD1457L
private const val COLOR_PETS = 0xFF8D6E63L
private const val COLOR_PERSONAL = 0xFF00897BL
private const val COLOR_OTHER_EXPENSE = 0xFF546E7AL

private const val COLOR_INCOME_SALARY = 0xFF1B6B4AL
private const val COLOR_INCOME_BONUS = 0xFFEF6C00L
private const val COLOR_INCOME_GIFT = 0xFF8E24AAL
private const val COLOR_INCOME_INVESTMENT = 0xFF0277BDL
private const val COLOR_OTHER_INCOME = 0xFF455A64L

object DefaultCategories {

    private data class SeedSpec(
        val seedKey: String,
        val type: CategoryType,
        val icon: String,
        val color: Long,
        val sortOrder: Int,
        @get:StringRes val nameRes: Int,
    )

    private val specs: List<SeedSpec> = listOf(
        SeedSpec(
            seedKey = "food_dining",
            type = CategoryType.EXPENSE,
            icon = "restaurant",
            color = COLOR_FOOD_DINING,
            sortOrder = 1,
            nameRes = R.string.category_food_dining,
        ),
        SeedSpec(
            seedKey = "groceries",
            type = CategoryType.EXPENSE,
            icon = "shopping_cart",
            color = COLOR_GROCERIES,
            sortOrder = 2,
            nameRes = R.string.category_groceries,
        ),
        SeedSpec(
            seedKey = "transportation",
            type = CategoryType.EXPENSE,
            icon = "directions_car",
            color = COLOR_TRANSPORTATION,
            sortOrder = 3,
            nameRes = R.string.category_transportation,
        ),
        SeedSpec(
            seedKey = "shopping",
            type = CategoryType.EXPENSE,
            icon = "shopping_bag",
            color = COLOR_SHOPPING,
            sortOrder = 4,
            nameRes = R.string.category_shopping,
        ),
        SeedSpec(
            seedKey = "bills",
            type = CategoryType.EXPENSE,
            icon = "receipt_long",
            color = COLOR_BILLS,
            sortOrder = 5,
            nameRes = R.string.category_bills,
        ),
        SeedSpec(
            seedKey = "housing",
            type = CategoryType.EXPENSE,
            icon = "home",
            color = COLOR_HOUSING,
            sortOrder = 6,
            nameRes = R.string.category_housing,
        ),
        SeedSpec(
            seedKey = "entertainment",
            type = CategoryType.EXPENSE,
            icon = "movie",
            color = COLOR_ENTERTAINMENT,
            sortOrder = 7,
            nameRes = R.string.category_entertainment,
        ),
        SeedSpec(
            seedKey = "health",
            type = CategoryType.EXPENSE,
            icon = "medical_services",
            color = COLOR_HEALTH,
            sortOrder = 8,
            nameRes = R.string.category_health,
        ),
        SeedSpec(
            seedKey = "education",
            type = CategoryType.EXPENSE,
            icon = "school",
            color = COLOR_EDUCATION,
            sortOrder = 9,
            nameRes = R.string.category_education,
        ),
        SeedSpec(
            seedKey = "family",
            type = CategoryType.EXPENSE,
            icon = "family_restroom",
            color = COLOR_FAMILY,
            sortOrder = 10,
            nameRes = R.string.category_family,
        ),
        SeedSpec(
            seedKey = "pets",
            type = CategoryType.EXPENSE,
            icon = "pets",
            color = COLOR_PETS,
            sortOrder = 11,
            nameRes = R.string.category_pets,
        ),
        SeedSpec(
            seedKey = "personal",
            type = CategoryType.EXPENSE,
            icon = "face",
            color = COLOR_PERSONAL,
            sortOrder = 12,
            nameRes = R.string.category_personal,
        ),
        SeedSpec(
            seedKey = "other_expense",
            type = CategoryType.EXPENSE,
            icon = "more_horiz",
            color = COLOR_OTHER_EXPENSE,
            sortOrder = 13,
            nameRes = R.string.category_other_expense,
        ),
        SeedSpec(
            seedKey = "income_salary",
            type = CategoryType.INCOME,
            icon = "payments",
            color = COLOR_INCOME_SALARY,
            sortOrder = 1,
            nameRes = R.string.category_income_salary,
        ),
        SeedSpec(
            seedKey = "income_bonus",
            type = CategoryType.INCOME,
            icon = "card_giftcard",
            color = COLOR_INCOME_BONUS,
            sortOrder = 2,
            nameRes = R.string.category_income_bonus,
        ),
        SeedSpec(
            seedKey = "income_gift",
            type = CategoryType.INCOME,
            icon = "redeem",
            color = COLOR_INCOME_GIFT,
            sortOrder = 3,
            nameRes = R.string.category_income_gift,
        ),
        SeedSpec(
            seedKey = "income_investment",
            type = CategoryType.INCOME,
            icon = "trending_up",
            color = COLOR_INCOME_INVESTMENT,
            sortOrder = 4,
            nameRes = R.string.category_income_investment,
        ),
        SeedSpec(
            seedKey = "other_income",
            type = CategoryType.INCOME,
            icon = "attach_money",
            color = COLOR_OTHER_INCOME,
            sortOrder = 5,
            nameRes = R.string.category_other_income,
        ),
    )

    val entities: List<CategoryEntity> = specs.map { spec ->
        CategoryEntity(
            seedKey = spec.seedKey,
            name = null,
            type = spec.type,
            icon = spec.icon,
            color = spec.color,
            sortOrder = spec.sortOrder,
        )
    }

    private val nameResByKey: Map<String, Int> = specs.associate { it.seedKey to it.nameRes }

    @StringRes
    fun nameResFor(seedKey: String?): Int? = nameResByKey[seedKey]
}
