package hung.lct.chitieu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

private const val MAX_DAY = 28
private const val INVALID_HIGH_DAY = 29

class UserPreferencesTest {

    @Test
    fun create_defaults_matchExpectedValues() {
        val prefs = UserPreferences()
        assertNull(prefs.defaultWalletId)
        assertEquals(1, prefs.monthStartDay)
        assertEquals(ThemeMode.SYSTEM, prefs.themeMode)
        assertFalse(prefs.useDynamicColor)
        assertFalse(prefs.onboardingCompleted)
    }

    @Test
    fun create_boundaryMonthStartDays_succeeds() {
        val minPrefs = UserPreferences(monthStartDay = 1)
        val maxPrefs = UserPreferences(monthStartDay = MAX_DAY)
        assertEquals(1, minPrefs.monthStartDay)
        assertEquals(MAX_DAY, maxPrefs.monthStartDay)
    }

    @Test
    fun create_zeroMonthStartDay_throwsException() {
        assertThrows(IllegalArgumentException::class.java) {
            UserPreferences(monthStartDay = 0)
        }
    }

    @Test
    fun create_monthStartDayAbove28_throwsException() {
        assertThrows(IllegalArgumentException::class.java) {
            UserPreferences(monthStartDay = INVALID_HIGH_DAY)
        }
    }
}
