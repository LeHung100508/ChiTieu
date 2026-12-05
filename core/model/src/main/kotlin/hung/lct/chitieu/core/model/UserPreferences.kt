package hung.lct.chitieu.core.model

data class UserPreferences(
    val defaultWalletId: Long? = null,
    val monthStartDay: Int = 1,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val onboardingCompleted: Boolean = false,
) {
    companion object {
        const val MIN_MONTH_START_DAY = 1
        const val MAX_MONTH_START_DAY = 28
    }
    init {
        require(monthStartDay in MIN_MONTH_START_DAY..MAX_MONTH_START_DAY) {
            "Ngày bắt đầu không hợp lệ $monthStartDay"
        }
    }
}
