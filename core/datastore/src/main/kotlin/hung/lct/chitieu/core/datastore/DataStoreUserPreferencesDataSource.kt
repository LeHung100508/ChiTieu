package hung.lct.chitieu.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import hung.lct.chitieu.core.model.UserPreferences.Companion.MAX_MONTH_START_DAY
import hung.lct.chitieu.core.model.UserPreferences.Companion.MIN_MONTH_START_DAY
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DataStoreUserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesDataSource {

    private object Keys {
        val DEFAULT_WALLET_ID = longPreferencesKey("default_wallet_id")
        val MONTH_START_DAY = intPreferencesKey("month_start_day")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    override val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val rawDay = prefs[Keys.MONTH_START_DAY] ?: MIN_MONTH_START_DAY
            val safeDay = if (rawDay in MIN_MONTH_START_DAY..MAX_MONTH_START_DAY) {
                rawDay
            } else {
                MIN_MONTH_START_DAY
            }
            val rawTheme = prefs[Keys.THEME_MODE]
            val themeMode =
                ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM

            UserPreferences(
                defaultWalletId = prefs[Keys.DEFAULT_WALLET_ID],
                monthStartDay = safeDay,
                themeMode = themeMode,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            )
        }

    override suspend fun setDefaultWalletId(walletId: Long?) {
        dataStore.edit { prefs ->
            if (walletId == null) {
                prefs.remove(Keys.DEFAULT_WALLET_ID)
            } else {
                prefs[Keys.DEFAULT_WALLET_ID] = walletId
            }
        }
    }

    override suspend fun setMonthStartDay(day: Int) {
        require(day in MIN_MONTH_START_DAY..MAX_MONTH_START_DAY)
        dataStore.edit { prefs ->
            prefs[Keys.MONTH_START_DAY] = day
        }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }
}
