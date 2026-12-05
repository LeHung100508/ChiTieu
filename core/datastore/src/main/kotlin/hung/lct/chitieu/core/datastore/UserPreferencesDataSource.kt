package hung.lct.chitieu.core.datastore

import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesDataSource {
    val userPreferences: Flow<UserPreferences>
    suspend fun setDefaultWalletId(walletId: Long?)
    suspend fun setMonthStartDay(day: Int)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
}
