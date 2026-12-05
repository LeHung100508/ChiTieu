package hung.lct.chitieu.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val SAMPLE_WALLET_ID = 10L
private const val SAMPLE_MONTH_START_DAY = 25
private const val INVALID_HIGH_DAY = 29
private const val CORRUPTED_DAY = 99

class DataStoreUserPreferencesDataSourceTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun userPreferences_whenEmpty_emitsDefaults() = runTest {
        val dataSource = createDataStore().let(::DataStoreUserPreferencesDataSource)
        assertEquals(UserPreferences(), dataSource.userPreferences.first())
    }

    @Test
    fun setters_updatePreferencesAndEmitNewValues() = runTest {
        val dataSource = DataStoreUserPreferencesDataSource(createDataStore())

        dataSource.userPreferences.test {
            assertEquals(UserPreferences(), awaitItem())
            dataSource.setDefaultWalletId(SAMPLE_WALLET_ID)
            assertEquals(SAMPLE_WALLET_ID, awaitItem().defaultWalletId)
            dataSource.setMonthStartDay(SAMPLE_MONTH_START_DAY)
            assertEquals(SAMPLE_MONTH_START_DAY, awaitItem().monthStartDay)
            dataSource.setThemeMode(ThemeMode.DARK)
            assertEquals(ThemeMode.DARK, awaitItem().themeMode)
            dataSource.setUseDynamicColor(true)
            assertEquals(true, awaitItem().useDynamicColor)
            dataSource.setOnboardingCompleted(true)
            assertEquals(true, awaitItem().onboardingCompleted)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun setDefaultWalletId_withNull_clearsExistingWalletId() = runTest {
        val dataSource = DataStoreUserPreferencesDataSource(createDataStore())
        dataSource.setDefaultWalletId(SAMPLE_WALLET_ID)
        dataSource.setDefaultWalletId(null)

        assertNull(dataSource.userPreferences.first().defaultWalletId)
    }

    @Test
    fun setMonthStartDay_outOfRange_throwsIllegalArgumentException() = runTest {
        val dataSource = DataStoreUserPreferencesDataSource(createDataStore())
        try {
            dataSource.setMonthStartDay(INVALID_HIGH_DAY)
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
        try {
            dataSource.setMonthStartDay(0)
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun userPreferences_whenRawValuesInvalid_fallsBackSafely() = runTest {
        val dataStore = createDataStore()
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("theme_mode")] = "UNKNOWN_MODE"
            prefs[intPreferencesKey("month_start_day")] = CORRUPTED_DAY
        }
        val dataSource = DataStoreUserPreferencesDataSource(dataStore)
        val loaded = dataSource.userPreferences.first()

        assertEquals(ThemeMode.SYSTEM, loaded.themeMode)
        assertEquals(1, loaded.monthStartDay)
    }

    private fun TestScope.createDataStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { tmpFolder.newFolder().resolve("user_preferences_test.preferences_pb") },
    )
}
