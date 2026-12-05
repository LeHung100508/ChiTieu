package hung.lct.chitieu.core.testing.repository

import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import hung.lct.chitieu.core.model.UserPreferences.Companion.MAX_MONTH_START_DAY
import hung.lct.chitieu.core.model.UserPreferences.Companion.MIN_MONTH_START_DAY
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeUserDataRepository : UserDataRepository {

    private val state = MutableStateFlow(UserPreferences())

    override val userPreferences: Flow<UserPreferences> = state.asStateFlow()

    override suspend fun setDefaultWalletId(walletId: Long?) {
        state.update { it.copy(defaultWalletId = walletId) }
    }

    override suspend fun setMonthStartDay(day: Int) {
        require(day in MIN_MONTH_START_DAY..MAX_MONTH_START_DAY) { "Ngày bắt đầu không hợp lệ $day" }
        state.update { it.copy(monthStartDay = day) }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        state.update { it.copy(useDynamicColor = enabled) }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.update { it.copy(onboardingCompleted = completed) }
    }
}
