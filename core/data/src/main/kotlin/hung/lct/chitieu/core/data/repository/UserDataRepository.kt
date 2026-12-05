package hung.lct.chitieu.core.data.repository

import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserDataRepository {
    val userPreferences: Flow<UserPreferences>
    suspend fun setDefaultWalletId(walletId: Long?)

    /** Ném [IllegalArgumentException] nếu [day] nằm ngoài 1..28. */
    suspend fun setMonthStartDay(day: Int)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
}
