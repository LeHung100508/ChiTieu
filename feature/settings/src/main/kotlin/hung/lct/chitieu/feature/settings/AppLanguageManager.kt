package hung.lct.chitieu.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import javax.inject.Inject

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    VIETNAMESE("vi"),
    ENGLISH("en"),
}

interface AppLanguageManager {
    fun getCurrentLanguage(): AppLanguage
    fun setLanguage(language: AppLanguage)
}

class AppCompatLanguageManager @Inject constructor() : AppLanguageManager {
    override fun getCurrentLanguage(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return AppLanguage.SYSTEM
        return AppLanguage.entries.firstOrNull { it.languageTag == locales[0]?.language }
            ?: AppLanguage.SYSTEM
    }

    override fun setLanguage(language: AppLanguage) {
        val locales = if (language.languageTag.isNullOrBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(language.languageTag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
