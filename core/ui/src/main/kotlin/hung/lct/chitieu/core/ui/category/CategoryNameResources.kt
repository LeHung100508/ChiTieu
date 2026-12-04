package hung.lct.chitieu.core.ui.category

import androidx.annotation.StringRes
import hung.lct.chitieu.core.ui.R

object CategoryNameResources {

    private val nameResByKey: Map<String, Int> = mapOf(
        // 13 danh mục Chi
        "food_dining" to R.string.category_food_dining,
        "groceries" to R.string.category_groceries,
        "transportation" to R.string.category_transportation,
        "shopping" to R.string.category_shopping,
        "bills" to R.string.category_bills,
        "housing" to R.string.category_housing,
        "entertainment" to R.string.category_entertainment,
        "health" to R.string.category_health,
        "education" to R.string.category_education,
        "family" to R.string.category_family,
        "pets" to R.string.category_pets,
        "personal" to R.string.category_personal,
        "other_expense" to R.string.category_other_expense,

        // 5 danh mục Thu
        "income_salary" to R.string.category_income_salary,
        "income_bonus" to R.string.category_income_bonus,
        "income_gift" to R.string.category_income_gift,
        "income_investment" to R.string.category_income_investment,
        "other_income" to R.string.category_other_income,
    )

    @StringRes
    fun nameResFor(seedKey: String?): Int? = nameResByKey[seedKey]

    val allSeedKeys: Set<String> = nameResByKey.keys
}
